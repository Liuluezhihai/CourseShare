package com.courseshare.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseshare.learning.entity.LearningPlanItem;

/**
 * 学习计划条目Mapper，继承MyBatis-Plus提供的BaseMapper
 * 自动获得CRUD基础方法，不需要手写简单SQL
 */
public interface LearningPlanItemMapper extends BaseMapper<LearningPlanItem> {
    // BaseMapper自带：selectById、insert、updateById、deleteById、selectList等常用方法
    // 业务上批量删除、批量新增等复杂逻辑，后续可以在这里自定义方法
}
