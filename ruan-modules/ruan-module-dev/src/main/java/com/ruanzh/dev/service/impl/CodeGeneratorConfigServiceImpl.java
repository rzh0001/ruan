package com.ruanzh.dev.service.impl;

import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.service.CodeGeneratorConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 代码生成器配置服务实现
 * 暂时使用内存存储，后续可以改为数据库存储
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class CodeGeneratorConfigServiceImpl implements CodeGeneratorConfigService {

    // 暂时使用静态变量存储配置，后续可以改为数据库存储
    private static CodeGeneratorConfig currentConfig = CodeGeneratorConfig.createDefault();

    @Override
    public CodeGeneratorConfig getConfig() {
        log.debug("获取代码生成器配置");
        return currentConfig;
    }

    @Override
    public CodeGeneratorConfig updateConfig(CodeGeneratorConfig config) {
        log.info("更新代码生成器配置");
        currentConfig = config;
        log.info("代码生成器配置更新完成");
        return config;
    }

    @Override
    public CodeGeneratorConfig resetToDefault() {
        log.info("重置代码生成器配置为默认值");
        currentConfig = CodeGeneratorConfig.createDefault();
        return currentConfig;
    }
}