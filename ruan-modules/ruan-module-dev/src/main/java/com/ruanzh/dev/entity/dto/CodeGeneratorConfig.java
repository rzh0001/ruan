package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 代码生成器配置
 * 对应前端的配置项，存储在系统配置表中
 *
 * @author ruanzh
 * @since 1.0
 */
@Schema(description = "代码生成器配置")
public record CodeGeneratorConfig(
        
        // 基本信息配置
        @Schema(description = "作者", example = "ruanzh")
        String author,
        
        // 后端配置
        @Schema(description = "基础包名", example = "com.ruanzh")
        String basePackage,
        
        @Schema(description = "实体基类", example = "com.ruanzh.commons.entity.BaseEntity")
        String entityBase,
        
        @Schema(description = "后端代码路径", example = "ruan-modules")
        String backendPath,
        
        @Schema(description = "前端代码路径", example = "ruan-frontend/src/modules")
        String frontendPath,
        
        // 生成选项
        @Schema(description = "是否生成实体类", defaultValue = "true")
        Boolean genEntity,
        
        @Schema(description = "是否生成控制器", defaultValue = "true")
        Boolean genController,
        
        @Schema(description = "是否生成服务层", defaultValue = "true")
        Boolean genService,
        
        @Schema(description = "是否生成Mapper", defaultValue = "true")
        Boolean genMapper,
        
        @Schema(description = "是否生成DTO", defaultValue = "true")
        Boolean genDto,
        
        @Schema(description = "是否生成VO", defaultValue = "true")
        Boolean genVo,
        
        @Schema(description = "是否生成前端代码", defaultValue = "false")
        Boolean genFrontend
) {
    
    /**
     * 创建默认配置
     *
     * @return 默认配置
     */
    public static CodeGeneratorConfig createDefault() {
        return new CodeGeneratorConfig(
                "ruanzh",
                "com.ruanzh",
                "com.ruanzh.commons.entity.BaseEntity",
                "ruan-modules",
                "ruan-frontend/src/modules",
                true,
                true,
                true,
                true,
                true,
                true,
                false
        );
    }
}