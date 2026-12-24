package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.vo.SysRoleVO;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.web.exception.BusinessException;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

import com.ruanzh.base.util.ExcelExportUtil;
import jakarta.servlet.http.HttpServletResponse;
import com.ruanzh.sys.entity.dto.SysRoleCreateDto;
import com.ruanzh.sys.entity.dto.SysRoleUpdateDto;
import com.ruanzh.sys.entity.dto.SysRoleQueryDto;
import jakarta.validation.Valid;

/**
 * 角色表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色表管理接口")
@RequestMapping("/api/system/sys-role")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;
    private final SysVoConverter sysVoConverter;

    /**
     * 创建角色表
     *
     * @param createDto 角色表创建参数
     * @return 创建的角色表
     */
    @PostMapping
    @Operation(summary = "创建角色表")
    @OperationLog(module = "角色管理", action = "创建", description = "新增系统角色")
    @SaCheckPermission("system:role:create")
    public SysRoleVO create(@Valid @RequestBody @Parameter(description = "角色表创建参数")SysRoleCreateDto createDto) {
        SysRole sysRole = createDto.toEntity();
        return sysVoConverter.toRoleVO(sysRoleService.createEntity(sysRole));
    }

    /**
     * 删除角色表
     *
     * @param id 角色表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色表")
    @OperationLog(module = "角色管理", action = "删除", description = "删除单个系统角色")
    @SaCheckPermission("system:role:delete")
    public boolean remove(@PathVariable @Parameter(description = "角色表ID") UUID id) {
        return sysRoleService.deleteEntity(id);
    }

    /**
     * 批量删除角色表
     *
     * @param ids 角色表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色表")
    @OperationLog(module = "角色管理", action = "批量删除", description = "批量删除系统角色")
    @SaCheckPermission("system:role:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "角色表ID列表") List<UUID> ids) {
        return sysRoleService.batchDeleteEntity(ids);
    }

    /**
     * 更新角色表信息
     *
     * @param updateDto 角色表更新参数
     * @return 更新后的角色表
     */
    @PutMapping
    @Operation(summary = "更新角色表信息")
    @OperationLog(module = "角色管理", action = "更新", description = "修改系统角色信息")
    @SaCheckPermission("system:role:update")
    public SysRoleVO update(@Valid @RequestBody @Parameter(description = "角色表更新参数")SysRoleUpdateDto updateDto) {
        SysRole existingSysRole = sysRoleService.getById(updateDto.id());
        if (existingSysRole == null) {
            throw new BusinessException("角色表不存在");
        }
        SysRole sysRole = updateDto.toEntity(existingSysRole);
        return sysVoConverter.toRoleVO(sysRoleService.updateEntity(sysRole));
    }

    /**
     * 分页查询角色表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色表列表")
    @SaCheckPermission("system:role:view")
    public Page<SysRoleVO> page(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        SysRoleQueryDto scoped = defaultSystemScope(queryDto);
        Page<SysRole> page = PageUtils.of(scoped.pageNum(), scoped.pageSize());
        Page<SysRole> result = sysRoleService.pageWithQuery(page, scoped);
        return sysVoConverter.toPage(result, sysVoConverter::toRoleVO);
    }

    /**
     * 根据ID获取角色表详情
     *
     * @param id 角色表ID
     * @return 角色表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色表详情")
    @SaCheckPermission("system:role:view")
    public SysRoleVO getInfo(@PathVariable @Parameter(description = "角色表ID") UUID id) {
        return sysVoConverter.toRoleVO(sysRoleService.getEntityById(id));
    }

    /**
     * 获取角色表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 角色表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取角色表列表")
    @SaCheckPermission("system:role:view")
    public List<SysRoleVO> list(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        List<SysRole> list = sysRoleService.listWithQuery(defaultSystemScope(queryDto));
        return sysVoConverter.toList(list, sysVoConverter::toRoleVO);
    }

    /**
     * 导出角色表数据（Excel）
     *
     * @param queryDto 查询参数
     */
    @GetMapping("/export")
    @Operation(summary = "导出角色表数据")
    @SaCheckPermission("system:role:export")
    public void export(@Parameter(description = "查询参数") SysRoleQueryDto queryDto,
                       HttpServletResponse response) {
        List<SysRole> list = sysRoleService.exportData(defaultSystemScope(queryDto));
        ExcelExportUtil.export(list, Map.of(
            "id", "角色ID",
            "roleName", "角色名称",
            "roleCode", "角色编码",
            "description", "角色描述",
            "dataScope", "数据权限范围",
            "status", "状态",
            "sortOrder", "显示顺序"
        ), "角色数据", response);
    }

    /**
     * 统计角色表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计角色表数量")
    @SaCheckPermission("system:role:count")
    public long count(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        return sysRoleService.countWithQuery(defaultSystemScope(queryDto));
    }

    /**
     * 角色管理默认只查系统角色（{@code scope=system}）：项目角色（{@code scope=project}）不串入
     * 系统角色管理列表；显式传 {@code scope=project} 时才按项目角色过滤（系统管理员在角色管理中按
     * scope 过滤管理项目角色，不新增入口/权限码）。
     */
    private static SysRoleQueryDto defaultSystemScope(SysRoleQueryDto queryDto) {
        if (queryDto == null) {
            return new SysRoleQueryDto(null, null, PermissionConstants.RoleScope.SYSTEM, null, null, null, null,
                    null, null);
        }
        if (queryDto.scope() != null && !queryDto.scope().isBlank()) {
            return queryDto;
        }
        return new SysRoleQueryDto(queryDto.roleName(), queryDto.roleCode(), PermissionConstants.RoleScope.SYSTEM,
                queryDto.description(), queryDto.dataScope(), queryDto.status(), queryDto.sortOrder(),
                queryDto.pageNum(), queryDto.pageSize());
    }

}
