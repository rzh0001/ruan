package com.ruanzh.sys.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.service.SysRolePermissionService;
import com.ruanzh.web.exception.BusinessException;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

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
@RequestMapping("/api/system/sys-role-permission")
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
    @SaCheckPermission("system:rolePermission:create")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色权限关联表创建参数") SysRolePermissionCreateDto createDto) {
        boolean success = sysRolePermissionService.save(createDto.toEntity());
        if (!success) throw new BusinessException("创建失败");
        return true;
    }

    /**
     * 删除角色权限关联表
     *
     * @param id 角色权限关联表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色权限关联表")
    @SaCheckPermission("system:rolePermission:delete")
    public boolean remove(@PathVariable @Parameter(description = "角色权限关联表ID") UUID id) {
        boolean success = sysRolePermissionService.removeById(id);
        if (!success) throw new BusinessException("删除失败");
        return true;
    }

    /**
     * 批量删除角色权限关联表
     *
     * @param ids 角色权限关联表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色权限关联表")
    @SaCheckPermission("system:rolePermission:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "角色权限关联表ID列表") List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的数据");
        }
        boolean success = sysRolePermissionService.removeByIds(ids);
        if (!success) throw new BusinessException("批量删除失败");
        return true;
    }

    /**
     * 更新角色权限关联表信息
     *
     * @param updateDto 角色权限关联表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新角色权限关联表信息")
    @SaCheckPermission("system:rolePermission:update")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色权限关联表更新参数") SysRolePermissionUpdateDto updateDto) {

        boolean success = sysRolePermissionService.updateById(updateDto.toEntity());
        if (!success) throw new BusinessException("更新失败");
        return true;
    }

    /**
     * 获取角色权限关联表列表
     *
     * @param queryDto 查询参数
     * @return 角色权限关联表列表
     */
    @GetMapping
    @Operation(summary = "获取角色权限关联表列表")
    @SaCheckPermission("system:rolePermission:view")
    public List<SysRolePermission> list(@Parameter(description = "查询参数") SysRolePermissionQueryDto queryDto) {
        List<SysRolePermission> list = sysRolePermissionService.list();
        return list;
    }

    /**
     * 根据ID获取角色权限关联表详情
     *
     * @param id 角色权限关联表ID
     * @return 角色权限关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色权限关联表详情")
    @SaCheckPermission("system:rolePermission:view")
    public SysRolePermission getInfo(@PathVariable @Parameter(description = "角色权限关联表ID") UUID id) {
        SysRolePermission entity = sysRolePermissionService.getById(id);
        if (entity == null) throw new BusinessException("数据不存在");
        return entity;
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
    @SaCheckPermission("system:rolePermission:view")
    public Page<SysRolePermission> page(@Parameter(description = "分页信息") Page<SysRolePermission> page, @Parameter(description = "查询参数") SysRolePermissionQueryDto queryDto) {
        Page<SysRolePermission> pageResult = sysRolePermissionService.page(page);
        return pageResult;
    }

}
