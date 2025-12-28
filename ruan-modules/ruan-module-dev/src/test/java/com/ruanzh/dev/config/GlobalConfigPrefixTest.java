package com.ruanzh.dev.config;

import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.dto.GlobalConfigUpdateDto;
import com.ruanzh.dev.util.CodeGenConfigUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 全局配置前缀化测试
 * 验证配置项前缀是否正确应用
 */
class GlobalConfigPrefixTest {

    @Test
    @DisplayName("测试后端配置前缀")
    void testBackendConfigPrefix() {
        DevGlobalConfig config = new DevGlobalConfig();
        
        // 设置后端配置
        config.setBackendBasePackage("com.ruanzh");
        config.setBackendEnable(1);
        config.setBackendUseLombok(1);
        config.setBackendUseSwagger(1);
        config.setBackendUseValidation(1);
        config.setBackendUseRecordDto(1);
        config.setBackendModulesPath("ruan-modules");
        
        // 验证后端配置工具方法
        assertTrue(CodeGenConfigUtils.isBackendGenerationEnabled(config));
        assertTrue(CodeGenConfigUtils.isLombokEnabled(config));
        assertTrue(CodeGenConfigUtils.isSwaggerEnabled(config));
        assertTrue(CodeGenConfigUtils.isValidationEnabled(config));
        assertTrue(CodeGenConfigUtils.isRecordDtoEnabled(config));
        
        // 验证字段名包含正确的前缀
        assertNotNull(config.getBackendBasePackage());
        assertNotNull(config.getBackendEnable());
        assertNotNull(config.getBackendUseLombok());
        assertNotNull(config.getBackendUseSwagger());
        assertNotNull(config.getBackendUseValidation());
        assertNotNull(config.getBackendUseRecordDto());
        assertNotNull(config.getBackendModulesPath());
    }

    @Test
    @DisplayName("测试前端配置前缀")
    void testFrontendConfigPrefix() {
        DevGlobalConfig config = new DevGlobalConfig();
        
        // 设置前端配置
        config.setFrontendEnable(1);
        config.setFrontendModulesPath("ruan-frontend/src/modules");
        
        // 验证前端配置工具方法
        assertTrue(CodeGenConfigUtils.isFrontendGenerationEnabled(config));
        
        // 验证字段名包含正确的前缀
        assertNotNull(config.getFrontendEnable());
        assertNotNull(config.getFrontendModulesPath());
    }

    @Test
    @DisplayName("测试通用配置无前缀")
    void testCommonConfigNoPrefix() {
        DevGlobalConfig config = new DevGlobalConfig();
        
        // 设置通用配置
        config.setDefaultAuthor("ruanzh");
        config.setDefaultVersion("1.0");
        
        // 验证通用配置字段名无前缀
        assertNotNull(config.getDefaultAuthor());
        assertNotNull(config.getDefaultVersion());
    }

    @Test
    @DisplayName("测试DTO配置前缀一致性")
    void testDtoConfigPrefixConsistency() {
        GlobalConfigUpdateDto dto = new GlobalConfigUpdateDto(
            "ruanzh",                           // defaultAuthor - 无前缀
            "1.0",                             // defaultVersion - 无前缀
            "com.ruanzh",                      // backendBasePackage - 后端前缀
            "BaseEntity",                      // backendBaseEntity - 后端前缀
            "BaseController",                  // backendBaseController - 后端前缀
            "BaseService",                     // backendBaseService - 后端前缀
            1,                                 // backendEnable - 后端前缀
            1,                                 // backendUseLombok - 后端前缀
            1,                                 // backendUseSwagger - 后端前缀
            1,                                 // backendUseValidation - 后端前缀
            1,                                 // backendUseRecordDto - 后端前缀
            "ruan-modules",                    // backendModulesPath - 后端前缀
            1,                                 // frontendEnable - 前端前缀
            "ruan-frontend/src/modules",       // frontendModulesPath - 前端前缀
            "id,created,updated"               // frontendExcludeColumns - 前端前缀
        );
        
        // 验证DTO字段可以正常访问
        assertEquals("ruanzh", dto.defaultAuthor());
        assertEquals("com.ruanzh", dto.backendBasePackage());
        assertEquals(Integer.valueOf(1), dto.backendEnable());
        assertEquals(Integer.valueOf(1), dto.frontendEnable());
        assertEquals("id,created,updated", dto.frontendExcludeColumns());
    }

    @Test
    @DisplayName("测试配置验证")
    void testConfigValidation() {
        DevGlobalConfig config = new DevGlobalConfig();
        config.setDefaultAuthor("ruanzh");
        config.setBackendBasePackage("com.ruanzh");
        config.setBackendModulesPath("ruan-modules");
        config.setFrontendModulesPath("ruan-frontend/src/modules");
        
        // 验证配置应该通过
        String validationResult = CodeGenConfigUtils.validateGlobalConfig(config);
        assertNull(validationResult, "配置验证应该通过");
        
        // 测试无效配置
        config.setBackendBasePackage("");
        validationResult = CodeGenConfigUtils.validateGlobalConfig(config);
        assertNotNull(validationResult, "空的基础包名应该验证失败");
        assertTrue(validationResult.contains("基础包名"), "错误消息应该包含基础包名");
    }
}