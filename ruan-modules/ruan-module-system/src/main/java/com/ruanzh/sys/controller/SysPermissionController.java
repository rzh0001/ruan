package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.base.BaseController;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysPermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysPermissionUpdateDto;
import com.ruanzh.sys.entity.dto.SysPermissionQueryDto;
import jakarta.validation.Valid;

/**
 * 权限表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "权限表管理接口")
@RequestMapping("/api/system/sys-permission")
@RequiredArgsConstructor
public class SysPermissionController extends BaseController {

    private final SysPermissionService sysPermissionService;

    /**
     * 创建权限表
     *
     * @param createDto 权限表创建参数
     * @return 创建的权限表
     */
    @PostMapping
    @Operation(summary = "创建权限表")
    @SaCheckPermission("system:permission:create")
    public SysPermission create(@Valid @RequestBody @Parameter(description = "权限表创建参数") SysPermissionCreateDto createDto) {
        SysPermission sysPermission = createDto.toEntity();
        return sysPermissionService.createEntity(sysPermission);
    }

    /**
     * 删除权限表
     *
     * @param id 权限表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除权限表")
    @SaCheckPermission("system:permission:delete")
    public boolean remove(@PathVariable @Parameter(description = "权限表ID") UUID id) {
        return sysPermissionService.deleteEntity(id);
    }

    /**
     * 批量删除权限表
     *
     * @param ids 权限表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除权限表")
    @SaCheckPermission("system:permission:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "权限表ID列表") List<UUID> ids) {
        return sysPermissionService.batchDeleteEntity(ids);
    }

    /**
     * 更新权限表信息
     *
     * @param updateDto 权限表更新参数
     * @return 更新后的权限表
     */
    @PutMapping
    @Operation(summary = "更新权限表信息")
    @SaCheckPermission("system:permission:update")
    public SysPermission update(@Valid @RequestBody @Parameter(description = "权限表更新参数") SysPermissionUpdateDto updateDto) {
        SysPermission existingSysPermission = sysPermissionService.getEntityById(updateDto.id());
        SysPermission sysPermission = updateDto.toEntity(existingSysPermission);
        return sysPermissionService.updateEntity(sysPermission);
    }

    /**
     * 分页查询权限表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询权限表列表")
    @SaCheckPermission("system:permission:view")
    public Page<SysPermission> page(@Parameter(description = "查询参数") SysPermissionQueryDto queryDto) {
        Page<SysPermission> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        return sysPermissionService.pageWithQuery(page, queryDto);
    }

    /**
     * 根据ID获取权限表详情
     *
     * @param id 权限表ID
     * @return 权限表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取权限表详情")
    @SaCheckPermission("system:permission:view")
    public SysPermission getInfo(@PathVariable @Parameter(description = "权限表ID") UUID id) {
        return sysPermissionService.getEntityById(id);
    }

    /**
     * 获取权限表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 权限表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取权限表列表")
    @SaCheckPermission("system:permission:view")
    public List<SysPermission> list(@Parameter(description = "查询参数") SysPermissionQueryDto queryDto) {
        return sysPermissionService.listWithQuery(queryDto);
    }

    /**
     * 导出权限表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出权限表数据")
    @SaCheckPermission("system:permission:export")
    public List<SysPermission> export(@Parameter(description = "查询参数") SysPermissionQueryDto queryDto) {
        return sysPermissionService.exportData(queryDto);
    }

    /**
     * 统计权限表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计权限表数量")
    @SaCheckPermission("system:permission:count")
    public long count(@Parameter(description = "查询参数") SysPermissionQueryDto queryDto) {
        return sysPermissionService.countWithQuery(queryDto);
    }

}
