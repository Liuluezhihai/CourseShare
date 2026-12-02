package com.courseshare.recommendation.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.recommendation.vo.RankedResourceVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 排行榜相关自定义Mapper
 * 处理热门榜单统计、每日指标计数，不走通用CRUD
 */
public interface RankingMapper {

    /**
     * 分页查询资源排行榜
     * @param page MP分页对象
     * @param dimension 排行维度（popular / view / download 等）
     * @param dateFrom 统计起始时间（对应窗口：1d/7d/30d）
     * @return 排行结果分页VO
     */
    IPage<RankedResourceVO> selectRankingPage(
            Page<RankedResourceVO> page,
            @Param("dimension") String dimension,
            @Param("dateFrom") LocalDateTime dateFrom
    );

    /**
     * 资源日浏览计数 +1
     */
    int incrementDailyView(@Param("resourceId") Long resourceId);

    /**
     * 资源日下载计数 +1
     */
    int incrementDailyDownload(@Param("resourceId") Long resourceId);
}
