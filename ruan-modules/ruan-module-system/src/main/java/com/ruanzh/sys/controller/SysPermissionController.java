package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.service.SysPermissionService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysPermissionCR;
import com.ruanzh.sys.entity.dto.SysPermissionUR;
import jakarta.validation.Valid;

/**
 * 权限表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "权限表接口")
@RequestMapping("/api/sysPermission")
@RequiredArgsConstructor
public class SysPermissionController {

    private final SysPermissionService sysPermissionService;

    /**
     * 保存权限表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增权限表")
    public boolean add(@Valid @RequestBody @Parameter(description = "权限表") SysPermissionCR cr) {
        SysPermission sysPermission = new SysPermission();
        BeanUtils.copyProperties(cr, sysPermission);
        return sysPermissionService.save(sysPermission);
    }

    /**
     * 根据主键删除权限表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除权限表")
    public boolean remove(@PathVariable @Parameter(description = "权限表主键") Long id) {
        return sysPermissionService.removeById(id);
    }

    /**
     * 根据主键更新权限表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新权限表")
    public boolean update(@Valid @RequestBody @Parameter(description = "权限表") SysPermissionUR ur) {

        SysPermission sysPermission = new SysPermission();
        BeanUtils.copyProperties(ur, sysPermission);
        return sysPermissionService.updateById(sysPermission);
    }

    /**
     * 查询所有权限表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有权限表")
    public List<SysPermission> list() {
        return sysPermissionService.list();
    }

    /**
     * 根据主键获取权限表。
     *
     * @param id 权限表主键
     * @return 权限表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取权限表")
    public SysPermission getInfo(@PathVariable @Parameter(description = "权限表主键") Long id) {
        return sysPermissionService.getById(id);
    }

    /**
     * 分页查询权限表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询权限表")
    public Page<SysPermission> page(@Parameter(description = "分页信息") Page<SysPermission> page) {
        return sysPermissionService.page(page);
    }

}
