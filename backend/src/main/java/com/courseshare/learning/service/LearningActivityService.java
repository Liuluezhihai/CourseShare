package com.courseshare.learning.service;

import com.courseshare.learning.mapper.LearningActivityMapper;
import org.springframework.stereotype.Service;

/**
 * 学习行为流水服务
 * 只负责写入用户学习行为日志，用于统计、行为溯源，不参与进度和计划业务逻辑
 */
@Service
public class LearningActivityService {

    // 行为类型常量，统一管理，避免硬编码字符串散落在各处
    public static final String VIEW = "VIEW";            // 浏览/打开资源
    public static final String DOWNLOAD = "DOWNLOAD";    // 下载资源
    public static final String FAVORITE = "FAVORITE";    // 收藏资源
    public static final String ADD_TO_PLAN = "ADD_TO_PLAN"; // 添加到学习计划
    public static final String COMPLETE = "COMPLETE";    // 标记资源完成

    private final LearningActivityMapper activityMapper;

    // 构造注入，Spring推荐的注入方式，方便单元测试
    public LearningActivityService(LearningActivityMapper activityMapper) {
        this.activityMapper = activityMapper;
    }

    /**
     * 记录一条学习行为流水
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param actionType 行为类型，使用本类定义的常量
     */
    public void record(Long userId, Long resourceId, String actionType) {
        activityMapper.recordActivity(userId, resourceId, actionType);
    }
}
