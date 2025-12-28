package com.ruanzh.dev.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 开发工具全局配置表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "开发工具全局配置表")
@Table("dev_global_config")
public class DevGlobalConfig extends BaseEntity {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto)
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 默认作者
     */
    @Schema(description = "默认作者")
    private String defaultAuthor;

    /**
     * 默认版本
     */
    @Schema(description = "默认版本")
    private String defaultVersion;

    /**
     * 后端基础包名
     */
    @Schema(description = "后端基础包名")
    private String backendBasePackage;

    /**
     * 后端基础实体类
     */
    @Schema(description = "后端基础实体类")
    private String backendBaseEntity;

    /**
     * 后端基础控制器类
     */
    @Schema(description = "后端基础控制器类")
    private String backendBaseController;

    /**
     * 后端基础服务类
     */
    @Schema(description = "后端基础服务类")
    private String backendBaseService;

    /**
     * 启用后端代码生成：0-否 1-是
     */
    @Schema(description = "启用后端代码生成：0-否 1-是")
    private Integer backendEnable;

    /**
     * 后端使用Lombok：0-否 1-是
     */
    @Schema(description = "后端使用Lombok：0-否 1-是")
    private Integer backendUseLombok;

    /**
     * 后端使用Swagger注解：0-否 1-是
     */
    @Schema(description = "后端使用Swagger注解：0-否 1-是")
    private Integer backendUseSwagger;

    /**
     * 后端使用验证注解：0-否 1-是
     */
    @Schema(description = "后端使用验证注解：0-否 1-是")
    private Integer backendUseValidation;

    /**
     * 后端使用Record作为DTO（而非传统Class）：0-否 1-是
     */
    @Schema(description = "后端使用Record作为DTO（而非传统Class）：0-否 1-是")
    private Integer backendUseRecordDto;

    /**
     * 后端模块输出路径
     */
    @Schema(description = "后端模块输出路径")
    private String backendModulesPath;

    /**
     * 启用前端代码生成：0-否 1-是
     */
    @Schema(description = "启用前端代码生成：0-否 1-是")
    private Integer frontendEnable;

    /**
     * 前端模块输出路径
     */
    @Schema(description = "前端模块输出路径")
    private String frontendModulesPath;

    /**
     * 前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）
     */
    @Schema(description = "前端排除字段列表（不参与表单生成的字段，多个用逗号分隔）")
    private String frontendExcludeColumns;

}