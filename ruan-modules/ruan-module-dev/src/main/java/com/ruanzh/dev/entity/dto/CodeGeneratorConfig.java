package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 代码生成器配置
 * 对应前端的配置项，存储在系统配置表中
 * 注意：字段名与数据库和前端保持一致
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "代码生成器配置")
public record CodeGeneratorConfig(
        
        // 基本信息配置
        @Schema(description = "作者", example = "ruanzh")
        String author,
        
        // 后端配置（字段名与数据库保持一致）
        @Schema(description = "包名", example = "com.ruanzh")
        String packageName,
        
        @Schema(description = "实体基类", example = "com.ruanzh.commons.entity.BaseEntity")
        String entityBase,
        
        @Schema(description = "后端根目录", example = "ruan-modules")
        String backendRootDir,
        
        @Schema(description = "实体类路径", example = "entity")
        String entityPath,
        
        @Schema(description = "Mapper路径", example = "dao")
        String mapperPath,
        
        @Schema(description = "Service路径", example = "service")
        String servicePath,
        
        @Schema(description = "Controller路径", example = "controller")
        String controllerPath,
        
        @Schema(description = "前端根目录", example = "ruan-frontend/src/modules")
        String frontendRootDir
) {
    
    /**
     * 创建空配置（用于没有数据时返回）
     *
     * @return 空配置
     */
    public static CodeGeneratorConfig createEmpty() {
        return new CodeGeneratorConfig(
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                ""
        );
    }
    
    /**
     * 创建默认配置（用于重置功能）
     *
     * @return 默认配置
     */
    public static CodeGeneratorConfig createDefault() {
        return new CodeGeneratorConfig(
                "ruanzh",
                "com.ruanzh",
                "com.ruanzh.commons.entity.BaseEntity",
                "ruan-modules",
                "entity",
                "dao",
                "service",
                "controller",
                "ruan-frontend/src/modules"
        );
    }

}