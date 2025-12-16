package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.service.SysAccountService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysAccountCreateDto;
import com.ruanzh.sys.entity.dto.SysAccountUpdateDto;
import com.ruanzh.sys.entity.dto.SysAccountQueryDto;
import jakarta.validation.Valid;

/**
 * 用户表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "用户表管理接口")
@RequestMapping("/api/sysAccount")
@RequiredArgsConstructor
public class SysAccountController {

    private final SysAccountService sysAccountService;

    /**
     * 创建用户表。
     *
     * @param createDto 用户表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建用户表")
    public boolean add(@Valid @RequestBody @Parameter(description = "用户表创建参数") SysAccountCreateDto createDto) {
        SysAccount sysAccount = new SysAccount();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysAccount); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysAccountService.save(sysAccount);
    }

    /**
     * 删除用户表。
     *
     * @param id 用户表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除用户表")
    public boolean remove(@PathVariable @Parameter(description = "用户表ID") Long id) {
        return sysAccountService.removeById(id);
    }

    /**
     * 更新用户表信息。
     *
     * @param updateDto 用户表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新用户表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "用户表更新参数") SysAccountUpdateDto updateDto) {

        SysAccount sysAccount = new SysAccount();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysAccount); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysAccountService.updateById(sysAccount);
    }

    /**
     * 获取用户表列表。
     *
     * @param queryDto 查询参数
     * @return 用户表列表
     */
    @GetMapping
    @Operation(summary = "获取用户表列表")
    public List<SysAccount> list(@Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        return sysAccountService.list();
    }

    /**
     * 根据ID获取用户表详情。
     *
     * @param id 用户表ID
     * @return 用户表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取用户表详情")
    public SysAccount getInfo(@PathVariable @Parameter(description = "用户表ID") Long id) {
        return sysAccountService.getById(id);
    }

    /**
     * 分页查询用户表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询用户表列表")
    public Page<SysAccount> page(@Parameter(description = "分页信息") Page<SysAccount> page, @Parameter(description = "查询参数") SysAccountQueryDto queryDto) {
        return sysAccountService.page(page);
    }

}
