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

    // 配置键名前缀（替代原来的 module/group 两级分类）
    private static final String KEY_PREFIX = "code-generator.";

    public CodeGeneratorConfigServiceImpl(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    @Override
    public CodeGeneratorConfig getConfig() {
        log.debug("从数据库获取代码生成器配置");

        // 获取全部配置，按前缀筛选代码生成器配置
        Map<String, String> configMap = sysConfigService.getConfigMap();
        Map<String, String> filtered = new java.util.HashMap<>();
        configMap.forEach((key, value) -> {
            if (key.startsWith(KEY_PREFIX)) {
                filtered.put(key.substring(KEY_PREFIX.length()), value);
            }
        });

        if (filtered.isEmpty()) {
            log.info("数据库中未找到代码生成器配置，返回空配置");
            return CodeGeneratorConfig.createEmpty();
        }

        // 构建配置对象（字段名与数据库保持一致）
        return new CodeGeneratorConfig(
                filtered.getOrDefault("author", ""),
                filtered.getOrDefault("packageName", ""),
                filtered.getOrDefault("entityBase", ""),
                filtered.getOrDefault("backendRootDir", ""),
                filtered.getOrDefault("entityPath", ""),
                filtered.getOrDefault("mapperPath", ""),
                filtered.getOrDefault("servicePath", ""),
                filtered.getOrDefault("controllerPath", ""),
                filtered.getOrDefault("frontendRootDir", "")
        );
    }

    @Override
    public CodeGeneratorConfig updateConfig(CodeGeneratorConfig config) {
        log.info("更新代码生成器配置到数据库");

        // 只保存基本配置项，不保存代码生成选项
        sysConfigService.saveOrUpdateConfig("代码生成器作者", KEY_PREFIX + "author", config.author(), "代码生成器作者");
        sysConfigService.saveOrUpdateConfig("包名", KEY_PREFIX + "packageName", config.packageName(), "包名");
        sysConfigService.saveOrUpdateConfig("实体基类", KEY_PREFIX + "entityBase", config.entityBase(), "实体基类");
        sysConfigService.saveOrUpdateConfig("后端根目录", KEY_PREFIX + "backendRootDir", config.backendRootDir(), "后端根目录");
        sysConfigService.saveOrUpdateConfig("实体类路径", KEY_PREFIX + "entityPath", config.entityPath(), "实体类路径");
        sysConfigService.saveOrUpdateConfig("Mapper路径", KEY_PREFIX + "mapperPath", config.mapperPath(), "Mapper路径");
        sysConfigService.saveOrUpdateConfig("Service路径", KEY_PREFIX + "servicePath", config.servicePath(), "Service路径");
        sysConfigService.saveOrUpdateConfig("Controller路径", KEY_PREFIX + "controllerPath", config.controllerPath(), "Controller路径");
        sysConfigService.saveOrUpdateConfig("前端根目录", KEY_PREFIX + "frontendRootDir", config.frontendRootDir(), "前端根目录");

        log.info("代码生成器配置更新完成");
        return config;
    }

    @Override
    public CodeGeneratorConfig resetToDefault() {
        log.info("重置代码生成器配置为默认值");

        // 覆盖为默认配置
        CodeGeneratorConfig defaultConfig = CodeGeneratorConfig.createDefault();
        updateConfig(defaultConfig);

        log.info("代码生成器配置重置完成");
        return defaultConfig;
    }
}
