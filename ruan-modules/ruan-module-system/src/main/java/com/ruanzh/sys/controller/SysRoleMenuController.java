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
import com.ruanzh.sys.entity.dto.SysRoleMenuCR;
import com.ruanzh.sys.entity.dto.SysRoleMenuUR;
import jakarta.validation.Valid;

/**
 * 角色菜单关联表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色菜单关联表接口")
@RequestMapping("/api/sysRoleMenu")
@RequiredArgsConstructor
public class SysRoleMenuController {

    private final SysRoleMenuService sysRoleMenuService;

    /**
     * 保存角色菜单关联表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增角色菜单关联表")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色菜单关联表") SysRoleMenuCR cr) {
        SysRoleMenu sysRoleMenu = new SysRoleMenu();
        BeanUtils.copyProperties(cr, sysRoleMenu);
        return sysRoleMenuService.save(sysRoleMenu);
    }

    /**
     * 根据主键删除角色菜单关联表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除角色菜单关联表")
    public boolean remove(@PathVariable @Parameter(description = "角色菜单关联表主键") Long id) {
        return sysRoleMenuService.removeById(id);
    }

    /**
     * 根据主键更新角色菜单关联表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新角色菜单关联表")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色菜单关联表") SysRoleMenuUR ur) {

        SysRoleMenu sysRoleMenu = new SysRoleMenu();
        BeanUtils.copyProperties(ur, sysRoleMenu);
        return sysRoleMenuService.updateById(sysRoleMenu);
    }

    /**
     * 查询所有角色菜单关联表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有角色菜单关联表")
    public List<SysRoleMenu> list() {
        return sysRoleMenuService.list();
    }

    /**
     * 根据主键获取角色菜单关联表。
     *
     * @param id 角色菜单关联表主键
     * @return 角色菜单关联表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取角色菜单关联表")
    public SysRoleMenu getInfo(@PathVariable @Parameter(description = "角色菜单关联表主键") Long id) {
        return sysRoleMenuService.getById(id);
    }

    /**
     * 分页查询角色菜单关联表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询角色菜单关联表")
    public Page<SysRoleMenu> page(@Parameter(description = "分页信息") Page<SysRoleMenu> page) {
        return sysRoleMenuService.page(page);
    }

}
