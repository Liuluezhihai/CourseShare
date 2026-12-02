package com.courseshare.learning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.learning.dto.PlanCreateRequest;
import com.courseshare.learning.dto.PlanItemUpdateRequest;
import com.courseshare.learning.dto.PlanItemsReplaceRequest;
import com.courseshare.learning.dto.PlanQuery;
import com.courseshare.learning.dto.PlanUpdateRequest;
import com.courseshare.learning.entity.LearningPlan;
import com.courseshare.learning.entity.LearningPlanItem;
import com.courseshare.learning.mapper.LearningPlanItemMapper;
import com.courseshare.learning.mapper.LearningPlanMapper;
import com.courseshare.learning.mapper.UserResourceLearningMapper;
import com.courseshare.learning.vo.LearningPlanDetailVO;
import com.courseshare.learning.vo.LearningPlanItemVO;
import com.courseshare.learning.vo.LearningPlanVO;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.ResourceDetailVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 学习计划服务，承载计划的增删改查、条目全量替换、单条条目完成状态修改、状态联动逻辑
 */
@Service
public class LearningPlanService {

    // 计划状态常量，统一维护
    public static final int ACTIVE = 1;     // 进行中
    public static final int COMPLETED = 2;  // 已完成
    public static final int ARCHIVED = 3;   // 已归档

    private final LearningPlanMapper planMapper;
    private final LearningPlanItemMapper itemMapper;
    private final UserResourceLearningMapper learningMapper;
    private final CmsArticleMapper articleMapper;
    private final LearningActivityService activityService;

    // 构造注入，Spring推荐方式
    public LearningPlanService(
            LearningPlanMapper planMapper,
            LearningPlanItemMapper itemMapper,
            UserResourceLearningMapper learningMapper,
            CmsArticleMapper articleMapper,
            LearningActivityService activityService) {
        this.planMapper = planMapper;
        this.itemMapper = itemMapper;
        this.learningMapper = learningMapper;
        this.articleMapper = articleMapper;
        this.activityService = activityService;
    }

    /**
     * 分页查询学习计划列表
     */
    public PageResult<LearningPlanVO> page(Long userId, PlanQuery query) {
        // 校验前端传入的筛选状态是否合法
        validateStatusFilter(query.getStatus());
        // 构造MP分页对象，规范化page、size（防止page=0、size过大）
        Page<LearningPlanVO> page = new Page<>(query.normalizedPage(), query.normalizedSize());
        // IPage转项目统一分页返回包装PageResult
        return PageResult.from(planMapper.selectPlanPage(page, userId, query));
    }

    /**
     * 查询计划详情（计划基础信息 + 下属条目列表）
     */
    public LearningPlanDetailVO detail(Long userId, Long planId) {
        LearningPlanDetailVO detail = planMapper.selectPlanDetail(userId, planId);
        if (detail == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学习计划不存在");
        }
        // 额外查询该计划下全部条目，组装进详情VO
        detail.setItems(planMapper.selectPlanItems(planId));
        return detail;
    }

    /**
     * 创建学习计划，事务保证原子性
     */
    @Transactional
    public LearningPlanDetailVO create(Long userId, PlanCreateRequest request) {
        LearningPlan plan = new LearningPlan();
        plan.setUserId(userId);
        plan.setName(request.name().trim());
        plan.setTargetDate(request.targetDate());
        // 新建计划默认状态：进行中
        plan.setStatus(ACTIVE);
        plan.setVersion(0);
        planMapper.insert(plan);
        // 创建完成后直接返回详情
        return detail(userId, plan.getId());
    }

