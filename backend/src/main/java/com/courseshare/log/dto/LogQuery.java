package com.courseshare.log.dto;

import com.courseshare.common.util.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 操作日志查询条件DTO
 * 继承分页基础类，用于 AdminLogController 分页查询审计日志
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LogQuery extends PageQuery {
    // 关键词模糊搜索，一般匹配用户名、操作描述、请求路径
    private String keyword;
    // 模块筛选，对应 @OperationLog(module = "xxx")，例如：学习计划
    private String module;
    // 操作人userId，精准查询某个用户的操作记录
    private Long userId;
    // 是否成功：1成功，0失败；对应日志里的success布尔字段
    private Integer success;

    // 起始日期，GET传参自动按 yyyy-MM-dd 格式解析
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFrom;
    // 结束日期
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateTo;
}
