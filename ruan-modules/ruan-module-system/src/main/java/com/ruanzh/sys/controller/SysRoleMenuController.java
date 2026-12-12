package com.ruanzh.sys.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.service.SysRoleMenuService;
import com.ruanzh.web.exception.BusinessException;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysRoleMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysRoleMenuUpdateDto;
import com.ruanzh.sys.entity.dto.SysRoleMenuQueryDto;
import jakarta.validation.Valid;

/**
 * 角色菜单关联表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色菜单关联表管理接口")
@RequestMapping("/api/system/sys-role-menu")
@RequiredArgsConstructor
public class SysRoleMenuController {

    private final SysRoleMenuService sysRoleMenuService;

    /**
     * 创建角色菜单关联表
     *
     * @param createDto 角色菜单关联表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建角色菜单关联表")
    @SaCheckPermission("system:roleMenu:create")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色菜单关联表创建参数") SysRoleMenuCreateDto createDto) {
        boolean success = sysRoleMenuService.save(createDto.toEntity());
        if (!success) throw new BusinessException("创建失败");
        return true;
    }

    /**
     * 删除角色菜单关联表
     *
     * @param id 角色菜单关联表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色菜单关联表")
    @SaCheckPermission("system:roleMenu:delete")
    public boolean remove(@PathVariable @Parameter(description = "角色菜单关联表ID") UUID id) {
        boolean success = sysRoleMenuService.removeById(id);
        if (!success) throw new BusinessException("删除失败");
        return true;
    }

    /**
     * 批量删除角色菜单关联表
     *
     * @param ids 角色菜单关联表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色菜单关联表")
    @SaCheckPermission("system:roleMenu:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "角色菜单关联表ID列表") List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的数据");
        }
        boolean success = sysRoleMenuService.removeByIds(ids);
        if (!success) throw new BusinessException("批量删除失败");
        return true;
    }

    /**
     * 更新角色菜单关联表信息
     *
     * @param updateDto 角色菜单关联表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新角色菜单关联表信息")
    @SaCheckPermission("system:roleMenu:update")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色菜单关联表更新参数") SysRoleMenuUpdateDto updateDto) {

        boolean success = sysRoleMenuService.updateById(updateDto.toEntity());
        if (!success) throw new BusinessException("更新失败");
        return true;
    }

    /**
     * 获取角色菜单关联表列表
     *
     * @param queryDto 查询参数
     * @return 角色菜单关联表列表
     */
    @GetMapping
    @Operation(summary = "获取角色菜单关联表列表")
    @SaCheckPermission("system:roleMenu:view")
    public List<SysRoleMenu> list(@Parameter(description = "查询参数") SysRoleMenuQueryDto queryDto) {
        List<SysRoleMenu> list = sysRoleMenuService.list();
        return list;
    }

    /**
     * 根据ID获取角色菜单关联表详情
     *
     * @param id 角色菜单关联表ID
     * @return 角色菜单关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色菜单关联表详情")
    @SaCheckPermission("system:roleMenu:view")
    public SysRoleMenu getInfo(@PathVariable @Parameter(description = "角色菜单关联表ID") UUID id) {
        SysRoleMenu entity = sysRoleMenuService.getById(id);
        if (entity == null) throw new BusinessException("数据不存在");
        return entity;
    }

    /**
     * 分页查询角色菜单关联表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色菜单关联表列表")
    @SaCheckPermission("system:roleMenu:view")
    public Page<SysRoleMenu> page(@Parameter(description = "分页信息") Page<SysRoleMenu> page, @Parameter(description = "查询参数") SysRoleMenuQueryDto queryDto) {
        Page<SysRoleMenu> pageResult = sysRoleMenuService.page(page);
        return pageResult;
    }

}