    /**
     * 修改计划基础信息（名称、截止日期、状态）
     */
    @Transactional
    public LearningPlanDetailVO update(Long userId, Long planId, PlanUpdateRequest request) {
        // 1. 校验计划归属，防止越权
        LearningPlan plan = requireOwned(userId, planId);
        // 2. 乐观锁版本校验
        requireVersion(plan, request.version());
        // 业务规则：手动标记计划为【已完成】前，必须所有条目全部完成
        if (request.status() == COMPLETED) {
            List<LearningPlanItemVO> items = planMapper.selectPlanItems(planId);
            if (items.isEmpty() || items.stream().anyMatch(item -> !item.getCompleted())) {
                throw new BusinessException(ErrorCode.STATE_CONFLICT, "计划项全部完成后才能标记为已完成");
            }
        }
        plan.setName(request.name().trim());
        plan.setTargetDate(request.targetDate());
        plan.setStatus(request.status());
        // updateById返回0代表版本冲突，更新失败
        if (planMapper.updateById(plan) == 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        return detail(userId, planId);
    }

    /**
     * 归档计划
     */
    @Transactional
    public void archive(Long userId, Long planId) {
        LearningPlan plan = requireOwned(userId, planId);
        // 已经归档直接返回，不抛异常
        if (plan.getStatus() == ARCHIVED) {
            return;
        }
        plan.setStatus(ARCHIVED);
        if (planMapper.updateById(plan) == 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
    }

    /**
     * 【重点】全量替换计划条目（PUT接口）
     * 逻辑：清空旧条目，按新resourceIds重建；保留原有条目的完成状态、快照，新增资源拉取标题快照
     */
    @Transactional
    public LearningPlanDetailVO replaceItems(
            Long userId,
            Long planId,
            PlanItemsReplaceRequest request) {
        LearningPlan plan = requireOwned(userId, planId);
        requireVersion(plan, request.version());
        // 归档计划禁止编辑条目
        if (plan.getStatus() == ARCHIVED) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "归档计划不能编辑，请先恢复为进行中");
        }

        // 校验：列表内资源ID不能重复
        Set<Long> uniqueIds = new HashSet<>();
        for (Long resourceId : request.resourceIds()) {
            if (!uniqueIds.add(resourceId)) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "计划资源不能重复");
            }
        }

        // 查询当前计划已存在的条目，放到map方便复用原有数据
        Map<Long, LearningPlanItem> existing = new LinkedHashMap<>();
        for (LearningPlanItem item : itemMapper.selectList(
                new LambdaQueryWrapper<LearningPlanItem>()
                        .eq(LearningPlanItem::getPlanId, planId))) {
            existing.put(item.getResourceId(), item);
        }

        List<LearningPlanItem> nextItems = new ArrayList<>();
        List<Long> addedIds = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        // 按传入顺序生成新条目，index作为sortOrder实现拖拽排序
        for (int index = 0; index < request.resourceIds().size(); index++) {
            Long resourceId = request.resourceIds().get(index);
            LearningPlanItem current = existing.get(resourceId);
            LearningPlanItem item = new LearningPlanItem();
            item.setPlanId(planId);
            item.setResourceId(resourceId);
            item.setSortOrder(index);
            if (current != null) {
                // 已存在的资源：复用快照、完成状态、完成时间
                item.setResourceTitleSnapshot(current.getResourceTitleSnapshot());
                item.setCompleted(current.getCompleted());
                item.setCompletedAt(current.getCompletedAt());
            } else {
                // 新增资源：去资源表拉取标题做快照
                ResourceDetailVO resource = articleMapper.selectResourceDetail(resourceId, true);
                if (resource == null) {
                    throw new BusinessException(
                            ErrorCode.NOT_FOUND,
                            "资源 " + resourceId + " 不存在、已下架或尚未发布"
                    );
                }
                item.setResourceTitleSnapshot(resource.getTitle());
                item.setCompleted(0);
                addedIds.add(resourceId);
            }
            nextItems.add(item);
        }

        // 如果原计划是已完成，修改条目后自动激活为进行中
        if (plan.getStatus() == COMPLETED) {
            planMapper.activatePlan(userId, planId, now);
        }
        // 删除该计划下全部旧条目
        itemMapper.delete(new LambdaQueryWrapper<LearningPlanItem>()
                .eq(LearningPlanItem::getPlanId, planId));
        // 批量插入新条目
        for (LearningPlanItem item : nextItems) {
            itemMapper.insert(item);
        }
        // 新增资源埋点：ADD_TO_PLAN
        for (Long resourceId : addedIds) {
            activityService.record(userId, resourceId, LearningActivityService.ADD_TO_PLAN);
        }
        // 重新统计、自动更新计划主状态
        planMapper.recomputePlanStatus(userId, planId);
        return detail(userId, planId);
    }

    /**
     * 修改单个计划条目的完成状态（PATCH接口）
     */
    @Transactional
    public LearningPlanDetailVO updateItem(
            Long userId,
            Long planId,
            Long resourceId,
            PlanItemUpdateRequest request) {
        LearningPlan plan = requireOwned(userId, planId);
        requireVersion(plan, request.version());
        if (plan.getStatus() == ARCHIVED) {
            throw new BusinessException(ErrorCode.STATE_CONFLICT, "归档计划不能修改计划项");
        }
        // 查询这条计划条目
        LearningPlanItem item = itemMapper.selectOne(
                new LambdaQueryWrapper<LearningPlanItem>()
                        .eq(LearningPlanItem::getPlanId, planId)
                        .eq(LearningPlanItem::getResourceId, resourceId)
        );
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计划项不存在");
        }
        // 业务限制：资源已经下架，不能标记为完成
        if (request.completed() && articleMapper.selectResourceDetail(resourceId, true) == null) {
            throw new BusinessException(
                    ErrorCode.STATE_CONFLICT,
                    "资源已下架，不能重新标记为完成"
            );
        }
        item.setCompleted(request.completed() ? 1 : 0);
        item.setCompletedAt(request.completed() ? LocalDateTime.now() : null);
        if (itemMapper.updateById(item) == 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 【重点联动】同步更新学习记录的完成状态
        syncLearningCompletion(userId, resourceId, request.completed());
        // 重新计算当前计划状态
        planMapper.recomputePlanStatus(userId, planId);
        return detail(userId, planId);
    }

    /**
     * 同步完成状态：
     * 1. 更新user_resource_learning学习记录
     * 2. 找到用户所有包含该资源的【进行中计划】，批量更新该资源条目状态 + 重算每个计划状态
     */
    @Transactional
    public void syncLearningCompletion(Long userId, Long resourceId, boolean completed) {
        LocalDateTime now = LocalDateTime.now();
        // upsert学习记录状态
        learningMapper.upsertPlanItemStatus(
                userId,
                resourceId,
                completed ? LearningService.COMPLETED : LearningService.IN_PROGRESS,
                now
        );
        // 标记完成时埋点COMPLETE
        if (completed) {
            activityService.record(userId, resourceId, LearningActivityService.COMPLETE);
        }
        // 查询所有包含该资源的进行中计划
        List<Long> activePlanIds = planMapper.selectActivePlanIdsContainingResource(
                userId,
                resourceId
        );
        for (Long planId : activePlanIds) {
            // 批量更新该计划内这条资源的完成状态
            itemMapper.update(
                    null,
                    new UpdateWrapper<LearningPlanItem>()
                            .eq("plan_id", planId)
                            .eq("resource_id", resourceId)
                            .set("completed", completed ? 1 : 0)
                            .set("completed_at", completed ? now : null)
                            .set("updated_at", now)
            );
            // 每个计划都重新统计状态
            planMapper.recomputePlanStatus(userId, planId);
        }
    }

    /**
     * 根据计划进度，生成鼓励文案
     */
    public String encouragement(Long userId, Long planId) {
        LearningPlanDetailVO plan = detail(userId, planId);
        long itemCount = plan.getItemCount() == null ? 0 : plan.getItemCount();
        long completedCount = plan.getCompletedCount() == null ? 0 : plan.getCompletedCount();
        if (itemCount == 0) {
            return "先给计划加入一份资源，迈出清晰的一步。";
        }
        if (completedCount == itemCount) {
            return "计划已全部完成，回顾收获，再开启下一段学习。";
        }
        if (Boolean.TRUE.equals(plan.getOverdue())) {
            return "目标日期已过，调整节奏，今天先完成一小项。";
        }
        if (completedCount == 0) {
            return "从最容易的一项开始，专注 25 分钟就有进展。";
        }
        if (plan.getTargetDate() != null && plan.getTargetDate().isBefore(LocalDate.now().plusDays(3))) {
            return "已进入冲刺阶段，优先完成剩余计划项。";
        }
        return "已经完成 " + completedCount + "/" + itemCount + "，继续保持这个节奏。";
    }

    /**
     * 工具方法：校验计划归属，越权/不存在抛异常
     */
    private LearningPlan requireOwned(Long userId, Long planId) {
        LearningPlan plan = planMapper.selectById(planId);
        if (plan == null || !plan.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学习计划不存在");
        }
        return plan;
    }

    /**
     * 工具方法：乐观锁版本校验
     */
    private void requireVersion(LearningPlan plan, Integer version) {
        if (version == null || !version.equals(plan.getVersion())) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
    }

    /**
     * 工具方法：校验筛选状态枚举合法
     */
    private void validateStatusFilter(Integer status) {
        if (status != null && status != ACTIVE && status != COMPLETED && status != ARCHIVED) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "计划状态不合法");
        }
    }
}
