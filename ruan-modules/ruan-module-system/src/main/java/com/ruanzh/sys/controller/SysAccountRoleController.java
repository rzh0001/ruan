package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.service.SysAccountRoleService;
import com.ruanzh.web.domain.Result;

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
 * 账户角色关联表管理控制层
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
     * 创建账户角色关联表
     *
     * @param createDto 账户角色关联表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建账户角色关联表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "账户角色关联表创建参数") SysAccountRoleCreateDto createDto) {
        SysAccountRole sysAccountRole = new SysAccountRole();
        BeanUtils.copyProperties(createDto, sysAccountRole);
        boolean success = sysAccountRoleService.save(sysAccountRole);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除账户角色关联表
     *
     * @param id 账户角色关联表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除账户角色关联表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "账户角色关联表ID") Long id) {
        boolean success = sysAccountRoleService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除账户角色关联表
     *
     * @param ids 账户角色关联表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除账户角色关联表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "账户角色关联表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysAccountRoleService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新账户角色关联表信息
     *
     * @param updateDto 账户角色关联表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新账户角色关联表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "账户角色关联表更新参数") SysAccountRoleUpdateDto updateDto) {

        SysAccountRole sysAccountRole = new SysAccountRole();
        BeanUtils.copyProperties(updateDto, sysAccountRole);
        boolean success = sysAccountRoleService.updateById(sysAccountRole);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取账户角色关联表列表
     *
     * @param queryDto 查询参数
     * @return 账户角色关联表列表
     */
    @GetMapping
    @Operation(summary = "获取账户角色关联表列表")
    public Result<List<SysAccountRole>> list(@Parameter(description = "查询参数") SysAccountRoleQueryDto queryDto) {
        List<SysAccountRole> list = sysAccountRoleService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取账户角色关联表详情
     *
     * @param id 账户角色关联表ID
     * @return 账户角色关联表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取账户角色关联表详情")
    public Result<SysAccountRole> getInfo(@PathVariable @Parameter(description = "账户角色关联表ID") Long id) {
        SysAccountRole entity = sysAccountRoleService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询账户角色关联表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询账户角色关联表列表")
    public Result<Page<SysAccountRole>> page(@Parameter(description = "分页信息") Page<SysAccountRole> page, @Parameter(description = "查询参数") SysAccountRoleQueryDto queryDto) {
        Page<SysAccountRole> pageResult = sysAccountRoleService.page(page);
        return Result.success(pageResult);
    }

}
