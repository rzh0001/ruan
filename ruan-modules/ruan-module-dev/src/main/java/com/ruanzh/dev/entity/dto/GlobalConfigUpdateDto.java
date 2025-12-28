package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 全局配置更新DTO
 */
@Schema(description = "全局配置更新DTO")
public record GlobalConfigUpdateDto(
    
    /** 默认作者 */
    @NotBlank(message = "默认作者不能为空")
    @Schema(description = "默认作者")
    String defaultAuthor,
    
    /** 默认版本 */
    @NotBlank(message = "默认版本不能为空")
    @Schema(description = "默认版本")
    String defaultVersion,
    
    /** 后端基础包名 */
    @NotBlank(message = "后端基础包名不能为空")
    @Schema(description = "后端基础包名")
    String backendBasePackage,
    
    /** 后端基础实体类 */
    @Schema(description = "后端基础实体类")
    String backendBaseEntity,
    
    /** 后端基础控制器类 */
    @Schema(description = "后端基础控制器类")
    String backendBaseController,
    
    /** 后端基础服务类 */
    @Schema(description = "后端基础服务类")
    String backendBaseService,
    
    /** 启用后端代码生成 */
    @NotNull(message = "启用后端代码生成不能为空")
    @Schema(description = "启用后端代码生成：0-否 1-是")
    Integer backendEnable,
    
    /** 后端使用Lombok */
    @NotNull(message = "后端使用Lombok不能为空")
    @Schema(description = "后端使用Lombok：0-否 1-是")
    Integer backendUseLombok,
    
    /** 后端使用Swagger注解 */
    @NotNull(message = "后端使用Swagger注解不能为空")
    @Schema(description = "后端使用Swagger注解：0-否 1-是")
    Integer backendUseSwagger,
    
    /** 后端使用验证注解 */
    @NotNull(message = "后端使用验证注解不能为空")
    @Schema(description = "后端使用验证注解：0-否 1-是")
    Integer backendUseValidation,
    
    /** 后端使用Record作为DTO（而非传统Class） */
    @NotNull(message = "后端使用Record作为DTO不能为空")
    @Schema(description = "后端使用Record作为DTO（而非传统Class）：0-否 1-是")
    Integer backendUseRecordDto,
    
    /** 后端模块输出路径 */
    @Schema(description = "后端模块输出路径")
    String backendModulesPath,
    
    /** 启用前端代码生成 */
    @NotNull(message = "启用前端代码生成不能为空")
    @Schema(description = "启用前端代码生成：0-否 1-是")
    Integer frontendEnable,
    
    /** 前端模块输出路径 */
    @Schema(description = "前端模块输出路径")
    String frontendModulesPath,
    
    /** 前端排除字段列表 */
    @Schema(description = "前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）")
    String frontendExcludeColumns
) {}