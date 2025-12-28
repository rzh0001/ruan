package com.ruanzh.dev.entity.dto;

/**
 * 数据库字段信息
 */
public record ColumnInfo(
    /** 字段名 */
    String columnName,
    
    /** 字段类型 */
    String columnType,
    
    /** 字段长度 */
    Integer columnLength,
    
    /** 是否可为空 */
    boolean nullable,
    
    /** 默认值 */
    String columnDefault,
    
    /** 字段注释 */
    String columnComment,
    
    /** 是否主键 */
    boolean primaryKey,
    
    /** 是否自增 */
    boolean autoIncrement,
    
    /** 字段位置 */
    Integer ordinalPosition
) {}