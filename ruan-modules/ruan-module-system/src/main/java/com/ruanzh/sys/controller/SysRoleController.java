package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.service.SysRoleService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysRoleCreateDto;
import com.ruanzh.sys.entity.dto.SysRoleUpdateDto;
import com.ruanzh.sys.entity.dto.SysRoleQueryDto;
import jakarta.validation.Valid;

/**
 * 角色表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色表管理接口")
@RequestMapping("/api/sysRole")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;

    /**
     * 创建角色表。
     *
     * @param createDto 角色表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建角色表")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色表创建参数") SysRoleCreateDto createDto) {
        SysRole sysRole = new SysRole();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysRole); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysRoleService.save(sysRole);
    }

    /**
     * 删除角色表。
     *
     * @param id 角色表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色表")
    public boolean remove(@PathVariable @Parameter(description = "角色表ID") Long id) {
        return sysRoleService.removeById(id);
    }

    /**
     * 更新角色表信息。
     *
     * @param updateDto 角色表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新角色表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色表更新参数") SysRoleUpdateDto updateDto) {

        SysRole sysRole = new SysRole();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysRole); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysRoleService.updateById(sysRole);
    }

    /**
     * 获取角色表列表。
     *
     * @param queryDto 查询参数
     * @return 角色表列表
     */
    @GetMapping
    @Operation(summary = "获取角色表列表")
    public List<SysRole> list(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        return sysRoleService.list();
    }

    /**
     * 根据ID获取角色表详情。
     *
     * @param id 角色表ID
     * @return 角色表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色表详情")
    public SysRole getInfo(@PathVariable @Parameter(description = "角色表ID") Long id) {
        return sysRoleService.getById(id);
    }

    /**
     * 分页查询角色表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色表列表")
    public Page<SysRole> page(@Parameter(description = "分页信息") Page<SysRole> page, @Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        return sysRoleService.page(page);
    }

}
