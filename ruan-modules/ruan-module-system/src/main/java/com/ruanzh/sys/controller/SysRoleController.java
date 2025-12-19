package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.web.domain.Result;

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
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建角色表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "角色表创建参数") SysRoleCreateDto createDto) {
        SysRole sysRole = new SysRole();
        BeanUtils.copyProperties(createDto, sysRole);
        boolean success = sysRoleService.save(sysRole);
        return success ? Result.success(true) : Result.error("创建失败");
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
        boolean success = sysRoleService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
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
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysRoleService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新角色表信息
     *
     * @param updateDto 角色表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新角色表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "角色表更新参数") SysRoleUpdateDto updateDto) {

        SysRole sysRole = new SysRole();
        BeanUtils.copyProperties(updateDto, sysRole);
        boolean success = sysRoleService.updateById(sysRole);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取角色表列表
     *
     * @param queryDto 查询参数
     * @return 角色表列表
     */
    @GetMapping
    @Operation(summary = "获取角色表列表")
    public Result<List<SysRole>> list(@Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        List<SysRole> list = sysRoleService.list();
        return Result.success(list);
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
        SysRole entity = sysRoleService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询角色表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询角色表列表")
    public Result<Page<SysRole>> page(@Parameter(description = "分页信息") Page<SysRole> page, @Parameter(description = "查询参数") SysRoleQueryDto queryDto) {
        Page<SysRole> pageResult = sysRoleService.page(page);
        return Result.success(pageResult);
    }

}
