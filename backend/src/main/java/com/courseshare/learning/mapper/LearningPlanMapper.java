package com.courseshare.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.learning.dto.PlanQuery;
import com.courseshare.learning.entity.LearningPlan;
import com.courseshare.learning.vo.LearningPlanDetailVO;
import com.courseshare.learning.vo.LearningPlanItemVO;
import com.courseshare.learning.vo.LearningPlanVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学习计划Mapper，继承BaseMapper，同时自定义复杂业务SQL
 */
public interface LearningPlanMapper extends BaseMapper<LearningPlan> {

    /**
     * 分页查询学习计划列表
     * @param page MP分页对象，自动处理分页、总数
     * @param userId 当前登录用户ID，做数据隔离
     * @param query 查询条件（状态status）
     * @return 分页VO，直接返回前端需要的视图对象，不需要在Java代码组装
     */
    IPage<LearningPlanVO> selectPlanPage(
            Page<LearningPlanVO> page,
            @Param("userId") Long userId,
            @Param("query") PlanQuery query
    );

    /**
     * 查询单个学习计划详情VO（计划基础信息）
     * @param userId 用户ID，越权校验
     * @param planId 计划ID
     * @return 详情VO
     */
    LearningPlanDetailVO selectPlanDetail(
            @Param("userId") Long userId,
            @Param("planId") Long planId
    );

    /**
     * 查询某个计划下所有条目（计划内资源项）
     * @param planId 计划ID
     * @return 条目VO列表，包含资源标题快照、完成状态、排序号
     */
    List<LearningPlanItemVO> selectPlanItems(@Param("planId") Long planId);

    /**
     * 查询用户所有【进行中】的计划中，包含该资源的计划ID集合
     * 场景：标记资源完成时，需要检查哪些计划里有这个资源，用来自动重算计划状态
     */
    List<Long> selectActivePlanIdsContainingResource(
            @Param("userId") Long userId,
            @Param("resourceId") Long resourceId
    );

    /**
     * 激活计划（一般用于归档后重新启用）
     * @param userId 用户ID
     * @param planId 计划ID
     * @param now 当前时间，更新updateTime
     * @return 影响行数
     */
    int activatePlan(
            @Param("userId") Long userId,
            @Param("planId") Long planId,
            @Param("now") LocalDateTime now
    );

    /**
     * 【重点】重新计算计划状态
     * 逻辑：统计计划下所有item的完成情况，自动更新plan主表status（全部完成→改成已完成）
     * 在条目完成状态变更之后调用，数据库层面统计更新
     * @return 影响行数
     */
    int recomputePlanStatus(@Param("userId") Long userId, @Param("planId") Long planId);
}
