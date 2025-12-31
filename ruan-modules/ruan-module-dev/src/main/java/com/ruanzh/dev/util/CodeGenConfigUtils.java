package com.ruanzh.dev.util;

import com.ruanzh.dev.config.CodeGenConstants;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;

import java.util.Arrays;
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
     * 检查是否启用后端生成（默认启用）
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isBackendGenerationEnabled(CodeGeneratorConfig config) {
        return true; // 默认启用后端生成
    }

    /**
     * 检查是否启用前端生成（默认启用）
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isFrontendGenerationEnabled(CodeGeneratorConfig config) {
        return true; // 默认启用前端生成
    }

    /**
     * 检查是否启用Entity生成
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isEntityGenerationEnabled(CodeGeneratorConfig config) {
        return isBackendGenerationEnabled(config);
    }

    /**
     * 检查是否启用Controller生成
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isControllerGenerationEnabled(CodeGeneratorConfig config) {
        return isBackendGenerationEnabled(config);
    }

    /**
     * 检查是否启用Service生成
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isServiceGenerationEnabled(CodeGeneratorConfig config) {
        return isBackendGenerationEnabled(config);
    }

    /**
     * 检查是否启用Mapper生成
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isMapperGenerationEnabled(CodeGeneratorConfig config) {
        return isBackendGenerationEnabled(config);
    }

    /**
     * 检查是否启用DTO生成
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isDtoGenerationEnabled(CodeGeneratorConfig config) {
        return isBackendGenerationEnabled(config);
    }

    /**
     * 检查是否启用VO生成
     *
     * @param config 代码生成器配置
     * @return 是否启用
     */
    public static boolean isVoGenerationEnabled(CodeGeneratorConfig config) {
        return isBackendGenerationEnabled(config);
    }

    /**
     * 检查是否使用Lombok（默认启用）
     *
     * @param config 代码生成器配置
     * @return 是否使用
     */
    public static boolean isLombokEnabled(CodeGeneratorConfig config) {
        return true; // 默认启用Lombok
    }

    /**
     * 检查是否使用Swagger（默认启用）
     *
     * @param config 代码生成器配置
     * @return 是否使用
     */
    public static boolean isSwaggerEnabled(CodeGeneratorConfig config) {
        return true; // 默认启用Swagger
    }

    /**
     * 检查是否使用验证注解（默认启用）
     *
     * @param config 代码生成器配置
     * @return 是否使用
     */
    public static boolean isValidationEnabled(CodeGeneratorConfig config) {
        return true; // 默认启用验证注解
    }

    /**
     * 检查是否使用Record作为DTO（默认启用）
     *
     * @param config 代码生成器配置
     * @return 是否使用
     */
    public static boolean isRecordDtoEnabled(CodeGeneratorConfig config) {
        return true; // 默认启用Record DTO
    }

    /**
     * 获取前端排除字段集合
     *
     * @param config 代码生成器配置
     * @return 排除字段集合
     */
    public static Set<String> getFrontendExcludeColumns(CodeGeneratorConfig config) {
        String excludeColumns = CodeGenConstants.DEFAULT_EXCLUDE_COLUMNS;

        return Arrays.stream(excludeColumns.split(","))
                     .map(String::trim)
                     .filter(s -> !s.isEmpty())
                     .collect(Collectors.toSet());
    }

    /**
     * 检查字段是否应该被前端排除
     *
     * @param columnName 字段名
     * @param config     代码生成器配置
     * @return 是否应该被排除
     */
    public static boolean shouldExcludeColumnFromFrontend(String columnName,
                                                          CodeGeneratorConfig config) {
        Set<String> excludeColumns = getFrontendExcludeColumns(config);
        return excludeColumns.contains(columnName.toLowerCase());
    }

    /**
     * 构建完整的包名
     *
     * @param config     代码生成器配置
     * @param moduleName 模块名
     * @param subPackage 子包名
     * @return 完整包名
     */
    public static String buildPackageName(CodeGeneratorConfig config,
                                          String moduleName,
                                          String subPackage) {
        StringBuilder packageName = new StringBuilder(config.packageName());
        packageName.append(".").append(moduleName);
        if (subPackage != null && !subPackage.trim().isEmpty()) {
            packageName.append(".").append(subPackage);
        }
        return packageName.toString();
    }

    /**
     * 构建输出路径
     *
     * @param config     代码生成器配置
     * @param moduleName 模块名
     * @param isBackend  是否为后端
     * @return 输出路径
     */
    public static String buildOutputPath(CodeGeneratorConfig config,
                                         String moduleName,
                                         boolean isBackend) {
        if (isBackend) {
            return config.backendRootDir() + "/ruan-module-" + moduleName;
        } else {
            return config.frontendRootDir() + "/" + moduleName;
        }
    }

    /**
     * 验证代码生成器配置
     *
     * @param config 代码生成器配置
     * @return 验证结果消息，null表示验证通过
     */
    public static String validateCodeGeneratorConfig(CodeGeneratorConfig config) {
        if (config.author() == null || config.author().trim().isEmpty()) {
            return "作者不能为空";
        }

        if (config.packageName() == null || config.packageName().trim().isEmpty()) {
            return "包名不能为空";
        }

        if (!config.packageName().matches("^[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)*$")) {
            return "包名格式不正确";
        }

        if (config.backendRootDir() == null || config.backendRootDir().trim().isEmpty()) {
            return "后端根目录不能为空";
        }

        if (config.frontendRootDir() == null || config.frontendRootDir().trim().isEmpty()) {
            return "前端根目录不能为空";
        }

        if (config.entityPath() == null || config.entityPath().trim().isEmpty()) {
            return "实体类路径不能为空";
        }

        if (config.mapperPath() == null || config.mapperPath().trim().isEmpty()) {
            return "Mapper路径不能为空";
        }

        if (config.servicePath() == null || config.servicePath().trim().isEmpty()) {
            return "Service路径不能为空";
        }

        if (config.controllerPath() == null || config.controllerPath().trim().isEmpty()) {
            return "Controller路径不能为空";
        }

        return null;
    }
}