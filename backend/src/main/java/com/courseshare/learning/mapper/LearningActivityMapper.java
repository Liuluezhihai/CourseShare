package com.courseshare.learning.mapper;

import org.apache.ibatis.annotations.Param;

/**
 * 学习行为记录Mapper
 * 用于记录用户对资源的各类学习行为日志，和学习进度表 user_resource_learning 职责分开
 */
public interface LearningActivityMapper {

    /**
     * 新增一条学习行为日志
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param actionType 行为类型，例如：view（浏览）、study（学习）、complete（完成）
     * @return 影响行数，1代表插入成功，0代表失败
     */
    int recordActivity(
            // @Param 给参数命名，xml映射文件里可以直接使用 #{userId} 取值
            @Param("userId") Long userId,
            @Param("resourceId") Long resourceId,
            @Param("actionType") String actionType
    );
}
