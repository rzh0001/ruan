package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.service.SysMenuService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysMenuCR;
import com.ruanzh.sys.entity.dto.SysMenuUR;
import jakarta.validation.Valid;

/**
 * 系统菜单表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "系统菜单表接口")
@RequestMapping("/api/sysMenu")
@RequiredArgsConstructor
public class SysMenuController {

    private final SysMenuService sysMenuService;

    /**
     * 保存系统菜单表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增系统菜单表")
    public boolean add(@Valid @RequestBody @Parameter(description = "系统菜单表") SysMenuCR cr) {
        SysMenu sysMenu = new SysMenu();
        BeanUtils.copyProperties(cr, sysMenu);
        return sysMenuService.save(sysMenu);
    }

    /**
     * 根据主键删除系统菜单表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除系统菜单表")
    public boolean remove(@PathVariable @Parameter(description = "系统菜单表主键") Long id) {
        return sysMenuService.removeById(id);
    }

    /**
     * 根据主键更新系统菜单表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新系统菜单表")
    public boolean update(@Valid @RequestBody @Parameter(description = "系统菜单表") SysMenuUR ur) {

        SysMenu sysMenu = new SysMenu();
        BeanUtils.copyProperties(ur, sysMenu);
        return sysMenuService.updateById(sysMenu);
    }

    /**
     * 查询所有系统菜单表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有系统菜单表")
    public List<SysMenu> list() {
        return sysMenuService.list();
    }

    /**
     * 根据主键获取系统菜单表。
     *
     * @param id 系统菜单表主键
     * @return 系统菜单表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取系统菜单表")
    public SysMenu getInfo(@PathVariable @Parameter(description = "系统菜单表主键") Long id) {
        return sysMenuService.getById(id);
    }

    /**
     * 分页查询系统菜单表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询系统菜单表")
    public Page<SysMenu> page(@Parameter(description = "分页信息") Page<SysMenu> page) {
        return sysMenuService.page(page);
    }

}
