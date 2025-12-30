package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.dto.*;
import com.ruanzh.dev.service.DatabaseMetadataService;
import com.ruanzh.dev.service.biz.CodeGenConfigBizService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 代码生成器控制器
 * 提供简化的代码生成器管理接口
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "代码生成器接口", description = "提供代码生成器的简化管理功能")
@RequestMapping("/api/dev/generator")
@RequiredArgsConstructor
public class GeneratorController {

    private final CodeGenConfigBizService codeGenConfigBizService;
    private final DatabaseMetadataService databaseMetadataService;

    // ==================== 全局配置相关 ====================

    /**
     * 获取全局配置
     */
    @GetMapping("/global-config")
    @Operation(summary = "获取全局配置", description = "获取代码生成的全局配置")
    public Result<DevGlobalConfig> getGlobalConfig() {
        try {
            DevGlobalConfig result = codeGenConfigBizService.getGlobalConfig();
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取全局配置失败: {}", e.getMessage(), e);
            return Result.error("获取全局配置失败: " + e.getMessage());
        }
    }

    /**
     * 更新全局配置
     */
    @PutMapping("/global-config")
    @Operation(summary = "更新全局配置", description = "更新代码生成的全局配置")
    public Result<Boolean> updateGlobalConfig(
            @Valid @RequestBody @Parameter(description = "全局配置") DevGlobalConfig config) {
        try {
            codeGenConfigBizService.updateGlobalConfig(config);
            return Result.success(true);
        } catch (Exception e) {
            log.error("更新全局配置失败: {}", e.getMessage(), e);
            return Result.error("更新全局配置失败: " + e.getMessage());
        }
    }

    // ==================== 表配置相关 ====================

    /**
     * 获取所有表配置
     */
    @GetMapping("/table-configs")
    @Operation(summary = "获取所有表配置", description = "获取所有已配置的表配置列表")
    public Result<List<DevTableConfigVO>> getTableConfigs() {
        try {
            List<DevTableConfigVO> result = codeGenConfigBizService.getAllTableConfigs();
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取表配置列表失败: {}", e.getMessage(), e);
            return Result.error("获取表配置列表失败: " + e.getMessage());
        }
    }

    /**
     * 创建表配置
     */
    @PostMapping("/table-config")
    @Operation(summary = "创建表配置", description = "创建新的表配置")
    public Result<Boolean> createTableConfig(
            @Valid @RequestBody @Parameter(description = "表配置创建参数") DevTableConfigCreateDto createDto) {
        try {
            codeGenConfigBizService.createTableConfig(createDto);
            return Result.success(true);
        } catch (Exception e) {
            log.error("创建表配置失败: {}", e.getMessage(), e);
            return Result.error("创建表配置失败: " + e.getMessage());
        }
    }

    /**
     * 更新表配置
     */
    @PutMapping("/table-config/{id}")
    @Operation(summary = "更新表配置", description = "更新指定的表配置")
    public Result<Boolean> updateTableConfig(
            @PathVariable @Parameter(description = "配置ID") Long id,
            @Valid @RequestBody @Parameter(description = "表配置更新参数") DevTableConfigUpdateDto updateDto) {
        try {
            // 由于Record不可变，需要创建新的实例来设置ID
            DevTableConfigUpdateDto updateDtoWithId = new DevTableConfigUpdateDto(
                id,
                updateDto.tableName(),
                updateDto.tableComment(),
                updateDto.moduleName(),
                updateDto.packageName(),
                updateDto.className(),
                updateDto.functionName(),
                updateDto.isTree(),
                updateDto.treeNodeField(),
                updateDto.treeNameField(),
                updateDto.treeCodeField(),
                updateDto.columnConfigs()
            );
            codeGenConfigBizService.updateTableConfig(updateDtoWithId);
            return Result.success(true);
        } catch (Exception e) {
            log.error("更新表配置失败: {}", e.getMessage(), e);
            return Result.error("更新表配置失败: " + e.getMessage());
        }
    }

    /**
     * 删除表配置
     */
    @DeleteMapping("/table-config/{id}")
    @Operation(summary = "删除表配置", description = "删除指定的表配置")
    public Result<Boolean> deleteTableConfig(
            @PathVariable @Parameter(description = "配置ID") Long id) {
        try {
            codeGenConfigBizService.deleteTableConfig(id);
            return Result.success(true);
        } catch (Exception e) {
            log.error("删除表配置失败: {}", e.getMessage(), e);
            return Result.error("删除表配置失败: " + e.getMessage());
        }
    }

    /**
     * 获取可用的数据表（未配置的表）
     */
    @GetMapping("/available-tables")
    @Operation(summary = "获取可用的数据表", description = "获取数据库中未配置的表列表")
    public Result<List<TableStructure>> getAvailableTables() {
        try {
            List<TableStructure> result = databaseMetadataService.getAvailableTables();
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取可用表列表失败: {}", e.getMessage(), e);
            return Result.error("获取可用表列表失败: " + e.getMessage());
        }
    }

    /**
     * 生成代码
     */
    @PostMapping("/generate/{tableId}")
    @Operation(summary = "生成代码", description = "为指定表生成代码")
    public Result<Boolean> generateCode(
            @PathVariable @Parameter(description = "表配置ID") Long tableId) {
        try {
            codeGenConfigBizService.generateCode(tableId);
            return Result.success(true);
        } catch (Exception e) {
            log.error("生成代码失败: {}", e.getMessage(), e);
            return Result.error("生成代码失败: " + e.getMessage());
        }
    }
}