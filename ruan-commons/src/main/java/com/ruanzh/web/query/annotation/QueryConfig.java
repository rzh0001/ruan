package com.ruanzh.web.query.annotation;

import com.ruanzh.web.query.QueryStrategy;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 统一查询配置注解
 * 替代所有其他查询注解，简化设计
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface QueryConfig {
    
    /** 查询策略 */
    QueryStrategy strategy() default QueryStrategy.EQ;
    
    /** 对应的实体字段名（默认使用当前字段名） */
    String field() default "";
    
    /** 是否忽略空值 */
    boolean ignoreEmpty() default true;
}