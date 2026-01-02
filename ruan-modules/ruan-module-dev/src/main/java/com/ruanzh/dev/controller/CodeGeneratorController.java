package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.service.DevTableConfigService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
     * @return 生成结果
     */
    @PostMapping("/generate/{tableConfigId}")
    @Operation(summary = "生成代码", description = "根据表配置生成代码文件")
    public Result<String> generateCode(
            @PathVariable @Parameter(description = "表配置ID") Long tableConfigId) {
        try {
            // 获取表配置
            DevTableConfig tableConfig = devTableConfigService.getEntityById(tableConfigId);

            // TODO: 实现代码生成逻辑
            // 这里应该调用代码生成器服务来生成实际的代码文件

            String message = String.format("代码生成功能开发中... 表: %s, 模块: %s",
                    tableConfig.getTableName(), tableConfig.getModuleName());

            log.info("代码生成请求: 表配置ID={}, 表名={}", tableConfigId, tableConfig.getTableName());

            return Result.success(message);
        } catch (Exception e) {
            log.error("生成代码失败: {}", e.getMessage(), e);
            return Result.error("生成代码失败: " + e.getMessage());
        }
    }

    /**
     * 批量生成代码
     *
     * @param tableConfigIds 表配置ID列表
     * @return 生成结果
     */
    @PostMapping("/generate/batch")
    @Operation(summary = "批量生成代码", description = "批量生成多个表的代码文件")
    public Result<String> batchGenerateCode(
            @RequestBody @Parameter(description = "表配置ID列表") List<Long> tableConfigIds) {
        try {
            if (tableConfigIds == null || tableConfigIds.isEmpty()) {
                return Result.error("请选择要生成代码的表配置");
            }

            // 获取所有表配置
            List<DevTableConfig> tableConfigs = devTableConfigService.listByIds(tableConfigIds);

            if (tableConfigs.size() != tableConfigIds.size()) {
                return Result.error("部分表配置不存在");
            }

            // TODO: 实现批量代码生成逻辑

            String message = String.format("批量代码生成功能开发中... 共 %d 个表", tableConfigs.size());

            log.info("批量代码生成请求: {} 个表配置", tableConfigs.size());

            return Result.success(message);
        } catch (Exception e) {
            log.error("批量生成代码失败: {}", e.getMessage(), e);
            return Result.error("批量生成代码失败: " + e.getMessage());
        }
    }

    /**
     * 预览生成的代码
     *
     * @param tableConfigId 表配置ID
     * @param fileType      文件类型 (entity, controller, service, mapper, dto, vo, frontend)
     * @return 代码预览内容
     */
    @GetMapping("/preview/{tableConfigId}/{fileType}")
    @Operation(summary = "预览生成的代码", description = "预览指定表配置和文件类型的生成代码")
    public Result<String> previewCode(
            @PathVariable @Parameter(description = "表配置ID") Long tableConfigId,
            @PathVariable @Parameter(description = "文件类型") String fileType) {
        try {
            // 获取表配置
            DevTableConfig tableConfig = devTableConfigService.getEntityById(tableConfigId);

            // TODO: 实现代码预览逻辑

            String previewContent = String.format(
                    "代码预览功能开发中...\n表: %s\n文件类型: %s\n模块: %s",
                    tableConfig.getTableName(), fileType, tableConfig.getModuleName()
            );

            log.info("代码预览请求: 表配置ID={}, 文件类型={}", tableConfigId, fileType);

            return Result.success(previewContent);
        } catch (Exception e) {
            log.error("预览代码失败: {}", e.getMessage(), e);
            return Result.error("预览代码失败: " + e.getMessage());
        }
    }

}