package com.courseshare.category.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.courseshare.category.entity.CmsCategory;

/**
 * 分类Mapper，操作 cms_category 分类主表
 * 继承 BaseMapper，自动获得MyBatis-Plus内置的单表CRUD方法
 */
public interface CmsCategoryMapper extends BaseMapper<CmsCategory> {
}
