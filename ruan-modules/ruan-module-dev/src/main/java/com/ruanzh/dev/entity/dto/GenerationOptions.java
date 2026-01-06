package com.ruanzh.dev.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 代码生成选项
 * 控制生成哪些类型的代码文件
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Schema(description = "代码生成选项")
public class GenerationOptions {

    @Schema(description = "是否生成实体类", defaultValue = "true")
    private boolean genEntity = true;

    @Schema(description = "是否生成控制器", defaultValue = "true")
    private boolean genController = true;

    @Schema(description = "是否生成服务层", defaultValue = "true")
    private boolean genService = true;

    @Schema(description = "是否生成Mapper", defaultValue = "true")
    private boolean genMapper = true;

    @Schema(description = "是否生成DTO", defaultValue = "true")
    private boolean genDto = true;

    @Schema(description = "是否生成前端代码", defaultValue = "false")
    private boolean genFrontend = false;

    @Schema(description = "是否覆盖已存在的文件", defaultValue = "false")
    private boolean overwrite = false;

    @Schema(description = "输出目录")
    private String outputDir;

    /**
     * 创建默认选项
     */
    public static GenerationOptions createDefault() {
        GenerationOptions options = new GenerationOptions();
        options.setGenEntity(true);
        options.setGenController(true);
        options.setGenService(true);
        options.setGenMapper(true);
        options.setGenDto(true);
        options.setGenFrontend(false);
        options.setOverwrite(false);
        return options;
    }

    /**
     * 创建仅后端代码的选项
     */
    public static GenerationOptions createBackendOnly() {
        GenerationOptions options = createDefault();
        options.setGenFrontend(false);
        return options;
    }

    /**
     * 创建仅前端代码的选项
     */
    public static GenerationOptions createFrontendOnly() {
        GenerationOptions options = new GenerationOptions();
        options.setGenEntity(false);
        options.setGenController(false);
        options.setGenService(false);
        options.setGenMapper(false);
        options.setGenDto(false);
        options.setGenFrontend(true);
        return options;
    }

    /**
     * 创建全部代码的选项
     */
    public static GenerationOptions createAll() {
        GenerationOptions options = createDefault();
        options.setGenFrontend(true);
        return options;
    }
}