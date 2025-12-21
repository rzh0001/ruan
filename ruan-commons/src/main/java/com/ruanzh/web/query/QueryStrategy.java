package com.ruanzh.web.query;

/**
 * 查询策略枚举
 */
public enum QueryStrategy {
    /** 精确查询：field = value */
    EQ,
    /** 模糊查询：field LIKE %value% */
    LIKE,
    /** 智能范围查询：单值用=，多值用IN */
    RANGE,
    /** 智能区间查询：两值用BETWEEN，单值用>=或<= */
    BETWEEN,
    /** 大于：field > value */
    GT,
    /** 大于等于：field >= value */
    GE,
    /** 小于：field < value */
    LT,
    /** 小于等于：field <= value */
    LE,
    /** 空值查询：field IS NULL */
    IS_NULL,
    /** 非空查询：field IS NOT NULL */
    IS_NOT_NULL
}