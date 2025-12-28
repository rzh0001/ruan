package com.ruanzh.dev.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.dev.entity.DevGlobalConfig;

/**
 * 开发工具全局配置表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface DevGlobalConfigService extends BaseService<DevGlobalConfig> {

    /**
     * 获取全局配置（单例模式）
     * @return 全局配置
     */
    DevGlobalConfig getGlobalConfig();

    /**
     * 更新全局配置
     * @param config 配置信息
     * @return 更新后的配置
     */
    DevGlobalConfig updateGlobalConfig(DevGlobalConfig config);

}