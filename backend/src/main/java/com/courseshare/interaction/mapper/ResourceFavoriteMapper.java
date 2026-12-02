package com.courseshare.interaction.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.courseshare.resource.vo.ResourceListItemVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收藏 Mapper
 * 操作资源收藏中间表，收藏是用户和资源的多对多关系
 */
public interface ResourceFavoriteMapper {

    /**
     * 插入收藏记录，存在则忽略（避免重复收藏）
     * 底层一般对应 INSERT IGNORE SQL
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @return 影响行数，0=已经收藏，1=新增收藏成功
     */
    int insertIgnore(@Param("userId") Long userId, @Param("resourceId") Long resourceId);

    /**
     * 删除收藏记录（取消收藏）
     * @param userId 用户ID
     * @param resourceId 资源ID
     * @return 影响行数，0=本来没有这条收藏，1=取消收藏成功
     */
    int delete(@Param("userId") Long userId, @Param("resourceId") Long resourceId);

    /**
     * 查询当前用户所有已收藏资源ID列表
     * 对应接口 /me/favorite-ids，用于前端批量标记收藏状态
     * @param userId 用户ID
     * @return 收藏的资源id集合
     */
    List<Long> selectResourceIds(@Param("userId") Long userId);

    /**
     * 分页查询用户收藏的资源列表
     * 多表关联：收藏表 + 资源主表，直接映射成VO返回，不在Java里再做转换
     * @param page MP分页对象，会自动携带pageNum、pageSize，自动拼接limit
     * @param userId 用户ID
     * @return IPage分页对象，里面每一条是给前端的ResourceListItemVO
     */
    IPage<ResourceListItemVO> selectFavoritePage(
            Page<ResourceListItemVO> page,
            @Param("userId") Long userId
    );
}
