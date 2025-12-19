package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.web.domain.Result;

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
 * 菜单表管理控制层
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
     * 创建菜单表
     *
     * @param createDto 菜单表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建菜单表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "菜单表创建参数") SysMenuCreateDto createDto) {
        SysMenu sysMenu = new SysMenu();
        BeanUtils.copyProperties(createDto, sysMenu);
        boolean success = sysMenuService.save(sysMenu);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除菜单表
     *
     * @param id 菜单表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除菜单表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "菜单表ID") Long id) {
        boolean success = sysMenuService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除菜单表
     *
     * @param ids 菜单表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除菜单表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "菜单表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysMenuService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新菜单表信息
     *
     * @param updateDto 菜单表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新菜单表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "菜单表更新参数") SysMenuUpdateDto updateDto) {

        SysMenu sysMenu = new SysMenu();
        BeanUtils.copyProperties(updateDto, sysMenu);
        boolean success = sysMenuService.updateById(sysMenu);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取菜单表列表
     *
     * @param queryDto 查询参数
     * @return 菜单表列表
     */
    @GetMapping
    @Operation(summary = "获取菜单表列表")
    public Result<List<SysMenu>> list(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        List<SysMenu> list = sysMenuService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取菜单表详情
     *
     * @param id 菜单表ID
     * @return 菜单表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取菜单表详情")
    public Result<SysMenu> getInfo(@PathVariable @Parameter(description = "菜单表ID") Long id) {
        SysMenu entity = sysMenuService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询菜单表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询菜单表列表")
    public Result<Page<SysMenu>> page(@Parameter(description = "分页信息") Page<SysMenu> page, @Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        Page<SysMenu> pageResult = sysMenuService.page(page);
        return Result.success(pageResult);
    }

}
