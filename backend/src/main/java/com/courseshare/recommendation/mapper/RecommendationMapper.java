package com.courseshare.recommendation.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.recommendation.vo.RecommendationCandidateVO;
import com.courseshare.recommendation.vo.ResourceInterestVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 个性化推荐自定义Mapper
 * 负责用户兴趣读取、召回后数据补齐、兜底推荐、全量资源拉取
 */
public interface RecommendationMapper {

    /**
     * 查询用户最近的兴趣资源（浏览/收藏等历史），用来生成用户输入文本做Embedding
     * @param userId 用户ID
     * @param limit 返回条数
     */
    List<ResourceInterestVO> selectRecentInterests(
            @Param("userId") Long userId,
            @Param("limit") int limit
    );

    /**
     * 根据Qdrant召回得到的一批resourceId，补齐资源详情、权限、过滤字段
     * @param resourceIds 向量召回拿到的id列表
     * @param userId 当前用户，用于权限过滤、个性化标记
     */
    List<RecommendationCandidateVO> selectCandidatesByIds(
            @Param("resourceIds") List<Long> resourceIds,
            @Param("userId") Long userId
    );

    /**
     * 兜底推荐分页：向量召回失败/游客无兴趣时，返回备选资源（常为热门资源）
     */
    IPage<RecommendationCandidateVO> selectFallbackPage(
            Page<RecommendationCandidateVO> page,
            @Param("userId") Long userId
    );

    /**
     * 查询所有已发布资源id列表，给重建向量任务遍历全量资源使用
     */
    List<Long> selectPublishedResourceIds();
}
