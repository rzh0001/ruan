package com.ruanzh.dev.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.service.DevTableConfigService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.dev.entity.dto.DevTableConfigCreateDto;
import com.ruanzh.dev.entity.dto.DevTableConfigUpdateDto;
import com.ruanzh.dev.entity.dto.DevTableConfigQueryDto;
import jakarta.validation.Valid;

/**
 * 开发工具表配置表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "开发工具表配置表管理接口", description = "提供表配置的增删改查功能")
@RequestMapping("/api/dev/table-config")
@RequiredArgsConstructor
public class DevTableConfigController {

    private final DevTableConfigService devTableConfigService;

    /**
     * 创建开发工具表配置表
     *
     * @param createDto 开发工具表配置表创建参数
     * @return 创建的开发工具表配置表
     */
    @PostMapping
    @Operation(summary = "创建开发工具表配置表", description = "根据提供的参数创建新的表配置")
    public Result<DevTableConfig> create(@Valid @RequestBody @Parameter(description = "开发工具表配置表创建参数")DevTableConfigCreateDto createDto) {
        try {
            // DTO转换在Controller层处理 - 使用Record的toEntity方法
            DevTableConfig devTableConfig = createDto.toEntity();
            
            // 使用BaseService的createEntity方法
            DevTableConfig result = devTableConfigService.createEntity(devTableConfig);
            return Result.success(result);
        } catch (Exception e) {
            log.error("创建表配置失败: {}", e.getMessage(), e);
            return Result.error("创建表配置失败: " + e.getMessage());
        }
    }

    /**
     * 删除开发工具表配置表
     *
     * @param id 开发工具表配置表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除开发工具表配置表", description = "根据ID删除表配置，同时删除关联的字段配置")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "开发工具表配置表ID") Long id) {
        try {
            boolean success = devTableConfigService.deleteEntity(id);
            return Result.success(success);
        } catch (Exception e) {
            log.error("删除表配置失败: {}", e.getMessage(), e);
            return Result.error("删除表配置失败: " + e.getMessage());
        }
    }

    /**
     * 批量删除开发工具表配置表
     *
     * @param ids 开发工具表配置表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除开发工具表配置表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "开发工具表配置表ID列表") List<Long> ids) {
        boolean success = devTableConfigService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新开发工具表配置表信息
     *
     * @param updateDto 开发工具表配置表更新参数
     * @return 更新后的开发工具表配置表
     */
    @PutMapping
    @Operation(summary = "更新开发工具表配置表信息", description = "根据ID更新表配置信息")
    public Result<DevTableConfig> update(@Valid @RequestBody @Parameter(description = "开发工具表配置表更新参数")DevTableConfigUpdateDto updateDto) {
        try {
            // DTO转换在Controller层处理 - 使用Record的toEntity方法
            DevTableConfig existingDevTableConfig = devTableConfigService.getById(updateDto.id());
            if (existingDevTableConfig == null) {
                return Result.error("开发工具表配置表不存在");
            }
            
            DevTableConfig devTableConfig = updateDto.toEntity(existingDevTableConfig);
            
            // 使用BaseService的updateEntity方法
            DevTableConfig result = devTableConfigService.updateEntity(devTableConfig);
            return Result.success(result);
        } catch (Exception e) {
            log.error("更新表配置失败: {}", e.getMessage(), e);
            return Result.error("更新表配置失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询开发工具表配置表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询开发工具表配置表列表")
    public Result<Page<DevTableConfig>> page(@Parameter(description = "查询参数") DevTableConfigQueryDto queryDto) {
        Page<DevTableConfig> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<DevTableConfig> result = devTableConfigService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取开发工具表配置表详情
     *
     * @param id 开发工具表配置表ID
     * @return 开发工具表配置表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取开发工具表配置表详情")
    public Result<DevTableConfig> getInfo(@PathVariable @Parameter(description = "开发工具表配置表ID") Long id) {
        DevTableConfig devTableConfig = devTableConfigService.getEntityById(id);
        return Result.success(devTableConfig);
    }

    /**
     * 获取开发工具表配置表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 开发工具表配置表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取开发工具表配置表列表")
    public Result<List<DevTableConfig>> list(@Parameter(description = "查询参数") DevTableConfigQueryDto queryDto) {
        List<DevTableConfig> list = devTableConfigService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出开发工具表配置表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出开发工具表配置表数据")
    public Result<List<DevTableConfig>> export(@Parameter(description = "查询参数") DevTableConfigQueryDto queryDto) {
        List<DevTableConfig> data = devTableConfigService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计开发工具表配置表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计开发工具表配置表数量")
    public Result<Long> count(@Parameter(description = "查询参数") DevTableConfigQueryDto queryDto) {
        long count = devTableConfigService.countWithQuery(queryDto);
        return Result.success(count);
    }

    /**
     * 根据表名生成默认配置
     *
     * @param tableName 表名
     * @return 生成的表配置（包含字段配置）
     */
    @PostMapping("/generate-default/{tableName}")
    @Operation(summary = "根据表名生成默认配置", description = "根据数据库表结构自动生成推荐的表配置和字段配置")
    public Result<DevTableConfig> generateDefaultConfig(
            @PathVariable @Parameter(description = "表名") String tableName) {
        try {
            DevTableConfig result = devTableConfigService.generateDefaultConfig(tableName);
            return Result.success(result);
        } catch (Exception e) {
            log.error("生成默认配置失败: {}", e.getMessage(), e);
            return Result.error("生成默认配置失败: " + e.getMessage());
        }
    }


}
