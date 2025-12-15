package com.ruanzh.annotation;

import java.lang.annotation.*;

/**
 * 数据权限注解
 * 用于标记需要进行数据权限过滤的方法
 *
 * @author ruanzh
 * @since 1.0
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {

    /**
     * 数据权限字段名称（数据库字段）
     * 默认为 "created_by"，表示数据创建者字段
     */
    String value() default "created_by";

    /**
     * 部门字段名称（数据库字段）
     * 默认为 "dept_id"，表示数据所属部门字段
     */
    String deptAlias() default "dept_id";

    /**
     * 用户字段名称（数据库字段）
     * 默认为 "created_by"，表示数据创建者字段
     */
    String userAlias() default "created_by";

    /**
     * 是否启用数据权限过滤
     * 默认为 true
     */
    boolean enabled() default true;
}