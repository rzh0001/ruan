package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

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
@RequestMapping("/api/sysRole")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;

    /**
     * 创建角色表
     *
     * @param createDto 角色表创建参数
     * @return 创建的角色表
     */
    @PostMapping
    @Operation(summary = "创建角色表")
    public Result<SysRole> create(@Valid @RequestBody @Parameter(description = "角色表创建参数")SysRoleCreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysRole sysRole = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        SysRole result = sysRoleService.createEntity(sysRole);
        return Result.success(result);
    }

    /**
     * 删除角色表
     *
     * @param id 角色表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除角色表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "角色表ID") Long id) {
        boolean success = sysRoleService.deleteEntity(id);
        return Result.success(success);
    }

    /**
     * 批量删除角色表
     *
     * @param ids 角色表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除角色表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "角色表ID列表") List<Long> ids) {
        boolean success = sysRoleService.batchDeleteEntity(ids);
        return Result.success(success);
    }

    /**
     * 更新角色表信息
     *
     * @param updateDto 角色表更新参数
     * @return 更新后的角色表
     */
    @PutMapping
    @Operation(summary = "更新角色表信息")
    public Result<SysRole> update(@Valid @RequestBody @Parameter(description = "角色表更新参数")SysRoleUpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        SysRole existingSysRole = sysRoleService.getById(updateDto.id());
        if (existingSysRole == null) {
            return Result.error("角色表不存在");
        }
        
        SysRole sysRole = updateDto.toEntity(existingSysRole);
        
        // 使用BaseService的updateEntity方法
        SysRole result = sysRoleService.updateEntity(sysRole);
        return Result.success(result);
    }

    /**
     * 分页查询角色表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色表列表")
    public Result<Page<SysRole>> page(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        Page<SysRole> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<SysRole> result = sysRoleService.pageWithQuery(page, queryDto);
        return Result.success(result);
    }

    /**
     * 根据ID获取角色表详情
     *
     * @param id 角色表ID
     * @return 角色表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取角色表详情")
    public Result<SysRole> getInfo(@PathVariable @Parameter(description = "角色表ID") Long id) {
        SysRole sysRole = sysRoleService.getEntityById(id);
        return Result.success(sysRole);
    }

    /**
     * 获取角色表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 角色表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取角色表列表")
    public Result<List<SysRole>> list(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        List<SysRole> list = sysRoleService.listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出角色表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出角色表数据")
    @SaCheckPermission("role:export")
    public Result<List<SysRole>> export(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        List<SysRole> data = sysRoleService.exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计角色表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计角色表数量")
    @SaCheckPermission("role:count")
    public Result<Long> count(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        long count = sysRoleService.countWithQuery(queryDto);
        return Result.success(count);
    }


}
