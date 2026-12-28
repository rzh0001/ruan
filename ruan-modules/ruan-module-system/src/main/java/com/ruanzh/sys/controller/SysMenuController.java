package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuVO;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.web.exception.BusinessException;

import com.ruanzh.base.BaseController;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

import com.ruanzh.util.ExcelExportUtil;
import jakarta.servlet.http.HttpServletResponse;
import com.ruanzh.sys.entity.dto.SysMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysMenuUpdateDto;
import com.ruanzh.sys.entity.dto.SysMenuQueryDto;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.service.SysAppService;
import com.ruanzh.ErrorCode;
import jakarta.validation.Valid;

/**
 * 菜单表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "菜单表管理接口")
@RequestMapping("/api/system/sys-menu")
@RequiredArgsConstructor
public class SysMenuController extends BaseController {

    private final SysMenuService sysMenuService;
    private final SysAppService sysAppService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建菜单表
     *
     * @param createDto 菜单表创建参数
     * @return 创建的菜单表
     */
    @PostMapping
    @Operation(summary = "创建菜单表")
    @SaCheckPermission("system:menu:create")
    public SysMenuVO create(@Valid @RequestBody @Parameter(description = "菜单表创建参数")SysMenuCreateDto createDto) {
        SysMenu sysMenu = createDto.toEntity();
        return sysVoConverter.toMenuVO(sysMenuService.createEntity(sysMenu));
    }

    /**
     * 删除菜单表
     *
     * @param id 菜单表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除菜单表")
    @SaCheckPermission("system:menu:delete")
    public boolean remove(@PathVariable @Parameter(description = "菜单表ID") UUID id) {
        return sysMenuService.deleteEntity(id);
    }

    /**
     * 批量删除菜单表
     *
     * @param ids 菜单表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除菜单表")
    @SaCheckPermission("system:menu:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "菜单表ID列表") List<UUID> ids) {
        return sysMenuService.batchDeleteEntity(ids);
    }

    /**
     * 更新菜单表信息
     *
     * @param updateDto 菜单表更新参数
     * @return 更新后的菜单表
     */
    @PutMapping
    @Operation(summary = "更新菜单表信息")
    @SaCheckPermission("system:menu:update")
    public SysMenuVO update(@Valid @RequestBody @Parameter(description = "菜单表更新参数")SysMenuUpdateDto updateDto) {
        SysMenu existingSysMenu = sysMenuService.getById(updateDto.id());
        if (existingSysMenu == null) {
            throw new BusinessException("菜单表不存在");
        }
        SysMenu sysMenu = updateDto.toEntity(existingSysMenu);
        return sysVoConverter.toMenuVO(sysMenuService.updateEntity(sysMenu));
    }

    /**
     * 分页查询菜单表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询菜单表列表")
    @SaCheckPermission("system:menu:view")
    public Page<SysMenuVO> page(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        Page<SysMenu> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        Page<SysMenu> result = sysMenuService.pageWithQuery(page, queryDto);
        return sysVoConverter.toMenuVOPage(result);
    }

    /**
     * 根据ID获取菜单表详情
     *
     * @param id 菜单表ID
     * @return 菜单表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取菜单表详情")
    @SaCheckPermission("system:menu:view")
    public SysMenuVO getInfo(@PathVariable @Parameter(description = "菜单表ID") UUID id) {
        return sysVoConverter.toMenuVO(sysMenuService.getEntityById(id));
    }

    /**
     * 获取菜单表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 菜单表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取菜单表列表")
    @SaCheckPermission("system:menu:view")
    public List<SysMenuVO> list(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        List<SysMenu> list = sysMenuService.listWithQuery(queryDto);
        return sysVoConverter.toMenuVOList(list);
    }

    /**
     * 导出菜单表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出菜单表数据")
    @SaCheckPermission("system:menu:export")
    public void export(@Parameter(description = "查询参数") SysMenuQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysMenu> list = sysMenuService.exportData(queryDto);
        ExcelExportUtil.export(list, Map.ofEntries(
            Map.entry("id", "菜单ID"),
            Map.entry("appId", "归属应用ID"),
            Map.entry("menuName", "菜单名称"),
            Map.entry("menuCode", "菜单编码"),
            Map.entry("parentId", "父菜单ID"),
            Map.entry("menuType", "菜单类型"),
            Map.entry("path", "路由路径"),
            Map.entry("component", "组件路径"),
            Map.entry("icon", "图标"),
            Map.entry("title", "菜单标题"),
            Map.entry("permissionCode", "权限标识"),
            Map.entry("isHidden", "是否隐藏"),
            Map.entry("sortOrder", "显示顺序")
        ), "菜单数据", response);
    }

    /**
     * 统计菜单表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计菜单表数量")
    @SaCheckPermission("system:menu:count")
    public long count(@Parameter(description = "查询参数") SysMenuQueryDto queryDto) {
        return sysMenuService.countWithQuery(queryDto);
    }

    /**
     * 获取菜单表树形结构
     *
     * @return 树形结构列表
     */
    @GetMapping("/tree")
    @Operation(summary = "获取菜单表树形结构")
    @SaCheckPermission("system:menu:view")
    public List<SysMenuTreeVO> getTree(
            @RequestParam(value = "appId", required = false) UUID appId) {
        return sysMenuService.getTree(appId);
    }

    /**
     * 获取导航菜单树形结构（前端导航用）
     * 只返回启用状态的菜单项，用于前端导航显示
     *
     * @return 导航菜单树形结构列表
     */
    @GetMapping("/navigation")
    @Operation(summary = "获取导航菜单树形结构")
    public List<SysMenuTreeVO> getNavigationTree(
            @RequestParam(value = "appCode", required = false) String appCode) {
        String resolvedAppCode = appCode == null || appCode.isBlank() ? "ruan-admin" : appCode.trim();
        SysApp app = sysAppService.getEnabledByCode(resolvedAppCode);
        if (app == null) {
            // 未知/停用/未授权应用统一 404，不泄露应用是否存在
            throw new BusinessException(ErrorCode.NOT_FOUND, "导航应用不存在");
        }
        return sysMenuService.getNavigationTreeByAppId(app.getId());
    }

    /**
     * 调试接口：获取所有菜单数据（临时调试用）
     * 
     * @return 所有菜单数据
     */
    @GetMapping("/debug/all")
    @Operation(summary = "调试：获取所有菜单数据")
    @SaCheckPermission("system:menu:view")
    @cn.dev33.satoken.annotation.SaCheckRole("admin")
    public List<SysMenuVO> getAllMenusForDebug() {
        List<SysMenu> list = sysMenuService.list();
        return sysVoConverter.toMenuVOList(list);
    }

    /**
     * 调试接口：获取启用且可见的菜单数据（临时调试用）
     * 
     * @return 启用且可见的菜单数据
     */
    @GetMapping("/debug/enabled")
    @Operation(summary = "调试：获取可见的菜单数据")
    @SaCheckPermission("system:menu:view")
    @cn.dev33.satoken.annotation.SaCheckRole("admin")
    public List<SysMenuVO> getEnabledMenusForDebug() {
        List<SysMenu> list = sysMenuService.list(
            com.mybatisflex.core.query.QueryWrapper.create()
                .where(com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU.IS_HIDDEN.eq(0))
                .orderBy(com.ruanzh.sys.entity.table.SysMenuTableDef.SYS_MENU.SORT_ORDER.asc())
        );
        return sysVoConverter.toMenuVOList(list);
    }

}
