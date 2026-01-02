package com.ruanzh.dev.service.impl;

import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.service.CodeGeneratorConfigService;
import com.ruanzh.sys.service.SysConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 代码生成器配置服务实现
 * 使用系统配置表存储配置信息
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@Transactional
public class CodeGeneratorConfigServiceImpl implements CodeGeneratorConfigService {

    private final SysConfigService sysConfigService;
    
    // 配置常量
    private static final String MODULE = "dev";
    private static final String GROUP = "code-generator";
    
    public CodeGeneratorConfigServiceImpl(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    @Override
    public CodeGeneratorConfig getConfig() {
        log.debug("从数据库获取代码生成器配置");
        
        // 获取所有代码生成器配置
        Map<String, String> configMap = sysConfigService.getConfigMapByModuleAndGroup(MODULE, GROUP);
        
        if (configMap.isEmpty()) {
            log.warn("数据库中未找到代码生成器配置，返回默认配置");
            return CodeGeneratorConfig.createDefault();
        }
        
        // 构建配置对象
        return new CodeGeneratorConfig(
                configMap.getOrDefault("author", "ruanzh"),
                configMap.getOrDefault("packageName", "com.ruanzh"),
                configMap.getOrDefault("entityBase", "com.ruanzh.commons.entity.BaseEntity"),
                configMap.getOrDefault("backendRootDir", "ruan-modules"),
                configMap.getOrDefault("entityPath", "entity"),
                configMap.getOrDefault("mapperPath", "dao"),
                configMap.getOrDefault("servicePath", "service"),
                configMap.getOrDefault("controllerPath", "controller"),
                configMap.getOrDefault("frontendRootDir", "ruan-frontend/src/modules")
        );
    }

    @Override
    public CodeGeneratorConfig updateConfig(CodeGeneratorConfig config) {
        log.info("更新代码生成器配置到数据库");
        
        // 更新或插入配置项
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "author", config.author(), "代码生成器作者");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "packageName", config.packageName(), "包名");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "entityBase", config.entityBase(), "实体基类");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "backendRootDir", config.backendRootDir(), "后端根目录");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "entityPath", config.entityPath(), "实体类路径");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "mapperPath", config.mapperPath(), "Mapper路径");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "servicePath", config.servicePath(), "Service路径");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "controllerPath", config.controllerPath(), "Controller路径");
        sysConfigService.saveOrUpdateConfig(MODULE, GROUP, "frontendRootDir", config.frontendRootDir(), "前端根目录");
        
        log.info("代码生成器配置更新完成");
        return config;
    }

    @Override
    public CodeGeneratorConfig resetToDefault() {
        log.info("重置代码生成器配置为默认值");
        
        // 删除现有配置
        sysConfigService.deleteConfigsByModuleAndGroup(MODULE, GROUP);
        
        // 插入默认配置
        CodeGeneratorConfig defaultConfig = CodeGeneratorConfig.createDefault();
        updateConfig(defaultConfig);
        
        log.info("代码生成器配置重置完成");
        return defaultConfig;
    }
}