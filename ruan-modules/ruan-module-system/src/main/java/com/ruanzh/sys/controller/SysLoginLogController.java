package com.ruanzh.sys.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.service.SysLoginLogService;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.base.BaseController;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.sys.entity.dto.SysLoginLogCreateDto;
import com.ruanzh.sys.entity.dto.SysLoginLogUpdateDto;
import com.ruanzh.sys.entity.dto.SysLoginLogQueryDto;
import jakarta.validation.Valid;

/**
 * 登录日志表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "登录日志表管理接口")
@RequestMapping("/api/system/sys-login-log")
@RequiredArgsConstructor
public class SysLoginLogController extends BaseController {

    private final SysLoginLogService sysLoginLogService;

    /**
     * 创建登录日志表
     *
     * @param createDto 登录日志表创建参数
     * @return 创建的登录日志表
     */
    @PostMapping
    @Operation(summary = "创建登录日志表")
    @SaCheckPermission("system:loginLog:create")
    public SysLoginLog create(@Valid @RequestBody @Parameter(description = "登录日志表创建参数") SysLoginLogCreateDto createDto) {
        SysLoginLog sysLoginLog = createDto.toEntity();
        return sysLoginLogService.createEntity(sysLoginLog);
    }

    /**
     * 删除登录日志表
     *
     * @param id 登录日志表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除登录日志表")
    @SaCheckPermission("system:loginLog:delete")
    public boolean remove(@PathVariable @Parameter(description = "登录日志表ID") UUID id) {
        return sysLoginLogService.deleteEntity(id);
    }

    /**
     * 批量删除登录日志表
     *
     * @param ids 登录日志表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除登录日志表")
    @SaCheckPermission("system:loginLog:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "登录日志表ID列表") List<UUID> ids) {
        return sysLoginLogService.batchDeleteEntity(ids);
    }

    /**
     * 更新登录日志表信息
     *
     * @param updateDto 登录日志表更新参数
     * @return 更新后的登录日志表
     */
    @PutMapping
    @Operation(summary = "更新登录日志表信息")
    @SaCheckPermission("system:loginLog:update")
    public SysLoginLog update(@Valid @RequestBody @Parameter(description = "登录日志表更新参数") SysLoginLogUpdateDto updateDto) {
        SysLoginLog existingSysLoginLog = sysLoginLogService.getEntityById(updateDto.id());
        SysLoginLog sysLoginLog = updateDto.toEntity(existingSysLoginLog);
        return sysLoginLogService.updateEntity(sysLoginLog);
    }

    /**
     * 分页查询登录日志表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询登录日志表列表")
    @SaCheckPermission("system:loginLog:view")
    public Page<SysLoginLog> page(@Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        Page<SysLoginLog> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        return sysLoginLogService.pageWithQuery(page, queryDto);
    }

    /**
     * 根据ID获取登录日志表详情
     *
     * @param id 登录日志表ID
     * @return 登录日志表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取登录日志表详情")
    @SaCheckPermission("system:loginLog:view")
    public SysLoginLog getInfo(@PathVariable @Parameter(description = "登录日志表ID") UUID id) {
        return sysLoginLogService.getEntityById(id);
    }

    /**
     * 获取登录日志表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 登录日志表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取登录日志表列表")
    @SaCheckPermission("system:loginLog:view")
    public List<SysLoginLog> list(@Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        return sysLoginLogService.listWithQuery(queryDto);
    }

    /**
     * 导出登录日志表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出登录日志表数据")
    @SaCheckPermission("system:loginLog:export")
    public List<SysLoginLog> export(@Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        return sysLoginLogService.exportData(queryDto);
    }

    /**
     * 统计登录日志表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计登录日志表数量")
    @SaCheckPermission("system:loginLog:count")
    public long count(@Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        return sysLoginLogService.countWithQuery(queryDto);
    }

}
