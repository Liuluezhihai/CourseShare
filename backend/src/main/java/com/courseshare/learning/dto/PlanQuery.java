package com.courseshare.learning.dto;

import com.courseshare.common.util.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习计划列表查询DTO
 * 继承通用分页父类PageQuery，用于GET /api/me/plans 分页查询自己的学习计划
 */
@Data
// 继承分页父类，callSuper=true：equals、hashCode包含父类的page、size字段，避免判等漏洞
@EqualsAndHashCode(callSuper = true)
public class PlanQuery extends PageQuery {

    // 计划状态筛选字段，可选；不传就不按状态过滤（例如：进行中、已归档）
    private Integer status;
}
