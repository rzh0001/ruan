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
import com.ruanzh.sys.entity.dto.SysMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysMenuUpdateDto;
import com.ruanzh.sys.entity.dto.SysMenuQueryDto;
import jakarta.validation.Valid;

/**
 * 菜单表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "菜单表管理接口")
@RequestMapping("/api/sysMenu")
@RequiredArgsConstructor
public class SysMenuController {

    private final SysMenuService sysMenuService;

    /**
     * 创建菜单表。
     *
     * @param createDto 菜单表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建菜单表")
    public boolean add(@Valid @RequestBody @Parameter(description = "菜单表创建参数") SysMenuCreateDto createDto) {
        SysMenu sysMenu = new SysMenu();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysMenu); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysMenuService.save(sysMenu);
    }

    /**
     * 删除菜单表。
     *
     * @param id 菜单表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除菜单表")
    public boolean remove(@PathVariable @Parameter(description = "菜单表ID") Long id) {
        return sysMenuService.removeById(id);
    }

    /**
     * 更新菜单表信息。
     *
     * @param updateDto 菜单表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新菜单表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "菜单表更新参数") SysMenuUpdateDto updateDto) {

        SysMenu sysMenu = new SysMenu();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysMenu); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysMenuService.updateById(sysMenu);
    }

    /**
     * 获取菜单表列表。
     *
     * @param queryDto 查询参数
     * @return 菜单表列表
     */
    @GetMapping
    @Operation(summary = "获取菜单表列表")
    public List<SysMenu> list(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        return sysMenuService.list();
    }

    /**
     * 根据ID获取菜单表详情。
     *
     * @param id 菜单表ID
     * @return 菜单表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取菜单表详情")
    public SysMenu getInfo(@PathVariable @Parameter(description = "菜单表ID") Long id) {
        return sysMenuService.getById(id);
    }

    /**
     * 分页查询菜单表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询菜单表列表")
    public Page<SysMenu> page(@Parameter(description = "分页信息") Page<SysMenu> page, @Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        return sysMenuService.page(page);
    }

}
