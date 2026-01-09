package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.BatchGenerateRequest;
import com.ruanzh.dev.entity.dto.BatchGenerationResult;
import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import com.ruanzh.dev.service.CodeGenerationEngine;
import com.ruanzh.dev.service.DevTableConfigService;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 代码生成器整体管理控制器
 * 提供代码生成器的整体管理功能
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "代码生成器整体管理接口", description = "提供代码生成器的整体管理功能")
@RequestMapping("/api/dev/code-generator")
@RequiredArgsConstructor
public class CodeGeneratorController {

    private final DevTableConfigService devTableConfigService;
    private final CodeGenerationEngine codeGenerationEngine;
    
    // 用于并行生成的线程池
    private final Executor executor = Executors.newFixedThreadPool(4);

    /**
     * 获取所有表配置概览
     *
     * @return 所有表配置列表
     */
    @GetMapping("/overview")
    @Operation(summary = "获取代码生成器概览", description = "获取所有已配置表的概览信息")
    public Result<List<DevTableConfig>> getOverview() {
        try {
            List<DevTableConfig> allConfigs = devTableConfigService.list();
            log.info("获取代码生成器概览，共 {} 个表配置", allConfigs.size());
            return Result.success(allConfigs);
        } catch (Exception e) {
            log.error("获取代码生成器概览失败: {}", e.getMessage(), e);
            return Result.error("获取概览失败: " + e.getMessage());
        }
    }

    /**
     * 生成代码
     *
     * @param tableConfigId 表配置ID
     * @param options       生成选项
     * @return 生成结果
     */
    @PostMapping("/generate/{tableConfigId}")
    @Operation(summary = "生成代码", description = "根据表配置生成代码文件")
    public Result<GenerationResult> generateCode(
            @PathVariable @Parameter(description = "表配置ID") Long tableConfigId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {
        try {
            // 如果没有提供选项，使用默认选项
            if (options == null) {
                options = GenerationOptions.createDefault();
            }
            
            // 调用代码生成引擎
            GenerationResult result = codeGenerationEngine.generateCode(tableConfigId, options);
            
            if (result.isSuccess()) {
                log.info("代码生成成功: 表配置ID={}, 生成文件数={}", tableConfigId, result.getFileCount());
                return Result.success(result);
            } else {
                log.error("代码生成失败: 表配置ID={}, 错误={}", tableConfigId, result.getMessage());
                return Result.error(result.getMessage());
            }
        } catch (Exception e) {
            log.error("生成代码失败: {}", e.getMessage(), e);
            return Result.error("生成代码失败: " + e.getMessage());
        }
    }

    /**
     * 批量生成代码
     *
     * @param request 批量生成请求
     * @return 批量生成结果
     */
    @PostMapping("/generate/batch")
    @Operation(summary = "批量生成代码", description = "批量生成多个表的代码文件")
    public Result<BatchGenerationResult> batchGenerateCode(
            @RequestBody @Parameter(description = "批量生成请求") BatchGenerateRequest request) {
        try {
            if (!request.isValid()) {
                return Result.error("请选择要生成代码的表配置");
            }

            // 获取所有表配置
            List<DevTableConfig> tableConfigs = devTableConfigService.listByIds(request.getTableConfigIds());

            if (tableConfigs.size() != request.getTableConfigIds().size()) {
                return Result.error("部分表配置不存在");
            }

            BatchGenerationResult batchResult = new BatchGenerationResult();
            batchResult.setStartTime(LocalDateTime.now());

            // 获取有效的生成选项
            final GenerationOptions options = request.getEffectiveOptions();

            List<GenerationResult> results;
            
            if (request.isParallel()) {
                // 并行生成
                List<CompletableFuture<GenerationResult>> futures = request.getTableConfigIds().stream()
                        .map(configId -> CompletableFuture.supplyAsync(
                                () -> codeGenerationEngine.generateCode(configId, options), executor))
                        .collect(Collectors.toList());

                results = futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList());
            } else {
                // 串行生成
                results = request.getTableConfigIds().stream()
                        .map(configId -> {
                            try {
                                return codeGenerationEngine.generateCode(configId, options);
                            } catch (Exception e) {
                                log.error("生成代码失败，配置ID: {}", configId, e);
                                GenerationResult errorResult = new GenerationResult();
                                errorResult.setSuccess(false);
                                errorResult.setMessage("生成失败: " + e.getMessage());
                                return errorResult;
                            }
                        })
                        .collect(Collectors.toList());
            }

            batchResult.setEndTime(LocalDateTime.now());
            batchResult.addResults(results);
            batchResult.calculateDuration();
            batchResult.generateSummaryMessage();

            log.info("批量代码生成完成: 成功={}, 失败={}, 耗时={}ms", 
                    batchResult.getSuccessCount(), batchResult.getFailureCount(), batchResult.getTotalDuration());

            return Result.success(batchResult);
            
        } catch (Exception e) {
            log.error("批量生成代码失败: {}", e.getMessage(), e);
            return Result.error("批量生成代码失败: " + e.getMessage());
        }
    }

