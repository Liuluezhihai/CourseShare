package com.courseshare.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.learning.dto.LearningResourceQuery;
import com.courseshare.learning.entity.UserResourceLearning;
import com.courseshare.learning.vo.LearningResourceVO;
import com.courseshare.learning.vo.LearningSummaryVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 用户资源学习记录Mapper，继承BaseMapper，存放学习进度相关自定义SQL
 * 对应表 user_resource_learning，维护用户对资源的学习时长、状态、笔记
 */
public interface UserResourceLearningMapper extends BaseMapper<UserResourceLearning> {

    /**
     * 分页查询学习记录列表
     * @param page MP分页对象，自动处理分页、统计总数
     * @param userId 当前用户ID，数据隔离
     * @param query 查询条件（状态、关键词）
     * @return 分页VO，直接返回前端展示数据，一般JOIN资源主表带出资源标题等信息
     */
    IPage<LearningResourceVO> selectLearningPage(
            Page<LearningResourceVO> page,
            @Param("userId") Long userId,
            @Param("query") LearningResourceQuery query
    );

    /**
     * 查询单条资源的学习详情VO
     * @param userId 用户ID，越权校验
     * @param resourceId 资源ID
     * @return 学习进度VO（时长、状态、笔记、最后学习时间）
     */
    LearningResourceVO selectLearningResource(
            @Param("userId") Long userId,
            @Param("resourceId") Long resourceId
    );

    /**
     * 查询学习汇总统计数据
     * @param userId 用户ID
     * @return 汇总VO，例如总学习时长、已完成资源数量、进行中数量等看板数据
     */
    LearningSummaryVO selectSummary(@Param("userId") Long userId);

    /**
     * 【重点】心跳上报的新增或更新（upsert）
     * 有记录：累加学习秒数，刷新最后学习时间；无记录：新建一条学习记录
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param seconds 本次新增学习秒数
     * @return 影响行数
     */
    int upsertHeartbeat(
            @Param("userId") Long userId,
            @Param("resourceId") Long resourceId,
            @Param("seconds") long seconds
    );

    /**
     * 更新学习状态的upsert
     * 标记资源完成/修改状态时调用，存在记录则更新状态、完成时间；不存在则新建
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @param status 学习状态码
     * @param now 当前时间，用于填充completedAt、lastStudiedAt
     * @return 影响行数
     */
    int upsertPlanItemStatus(
            @Param("userId") Long userId,
            @Param("resourceId") Long resourceId,
            @Param("status") int status,
            @Param("now") LocalDateTime now
    );
}
