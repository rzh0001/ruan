package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.service.SysRoleMenuService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysRoleMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysRoleMenuUpdateDto;
import com.ruanzh.sys.entity.dto.SysRoleMenuQueryDto;
import jakarta.validation.Valid;

/**
 * 角色菜单关联表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色菜单关联表管理接口")
@RequestMapping("/api/sysRoleMenu")
@RequiredArgsConstructor
public class SysRoleMenuController {

    private final SysRoleMenuService sysRoleMenuService;

    /**
     * 创建角色菜单关联表。
     *
     * @param createDto 角色菜单关联表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建角色菜单关联表")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色菜单关联表创建参数") SysRoleMenuCreateDto createDto) {
        SysRoleMenu sysRoleMenu = new SysRoleMenu();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysRoleMenu); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysRoleMenuService.save(sysRoleMenu);
    }

    /**
     * 删除角色菜单关联表。
     *
     * @param id 角色菜单关联表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色菜单关联表")
    public boolean remove(@PathVariable @Parameter(description = "角色菜单关联表ID") Long id) {
        return sysRoleMenuService.removeById(id);
    }

    /**
     * 更新角色菜单关联表信息。
     *
     * @param updateDto 角色菜单关联表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新角色菜单关联表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色菜单关联表更新参数") SysRoleMenuUpdateDto updateDto) {

        SysRoleMenu sysRoleMenu = new SysRoleMenu();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysRoleMenu); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysRoleMenuService.updateById(sysRoleMenu);
    }

    /**
     * 获取角色菜单关联表列表。
     *
     * @param queryDto 查询参数
     * @return 角色菜单关联表列表
     */
    @GetMapping
    @Operation(summary = "获取角色菜单关联表列表")
    public List<SysRoleMenu> list(@Parameter(description = "查询参数") SysRoleMenuQueryDto queryDto) {
        return sysRoleMenuService.list();
    }

    /**
     * 根据ID获取角色菜单关联表详情。
     *
     * @param id 角色菜单关联表ID
     * @return 角色菜单关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色菜单关联表详情")
    public SysRoleMenu getInfo(@PathVariable @Parameter(description = "角色菜单关联表ID") Long id) {
        return sysRoleMenuService.getById(id);
    }

    /**
     * 分页查询角色菜单关联表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色菜单关联表列表")
    public Page<SysRoleMenu> page(@Parameter(description = "分页信息") Page<SysRoleMenu> page, @Parameter(description = "查询参数") SysRoleMenuQueryDto queryDto) {
        return sysRoleMenuService.page(page);
    }

}
