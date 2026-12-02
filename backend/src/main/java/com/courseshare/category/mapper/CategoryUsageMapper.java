package com.courseshare.category.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 分类资源统计Mapper
 * 专门用来统计某个分类下关联的文章数量，在删除分类前做引用校验
 */
public interface CategoryUsageMapper {

    /**
     * 统计指定分类下、未删除的文章总数
     * @param categoryId 分类id
     * @return 关联文章数量
     */
    @Select("""
            SELECT COUNT(*)
            FROM cms_article
            WHERE category_id = #{categoryId}
              AND deleted = 0
            """)
    long countResources(@Param("categoryId") Long categoryId);

    /**
     * 按分类分组，统计每个分类下【已发布】的文章数量
     * status=2 代表已发布
     * @return 集合，每条map包含 categoryId、resourceCount
     */
    @Select("""
            SELECT category_id AS categoryId, COUNT(*) AS resourceCount
            FROM cms_article
            WHERE deleted = 0
              AND status = 2
            GROUP BY category_id
            """)
    List<Map<String, Object>> countPublishedByCategory();
}
