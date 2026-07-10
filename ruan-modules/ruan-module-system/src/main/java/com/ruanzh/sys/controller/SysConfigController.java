package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysConfigCreateDto;
import com.ruanzh.sys.entity.dto.SysConfigUpdateDto;
import com.ruanzh.sys.entity.dto.SysConfigQueryDto;
import jakarta.validation.Valid;

/**
 * 系统配置表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "系统配置表管理接口")
@RequestMapping("/api/sysConfig")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    /**
     * 创建系统配置表
     *
     * @param createDto 系统配置表创建参数
     * @return 创建的系统配置表
     */
    @PostMapping
    @Operation(summary = "创建系统配置表")
    public Result<SysConfig> create(@Valid @RequestBody @Parameter(description = "系统配置表创建参数")SysConfigCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysConfig sysConfig = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysConfig result = sysConfigService.createEntity(sysConfig);
        return Result.success(result);
    }

    /**
     * 删除系统配置表
     *
     * @param id 系统配置表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除系统配置表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "系统配置表ID") Long id) {
        boolean success = sysConfigService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除系统配置表
     *
     * @param ids 系统配置表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除系统配置表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "系统配置表ID列表") List<Long> ids) {
        boolean success = sysConfigService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新系统配置表信息
     *
     * @param updateDto 系统配置表更新参数
     * @return 更新后的系统配置表
     */
    @PutMapping
    @Operation(summary = "更新系统配置表信息")
    public Result<SysConfig> update(@Valid @RequestBody @Parameter(description = "系统配置表更新参数")SysConfigUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysConfig existingSysConfig = sysConfigService.getById(updateDto.id());
        if (existingSysConfig == null) {
            return Result.error("系统配置表不存在");
        }
        
        SysConfig sysConfig = updateDto.toEntity(existingSysConfig);
        
        // 使用BaseService的updateEntity方法
        SysConfig result = sysConfigService.updateEntity(sysConfig);
        return Result.success(result);
    }

    /**
     * 分页查询系统配置表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询系统配置表列表")
    public Result<Page<SysConfig>> page(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        Page<SysConfig> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysConfig> result = sysConfigService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取系统配置表详情
     *
     * @param id 系统配置表ID
     * @return 系统配置表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取系统配置表详情")
    public Result<SysConfig> getInfo(@PathVariable @Parameter(description = "系统配置表ID") Long id) {
        SysConfig sysConfig = sysConfigService.getEntityById(id);
        return Result.success(sysConfig);
    }

    /**
     * 获取系统配置表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 系统配置表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取系统配置表列表")
    public Result<List<SysConfig>> list(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        List<SysConfig> list = sysConfigService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出系统配置表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出系统配置表数据")
    @SaCheckPermission("config:export")
    public Result<List<SysConfig>> export(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        List<SysConfig> data = sysConfigService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计系统配置表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计系统配置表数量")
    @SaCheckPermission("config:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysConfigQueryDto queryDto) {
        long count = sysConfigService.countWithQuery(queryDto);
        return Result.success(count);
    }


}
