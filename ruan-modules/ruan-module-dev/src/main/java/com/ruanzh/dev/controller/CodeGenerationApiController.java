package com.ruanzh.dev.controller;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.dto.GeneratedFile;
import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import com.ruanzh.dev.service.CodeGenerationEngine;
import com.ruanzh.dev.util.FileDownloadUtils;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;

import java.util.List;
import java.util.Map;

/**
 * 代码生成API控制器
 * 提供代码预览、生成和下载功能
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "代码生成API接口", description = "提供代码预览、生成和文件下载功能")
@RequestMapping("/api/dev/code-generation")
@RequiredArgsConstructor
public class CodeGenerationApiController {

    private final CodeGenerationEngine codeGenerationEngine;

    /**
     * 预览生成的代码
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 代码预览内容（文件名 -> 代码内容）
     */
    @PostMapping("/preview/{configId}")
    @Operation(summary = "预览生成的代码", description = "预览指定表配置的生成代码，返回文件名和内容的映射")
    public Result<Map<String, String>> previewCode(
            @PathVariable @Parameter(description = "表配置ID") Long configId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {

        log.info("开始预览代码，配置ID: {}", configId);
        if (options == null) {
            options = GenerationOptions.createDefault();
        }
        Map<String, String> preview = codeGenerationEngine.previewCode(configId, options);
        log.info("代码预览完成: 表配置ID={}, 文件数={}", configId, preview.size());
        return Result.success(preview);
    }

    /**
     * 预览生成的代码（包含文件路径）
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 生成的文件列表（包含文件名、路径和内容）
     */
    @PostMapping("/preview-with-path/{configId}")
    @Operation(summary = "预览生成的代码（包含路径）", description = "预览指定表配置的生成代码，返回包含文件路径的完整信息")
    public Result<List<GeneratedFile>> previewCodeWithPath(
            @PathVariable @Parameter(description = "表配置ID") Long configId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {

        log.info("开始预览代码（包含路径），配置ID: {}", configId);
        if (options == null) {
            options = GenerationOptions.createDefault();
        }
        List<GeneratedFile> files = codeGenerationEngine.previewCodeWithPath(configId, options);
        log.info("代码预览完成: 表配置ID={}, 文件数={}", configId, files.size());
        return Result.success(files);
    }

    /**
     * 生成代码
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @return 生成结果
     */
    @PostMapping("/generate/{configId}")
    @Operation(summary = "生成代码", description = "根据表配置生成代码文件，返回生成结果和文件信息")
    public Result<GenerationResult> generateCode(
            @PathVariable @Parameter(description = "表配置ID") Long configId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {

        log.info("开始生成代码，配置ID: {}", configId);
        if (options == null) {
            options = GenerationOptions.createDefault();
        }
        GenerationResult result = codeGenerationEngine.generateCode(configId, options);
        if (result.isSuccess()) {
            log.info("代码生成成功: 表配置ID={}, 生成文件数={}", configId, result.getFileCount());
            return Result.success(result);
        } else {
            log.error("代码生成失败: 表配置ID={}, 错误={}", configId, result.getMessage());
            return Result.error(result.getMessage());
        }
    }

    /**
     * 下载生成的代码文件（ZIP格式）
     *
     * @param configId 表配置ID
     * @param options  生成选项
     * @param response HTTP响应
     * @return ZIP文件下载
     */
    @PostMapping("/download/{configId}")
    @Operation(summary = "下载生成的代码", description = "生成代码并打包为ZIP文件下载")
    public ResponseEntity<ByteArrayResource> downloadCode(
            @PathVariable @Parameter(description = "表配置ID") Long configId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options,
            HttpServletResponse response) {

        log.info("开始下载代码，配置ID: {}", configId);
        if (options == null) {
            options = GenerationOptions.createDefault();
        }
        GenerationResult result = codeGenerationEngine.generateCode(configId, options);
        if (!result.isSuccess()) {
            log.error("生成代码失败，无法下载: {}", result.getMessage());
            return ResponseEntity.badRequest().build();
        }
        String fileName = FileDownloadUtils.buildDownloadFileName(result.getTableName(), ".zip");
        log.info("代码下载完成: 表配置ID={}, 文件数={}", configId, result.getFileCount());
        return FileDownloadUtils.createZipDownload(result, fileName);
    }

    /**
     * 下载单个文件
     *
     * @param configId 表配置ID
     * @param fileName 文件名
     * @param options  生成选项
     * @return 单个文件下载
     */
    @PostMapping("/download/{configId}/file")
    @Operation(summary = "下载单个代码文件", description = "下载指定的单个代码文件")
    public ResponseEntity<ByteArrayResource> downloadSingleFile(
            @PathVariable @Parameter(description = "表配置ID") Long configId,
            @RequestParam @Parameter(description = "文件名") String fileName,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {

        log.info("开始下载单个文件，配置ID: {}, 文件名: {}", configId, fileName);
        if (!FileDownloadUtils.isFileNameSafe(fileName)) {
            log.error("不安全的文件名: {}", fileName);
            return ResponseEntity.badRequest().build();
        }
        if (options == null) {
            options = GenerationOptions.createDefault();
        }
        GenerationResult result = codeGenerationEngine.generateCode(configId, options);
        if (!result.isSuccess()) {
            log.error("生成代码失败，无法下载文件: {}", result.getMessage());
            return ResponseEntity.badRequest().build();
        }
        GeneratedFile targetFile = result.getFiles().stream()
                                         .filter(file -> fileName.equals(file.getFileName()))
                                         .findFirst()
                                         .orElse(null);
        if (targetFile == null) {
            log.error("未找到指定文件: {}", fileName);
            return ResponseEntity.notFound().build();
        }
        log.info("单个文件下载完成: 文件名={}, 大小={}字节", fileName, targetFile.getFileSize());
        return FileDownloadUtils.createSingleFileDownload(targetFile);
    }

    /**
     * 测试模板渲染（仅用于调试，无需认证）
     *
     * @return 测试结果
     */
    @GetMapping("/test-template-no-auth")
    @Operation(summary = "测试模板渲染", description = "使用ID=1的配置测试模板渲染功能（仅开发环境）")
    @cn.dev33.satoken.annotation.SaCheckRole("admin")
    public Result<Map<String, Object>> testTemplateNoAuth() {
        log.info("开始测试模板渲染（无需认证）...");
        Long configId = 1L;

        // 测试Entity模板
        log.info("测试Entity模板...");
        Map<String, String> entityResult = codeGenerationEngine.previewCode(configId,
                buildTemplateTestOptions(true, false, false));
        log.info("Entity模板测试成功，生成文件数: {}", entityResult.size());

        // 测试Controller模板
        log.info("测试Controller模板...");
        Map<String, String> controllerResult = codeGenerationEngine.previewCode(configId,
                buildTemplateTestOptions(false, true, false));
        log.info("Controller模板测试成功，生成文件数: {}", controllerResult.size());

        // 测试前端模板
        log.info("测试前端模板...");
        Map<String, String> frontendResult = codeGenerationEngine.previewCode(configId,
                buildTemplateTestOptions(false, false, true));
        log.info("前端模板测试成功，生成文件数: {}", frontendResult.size());

        // 构建测试结果
        Map<String, Object> testResult = Map.of(
                "configId", configId,
                "entityTest", Map.of(
                        "success", true,
                        "fileCount", entityResult.size(),
                        "files", entityResult.keySet(),
                        "sampleContent", entityResult.values().iterator().hasNext() ?
                                entityResult.values().iterator().next().substring(0, Math.min(200, entityResult.values().iterator().next().length())) : ""
                ),
                "controllerTest", Map.of(
                        "success", true,
                        "fileCount", controllerResult.size(),
                        "files", controllerResult.keySet(),
                        "sampleContent", controllerResult.values().iterator().hasNext() ?
                                controllerResult.values().iterator().next().substring(0, Math.min(200, controllerResult.values().iterator().next().length())) : ""
                ),
                "frontendTest", Map.of(
                        "success", true,
                        "fileCount", frontendResult.size(),
                        "files", frontendResult.keySet(),
                        "sampleContent", frontendResult.values().iterator().hasNext() ?
                                frontendResult.values().iterator().next().substring(0, Math.min(200, frontendResult.values().iterator().next().length())) : ""
                )
        );

        log.info("模板渲染测试成功: Entity={}, Controller={}, Frontend={}",
                entityResult.size(), controllerResult.size(), frontendResult.size());
        return Result.success(testResult);
    }

    /**
     * 测试模板渲染（仅用于调试）
     *
     * @return 测试结果
     */
    @GetMapping("/test-template")
    @Operation(summary = "测试模板渲染", description = "使用ID=1的配置测试模板渲染功能")
    public Result<Map<String, Object>> testTemplate() {
        log.info("开始测试模板渲染...");
        Long configId = 1L;

        Map<String, String> entityResult = codeGenerationEngine.previewCode(configId,
                buildTemplateTestOptions(true, false, false));

        Map<String, String> controllerResult = codeGenerationEngine.previewCode(configId,
                buildTemplateTestOptions(false, true, false));

        Map<String, String> frontendResult = codeGenerationEngine.previewCode(configId,
                buildTemplateTestOptions(false, false, true));

        Map<String, Object> testResult = Map.of(
                "configId", configId,
                "entityTest", Map.of("success", true, "fileCount", entityResult.size(), "files", entityResult.keySet()),
                "controllerTest", Map.of("success", true, "fileCount", controllerResult.size(), "files", controllerResult.keySet()),
                "frontendTest", Map.of("success", true, "fileCount", frontendResult.size(), "files", frontendResult.keySet())
        );

        log.info("模板渲染测试成功: Entity={}, Controller={}, Frontend={}",
                entityResult.size(), controllerResult.size(), frontendResult.size());
        return Result.success(testResult);
    }

    /**
     * 构建模板测试选项
     */
    private GenerationOptions buildTemplateTestOptions(boolean entity, boolean controller, boolean frontend) {
        GenerationOptions options = new GenerationOptions();
        options.setGenEntity(entity);
        options.setGenController(controller);
        options.setGenService(false);
        options.setGenMapper(false);
        options.setGenDto(false);
        options.setGenFrontendApi(frontend);
        options.setGenFrontendTypes(frontend);
        options.setGenFrontendForm(frontend);
        options.setGenFrontendPages(frontend);
        options.setGenFrontendHooks(frontend);
        options.setOverwrite(false);
        return options;
    }

    /**
     * 测试下载代码（无需认证）
     *
     * @param configId 表配置ID
     * @return ZIP文件下载
     */
    @PostMapping("/download/{configId}/test")
    @Operation(summary = "测试下载生成的代码（无需认证）", description = "测试代码生成和下载功能，无需认证")
    public ResponseEntity<ByteArrayResource> testDownloadCode(
            @PathVariable @Parameter(description = "表配置ID") Long configId) {

        log.info("开始测试下载代码，配置ID: {}", configId);
        GenerationResult result = codeGenerationEngine.generateCode(configId, GenerationOptions.createDefault());
        if (!result.isSuccess()) {
            log.error("生成代码失败，无法下载: {}", result.getMessage());
            return ResponseEntity.badRequest().build();
        }
        String fileName = FileDownloadUtils.buildDownloadFileName(result.getTableName(), ".zip");
        log.info("测试代码下载完成: 表配置ID={}, 文件数={}", configId, result.getFileCount());
        return FileDownloadUtils.createZipDownload(result, fileName);
    }

    /**
     * 获取生成选项的默认值
     *
     * @return 默认生成选项
     */
    @GetMapping("/options/default")
    @Operation(summary = "获取默认生成选项", description = "获取代码生成的默认选项配置")
    public Result<GenerationOptions> getDefaultOptions() {
        GenerationOptions defaultOptions = GenerationOptions.createDefault();
        return Result.success(defaultOptions);
    }
}