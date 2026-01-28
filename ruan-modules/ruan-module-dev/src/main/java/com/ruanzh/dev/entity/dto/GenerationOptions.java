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

    // ========== 后端代码生成选项 ==========
    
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

    // ========== 前端代码生成选项 ==========
    
    @Schema(description = "是否生成API服务层", defaultValue = "true")
    private boolean genFrontendApi = true;

    @Schema(description = "是否生成类型定义", defaultValue = "true")
    private boolean genFrontendTypes = true;

    @Schema(description = "是否生成表单组件", defaultValue = "true")
    private boolean genFrontendForm = true;

    @Schema(description = "是否生成页面组件（包含列表、树形、页面）", defaultValue = "true")
    private boolean genFrontendPages = true;

    @Schema(description = "是否生成Hooks", defaultValue = "true")
    private boolean genFrontendHooks = true;

    // ========== 通用选项 ==========

    @Schema(description = "是否覆盖已存在的文件", defaultValue = "true")
    private boolean overwrite = true;

    @Schema(description = "输出目录")
    private String outputDir;

    /**
     * 创建默认选项
     */
    public static GenerationOptions createDefault() {
        GenerationOptions options = new GenerationOptions();
        // 后端代码默认全部生成
        options.setGenEntity(true);
        options.setGenController(true);
        options.setGenService(true);
        options.setGenMapper(true);
        options.setGenDto(true);
        
        // 前端代码默认生成
        options.setGenFrontendApi(true);
        options.setGenFrontendTypes(true);
        options.setGenFrontendForm(true);
        options.setGenFrontendPages(true);
        options.setGenFrontendHooks(true);
        
        // 通用选项
        options.setOverwrite(true);
        return options;
    }

    /**
     * 创建仅后端代码的选项
     */
    public static GenerationOptions createBackendOnly() {
        GenerationOptions options = new GenerationOptions();
        // 后端代码全部生成
        options.setGenEntity(true);
        options.setGenController(true);
        options.setGenService(true);
        options.setGenMapper(true);
        options.setGenDto(true);
        
        // 前端代码不生成
        options.setGenFrontendApi(false);
        options.setGenFrontendTypes(false);
        options.setGenFrontendForm(false);
        options.setGenFrontendPages(false);
        options.setGenFrontendHooks(false);
        
        options.setOverwrite(true);
        return options;
    }

    /**
     * 创建仅前端代码的选项
     */
    public static GenerationOptions createFrontendOnly() {
        GenerationOptions options = new GenerationOptions();
        // 后端代码不生成
        options.setGenEntity(false);
        options.setGenController(false);
        options.setGenService(false);
        options.setGenMapper(false);
        options.setGenDto(false);
        
        // 前端代码全部生成
        options.setGenFrontendApi(true);
        options.setGenFrontendTypes(true);
        options.setGenFrontendForm(true);
        options.setGenFrontendPages(true);
        options.setGenFrontendHooks(true);
        
        options.setOverwrite(true);
        return options;
    }

    /**
     * 创建全部代码的选项
     */
    public static GenerationOptions createAll() {
        return createDefault();
    }

    /**
     * 检查是否需要生成后端代码
     */
    public boolean shouldGenerateBackend() {
        return genEntity || genController || genService || genMapper || genDto;
    }

    /**
     * 检查是否需要生成前端代码
     */
    public boolean shouldGenerateFrontend() {
        return genFrontendApi || genFrontendTypes || genFrontendForm || 
               genFrontendPages || genFrontendHooks;
    }

    /**
     * 获取需要生成的前端文件类型列表
     */
    public java.util.List<String> getFrontendFileTypes() {
        java.util.List<String> types = new java.util.ArrayList<>();
        if (genFrontendApi) types.add("api");
        if (genFrontendTypes) types.add("types");
        if (genFrontendForm) types.add("form");
        if (genFrontendPages) {
            types.add("listPanel");
            types.add("page");
            types.add("route-page");
            types.add("treePanel");
            types.add("index");
        }
        if (genFrontendHooks) types.add("hooks");
        return types;
    }

    /**
     * 获取需要生成的后端文件类型列表
     */
    public java.util.List<String> getBackendFileTypes() {
        java.util.List<String> types = new java.util.ArrayList<>();
        if (genEntity) types.add("entity");
        if (genController) types.add("controller");
        if (genService) types.add("service");
        if (genMapper) types.add("mapper");
        if (genDto) types.add("dto");
        return types;
    }
}