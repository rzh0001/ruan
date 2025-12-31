package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;

/**
 * 代码生成器配置服务接口
 * 基于系统配置表管理代码生成器配置
 *
 * @author ruanzh
 * @since 1.0
 */
public interface CodeGeneratorConfigService {

    /**
     * 获取代码生成器配置
     *
     * @return 代码生成器配置
     */
    CodeGeneratorConfig getConfig();

    /**
     * 更新代码生成器配置
     *
     * @param config 配置信息
     * @return 更新后的配置
     */
    CodeGeneratorConfig updateConfig(CodeGeneratorConfig config);

    /**
     * 重置为默认配置
     *
     * @return 默认配置
     */
    CodeGeneratorConfig resetToDefault();
}