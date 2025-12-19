package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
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
@RequestMapping("/api/sysPermission")
@RequiredArgsConstructor
public class SysPermissionController {

    private final SysPermissionService sysPermissionService;

    /**
     * 创建权限表
     *
     * @param createDto 权限表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建权限表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "权限表创建参数") SysPermissionCreateDto createDto) {
        SysPermission sysPermission = new SysPermission();
        BeanUtils.copyProperties(createDto, sysPermission);
        boolean success = sysPermissionService.save(sysPermission);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除权限表
     *
     * @param id 权限表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除权限表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "权限表ID") Long id) {
        boolean success = sysPermissionService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除权限表
     *
     * @param ids 权限表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除权限表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "权限表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysPermissionService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新权限表信息
     *
     * @param updateDto 权限表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新权限表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "权限表更新参数") SysPermissionUpdateDto updateDto) {

        SysPermission sysPermission = new SysPermission();
        BeanUtils.copyProperties(updateDto, sysPermission);
        boolean success = sysPermissionService.updateById(sysPermission);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取权限表列表
     *
     * @param queryDto 查询参数
     * @return 权限表列表
     */
    @GetMapping
    @Operation(summary = "获取权限表列表")
    public Result<List<SysPermission>> list(@Parameter(description = "查询参数") SysPermissionQueryDto queryDto) {
        List<SysPermission> list = sysPermissionService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取权限表详情
     *
     * @param id 权限表ID
     * @return 权限表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取权限表详情")
    public Result<SysPermission> getInfo(@PathVariable @Parameter(description = "权限表ID") Long id) {
        SysPermission entity = sysPermissionService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询权限表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询权限表列表")
    public Result<Page<SysPermission>> page(@Parameter(description = "分页信息") Page<SysPermission> page, @Parameter(description = "查询参数") SysPermissionQueryDto queryDto) {
        Page<SysPermission> pageResult = sysPermissionService.page(page);
        return Result.success(pageResult);
    }

}
