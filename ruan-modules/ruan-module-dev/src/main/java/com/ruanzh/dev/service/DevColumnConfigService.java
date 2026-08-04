package com.ruanzh.dev.service;
import java.util.UUID;

import com.ruanzh.base.BaseService;
import com.ruanzh.dev.entity.DevColumnConfig;

import java.util.List;

/**
 * 开发工具字段配置表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface DevColumnConfigService extends BaseService<DevColumnConfig> {

    /**
     * 根据配置ID获取字段配置列表
     *
     * @param configId 表配置ID
     * @return 字段配置列表
     */
    List<DevColumnConfig> getByConfigId(UUID configId);
}