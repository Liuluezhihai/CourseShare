package com.courseshare.learning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.learning.dto.HeartbeatRequest;
import com.courseshare.learning.dto.LearningResourceQuery;
import com.courseshare.learning.dto.LearningUpdateRequest;
import com.courseshare.learning.entity.UserResourceLearning;
import com.courseshare.learning.mapper.UserResourceLearningMapper;
import com.courseshare.learning.vo.LearningResourceVO;
import com.courseshare.learning.vo.LearningSummaryVO;
import com.courseshare.resource.mapper.CmsArticleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 学习记录服务
 * 负责【用户-资源】维度学习进度、学习时长、笔记、学习状态的维护，和学习计划双向联动
 */
@Service
public class LearningService {

    // 学习状态常量：待学（想学习）
    public static final int WISH = 1;
    // 学习中
    public static final int IN_PROGRESS = 2;
    // 已完成
    public static final int COMPLETED = 3;
    // 笔记最大字符上限
    private static final int NOTE_LIMIT = 20_000;

    // 用户资源学习记录Mapper
    private final UserResourceLearningMapper learningMapper;
    // 资源文章Mapper，用来校验资源是否存在、是否上架
    private final CmsArticleMapper articleMapper;
    // 学习行为埋点服务
    private final LearningActivityService activityService;
    // 学习计划服务，用于状态双向联动
    private final LearningPlanService planService;

    /**
     * 构造函数注入依赖（Spring推荐方式，方便单元测试）
     */
    public LearningService(
            UserResourceLearningMapper learningMapper,
            CmsArticleMapper articleMapper,
            LearningActivityService activityService,
            LearningPlanService planService) {
        this.learningMapper = learningMapper;
        this.articleMapper = articleMapper;
        this.activityService = activityService;
        this.planService = planService;
    }

    /**
     * 查询用户学习汇总统计看板数据
     * @param userId 用户ID
     * @return 汇总VO：总时长、待学/进行中/已完成数量、进行中计划数量
     */
    public LearningSummaryVO summary(Long userId) {
        // 调用mapper一次性SQL聚合统计
        LearningSummaryVO summary = learningMapper.selectSummary(userId);
        // 没有统计数据时返回空对象，避免前端空指针
        if (summary == null) {
            summary = new LearningSummaryVO();
            summary.setTotalLearningSeconds(0L);
            summary.setWishCount(0L);
            summary.setInProgressCount(0L);
            summary.setCompletedCount(0L);
            summary.setActivePlanCount(0L);
        }
        return summary;
    }

    /**
     * 分页查询我的学习记录列表
     * @param userId 用户ID
     * @param query 查询条件：状态、关键词、分页参数
     * @return 统一分页包装结果
     */
    public PageResult<LearningResourceVO> page(Long userId, LearningResourceQuery query) {
        // 校验传入的状态参数是否合法
        if (query.getStatus() != null && !isLearningStatus(query.getStatus())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "学习状态不合法");
        }
        String keyword = query.getKeyword();
        // 关键词预处理：空值置null，并且对like通配符转义，防止SQL注入、通配符滥用
        query.setKeyword(keyword == null || keyword.isBlank()
                ? null
                : keyword.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_"));
        // 构造MP分页对象，规范化页码、页大小
        Page<LearningResourceVO> page = new Page<>(query.normalizedPage(), query.normalizedSize());
        // Mapper自定义分页查询，转为项目统一分页返回体
        return PageResult.from(learningMapper.selectLearningPage(page, userId, query));
    }

