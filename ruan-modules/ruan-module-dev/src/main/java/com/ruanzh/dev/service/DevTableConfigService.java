package com.ruanzh.dev.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.dev.entity.DevTableConfig;

/**
 * 开发工具表配置表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface DevTableConfigService extends BaseService<DevTableConfig> {

    /**
     * 根据表名生成默认配置
     * 
     * @param tableName 表名
     * @return 生成的表配置（包含字段配置）
     */
    DevTableConfig generateDefaultConfig(String tableName);
}