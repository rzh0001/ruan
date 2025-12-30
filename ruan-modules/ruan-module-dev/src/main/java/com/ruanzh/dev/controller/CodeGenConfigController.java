package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.dto.CodeGenConfigVO;
import com.ruanzh.dev.entity.dto.GlobalConfigUpdateDto;
import com.ruanzh.dev.entity.dto.SaveConfigDto;
import com.ruanzh.dev.service.biz.CodeGenConfigBizService;
import com.ruanzh.web.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 代码生成配置管理控制器
 * 提供统一的代码生成配置管理接口
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "代码生成配置管理接口", description = "提供代码生成配置的统一管理功能")
@RequestMapping("/api/codeGenConfig")
@RequiredArgsConstructor
public class CodeGenConfigController {

    private final CodeGenConfigBizService codeGenConfigBizService;

    /**
     * 创建表配置
     *
     * @param tableName 表名
     * @return 创建的配置信息
     */
    @PostMapping("/table/{tableName}")
    @Operation(summary = "创建表配置", description = "为指定表创建默认的代码生成配置")
    public Result<CodeGenConfigVO> createTableConfig(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            CodeGenConfigVO result = codeGenConfigBizService.createTableConfig(tableName);
            return Result.success(result);
        } catch (Exception e) {
            log.error("创建表配置失败: {}", e.getMessage(), e);
            return Result.error("创建表配置失败: " + e.getMessage());
        }
    }

    /**
     * 获取表配置
     *
     * @param tableName 表名
     * @return 表配置信息
     */
    @GetMapping("/table/{tableName}")
    @Operation(summary = "获取表配置", description = "获取指定表的代码生成配置")
    public Result<CodeGenConfigVO> getTableConfig(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            CodeGenConfigVO result = codeGenConfigBizService.getTableConfig(tableName);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取表配置失败: {}", e.getMessage(), e);
            return Result.error("获取表配置失败: " + e.getMessage());
        }
    }

    /**
     * 保存配置
     *
     * @param saveConfigDto 配置保存参数
     * @return 保存后的配置信息
     */
    @PostMapping("/save")
    @Operation(summary = "保存配置", description = "保存表配置和字段配置")
    public Result<CodeGenConfigVO> saveConfig(
            @Valid @RequestBody @Parameter(description = "配置保存参数") SaveConfigDto saveConfigDto) {
        try {
            CodeGenConfigVO result = codeGenConfigBizService.saveConfig(saveConfigDto);
            return Result.success(result);
        } catch (Exception e) {
            log.error("保存配置失败: {}", e.getMessage(), e);
            return Result.error("保存配置失败: " + e.getMessage());
        }
    }

    /**
     * 删除配置
     *
     * @param tableName 表名
     * @return 删除结果
     */
    @DeleteMapping("/table/{tableName}")
    @Operation(summary = "删除配置", description = "删除指定表的代码生成配置")
    public Result<Boolean> deleteConfig(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            boolean result = codeGenConfigBizService.deleteConfig(tableName);
            return Result.success(result);
        } catch (Exception e) {
            log.error("删除配置失败: {}", e.getMessage(), e);
            return Result.error("删除配置失败: " + e.getMessage());
        }
    }

    /**
     * 检查配置是否存在
     *
     * @param tableName 表名
     * @return 是否存在
     */
    @GetMapping("/table/{tableName}/exists")
    @Operation(summary = "检查配置是否存在", description = "检查指定表的配置是否存在")
    public Result<Boolean> checkConfigExists(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            codeGenConfigBizService.getTableConfig(tableName);
            return Result.success(true);
        } catch (Exception e) {
            return Result.success(false);
        }
    }

    /**
     * 获取全局配置
     *
     * @return 全局配置
     */
    @GetMapping("/global")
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
     *
     * @param updateDto 全局配置更新参数
     * @return 更新后的全局配置
     */
    @PutMapping("/global")
    @Operation(summary = "更新全局配置", description = "更新代码生成的全局配置")
    public Result<DevGlobalConfig> updateGlobalConfig(
            @Valid @RequestBody @Parameter(description = "全局配置更新参数") GlobalConfigUpdateDto updateDto) {
        try {
            DevGlobalConfig result = codeGenConfigBizService.updateGlobalConfig(updateDto);
            return Result.success(result);
        } catch (Exception e) {
            log.error("更新全局配置失败: {}", e.getMessage(), e);
            return Result.error("更新全局配置失败: " + e.getMessage());
        }
    }
}