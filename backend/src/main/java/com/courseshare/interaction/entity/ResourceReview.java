package com.courseshare.interaction.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.courseshare.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 资源评价数据库实体
 * 对应数据库表：cms_resource_review
 */
@Data
// 生成equals和hashCode，callSuper=true：把父类BaseEntity的字段也纳入比较
@EqualsAndHashCode(callSuper = true)
@TableName("cms_resource_review")
public class ResourceReview extends BaseEntity {

    // 主键自增
    @TableId(type = IdType.AUTO)
    private Long id;
    // 被评价的资源id
    private Long resourceId;
    // 评价发布人用户id
    private Long userId;
    // 评分：1~5星
    private Integer score;
    // 评价文字内容
    private String content;
    // 评价状态：用来控制可见性（对应管理员接口visible）
    // 例如：0=隐藏，1=正常展示
    private Integer status;
    // 点赞总数
    private Long likeCount;
}
