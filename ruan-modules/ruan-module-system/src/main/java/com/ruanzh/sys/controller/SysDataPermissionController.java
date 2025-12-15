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
import com.ruanzh.sys.entity.dto.SysDataPermissionCR;
import com.ruanzh.sys.entity.dto.SysDataPermissionUR;
import jakarta.validation.Valid;

/**
 * 数据权限表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "数据权限表接口")
@RequestMapping("/api/sysDataPermission")
@RequiredArgsConstructor
public class SysDataPermissionController {

    private final SysDataPermissionService sysDataPermissionService;

    /**
     * 保存数据权限表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增数据权限表")
    public boolean add(@Valid @RequestBody @Parameter(description = "数据权限表") SysDataPermissionCR cr) {
        SysDataPermission sysDataPermission = new SysDataPermission();
        BeanUtils.copyProperties(cr, sysDataPermission);
        return sysDataPermissionService.save(sysDataPermission);
    }

    /**
     * 根据主键删除数据权限表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除数据权限表")
    public boolean remove(@PathVariable @Parameter(description = "数据权限表主键") Long id) {
        return sysDataPermissionService.removeById(id);
    }

    /**
     * 根据主键更新数据权限表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新数据权限表")
    public boolean update(@Valid @RequestBody @Parameter(description = "数据权限表") SysDataPermissionUR ur) {

        SysDataPermission sysDataPermission = new SysDataPermission();
        BeanUtils.copyProperties(ur, sysDataPermission);
        return sysDataPermissionService.updateById(sysDataPermission);
    }

    /**
     * 查询所有数据权限表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有数据权限表")
    public List<SysDataPermission> list() {
        return sysDataPermissionService.list();
    }

    /**
     * 根据主键获取数据权限表。
     *
     * @param id 数据权限表主键
     * @return 数据权限表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取数据权限表")
    public SysDataPermission getInfo(@PathVariable @Parameter(description = "数据权限表主键") Long id) {
        return sysDataPermissionService.getById(id);
    }

    /**
     * 分页查询数据权限表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询数据权限表")
    public Page<SysDataPermission> page(@Parameter(description = "分页信息") Page<SysDataPermission> page) {
        return sysDataPermissionService.page(page);
    }

}
