package com.ruanzh.sys.controller;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysDataPermission;
import com.ruanzh.sys.service.SysDataPermissionService;
import com.ruanzh.web.exception.BusinessException;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysDataPermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysDataPermissionUpdateDto;
import com.ruanzh.sys.entity.dto.SysDataPermissionQueryDto;
import jakarta.validation.Valid;

/**
 * 数据权限表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "数据权限表管理接口")
@RequestMapping("/api/system/sys-data-permission")
@RequiredArgsConstructor
public class SysDataPermissionController {

    private final SysDataPermissionService sysDataPermissionService;

    /**
     * 创建数据权限表
     *
     * @param createDto 数据权限表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建数据权限表")
    @SaCheckPermission("system:dataPermission:create")
    public boolean add(@Valid @RequestBody @Parameter(description = "数据权限表创建参数") SysDataPermissionCreateDto createDto) {
        boolean success = sysDataPermissionService.save(createDto.toEntity());
        if (!success) throw new BusinessException("创建失败");
        return true;
    }

    /**
     * 删除数据权限表
     *
     * @param id 数据权限表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除数据权限表")
    @SaCheckPermission("system:dataPermission:delete")
    public boolean remove(@PathVariable @Parameter(description = "数据权限表ID") UUID id) {
        boolean success = sysDataPermissionService.removeById(id);
        if (!success) throw new BusinessException("删除失败");
        return true;
    }

    /**
     * 批量删除数据权限表
     *
     * @param ids 数据权限表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除数据权限表")
    @SaCheckPermission("system:dataPermission:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "数据权限表ID列表") List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的数据");
        }
        boolean success = sysDataPermissionService.removeByIds(ids);
        if (!success) throw new BusinessException("批量删除失败");
        return true;
    }

    /**
     * 更新数据权限表信息
     *
     * @param updateDto 数据权限表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新数据权限表信息")
    @SaCheckPermission("system:dataPermission:update")
    public boolean update(@Valid @RequestBody @Parameter(description = "数据权限表更新参数") SysDataPermissionUpdateDto updateDto) {

        boolean success = sysDataPermissionService.updateById(updateDto.toEntity());
        if (!success) throw new BusinessException("更新失败");
        return true;
    }

    /**
     * 获取数据权限表列表
     *
     * @param queryDto 查询参数
     * @return 数据权限表列表
     */
    @GetMapping
    @Operation(summary = "获取数据权限表列表")
    @SaCheckPermission("system:dataPermission:view")
    public List<SysDataPermission> list(@Parameter(description = "查询参数") SysDataPermissionQueryDto queryDto) {
        List<SysDataPermission> list = sysDataPermissionService.list();
        return list;
    }

    /**
     * 根据ID获取数据权限表详情
     *
     * @param id 数据权限表ID
     * @return 数据权限表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取数据权限表详情")
    @SaCheckPermission("system:dataPermission:view")
    public SysDataPermission getInfo(@PathVariable @Parameter(description = "数据权限表ID") UUID id) {
        SysDataPermission entity = sysDataPermissionService.getById(id);
        if (entity == null) throw new BusinessException("数据不存在");
        return entity;
    }

    /**
     * 分页查询数据权限表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询数据权限表列表")
    @SaCheckPermission("system:dataPermission:view")
    public Page<SysDataPermission> page(@Parameter(description = "分页信息") Page<SysDataPermission> page, @Parameter(description = "查询参数") SysDataPermissionQueryDto queryDto) {
        Page<SysDataPermission> pageResult = sysDataPermissionService.page(page);
        return pageResult;
    }

}
