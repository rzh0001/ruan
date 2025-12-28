package com.ruanzh.dev.util;

import com.ruanzh.dev.config.CodeGenConstants;
import com.ruanzh.dev.entity.DevGlobalConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 代码生成配置工具类
 *
 * @author ruanzh
 * @since 1.0
 */
public class CodeGenConfigUtils {

    /**
     * 检查是否启用后端生成
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isBackendGenerationEnabled(DevGlobalConfig globalConfig) {
        return CodeGenConstants.GenerationSwitch.ENABLED.equals(globalConfig.getBackendEnable());
    }

    /**
     * 检查是否启用前端生成
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isFrontendGenerationEnabled(DevGlobalConfig globalConfig) {
        return CodeGenConstants.GenerationSwitch.ENABLED.equals(globalConfig.getFrontendEnable());
    }

    /**
     * 检查是否启用Entity生成（基于后端生成总开关）
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isEntityGenerationEnabled(DevGlobalConfig globalConfig) {
        return isBackendGenerationEnabled(globalConfig);
    }

    /**
     * 检查是否启用Controller生成（基于后端生成总开关）
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isControllerGenerationEnabled(DevGlobalConfig globalConfig) {
        return isBackendGenerationEnabled(globalConfig);
    }

    /**
     * 检查是否启用Service生成（基于后端生成总开关）
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isServiceGenerationEnabled(DevGlobalConfig globalConfig) {
        return isBackendGenerationEnabled(globalConfig);
    }

    /**
     * 检查是否启用Mapper生成（基于后端生成总开关）
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isMapperGenerationEnabled(DevGlobalConfig globalConfig) {
        return isBackendGenerationEnabled(globalConfig);
    }

    /**
     * 检查是否启用DTO生成（基于后端生成总开关）
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isDtoGenerationEnabled(DevGlobalConfig globalConfig) {
        return isBackendGenerationEnabled(globalConfig);
    }

    /**
     * 检查是否启用VO生成（基于后端生成总开关）
     * @param globalConfig 全局配置
     * @return 是否启用
     */
    public static boolean isVoGenerationEnabled(DevGlobalConfig globalConfig) {
        return isBackendGenerationEnabled(globalConfig);
    }

    /**
     * 检查是否使用Lombok
     * @param globalConfig 全局配置
     * @return 是否使用
     */
    public static boolean isLombokEnabled(DevGlobalConfig globalConfig) {
        return CodeGenConstants.GenerationSwitch.ENABLED.equals(globalConfig.getBackendUseLombok());
    }

    /**
     * 检查是否使用Swagger
     * @param globalConfig 全局配置
     * @return 是否使用
     */
    public static boolean isSwaggerEnabled(DevGlobalConfig globalConfig) {
        return CodeGenConstants.GenerationSwitch.ENABLED.equals(globalConfig.getBackendUseSwagger());
    }

    /**
     * 检查是否使用验证注解
     * @param globalConfig 全局配置
     * @return 是否使用
     */
    public static boolean isValidationEnabled(DevGlobalConfig globalConfig) {
        return CodeGenConstants.GenerationSwitch.ENABLED.equals(globalConfig.getBackendUseValidation());
    }

    /**
     * 检查是否使用Record作为DTO
     * @param globalConfig 全局配置
     * @return 是否使用
     */
    public static boolean isRecordDtoEnabled(DevGlobalConfig globalConfig) {
        return CodeGenConstants.GenerationSwitch.ENABLED.equals(globalConfig.getBackendUseRecordDto());
    }

    /**
     * 获取前端排除字段集合
     * @param globalConfig 全局配置
     * @return 排除字段集合
     */
    public static Set<String> getFrontendExcludeColumns(DevGlobalConfig globalConfig) {
        String excludeColumns = globalConfig.getFrontendExcludeColumns();
        if (excludeColumns == null || excludeColumns.trim().isEmpty()) {
            excludeColumns = CodeGenConstants.DEFAULT_EXCLUDE_COLUMNS;
        }
        
        return Arrays.stream(excludeColumns.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    /**
     * 检查字段是否应该被前端排除
     * @param columnName 字段名
     * @param globalConfig 全局配置
     * @return 是否应该被排除
     */
    public static boolean shouldExcludeColumnFromFrontend(String columnName, DevGlobalConfig globalConfig) {
        Set<String> excludeColumns = getFrontendExcludeColumns(globalConfig);
        return excludeColumns.contains(columnName.toLowerCase());
    }

    /**
     * 构建完整的包名
     * @param globalConfig 全局配置
     * @param moduleName 模块名
     * @param subPackage 子包名
     * @return 完整包名
     */
    public static String buildPackageName(DevGlobalConfig globalConfig, String moduleName, String subPackage) {
        StringBuilder packageName = new StringBuilder(globalConfig.getBackendBasePackage());
        packageName.append(".").append(moduleName);
        if (subPackage != null && !subPackage.trim().isEmpty()) {
            packageName.append(".").append(subPackage);
        }
        return packageName.toString();
    }

    /**
     * 构建输出路径
     * @param globalConfig 全局配置
     * @param moduleName 模块名
     * @param isBackend 是否为后端
     * @return 输出路径
     */
    public static String buildOutputPath(DevGlobalConfig globalConfig, String moduleName, boolean isBackend) {
        if (isBackend) {
            return globalConfig.getBackendModulesPath() + "/ruan-module-" + moduleName;
        } else {
            return globalConfig.getFrontendModulesPath() + "/" + moduleName;
        }
    }

    /**
     * 验证全局配置
     * @param globalConfig 全局配置
     * @return 验证结果消息，null表示验证通过
     */
    public static String validateGlobalConfig(DevGlobalConfig globalConfig) {
        if (globalConfig.getDefaultAuthor() == null || globalConfig.getDefaultAuthor().trim().isEmpty()) {
            return "默认作者不能为空";
        }
        
        if (globalConfig.getBackendBasePackage() == null || globalConfig.getBackendBasePackage().trim().isEmpty()) {
            return "后端基础包名不能为空";
        }
        
        if (!globalConfig.getBackendBasePackage().matches("^[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)*$")) {
            return "后端基础包名格式不正确";
        }
        
        if (globalConfig.getBackendModulesPath() == null || globalConfig.getBackendModulesPath().trim().isEmpty()) {
            return "后端模块路径不能为空";
        }
        
        if (globalConfig.getFrontendModulesPath() == null || globalConfig.getFrontendModulesPath().trim().isEmpty()) {
            return "前端模块路径不能为空";
        }
        
        return null;
    }
}