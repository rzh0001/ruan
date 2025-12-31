package com.ruanzh.dev.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.service.DevColumnConfigService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.dev.entity.dto.DevColumnConfigCreateDto;
import com.ruanzh.dev.entity.dto.DevColumnConfigUpdateDto;
import com.ruanzh.dev.entity.dto.DevColumnConfigQueryDto;
import jakarta.validation.Valid;

/**
 * 开发工具字段配置表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestController
@Tag(name = "开发工具字段配置表管理接口", description = "提供字段配置的增删改查功能")
@RequestMapping("/api/dev/column-config")
@RequiredArgsConstructor
public class DevColumnConfigController {

    private final DevColumnConfigService devColumnConfigService;

    /**
     * 创建开发工具字段配置表
     *
     * @param createDto 开发工具字段配置表创建参数
     * @return 创建的开发工具字段配置表
     */
    @PostMapping
    @Operation(summary = "创建开发工具字段配置表", description = "为指定的表配置创建新的字段配置")
    public Result<DevColumnConfig> create(@Valid @RequestBody @Parameter(description = "开发工具字段配置表创建参数")DevColumnConfigCreateDto createDto) {
        try {
            // DTO转换在Controller层处理 - 使用Record的toEntity方法
            DevColumnConfig devColumnConfig = createDto.toEntity();
            
            // 使用BaseService的createEntity方法
            DevColumnConfig result = devColumnConfigService.createEntity(devColumnConfig);
            return Result.success(result);
        } catch (Exception e) {
            log.error("创建字段配置失败: {}", e.getMessage(), e);
            return Result.error("创建字段配置失败: " + e.getMessage());
        }
    }

    /**
     * 删除开发工具字段配置表
     *
     * @param id 开发工具字段配置表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除开发工具字段配置表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "开发工具字段配置表ID") Long id) {
        boolean success = devColumnConfigService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除开发工具字段配置表
     *
     * @param ids 开发工具字段配置表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除开发工具字段配置表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "开发工具字段配置表ID列表") List<Long> ids) {
        boolean success = devColumnConfigService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新开发工具字段配置表信息
     *
     * @param updateDto 开发工具字段配置表更新参数
     * @return 更新后的开发工具字段配置表
     */
    @PutMapping
    @Operation(summary = "更新开发工具字段配置表信息")
    public Result<DevColumnConfig> update(@Valid @RequestBody @Parameter(description = "开发工具字段配置表更新参数")DevColumnConfigUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        DevColumnConfig existingDevColumnConfig = devColumnConfigService.getById(updateDto.id());
        if (existingDevColumnConfig == null) {
            return Result.error("开发工具字段配置表不存在");
        }
        
        DevColumnConfig devColumnConfig = updateDto.toEntity(existingDevColumnConfig);
        
        // 使用BaseService的updateEntity方法
        DevColumnConfig result = devColumnConfigService.updateEntity(devColumnConfig);
        return Result.success(result);
    }

    /**
     * 分页查询开发工具字段配置表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询开发工具字段配置表列表")
    public Result<Page<DevColumnConfig>> page(@Parameter(description = "查询参数") DevColumnConfigQueryDto queryDto) {
        Page<DevColumnConfig> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<DevColumnConfig> result = devColumnConfigService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取开发工具字段配置表详情
     *
     * @param id 开发工具字段配置表ID
     * @return 开发工具字段配置表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取开发工具字段配置表详情")
    public Result<DevColumnConfig> getInfo(@PathVariable @Parameter(description = "开发工具字段配置表ID") Long id) {
        DevColumnConfig devColumnConfig = devColumnConfigService.getEntityById(id);
        return Result.success(devColumnConfig);
    }

    /**
     * 获取开发工具字段配置表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 开发工具字段配置表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取开发工具字段配置表列表")
    public Result<List<DevColumnConfig>> list(@Parameter(description = "查询参数") DevColumnConfigQueryDto queryDto) {
        List<DevColumnConfig> list = devColumnConfigService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出开发工具字段配置表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出开发工具字段配置表数据")
    public Result<List<DevColumnConfig>> export(@Parameter(description = "查询参数") DevColumnConfigQueryDto queryDto) {
        List<DevColumnConfig> data = devColumnConfigService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计开发工具字段配置表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计开发工具字段配置表数量")
    public Result<Long> count(@Parameter(description = "查询参数") DevColumnConfigQueryDto queryDto) {
        long count = devColumnConfigService.countWithQuery(queryDto);
        return Result.success(count);
    }


}
