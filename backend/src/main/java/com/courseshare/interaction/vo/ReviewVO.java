package com.courseshare.interaction.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单条评价视图VO
 * 资源详情评价信息流里，每一条评价卡片使用
 */
@Data
public class ReviewVO {
    // 评价主键id
    private Long id;
    // 所属资源id
    private Long resourceId;
    // 评价发布用户id
    private Long userId;
    // 评价人昵称
    private String nickname;
    // 评价星级 1~5
    private Integer score;
    // 评价文字内容
    private String content;
    // 评价点赞总数
    private Long likeCount;
    // 当前登录用户是否给这条评价点过赞（前端用来控制点赞按钮状态）
    private Boolean likedByMe;
    // 是否是当前登录用户自己发的评价（前端用来控制编辑、删除按钮）
    private Boolean mine;
    // 评价状态：1正常展示，0隐藏
    private Integer status;
    // 创建时间
    private LocalDateTime createdAt;
    // 修改时间
    private LocalDateTime updatedAt;
}
