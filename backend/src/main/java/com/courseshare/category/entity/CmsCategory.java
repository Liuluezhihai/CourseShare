package com.courseshare.category.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.courseshare.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分类数据库实体，对应表 cms_category
 * 继承 BaseEntity，一般自带 createTime、updateTime、createBy、updateBy 这类通用字段
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cms_category")
public class CmsCategory extends BaseEntity {

    /**
     * 主键自增
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    /**
     * 父分类ID，一级分类为null
     */
    private Long parentId;
    /**
     * 分类名称
     */
    private String name;
    /**
     * 层级：1一级、2二级……
     */
    private Integer level;
    /**
     * 排序号
     */
    private Integer sortOrder;
    /**
     * 状态：0禁用，1启用
     */
    private Integer status;
    /**
     * 分类描述
     */
    private String description;
    /**
     * 乐观锁版本号，MyBatis-Plus自动维护
     */
    @Version
    private Integer version;
    /**
     * 逻辑删除标记：0未删除，1已删除
     */
    @TableLogic
    private Integer deleted;
}
