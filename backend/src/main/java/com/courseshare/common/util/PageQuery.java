package com.courseshare.common.util;

import lombok.Data;

/**
 * 通用分页查询DTO
 * 接收前端分页参数，同时做参数规范化，防止非法分页参数
 */
@Data
public class PageQuery {

    // 当前页码，默认第1页
    private long page = 1;
    // 每页条数，默认10条
    private long size = 10;

    /**
     * 规范化页码：小于1强制变成1，不允许0页、负数页
     */
    public long normalizedPage() {
        return page < 1 ? 1 : page;
    }

    /**
     * 规范化页大小
     * 小于1 → 重置为默认10
     * 大于100 → 上限100（防止前端传超大size，一次性查几万条把数据库打崩）
     */
    public long normalizedSize() {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }
}
