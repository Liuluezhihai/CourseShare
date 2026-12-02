package com.courseshare.category.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.courseshare.category.dto.CategorySaveRequest;
import com.courseshare.category.entity.CmsCategory;
import com.courseshare.category.mapper.CategoryUsageMapper;
import com.courseshare.category.mapper.CmsCategoryMapper;
import com.courseshare.category.vo.CategoryTreeNode;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 分类业务服务层
 * 负责树形分类的新增、修改、状态切换、删除、树形组装、各种合法性校验
 * 规则：分类最多三级；父停用则子不能启用；父禁用时子自动禁用；同级名称唯一；防循环引用；乐观锁防并发覆盖
 */
@Service
public class CategoryService {

    // 分类主表Mapper，操作cms_category
    private final CmsCategoryMapper categoryMapper;
    // 分类统计专用Mapper，查询cms_article，统计分类下文章数量，用于删除校验
    private final CategoryUsageMapper usageMapper;

    /**
     * 构造器注入（推荐，方便单元测试，final变量强制赋值）
     */
    public CategoryService(CmsCategoryMapper categoryMapper, CategoryUsageMapper usageMapper) {
        this.categoryMapper = categoryMapper;
        this.usageMapper = usageMapper;
    }

    /**
     * 前台公开分类树
     * 场景：首页、筛选、游客浏览，只返回启用状态的分类
     */
    public List<CategoryTreeNode> publicTree() {
        // 构建查询条件：status=1 启用；按sortOrder升序，sortOrder相同按id升序
        List<CmsCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getStatus, 1)
                .orderByAsc(CmsCategory::getSortOrder)
                .orderByAsc(CmsCategory::getId));
        // includeDisabled=false：过滤禁用；withCounts=false：不加载文章统计，提升前台性能
        return buildTree(categories, false, false);
    }

    /**
     * 后台管理分类树
     * 场景：管理员后台管理，查看全部分类（启用+禁用），附带每个分类下已发布文章数量
     */
    public List<CategoryTreeNode> adminTree() {
        // 先按层级排序，再排序号，最后id；方便后台按层级展示
        List<CmsCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                .orderByAsc(CmsCategory::getLevel)
                .orderByAsc(CmsCategory::getSortOrder)
                .orderByAsc(CmsCategory::getId));
        // includeDisabled=true：保留禁用分类；withCounts=true：查询文章统计数量
        return buildTree(categories, true, true);
    }

    /**
     * 校验分类可用：分类本身存在+启用，并且整条祖先链全部启用
     * 场景：发布文章、选择分类时调用，保证选中的分类整条链路可用
     */
    public CmsCategory requireEnabled(Long id) {
        // 第一步：校验分类存在且未逻辑删除
        CmsCategory category = requireExisting(id);
        // 校验当前分类状态为启用
        if (!Integer.valueOf(1).equals(category.getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "分类已停用");
        }
        // 如果存在父分类，递归校验父分类也必须启用
        if (category.getParentId() != null && !Integer.valueOf(1).equals(requireExisting(category.getParentId()).getStatus())) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "父分类已停用");
        }
        return category;
    }

    /**
     * 基础校验：分类存在、没有被逻辑删除
     * 所有修改、查询单条分类的前置校验，统一抽离，避免重复代码
     */
    public CmsCategory requireExisting(Long id) {
        CmsCategory category = categoryMapper.selectById(id);
        // category == null 查不到；deleted=1 代表已经逻辑删除
        if (category == null || Integer.valueOf(1).equals(category.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }
        return category;
    }

    /**
     * BFS广度优先遍历，获取rootId下所有后代分类ID集合（子、孙、曾孙）
     * @param rootId 起始分类id
     * @param enabledOnly true：只收集启用的子分类；false：全部后代都收集
     */
    public Set<Long> descendantIds(Long rootId, boolean enabledOnly) {
        // 一次性查出所有分类，避免循环查库（N+1）
        List<CmsCategory> all = categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>());
        // key:父分类id，value：该父分类下所有子分类
        Map<Long, List<CmsCategory>> children = new HashMap<>();
        for (CmsCategory category : all) {
            // computeIfAbsent：key不存在则新建ArrayList，再add
            children.computeIfAbsent(category.getParentId(), key -> new ArrayList<>()).add(category);
        }
        Set<Long> result = new HashSet<>();
        // 队列，BFS广度优先
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            // 队首出队
            Long current = queue.removeFirst();
            // 取出当前节点所有子分类
            for (CmsCategory child : children.getOrDefault(current, List.of())) {
                // enabledOnly=false直接加入；true则判断child状态为启用才加入
                if (!enabledOnly || Integer.valueOf(1).equals(child.getStatus())) {
                    result.add(child.getId());
                }
                // 子节点入队，继续向下遍历
                queue.addLast(child.getId());
            }
        }
        return result;
    }

    /**
     * 获取所有启用分类的id集合，供上层业务过滤文章
     */
    public Set<Long> enabledCategoryIds() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                        .eq(CmsCategory::getStatus, 1))
                .stream()
                .map(CmsCategory::getId)
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * 新增分类，事务方法
     * 新增时校验：层级上限3级、同级名称唯一、父停用不能新建启用子分类
     */
    @Transactional
    public CmsCategory create(CategorySaveRequest request) {
        CmsCategory parent = null;
        int level = 1; // 不传parentId默认一级分类
        if (request.parentId() != null) {
            // 父分类必须存在
            parent = requireExisting(request.parentId());
            level = parent.getLevel() + 1;
            // 最大三级
            if (level > 3) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "分类最多支持三级");
            }
        }
        // 去除首尾空格，防止" 技术 "和"技术"判定为两个名称
        String name = request.name().trim();
        // 校验同级名称唯一，新增时excludeId传null
        ensureUniqueName(request.parentId(), name, null);
        // status不传默认1启用
        int status = request.status() == null ? 1 : request.status();
        // 父分类停用，不允许新建启用的子分类，保证状态链路一致
        if (parent != null && !Integer.valueOf(1).equals(parent.getStatus()) && status == 1) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "父分类停用时不能创建启用子分类");
        }

        // 组装实体
        CmsCategory category = new CmsCategory();
        category.setParentId(request.parentId());
        category.setName(name);
        category.setLevel(level);
        // sortOrder不传默认0
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setStatus(status);
        category.setDescription(request.description());
        category.setVersion(0); // 新建版本初始为0
        category.setDeleted(0); // 未删除
        categoryMapper.insert(category);
        return category;
    }

    /**
     * 编辑分类（全量更新），事务
     * 支持：修改名称、排序、描述、父分类、状态；支持拖拽移动分类
     * 重点校验：乐观锁、自引用、循环父子、移动后层级不超3级、同级名称唯一、状态联动
     */
    @Transactional
    public CmsCategory update(Long id, CategorySaveRequest request) {
        // 1. 校验分类存在
        CmsCategory existing = requireExisting(id);
        // 2. 乐观锁校验：前端携带版本和数据库版本不一致，说明别人已经修改过，直接冲突
        if (request.version() == null || !request.version().equals(existing.getVersion())) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 3. 不能自己作为自己的父分类
        if (request.parentId() != null && request.parentId().equals(id)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "分类不能作为自己的父分类");
        }

        // 一次性加载全部分类，用于循环校验、层级计算
        List<CmsCategory> all = categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>());
        Map<Long, CmsCategory> byId = new HashMap<>();
        all.forEach(category -> byId.put(category.getId(), category));
        // 4. 校验父子链路不能形成环（A→B→C→A）
        validateNoCycle(id, request.parentId(), byId);

        // 计算新层级
        int newLevel = 1;
        CmsCategory parent = null;
        if (request.parentId() != null) {
            parent = byId.get(request.parentId());
            if (parent == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "父分类不存在");
            }
            newLevel = parent.getLevel() + 1;
        }
        // 计算当前分类下最深子树深度，判断移动之后会不会超过三级上限
        int maxDescendantDepth = maxDescendantDepth(id, byId);
        if (newLevel + maxDescendantDepth > 3) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "移动后分类层级将超过三级");
        }

        // 名称去空格 + 同级唯一校验，编辑时excludeId传自己id，排除自身
        String name = request.name().trim();
        ensureUniqueName(request.parentId(), name, id);
        // status不传则保留原来状态
        int newStatus = request.status() == null ? existing.getStatus() : request.status();
        // 父分类停用，不能把当前分类改成启用
        if (parent != null && !Integer.valueOf(1).equals(parent.getStatus()) && newStatus == 1) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "父分类停用时不能启用子分类");
        }

        int oldLevel = existing.getLevel();
        // 如果层级发生变化（拖拽移动到别的父节点），批量更新所有后代的level
        if (oldLevel != newLevel) {
            int delta = newLevel - oldLevel;
            Set<Long> descendants = descendantIds(id, false);
            for (Long descendantId : descendants) {
                CmsCategory descendant = byId.get(descendantId);
                if (descendant != null) {
                    descendant.setLevel(descendant.getLevel() + delta);
                    categoryMapper.updateById(descendant);
                }
            }
        }

        // 覆盖字段
        existing.setParentId(request.parentId());
        existing.setName(name);
        existing.setLevel(newLevel);
        existing.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        existing.setDescription(request.description());
        int beforeStatus = existing.getStatus();
        existing.setStatus(newStatus);
        // updateById返回0：更新行数为0，代表版本冲突，已经被别人修改
        if (categoryMapper.updateById(existing) == 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 逻辑：本分类从启用改成禁用，自动禁用所有后代子分类
        if (beforeStatus == 1 && newStatus == 0) {
            disableDescendants(id);
        }
        // 重新查询返回最新数据（version已经自增）
        return categoryMapper.selectById(id);
    }

    /**
     * 单独切换分类启用/禁用状态，事务（PATCH接口调用）
     */
    @Transactional
    public void changeStatus(Long id, int status, int version) {
        CmsCategory existing = requireExisting(id);
        // 乐观锁校验
        if (!Integer.valueOf(version).equals(existing.getVersion())) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 如果是启用操作：父分类必须是启用状态
        if (status == 1) {
            if (existing.getParentId() != null) {
                requireEnabled(existing.getParentId());
            }
        }
        existing.setStatus(status);
        // 执行更新，判断是否更新成功
        if (categoryMapper.updateById(existing) == 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 如果本次是禁用，自动禁用全部后代
        if (status == 0) {
            disableDescendants(id);
        }
    }

    /**
     * 删除分类（逻辑删除），事务
     * 删除前置两道拦截：不能有子分类；分类下不能存在文章资源
     */
    @Transactional
    public void delete(Long id) {
        CmsCategory existing = requireExisting(id);
        // 查询是否存在子分类
        Long children = categoryMapper.selectCount(new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getParentId, id));
        if (children > 0) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "请先删除子分类");
        }
        // 查询该分类下是否还有未删除文章
        if (usageMapper.countResources(id) > 0) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "分类下仍有资源，不能删除");
        }
        // MP逻辑删除，底层执行update deleted=1
        categoryMapper.deleteById(existing.getId());
    }

    /**
     * 私有方法：批量禁用指定分类下所有后代子分类
     * 注意：批量更新不走MP自带@Version，需要手动写sql自增version
     */
    private void disableDescendants(Long id) {
        Set<Long> descendants = descendantIds(id, false);
        if (!descendants.isEmpty()) {
            categoryMapper.update(null, new LambdaUpdateWrapper<CmsCategory>()
                    .in(CmsCategory::getId, descendants)
                    .eq(CmsCategory::getStatus, 1) // 只修改当前启用的
                    .set(CmsCategory::getStatus, 0)
                    .setSql("version = version + 1"));
        }
    }

    /**
     * 私有校验：同级分类名称唯一
     * @param parentId 父分类id
     * @param name 分类名称
     * @param excludeId 编辑时排除自己id，新增时传null
     */
    private void ensureUniqueName(Long parentId, String name, Long excludeId) {
        LambdaQueryWrapper<CmsCategory> query = new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getName, name);
        // parentId为null：一级分类，判断parentId is null
        if (parentId == null) {
            query.isNull(CmsCategory::getParentId);
        } else {
            query.eq(CmsCategory::getParentId, parentId);
        }
        // 编辑场景：排除当前这条记录，避免和自己重名报错
        if (excludeId != null) {
            query.ne(CmsCategory::getId, excludeId);
        }
        // 查到数量>0，同级重名
        if (categoryMapper.selectCount(query) > 0) {
            throw new BusinessException(ErrorCode.DATA_CONFLICT, "同级分类名称不能重复");
        }
    }

    /**
     * 私有校验：防止循环引用
     * 向上追溯父链，不能追溯回自己，避免环形树
     */
    private void validateNoCycle(Long id, Long newParentId, Map<Long, CmsCategory> byId) {
        Long current = newParentId;
        while (current != null) {
            // 向上追溯到自己，形成环
            if (current.equals(id)) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "分类父子关系形成循环");
            }
            CmsCategory category = byId.get(current);
            current = category == null ? null : category.getParentId();
        }
    }

    /**
     * 计算当前分类的子树最大深度（包装方法）
     */
    private int maxDescendantDepth(Long id, Map<Long, CmsCategory> byId) {
        Map<Long, List<CmsCategory>> children = new HashMap<>();
        byId.values().forEach(category -> children
                .computeIfAbsent(category.getParentId(), key -> new ArrayList<>())
                .add(category));
        return maxDepth(id, children, 0);
    }

    /**
     * DFS递归，求子树最大深度
     * currentDepth：当前节点相对于起始节点的深度
     */
    private int maxDepth(Long id, Map<Long, List<CmsCategory>> children, int currentDepth) {
        List<CmsCategory> descendants = children.getOrDefault(id, List.of());
        int max = currentDepth;
        for (CmsCategory descendant : descendants) {
            max = Math.max(max, maxDepth(descendant.getId(), children, currentDepth + 1));
        }
        return max;
    }

    /**
     * 私有核心方法：把扁平列表组装成树形VO
     * @param categories 数据库查出的扁平分类列表
     * @param includeDisabled 是否保留禁用分类
     * @param withCounts 是否加载每个分类已发布文章数量
     */
    private List<CategoryTreeNode> buildTree(List<CmsCategory> categories, boolean includeDisabled, boolean withCounts) {
        Map<Long, Long> counts = new HashMap<>();
        // 如果需要统计数量，一次性查询所有分类的发布文章数，避免N+1
        if (withCounts) {
            for (Map<String, Object> row : usageMapper.countPublishedByCategory()) {
                Object id = row.get("categoryId");
                Object count = row.get("resourceCount");
                // 类型安全判断，防止类型转换异常
                if (id instanceof Number idNumber && count instanceof Number countNumber) {
                    counts.put(idNumber.longValue(), countNumber.longValue());
                }
            }
        }
        // LinkedHashMap：保证插入顺序，维持排序
        Map<Long, CategoryTreeNode> nodes = new LinkedHashMap<>();
        categories.stream()
                // 前台树会在这里过滤掉禁用分类
                .filter(category -> includeDisabled || Integer.valueOf(1).equals(category.getStatus()))
                // 排序：sortOrder优先，再id
                .sorted(Comparator.comparing(CmsCategory::getSortOrder).thenComparing(CmsCategory::getId))
                .forEach(category -> {
                    CategoryTreeNode node = new CategoryTreeNode();
                    node.setId(category.getId());
                    node.setParentId(category.getParentId());
                    node.setName(category.getName());
                    node.setLevel(category.getLevel());
                    node.setSortOrder(category.getSortOrder());
                    node.setStatus(category.getStatus());
                    node.setDescription(category.getDescription());
                    node.setVersion(category.getVersion());
                    // 取不到统计数量默认0
                    node.setResourceCount(counts.getOrDefault(category.getId(), 0L));
                    nodes.put(category.getId(), node);
                });

        List<CategoryTreeNode> roots = new ArrayList<>();
        // 遍历所有节点，挂载到父节点children集合
        for (CategoryTreeNode node : nodes.values()) {
            // 父id为空，或者父节点不在本次集合内 → 根节点
            if (node.getParentId() == null || !nodes.containsKey(node.getParentId())) {
                roots.add(node);
            } else {
                // 找到父节点，把当前节点加入父节点children
                nodes.get(node.getParentId()).getChildren().add(node);
            }
        }
        return roots;
    }
}
