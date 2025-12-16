package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.service.SysAccountRoleService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysAccountRoleCreateDto;
import com.ruanzh.sys.entity.dto.SysAccountRoleUpdateDto;
import com.ruanzh.sys.entity.dto.SysAccountRoleQueryDto;
import jakarta.validation.Valid;

/**
 * 账户角色关联表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "账户角色关联表管理接口")
@RequestMapping("/api/sysAccountRole")
@RequiredArgsConstructor
public class SysAccountRoleController {

    private final SysAccountRoleService sysAccountRoleService;

    /**
     * 创建账户角色关联表。
     *
     * @param createDto 账户角色关联表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建账户角色关联表")
    public boolean add(@Valid @RequestBody @Parameter(description = "账户角色关联表创建参数") SysAccountRoleCreateDto createDto) {
        SysAccountRole sysAccountRole = new SysAccountRole();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysAccountRole); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysAccountRoleService.save(sysAccountRole);
    }

    /**
     * 删除账户角色关联表。
     *
     * @param id 账户角色关联表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除账户角色关联表")
    public boolean remove(@PathVariable @Parameter(description = "账户角色关联表ID") Long id) {
        return sysAccountRoleService.removeById(id);
    }

    /**
     * 更新账户角色关联表信息。
     *
     * @param updateDto 账户角色关联表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新账户角色关联表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "账户角色关联表更新参数") SysAccountRoleUpdateDto updateDto) {

        SysAccountRole sysAccountRole = new SysAccountRole();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysAccountRole); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysAccountRoleService.updateById(sysAccountRole);
    }

    /**
     * 获取账户角色关联表列表。
     *
     * @param queryDto 查询参数
     * @return 账户角色关联表列表
     */
    @GetMapping
    @Operation(summary = "获取账户角色关联表列表")
    public List<SysAccountRole> list(@Parameter(description = "查询参数") SysAccountRoleQueryDto queryDto) {
        return sysAccountRoleService.list();
    }

    /**
     * 根据ID获取账户角色关联表详情。
     *
     * @param id 账户角色关联表ID
     * @return 账户角色关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取账户角色关联表详情")
    public SysAccountRole getInfo(@PathVariable @Parameter(description = "账户角色关联表ID") Long id) {
        return sysAccountRoleService.getById(id);
    }

    /**
     * 分页查询账户角色关联表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询账户角色关联表列表")
    public Page<SysAccountRole> page(@Parameter(description = "分页信息") Page<SysAccountRole> page, @Parameter(description = "查询参数") SysAccountRoleQueryDto queryDto) {
        return sysAccountRoleService.page(page);
    }

}
