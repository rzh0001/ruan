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
import com.ruanzh.sys.entity.dto.SysRoleCR;
import com.ruanzh.sys.entity.dto.SysRoleUR;
import jakarta.validation.Valid;

/**
 * 角色表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "角色表接口")
@RequestMapping("/api/sysRole")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;

    /**
     * 保存角色表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增角色表")
    public boolean add(@Valid @RequestBody @Parameter(description = "角色表") SysRoleCR cr) {
        SysRole sysRole = new SysRole();
        BeanUtils.copyProperties(cr, sysRole);
        return sysRoleService.save(sysRole);
    }

    /**
     * 根据主键删除角色表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除角色表")
    public boolean remove(@PathVariable @Parameter(description = "角色表主键") Long id) {
        return sysRoleService.removeById(id);
    }

    /**
     * 根据主键更新角色表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新角色表")
    public boolean update(@Valid @RequestBody @Parameter(description = "角色表") SysRoleUR ur) {

        SysRole sysRole = new SysRole();
        BeanUtils.copyProperties(ur, sysRole);
        return sysRoleService.updateById(sysRole);
    }

    /**
     * 查询所有角色表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有角色表")
    public List<SysRole> list() {
        return sysRoleService.list();
    }

    /**
     * 根据主键获取角色表。
     *
     * @param id 角色表主键
     * @return 角色表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取角色表")
    public SysRole getInfo(@PathVariable @Parameter(description = "角色表主键") Long id) {
        return sysRoleService.getById(id);
    }

    /**
     * 分页查询角色表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询角色表")
    public Page<SysRole> page(@Parameter(description = "分页信息") Page<SysRole> page) {
        return sysRoleService.page(page);
    }

}