    /**
     * 查询单条资源的学习详情
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @return 学习进度VO（时长、笔记、状态、资源信息）
     */
    public LearningResourceVO detail(Long userId, Long resourceId) {
        LearningResourceVO learning = learningMapper.selectLearningResource(userId, resourceId);
        // 没有学习记录直接抛异常
        if (learning == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "还没有该资源的学习记录");
        }
        return learning;
    }

    /**
     * 学习心跳上报（前端打开资源定时上报学习时长，高频接口）
     * upsert：无记录则新建，有记录则累加时长，不走乐观锁version
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param request 心跳请求，携带本次上报秒数
     * @return 更新后的学习记录详情
     */
    @Transactional
    public LearningResourceVO heartbeat(Long userId, Long resourceId, HeartbeatRequest request) {
        int seconds = request.seconds();
        // 校验单次上报时长范围，防止恶意上报超大时长
        if (seconds < 1 || seconds > 60) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "单次心跳必须在 1 到 60 秒之间");
        }
        // 校验资源必须公开、未下架
        requirePublicResource(resourceId);
        // 执行upsert，累加学习秒数
        learningMapper.upsertHeartbeat(userId, resourceId, seconds);
        // 埋点：浏览资源行为
        activityService.record(userId, resourceId, LearningActivityService.VIEW);
        // 返回最新详情
        return detail(userId, resourceId);
    }

    /**
     * 手动编辑学习记录：修改状态、学习时长、笔记
     * 存在记录 -> 更新（乐观锁version校验）；不存在记录 -> 创建
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param request 修改请求
     * @return 更新后的学习详情
     */
    @Transactional
    public LearningResourceVO update(
            Long userId,
            Long resourceId,
            LearningUpdateRequest request) {
        // 查询当前用户这条资源的学习实体
        UserResourceLearning learning = selectEntity(userId, resourceId);
        // 没有记录，走新建逻辑
        if (learning == null) {
            return createLearning(userId, resourceId, request);
        }
        // 乐观锁版本校验，版本不一致代表已经被别人修改，冲突报错
        if (!request.version().equals(learning.getVersion())) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 校验笔记长度
        validateNote(request.note());

        // 查询VO，获取资源是否下架标识
        LearningResourceVO current = detail(userId, resourceId);
        boolean available = Boolean.TRUE.equals(current.getResourceAvailable());
        // 修改前状态
        int previousStatus = learning.getStatus();
        // 目标状态：前端不传则保留原来状态
        int nextStatus = request.status() == null ? previousStatus : request.status();
        // 目标时长：前端不传则保留原来时长
        long nextSeconds = request.learningSeconds() == null
                ? learning.getLearningSeconds()
                : request.learningSeconds();
        // 时长不能为负数
        if (nextSeconds < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "学习时长不能为负数");
        }
        // 资源已下架的业务限制：不能改状态、不能增加时长，仅允许修正已有时长、看笔记
        if (!available) {
            if (nextStatus != previousStatus || nextSeconds > learning.getLearningSeconds()) {
                throw new BusinessException(
                        ErrorCode.STATE_CONFLICT,
                        "资源已下架，只能查看笔记或修正已有学习时长"
                );
            }
        }
        // 如果填写了学习时长>0，但是状态是待学，自动升级为学习中
        if (nextSeconds > 0 && nextStatus == WISH) {
            nextStatus = IN_PROGRESS;
        }

        LocalDateTime now = LocalDateTime.now();
        // 赋值新状态、新时长
        learning.setStatus(nextStatus);
        learning.setLearningSeconds(nextSeconds);
        // 笔记：空字符串转为null入库
        if (request.note() != null) {
            learning.setNote(request.note().isEmpty() ? null : request.note());
        }
        // 切换到已完成：设置完成时间；切出已完成：清空完成时间
        if (nextStatus == COMPLETED && previousStatus != COMPLETED) {
            learning.setCompletedAt(now);
        } else if (nextStatus != COMPLETED) {
            learning.setCompletedAt(null);
        }
        // 执行更新，返回0代表版本冲突（兜底）
        if (learningMapper.updateById(learning) == 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }

        // 【双向联动】状态变更同步到所有包含该资源的学习计划
        if (nextStatus == COMPLETED && previousStatus != COMPLETED) {
            activityService.record(userId, resourceId, LearningActivityService.COMPLETE);
            // 标记完成：同步计划条目为完成
            planService.syncLearningCompletion(userId, resourceId, true);
        } else if (previousStatus == COMPLETED && nextStatus != COMPLETED) {
            // 取消完成：同步计划条目为未完成
            planService.syncLearningCompletion(userId, resourceId, false);
        }
        return detail(userId, resourceId);
    }

    /**
     * 删除一条学习记录
     * @param userId 用户ID
     * @param resourceId 资源ID
     */
    @Transactional
    public void delete(Long userId, Long resourceId) {
        // 校验记录必须存在、属于该用户
        requireEntity(userId, resourceId);
        // 根据用户+资源联合条件删除
        learningMapper.delete(new LambdaQueryWrapper<UserResourceLearning>()
                .eq(UserResourceLearning::getUserId, userId)
                .eq(UserResourceLearning::getResourceId, resourceId));
    }

    /**
     * 工具方法：获取学习记录，不存在直接抛异常
     */
    private UserResourceLearning requireEntity(Long userId, Long resourceId) {
        UserResourceLearning learning = selectEntity(userId, resourceId);
        if (learning == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "还没有该资源的学习记录");
        }
        return learning;
    }

    /**
     * 工具方法：根据userId+resourceId查询单条学习实体
     */
    private UserResourceLearning selectEntity(Long userId, Long resourceId) {
        return learningMapper.selectOne(
                new LambdaQueryWrapper<UserResourceLearning>()
                        .eq(UserResourceLearning::getUserId, userId)
                        .eq(UserResourceLearning::getResourceId, resourceId)
        );
    }

    /**
     * 新建一条学习记录
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param request 创建请求
     * @return 新建完成后的详情VO
     */
    private LearningResourceVO createLearning(
            Long userId,
            Long resourceId,
            LearningUpdateRequest request) {
        // 校验资源公开可访问
        requirePublicResource(resourceId);
        // 新建时version必须传0，不符合则版本冲突
        if (request.version() != 0) {
            throw new BusinessException(ErrorCode.VERSION_CONFLICT);
        }
        // 校验笔记长度
        validateNote(request.note());
        // 时长：不传默认0
        long seconds = request.learningSeconds() == null ? 0 : request.learningSeconds();
        if (seconds < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "学习时长不能为负数");
        }
        // 状态：不传默认待学
        int status = request.status() == null ? WISH : request.status();
        // 有学习时长，状态是待学，自动改成学习中
        if (seconds > 0 && status == WISH) {
            status = IN_PROGRESS;
        }
        // 组装实体
        UserResourceLearning learning = new UserResourceLearning();
        learning.setUserId(userId);
        learning.setResourceId(resourceId);
        learning.setStatus(status);
        learning.setLearningSeconds(seconds);
        learning.setNote(request.note() == null || request.note().isEmpty() ? null : request.note());
        // 状态是已完成则填充完成时间
        learning.setCompletedAt(status == COMPLETED ? LocalDateTime.now() : null);
        // 新建版本号初始为0
        learning.setVersion(0);
        learningMapper.insert(learning);
        // 浏览埋点
        activityService.record(userId, resourceId, LearningActivityService.VIEW);
        // 如果新建直接标记完成，同步计划状态
        if (status == COMPLETED) {
            activityService.record(userId, resourceId, LearningActivityService.COMPLETE);
            planService.syncLearningCompletion(userId, resourceId, true);
        }
        return detail(userId, resourceId);
    }

    /**
     * 工具方法：校验资源是否公开、未下架
     */
    private void requirePublicResource(Long resourceId) {
        if (articleMapper.selectResourceDetail(resourceId, true) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资源不存在、已下架或尚未发布");
        }
    }

    /**
     * 工具方法：校验笔记字符上限
     */
    private void validateNote(String note) {
        if (note != null && note.length() > NOTE_LIMIT) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "笔记不能超过 20,000 个字符");
        }
    }

    /**
     * 工具方法：判断学习状态是否属于合法枚举
     */
    private boolean isLearningStatus(int status) {
        return status == WISH || status == IN_PROGRESS || status == COMPLETED;
    }
}
