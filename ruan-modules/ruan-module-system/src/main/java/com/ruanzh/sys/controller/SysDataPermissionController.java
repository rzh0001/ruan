package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysDataPermission;
import com.ruanzh.sys.service.SysDataPermissionService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysDataPermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysDataPermissionUpdateDto;
import com.ruanzh.sys.entity.dto.SysDataPermissionQueryDto;
import jakarta.validation.Valid;

/**
 * 数据权限表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "数据权限表管理接口")
@RequestMapping("/api/sysDataPermission")
@RequiredArgsConstructor
public class SysDataPermissionController {

    private final SysDataPermissionService sysDataPermissionService;

    /**
     * 创建数据权限表。
     *
     * @param createDto 数据权限表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建数据权限表")
    public boolean add(@Valid @RequestBody @Parameter(description = "数据权限表创建参数") SysDataPermissionCreateDto createDto) {
        SysDataPermission sysDataPermission = new SysDataPermission();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysDataPermission); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysDataPermissionService.save(sysDataPermission);
    }

    /**
     * 删除数据权限表。
     *
     * @param id 数据权限表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除数据权限表")
    public boolean remove(@PathVariable @Parameter(description = "数据权限表ID") Long id) {
        return sysDataPermissionService.removeById(id);
    }

    /**
     * 更新数据权限表信息。
     *
     * @param updateDto 数据权限表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新数据权限表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "数据权限表更新参数") SysDataPermissionUpdateDto updateDto) {

        SysDataPermission sysDataPermission = new SysDataPermission();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysDataPermission); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysDataPermissionService.updateById(sysDataPermission);
    }

    /**
     * 获取数据权限表列表。
     *
     * @param queryDto 查询参数
     * @return 数据权限表列表
     */
    @GetMapping
    @Operation(summary = "获取数据权限表列表")
    public List<SysDataPermission> list(@Parameter(description = "查询参数") SysDataPermissionQueryDto queryDto) {
        return sysDataPermissionService.list();
    }

    /**
     * 根据ID获取数据权限表详情。
     *
     * @param id 数据权限表ID
     * @return 数据权限表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取数据权限表详情")
    public SysDataPermission getInfo(@PathVariable @Parameter(description = "数据权限表ID") Long id) {
        return sysDataPermissionService.getById(id);
    }

    /**
     * 分页查询数据权限表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询数据权限表列表")
    public Page<SysDataPermission> page(@Parameter(description = "分页信息") Page<SysDataPermission> page, @Parameter(description = "查询参数") SysDataPermissionQueryDto queryDto) {
        return sysDataPermissionService.page(page);
    }

}
