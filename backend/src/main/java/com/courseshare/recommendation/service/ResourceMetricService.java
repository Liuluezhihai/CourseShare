// 包声明：当前类所在包路径
package com.courseshare.recommendation.service;

// 导入排行榜Mapper，用于执行指标相关数据库操作
import com.courseshare.recommendation.mapper.RankingMapper;
// Spring注解，标记当前类为业务层服务Bean，交给Spring容器管理
import org.springframework.stereotype.Service;

/**
 * 资源指标统计服务
 * 用于统计资源日浏览、日下载指标，为推荐模块热度计算提供基础数据
 */
@Service
public class ResourceMetricService {

    // 排行榜Mapper，数据库访问对象，用于更新每日浏览、下载计数
    private final RankingMapper rankingMapper;

    /**
     * 构造方法，采用构造注入方式注入RankingMapper
     * @param rankingMapper 排行榜数据访问Mapper
     */
    public ResourceMetricService(RankingMapper rankingMapper) {
        // 将传入的mapper赋值给成员变量
        this.rankingMapper = rankingMapper;
    }

    /**
     * 记录资源浏览行为，日浏览量 +1
     * @param resourceId 资源主键ID
     */
    public void recordView(Long resourceId) {
        // 调用mapper方法，执行数据库原子自增，增加该资源当日浏览次数
        rankingMapper.incrementDailyView(resourceId);
    }

    /**
     * 记录资源下载行为，日下载量 +1
     * @param resourceId 资源主键ID
     */
    public void recordDownload(Long resourceId) {
        // 调用mapper方法，执行数据库原子自增，增加该资源当日下载次数
        rankingMapper.incrementDailyDownload(resourceId);
    }
}
