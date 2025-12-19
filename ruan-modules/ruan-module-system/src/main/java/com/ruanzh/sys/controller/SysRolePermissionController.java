package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.service.SysRolePermissionService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysRolePermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysRolePermissionUpdateDto;
import com.ruanzh.sys.entity.dto.SysRolePermissionQueryDto;
import jakarta.validation.Valid;

/**
 * 角色权限关联表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色权限关联表管理接口")
@RequestMapping("/api/sysRolePermission")
@RequiredArgsConstructor
public class SysRolePermissionController {

    private final SysRolePermissionService sysRolePermissionService;

    /**
     * 创建角色权限关联表
     *
     * @param createDto 角色权限关联表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建角色权限关联表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "角色权限关联表创建参数") SysRolePermissionCreateDto createDto) {
        SysRolePermission sysRolePermission = new SysRolePermission();
        BeanUtils.copyProperties(createDto, sysRolePermission);
        boolean success = sysRolePermissionService.save(sysRolePermission);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除角色权限关联表
     *
     * @param id 角色权限关联表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色权限关联表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "角色权限关联表ID") Long id) {
        boolean success = sysRolePermissionService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除角色权限关联表
     *
     * @param ids 角色权限关联表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色权限关联表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "角色权限关联表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysRolePermissionService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新角色权限关联表信息
     *
     * @param updateDto 角色权限关联表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新角色权限关联表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "角色权限关联表更新参数") SysRolePermissionUpdateDto updateDto) {

        SysRolePermission sysRolePermission = new SysRolePermission();
        BeanUtils.copyProperties(updateDto, sysRolePermission);
        boolean success = sysRolePermissionService.updateById(sysRolePermission);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取角色权限关联表列表
     *
     * @param queryDto 查询参数
     * @return 角色权限关联表列表
     */
    @GetMapping
    @Operation(summary = "获取角色权限关联表列表")
    public Result<List<SysRolePermission>> list(@Parameter(description = "查询参数") SysRolePermissionQueryDto queryDto) {
        List<SysRolePermission> list = sysRolePermissionService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取角色权限关联表详情
     *
     * @param id 角色权限关联表ID
     * @return 角色权限关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色权限关联表详情")
    public Result<SysRolePermission> getInfo(@PathVariable @Parameter(description = "角色权限关联表ID") Long id) {
        SysRolePermission entity = sysRolePermissionService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询角色权限关联表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色权限关联表列表")
    public Result<Page<SysRolePermission>> page(@Parameter(description = "分页信息") Page<SysRolePermission> page, @Parameter(description = "查询参数") SysRolePermissionQueryDto queryDto) {
        Page<SysRolePermission> pageResult = sysRolePermissionService.page(page);
        return Result.success(pageResult);
    }

}
