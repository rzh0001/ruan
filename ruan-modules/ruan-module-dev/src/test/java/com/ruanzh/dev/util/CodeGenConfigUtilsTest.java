package com.ruanzh.dev.util;

import com.ruanzh.dev.entity.DevGlobalConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 代码生成配置工具类测试
 *
 * @author ruanzh
 * @since 1.0
 */
public class CodeGenConfigUtilsTest {

    /**
     * 测试配置工具类方法
     */
    @Test
    @DisplayName("测试配置工具类的各种检查方法")
    public void testCodeGenConfigUtils() {
        // 创建测试全局配置
        DevGlobalConfig globalConfig = DevGlobalConfig.builder()
                .defaultAuthor("ruanzh")
                .backendBasePackage("com.ruanzh")
                .backendEnable(1)
                .frontendEnable(1)
                .backendUseLombok(1)
                .backendUseSwagger(1)
                .backendUseValidation(1)
                .backendUseRecordDto(1)
                .backendModulesPath("ruan-modules")
                .frontendModulesPath("ruan-frontend/src/modules")
                .frontendExcludeColumns("id,created,created_by,updated,updated_by,version")
                .build();

        // 测试生成开关检查
        assertTrue(CodeGenConfigUtils.isBackendGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isFrontendGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isEntityGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isControllerGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isServiceGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isMapperGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isDtoGenerationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isVoGenerationEnabled(globalConfig));

        // 测试功能开关检查
        assertTrue(CodeGenConfigUtils.isLombokEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isSwaggerEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isValidationEnabled(globalConfig));
        assertTrue(CodeGenConfigUtils.isRecordDtoEnabled(globalConfig));

        // 测试排除字段
        assertTrue(CodeGenConfigUtils.shouldExcludeColumnFromFrontend("id", globalConfig));
        assertTrue(CodeGenConfigUtils.shouldExcludeColumnFromFrontend("created", globalConfig));
        assertTrue(CodeGenConfigUtils.shouldExcludeColumnFromFrontend("updated", globalConfig));
        assertFalse(CodeGenConfigUtils.shouldExcludeColumnFromFrontend("name", globalConfig));
        assertFalse(CodeGenConfigUtils.shouldExcludeColumnFromFrontend("status", globalConfig));

        // 测试包名构建
        String packageName = CodeGenConfigUtils.buildPackageName(globalConfig, "system", "entity");
        assertEquals("com.ruanzh.system.entity", packageName);

        // 测试路径构建
        String backendPath = CodeGenConfigUtils.buildOutputPath(globalConfig, "system", true);
        assertEquals("ruan-modules/ruan-module-system", backendPath);
        
        String frontendPath = CodeGenConfigUtils.buildOutputPath(globalConfig, "system", false);
        assertEquals("ruan-frontend/src/modules/system", frontendPath);

        // 测试配置验证
        String validationResult = CodeGenConfigUtils.validateGlobalConfig(globalConfig);
        assertNull(validationResult, "配置应该通过验证");
    }

    /**
     * 测试配置验证失败的情况
     */
    @Test
    @DisplayName("测试配置验证失败的各种情况")
    public void testConfigValidationFailure() {
        // 测试空作者
        DevGlobalConfig invalidConfig1 = DevGlobalConfig.builder()
                .defaultAuthor("")
                .backendBasePackage("com.ruanzh")
                .backendModulesPath("ruan-modules")
                .frontendModulesPath("ruan-frontend/src/modules")
                .build();
        
        String result1 = CodeGenConfigUtils.validateGlobalConfig(invalidConfig1);
        assertEquals("默认作者不能为空", result1);

        // 测试空包名
        DevGlobalConfig invalidConfig2 = DevGlobalConfig.builder()
                .defaultAuthor("ruanzh")
                .backendBasePackage("")
                .backendModulesPath("ruan-modules")
                .frontendModulesPath("ruan-frontend/src/modules")
                .build();
        
        String result2 = CodeGenConfigUtils.validateGlobalConfig(invalidConfig2);
        assertEquals("后端基础包名不能为空", result2);

        // 测试无效包名格式
        DevGlobalConfig invalidConfig3 = DevGlobalConfig.builder()
                .defaultAuthor("ruanzh")
                .backendBasePackage("Com.Ruanzh")  // 大写字母开头，不符合Java包名规范
                .backendModulesPath("ruan-modules")
                .frontendModulesPath("ruan-frontend/src/modules")
                .build();
        
        String result3 = CodeGenConfigUtils.validateGlobalConfig(invalidConfig3);
        assertEquals("后端基础包名格式不正确", result3);
    }

    /**
     * 测试禁用状态的配置
     */
    @Test
    @DisplayName("测试禁用状态的配置检查")
    public void testDisabledConfig() {
        // 创建禁用状态的配置
        DevGlobalConfig disabledConfig = DevGlobalConfig.builder()
                .defaultAuthor("ruanzh")
                .backendBasePackage("com.ruanzh")
                .backendEnable(0)  // 禁用后端生成
                .frontendEnable(0) // 禁用前端生成
                .backendUseLombok(0)
                .backendUseSwagger(0)
                .backendUseValidation(0)
                .backendUseRecordDto(0)
                .backendModulesPath("ruan-modules")
                .frontendModulesPath("ruan-frontend/src/modules")
                .frontendExcludeColumns("id,created,created_by,updated,updated_by,version")
                .build();

        // 测试生成开关检查（应该都是false）
        assertFalse(CodeGenConfigUtils.isBackendGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isFrontendGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isEntityGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isControllerGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isServiceGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isMapperGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isDtoGenerationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isVoGenerationEnabled(disabledConfig));

        // 测试功能开关检查（应该都是false）
        assertFalse(CodeGenConfigUtils.isLombokEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isSwaggerEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isValidationEnabled(disabledConfig));
        assertFalse(CodeGenConfigUtils.isRecordDtoEnabled(disabledConfig));
    }
}