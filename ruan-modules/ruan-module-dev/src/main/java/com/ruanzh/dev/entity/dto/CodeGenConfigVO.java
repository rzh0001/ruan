package com.ruanzh.dev.entity.dto;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;

import java.util.List;

/**
 * 代码生成配置视图对象
 */
public record CodeGenConfigVO(
    /** 表配置 */
    DevTableConfig config,
    
    /** 字段配置列表 */
    List<DevColumnConfig> fieldConfigs
) {}