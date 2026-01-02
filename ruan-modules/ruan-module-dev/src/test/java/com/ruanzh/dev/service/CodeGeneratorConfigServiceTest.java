package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 代码生成器配置服务测试
 *
 * @author ruanzh
 * @since 1.0
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CodeGeneratorConfigServiceTest {

    @Autowired
    private CodeGeneratorConfigService codeGeneratorConfigService;

    @Test
    void testGetDefaultConfig() {
        // 获取配置
        CodeGeneratorConfig config = codeGeneratorConfigService.getConfig();
        
        // 验证默认值
        assertNotNull(config);
        assertEquals("ruanzh", config.author());
        assertEquals("com.ruanzh", config.packageName());
        assertEquals("com.ruanzh.commons.entity.BaseEntity", config.entityBase());
        assertEquals("ruan-modules", config.backendRootDir());
        assertEquals("entity", config.entityPath());
        assertEquals("dao", config.mapperPath());
        assertEquals("service", config.servicePath());
        assertEquals("controller", config.controllerPath());
        assertEquals("ruan-frontend/src/modules", config.frontendRootDir());
    }

    @Test
    void testUpdateConfig() {
        // 创建新配置
        CodeGeneratorConfig newConfig = new CodeGeneratorConfig(
                "testAuthor",
                "com.test",
                "com.test.base.BaseEntity",
                "test-modules",
                "entities",
                "mappers",
                "services",
                "controllers",
                "test-frontend/src/modules"
        );
        
        // 更新配置
        CodeGeneratorConfig updatedConfig = codeGeneratorConfigService.updateConfig(newConfig);
        
        // 验证更新结果
        assertEquals(newConfig, updatedConfig);
        
        // 重新获取配置验证持久化
        CodeGeneratorConfig retrievedConfig = codeGeneratorConfigService.getConfig();
        assertEquals(newConfig, retrievedConfig);
    }

    @Test
    void testResetToDefault() {
        // 先更新为自定义配置
        CodeGeneratorConfig customConfig = new CodeGeneratorConfig(
                "customAuthor",
                "com.custom",
                "com.custom.base.BaseEntity",
                "custom-modules",
                "entities",
                "mappers",
                "services",
                "controllers",
                "custom-frontend/src/modules"
        );
        codeGeneratorConfigService.updateConfig(customConfig);
        
        // 重置为默认配置
        CodeGeneratorConfig resetConfig = codeGeneratorConfigService.resetToDefault();
        
        // 验证重置结果
        CodeGeneratorConfig defaultConfig = CodeGeneratorConfig.createDefault();
        assertEquals(defaultConfig, resetConfig);
        
        // 重新获取配置验证持久化
        CodeGeneratorConfig retrievedConfig = codeGeneratorConfigService.getConfig();
        assertEquals(defaultConfig, retrievedConfig);
    }

    @Test
    void testConfigPersistence() {
        // 创建测试配置
        CodeGeneratorConfig testConfig = new CodeGeneratorConfig(
                "persistenceTest",
                "com.persistence.test",
                "com.persistence.test.BaseEntity",
                "persistence-modules",
                "entities",
                "mappers",
                "services",
                "controllers",
                "persistence-frontend/src/modules"
        );
        
        // 保存配置
        codeGeneratorConfigService.updateConfig(testConfig);
        
        // 模拟应用重启，重新获取配置
        CodeGeneratorConfig retrievedConfig = codeGeneratorConfigService.getConfig();
        
        // 验证配置持久化
        assertEquals(testConfig, retrievedConfig);
    }
}