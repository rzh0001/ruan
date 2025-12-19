package com.ruanzh.sys.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.service.SysLoginLogService;
import com.ruanzh.web.domain.Result;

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
 * 登录日志表管理控制层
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
     * 创建登录日志表
     *
     * @param createDto 登录日志表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建登录日志表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "登录日志表创建参数") SysLoginLogCreateDto createDto) {
        SysLoginLog sysLoginLog = new SysLoginLog();
        BeanUtils.copyProperties(createDto, sysLoginLog);
        boolean success = sysLoginLogService.save(sysLoginLog);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除登录日志表
     *
     * @param id 登录日志表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除登录日志表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "登录日志表ID") Long id) {
        boolean success = sysLoginLogService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除登录日志表
     *
     * @param ids 登录日志表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除登录日志表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "登录日志表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = sysLoginLogService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新登录日志表信息
     *
     * @param updateDto 登录日志表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新登录日志表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "登录日志表更新参数") SysLoginLogUpdateDto updateDto) {

        SysLoginLog sysLoginLog = new SysLoginLog();
        BeanUtils.copyProperties(updateDto, sysLoginLog);
        boolean success = sysLoginLogService.updateById(sysLoginLog);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取登录日志表列表
     *
     * @param queryDto 查询参数
     * @return 登录日志表列表
     */
    @GetMapping
    @Operation(summary = "获取登录日志表列表")
    public Result<List<SysLoginLog>> list(@Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        List<SysLoginLog> list = sysLoginLogService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取登录日志表详情
     *
     * @param id 登录日志表ID
     * @return 登录日志表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取登录日志表详情")
    public Result<SysLoginLog> getInfo(@PathVariable @Parameter(description = "登录日志表ID") Long id) {
        SysLoginLog entity = sysLoginLogService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询登录日志表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询登录日志表列表")
    public Result<Page<SysLoginLog>> page(@Parameter(description = "分页信息") Page<SysLoginLog> page, @Parameter(description = "查询参数") SysLoginLogQueryDto queryDto) {
        Page<SysLoginLog> pageResult = sysLoginLogService.page(page);
        return Result.success(pageResult);
    }

}
