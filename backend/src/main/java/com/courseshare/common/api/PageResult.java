package com.courseshare.common.api;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/**
 * 分页结果包装 Record
 * 专门承接 MyBatis-Plus IPage，统一分页返回结构，和 ApiResponse 搭配使用
 * @param records 当前页数据列表
 * @param total 总数据条数
 * @param page 当前页码
 * @param size 每页条数
 * @param pages 总页数
 */
public record PageResult<T>(List<T> records, long total, long page, long size, long pages) {

    /**
     * 从 MP 的 IPage 对象直接转换生成分页结果（最常用）
     * @param source MyBatis-Plus 查询得到的分页对象
     * @return 包装好的 PageResult
     */
    public static <T> PageResult<T> from(IPage<T> source) {
        return new PageResult<>(
                source.getRecords(),
                source.getTotal(),
                source.getCurrent(),
                source.getSize(),
                source.getPages()
        );
    }

    /**
     * 手动构造分页（不依赖MP，比如自己写SQL分页、内存分页时使用）
     * 自动计算总页数 pages，避免上层重复计算
     * @param records 当前页数据
     * @param total 总条数
     * @param page 当前页码
     * @param size 每页大小
     * @return 包装好的 PageResult
     */
    public static <T> PageResult<T> of(List<T> records, long total, long page, long size) {
        // 向上取整公式：(total + size - 1) / size；size<=0 防除0异常
        long pages = size <= 0 ? 0 : (total + size - 1) / size;
        return new PageResult<>(records, total, page, size, pages);
    }
}
