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
import com.ruanzh.sys.entity.dto.SysAccountRoleCR;
import com.ruanzh.sys.entity.dto.SysAccountRoleUR;
import jakarta.validation.Valid;

/**
 * 用户角色关联表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "用户角色关联表接口")
@RequestMapping("/api/sysAccountRole")
@RequiredArgsConstructor
public class SysAccountRoleController {

    private final SysAccountRoleService sysAccountRoleService;

    /**
     * 保存用户角色关联表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增用户角色关联表")
    public boolean add(@Valid @RequestBody @Parameter(description = "用户角色关联表") SysAccountRoleCR cr) {
        SysAccountRole sysAccountRole = new SysAccountRole();
        BeanUtils.copyProperties(cr, sysAccountRole);
        return sysAccountRoleService.save(sysAccountRole);
    }

    /**
     * 根据主键删除用户角色关联表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除用户角色关联表")
    public boolean remove(@PathVariable @Parameter(description = "用户角色关联表主键") Long id) {
        return sysAccountRoleService.removeById(id);
    }

    /**
     * 根据主键更新用户角色关联表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新用户角色关联表")
    public boolean update(@Valid @RequestBody @Parameter(description = "用户角色关联表") SysAccountRoleUR ur) {

        SysAccountRole sysAccountRole = new SysAccountRole();
        BeanUtils.copyProperties(ur, sysAccountRole);
        return sysAccountRoleService.updateById(sysAccountRole);
    }

    /**
     * 查询所有用户角色关联表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有用户角色关联表")
    public List<SysAccountRole> list() {
        return sysAccountRoleService.list();
    }

    /**
     * 根据主键获取用户角色关联表。
     *
     * @param id 用户角色关联表主键
     * @return 用户角色关联表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取用户角色关联表")
    public SysAccountRole getInfo(@PathVariable @Parameter(description = "用户角色关联表主键") Long id) {
        return sysAccountRoleService.getById(id);
    }

    /**
     * 分页查询用户角色关联表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询用户角色关联表")
    public Page<SysAccountRole> page(@Parameter(description = "分页信息") Page<SysAccountRole> page) {
        return sysAccountRoleService.page(page);
    }

}
