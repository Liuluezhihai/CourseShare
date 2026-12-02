package com.courseshare.category.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类树形节点VO
 * 用于树形结构返回（前台树、后台管理树），是buildTree组装后的对外返回对象
 * 区别于数据库实体CmsCategory：增加children子节点集合、resourceCount资源统计字段
 */
@Data
public class CategoryTreeNode {
    // 分类主键ID
    private Long id;
    // 父分类ID，一级分类parentId为null
    private Long parentId;
    // 分类名称
    private String name;
    // 层级：1一级、2二级、3三级（本系统限制最多三级）
    private Integer level;
    // 排序号，数值越小越靠前
    private Integer sortOrder;
    // 状态：1启用，0禁用
    private Integer status;
    // 分类描述
    private String description;
    // 乐观锁版本号，前端修改/切换状态时携带，用于并发控制
    private Integer version;
    // 当前分类下资源数量（文章/课程数量），后台树展示用，前台树不填充
    private Long resourceCount;
    // 子分类节点列表，初始化空集合，避免返回null导致前端报错
    private List<CategoryTreeNode> children = new ArrayList<>();
}
