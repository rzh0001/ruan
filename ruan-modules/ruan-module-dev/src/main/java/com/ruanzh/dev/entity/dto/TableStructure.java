package com.ruanzh.dev.entity.dto;

import java.util.List;

/**
 * 数据库表结构信息
 */
public record TableStructure(
    /** 表名 */
    String tableName,
    
    /** 表注释 */
    String tableComment,
    
    /** 表类型 */
    String tableType,
    
    /** 数据库名 */
    String schemaName,
    
    /** 字段列表 */
    List<ColumnInfo> columns
) {}