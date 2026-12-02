package com.courseshare.interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 【我的评价】视图VO
 * 用于“我发布过的评价”列表页面，展示评价+关联资源简要信息
 */
@Data
public class MyReviewVO {
    // 评价主键id
    private Long id;
    // 被评价资源id
    private Long resourceId;
    // 资源标题（方便列表直接展示，不用再查资源）
    private String resourceTitle;
    // 资源发布状态：草稿/已发布等
    private Integer resourceStatus;
    // 资源是否已删除标记
    private Boolean resourceDeleted;
    // 评价星级 1~5
    private Integer score;
    // 评价文字内容
    private String content;
    // 评价点赞总数
    private Long likeCount;
    // 评价自身状态：1正常展示，0隐藏（管理员审核控制）
    private Integer status;
    // 评价创建时间
    private LocalDateTime createdAt;
    // 评价修改时间
    private LocalDateTime updatedAt;
}
