package com.courseshare.common.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 元对象处理器，用来实现字段自动填充
 * 和 BaseEntity 上 @TableField(fill = ...) 注解配套使用
 */
@Component
public class MybatisMetaObjectHandler implements MetaObjectHandler {

    /**
     * 新增数据时触发
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        // strictInsertFill：严格填充，只有字段为 null 才赋值；如果业务代码手动设置过，不会覆盖
        strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
    }

    /**
     * 更新数据时触发
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }
}