    /**
     * 批量下载生成的代码
     *
     * @param request 批量生成请求
     * @return ZIP文件下载
     */
    @PostMapping("/download/batch")
    @Operation(summary = "批量下载生成的代码", description = "批量生成代码并打包为ZIP文件下载")
    public ResponseEntity<ByteArrayResource> batchDownloadCode(
            @RequestBody @Parameter(description = "批量生成请求") BatchGenerateRequest request) {
        
        log.info("开始批量下载代码，表数量: {}", request.getTableConfigIds().size());
        
        try {
            if (!request.isValid()) {
                return ResponseEntity.badRequest().build();
            }

            // 批量生成代码
            Result<BatchGenerationResult> batchResult = batchGenerateCode(request);
            
            if (batchResult.getCode() != 200 || batchResult.getData() == null) {
                log.error("批量生成失败，无法下载");
                return ResponseEntity.badRequest().build();
            }

            BatchGenerationResult result = batchResult.getData();
            List<GenerationResult> successResults = result.getSuccessResults();
            
            if (successResults.isEmpty()) {
                log.error("没有成功生成的代码，无法下载");
                return ResponseEntity.badRequest().build();
            }

            // 创建批量ZIP文件
            String fileName = FileDownloadUtils.buildBatchDownloadFileName(successResults.size());
            
            log.info("批量代码下载完成: 表数量={}", successResults.size());
            
            return FileDownloadUtils.createBatchZipDownload(successResults, fileName);
                    
        } catch (Exception e) {
            log.error("批量下载代码失败: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 预览生成的代码
     *
     * @param tableConfigId 表配置ID
     * @param options       生成选项
     * @return 代码预览内容
     */
    @PostMapping("/preview/{tableConfigId}")
    @Operation(summary = "预览生成的代码", description = "预览指定表配置的生成代码")
    public Result<Map<String, String>> previewCode(
            @PathVariable @Parameter(description = "表配置ID") Long tableConfigId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {
        try {
            // 如果没有提供选项，使用默认选项
            if (options == null) {
                options = GenerationOptions.createDefault();
            }

            // 调用代码生成引擎预览
            Map<String, String> preview = codeGenerationEngine.previewCode(tableConfigId, options);

            log.info("代码预览完成: 表配置ID={}, 文件数={}", tableConfigId, preview.size());

            return Result.success(preview);
        } catch (Exception e) {
            log.error("预览代码失败: {}", e.getMessage(), e);
            return Result.error("预览代码失败: " + e.getMessage());
        }
    }

    /**
     * 下载生成的代码
     *
     * @param tableConfigId 表配置ID
     * @param options       生成选项
     * @return ZIP文件下载
     */
    @PostMapping("/download/{tableConfigId}")
    @Operation(summary = "下载生成的代码", description = "生成代码并打包为ZIP文件下载")
    public ResponseEntity<ByteArrayResource> downloadCode(
            @PathVariable @Parameter(description = "表配置ID") Long tableConfigId,
            @RequestBody(required = false) @Parameter(description = "生成选项") GenerationOptions options) {
        
        log.info("开始下载代码，表配置ID: {}", tableConfigId);
        
        try {
            // 如果没有提供选项，使用默认选项
            if (options == null) {
                options = GenerationOptions.createDefault();
            }

            // 生成代码
            GenerationResult result = codeGenerationEngine.generateCode(tableConfigId, options);
            
            if (!result.isSuccess()) {
                log.error("生成代码失败，无法下载: {}", result.getMessage());
                return ResponseEntity.badRequest().build();
            }
            
            // 构建文件名
            String fileName = FileDownloadUtils.buildDownloadFileName(result.getTableName(), ".zip");
            
            log.info("代码下载完成: 表配置ID={}, 文件数={}", tableConfigId, result.getFileCount());
            
            return FileDownloadUtils.createZipDownload(result, fileName);
                    
        } catch (Exception e) {
            log.error("下载代码失败: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }
}