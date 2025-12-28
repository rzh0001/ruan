package com.ruanzh.dev.entity.dto;

/**
 * 数据库表信息
 */
public record TableInfo(
    /** 表名 */
    String tableName,
    
    /** 表注释 */
    String tableComment,
    
    /** 表类型 */
    String tableType,
    
    /** 数据库名 */
    String schemaName
) {}