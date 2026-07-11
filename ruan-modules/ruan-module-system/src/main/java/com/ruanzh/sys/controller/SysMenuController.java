package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.web.domain.Result;

import com.ruanzh.base.BaseController;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysMenuUpdateDto;
import com.ruanzh.sys.entity.dto.SysMenuQueryDto;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import jakarta.validation.Valid;

/**
 * 菜单表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "菜单表管理接口")
@RequestMapping("/api/system/sysMenu")
@RequiredArgsConstructor
public class SysMenuController extends BaseController {

    private final SysMenuService sysMenuService;

    /**
     * 创建菜单表
     *
     * @param createDto 菜单表创建参数
     * @return 创建的菜单表
     */
    @PostMapping
    @Operation(summary = "创建菜单表")
    public Result<SysMenu> create(@Valid @RequestBody @Parameter(description = "菜单表创建参数")SysMenuCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysMenu sysMenu = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysMenu result = sysMenuService.createEntity(sysMenu);
        return Result.success(result);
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
        boolean success = sysMenuService.deleteEntity(id);
        return Result.success(success);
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
        boolean success = sysMenuService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新菜单表信息
     *
     * @param updateDto 菜单表更新参数
     * @return 更新后的菜单表
     */
    @PutMapping
    @Operation(summary = "更新菜单表信息")
    public Result<SysMenu> update(@Valid @RequestBody @Parameter(description = "菜单表更新参数")SysMenuUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysMenu existingSysMenu = sysMenuService.getById(updateDto.id());
        if (existingSysMenu == null) {
            return Result.error("菜单表不存在");
        }
        
        SysMenu sysMenu = updateDto.toEntity(existingSysMenu);
        
        // 使用BaseService的updateEntity方法
        SysMenu result = sysMenuService.updateEntity(sysMenu);
        return Result.success(result);
    }

    /**
     * 分页查询菜单表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询菜单表列表")
    public Result<Page<SysMenu>> page(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        Page<SysMenu> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysMenu> result = sysMenuService.pageWithQuery(page, queryDto);
        return Result.success(result);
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
        SysMenu sysMenu = sysMenuService.getEntityById(id);
        return Result.success(sysMenu);
    }

    /**
     * 获取菜单表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 菜单表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取菜单表列表")
    public Result<List<SysMenu>> list(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        List<SysMenu> list = sysMenuService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出菜单表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出菜单表数据")
    @SaCheckPermission("menu:export")
    public Result<List<SysMenu>> export(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        List<SysMenu> data = sysMenuService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计菜单表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计菜单表数量")
    @SaCheckPermission("menu:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        long count = sysMenuService.countWithQuery(queryDto);
        return Result.success(count);
    }

    /**
     * 获取菜单表树形结构
     *
     * @return 树形结构列表
     */
    @GetMapping("/tree")
    @Operation(summary = "获取菜单表树形结构")
    public Result<List<SysMenuTreeVO>> getTree() {
        List<SysMenuTreeVO> tree = sysMenuService.getTree();
        return Result.success(tree);
    }

    /**
     * 获取导航菜单树形结构（前端导航用）
     * 只返回启用状态的菜单项，用于前端导航显示
     *
     * @return 导航菜单树形结构列表
     */
    @GetMapping("/navigation")
    @Operation(summary = "获取导航菜单树形结构")
    public Result<List<SysMenuTreeVO>> getNavigationTree() {
        List<SysMenuTreeVO> navigationTree = sysMenuService.getNavigationTree();
        return Result.success(navigationTree);
    }

    /**
     * 调试接口：获取所有菜单数据（临时调试用）
     * 
     * @return 所有菜单数据
     */
    @GetMapping("/debug/all")
    @Operation(summary = "调试：获取所有菜单数据")
    @cn.dev33.satoken.annotation.SaCheckRole("admin")
    public Result<List<SysMenu>> getAllMenusForDebug() {
        List<SysMenu> allMenus = sysMenuService.list();
        return Result.success(allMenus);
    }

    /**
     * 调试接口：获取启用且可见的菜单数据（临时调试用）
     * 
     * @return 启用且可见的菜单数据
     */
    @GetMapping("/debug/enabled")
    @Operation(summary = "调试：获取可见的菜单数据")
    @cn.dev33.satoken.annotation.SaCheckRole("admin")
    public Result<List<SysMenu>> getEnabledMenusForDebug() {
        // 直接查询数据库，不构建树形结构
        List<SysMenu> enabledMenus = sysMenuService.list(
            com.mybatisflex.core.query.QueryWrapper.create()
                .where(com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU.IS_HIDDEN.eq(0))
                .orderBy(com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU.SORT_ORDER.asc())
        );
        return Result.success(enabledMenus);
    }

}