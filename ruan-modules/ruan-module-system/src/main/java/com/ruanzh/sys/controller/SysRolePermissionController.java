package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.service.SysRolePermissionService;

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
 * 角色权限关联表管理控制层。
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
     * 创建角色权限关联表。
     *
     * @param createDto 角色权限关联表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建角色权限关联表")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色权限关联表创建参数") SysRolePermissionCreateDto createDto) {
        SysRolePermission sysRolePermission = new SysRolePermission();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysRolePermission); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysRolePermissionService.save(sysRolePermission);
    }

    /**
     * 删除角色权限关联表。
     *
     * @param id 角色权限关联表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色权限关联表")
    public boolean remove(@PathVariable @Parameter(description = "角色权限关联表ID") Long id) {
        return sysRolePermissionService.removeById(id);
    }

    /**
     * 更新角色权限关联表信息。
     *
     * @param updateDto 角色权限关联表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新角色权限关联表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色权限关联表更新参数") SysRolePermissionUpdateDto updateDto) {

        SysRolePermission sysRolePermission = new SysRolePermission();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysRolePermission); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysRolePermissionService.updateById(sysRolePermission);
    }

    /**
     * 获取角色权限关联表列表。
     *
     * @param queryDto 查询参数
     * @return 角色权限关联表列表
     */
    @GetMapping
    @Operation(summary = "获取角色权限关联表列表")
    public List<SysRolePermission> list(@Parameter(description = "查询参数") SysRolePermissionQueryDto queryDto) {
        return sysRolePermissionService.list();
    }

    /**
     * 根据ID获取角色权限关联表详情。
     *
     * @param id 角色权限关联表ID
     * @return 角色权限关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色权限关联表详情")
    public SysRolePermission getInfo(@PathVariable @Parameter(description = "角色权限关联表ID") Long id) {
        return sysRolePermissionService.getById(id);
    }

    /**
     * 分页查询角色权限关联表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色权限关联表列表")
    public Page<SysRolePermission> page(@Parameter(description = "分页信息") Page<SysRolePermission> page, @Parameter(description = "查询参数") SysRolePermissionQueryDto queryDto) {
        return sysRolePermissionService.page(page);
    }

}
