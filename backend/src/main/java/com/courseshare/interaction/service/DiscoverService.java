package com.courseshare.interaction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.common.api.PageResult;
import com.courseshare.common.util.PageQuery;
import com.courseshare.resource.mapper.CmsArticleMapper;
import com.courseshare.resource.vo.DiscoverResourceVO;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;

/**
 * 发现页业务服务
 * 负责发现页资源分页查询，处理排序参数校验、归一化，调用资源Mapper查询
 */
@Service
public class DiscoverService {

    // 合法排序字段白名单：最新、热门、评分、点赞
    private static final Set<String> SORTS = Set.of("latest", "popular", "rating", "likes");

    // 资源文章Mapper（来自resource模块）
    private final CmsArticleMapper articleMapper;

    public DiscoverService(CmsArticleMapper articleMapper) {
        this.articleMapper = articleMapper;
    }

    /**
     * 分页查询发现页资源
     * @param sort 前端传入排序标识
     * @param query 分页参数（pageNum、pageSize）
     * @return 包装后的分页结果
     */
    public PageResult<DiscoverResourceVO> page(String sort, PageQuery query) {
        // 排序参数归一化：空值默认popular，全部转小写
        String normalized = sort == null ? "popular" : sort.toLowerCase(Locale.ROOT);
        // 非法排序值，兜底为热门
        if (!SORTS.contains(normalized)) {
            normalized = "popular";
        }
        // 构造MP分页对象，先对pageNum、pageSize做规范化（防止负数、超大页）
        Page<DiscoverResourceVO> page = new Page<>(query.normalizedPage(), query.normalizedSize());
        // 调用mapper查询，把MP的IPage转为项目统一的PageResult返回
        return PageResult.from(articleMapper.selectDiscoverPage(page, normalized));
    }
}
