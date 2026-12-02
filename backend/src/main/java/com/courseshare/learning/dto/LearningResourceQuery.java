package com.courseshare.learning.dto;

import com.courseshare.common.util.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习记录列表查询条件DTO
 * 继承通用分页父类PageQuery，自带page、size分页字段
 * 配合@ModelAttribute接收GET请求的查询参数
 */
@Data
// 继承父类时，callSuper=true 让equals、hashCode同时包含父类的分页字段
@EqualsAndHashCode(callSuper = true)
public class LearningResourceQuery extends PageQuery {

    // 学习状态筛选：例如未开始、学习中、已完成
    private Integer status;
    // 关键词搜索：匹配资源标题
    private String keyword;
}
