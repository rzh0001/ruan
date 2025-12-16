package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.service.SysLoginLogService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.sys.entity.dto.SysLoginLogCreateDto;
import com.ruanzh.sys.entity.dto.SysLoginLogUpdateDto;
import com.ruanzh.sys.entity.dto.SysLoginLogQueryDto;
import jakarta.validation.Valid;

/**
 * 登录日志表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "登录日志表管理接口")
@RequestMapping("/api/sysLoginLog")
@RequiredArgsConstructor
public class SysLoginLogController {

    private final SysLoginLogService sysLoginLogService;

    /**
     * 创建登录日志表。
     *
     * @param createDto 登录日志表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建登录日志表")
    public boolean add(@Valid @RequestBody @Parameter(description = "登录日志表创建参数") SysLoginLogCreateDto createDto) {
        SysLoginLog sysLoginLog = new SysLoginLog();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, sysLoginLog); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysLoginLogService.save(sysLoginLog);
    }

    /**
     * 删除登录日志表。
     *
     * @param id 登录日志表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除登录日志表")
    public boolean remove(@PathVariable @Parameter(description = "登录日志表ID") Long id) {
        return sysLoginLogService.removeById(id);
    }

    /**
     * 更新登录日志表信息。
     *
     * @param updateDto 登录日志表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新登录日志表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "登录日志表更新参数") SysLoginLogUpdateDto updateDto) {

        SysLoginLog sysLoginLog = new SysLoginLog();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, sysLoginLog); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return sysLoginLogService.updateById(sysLoginLog);
    }

    /**
     * 获取登录日志表列表。
     *
     * @param queryDto 查询参数
     * @return 登录日志表列表
     */
    @GetMapping
    @Operation(summary = "获取登录日志表列表")
    public List<SysLoginLog> list(@Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        return sysLoginLogService.list();
    }

    /**
     * 根据ID获取登录日志表详情。
     *
     * @param id 登录日志表ID
     * @return 登录日志表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取登录日志表详情")
    public SysLoginLog getInfo(@PathVariable @Parameter(description = "登录日志表ID") Long id) {
        return sysLoginLogService.getById(id);
    }

    /**
     * 分页查询登录日志表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询登录日志表列表")
    public Page<SysLoginLog> page(@Parameter(description = "分页信息") Page<SysLoginLog> page, @Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        return sysLoginLogService.page(page);
    }

}
