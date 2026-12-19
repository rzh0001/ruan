package com.ruanzh.job.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobLogService;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.base.BaseController;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import com.ruanzh.job.entity.dto.JobLogCreateDto;
import com.ruanzh.job.entity.dto.JobLogUpdateDto;
import com.ruanzh.job.entity.dto.JobLogQueryDto;
import jakarta.validation.Valid;

/**
 * 定时任务调度日志表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "定时任务调度日志表管理接口")
@RequestMapping("/api/job/job-log")
@RequiredArgsConstructor
public class JobLogController extends BaseController {

    private final JobLogService jobLogService;

    /**
     * 创建定时任务调度日志表
     *
     * @param createDto 定时任务调度日志表创建参数
     * @return 创建的定时任务调度日志表
     */
    @PostMapping
    @Operation(summary = "创建定时任务调度日志表")
    @SaCheckPermission("job:jobLog:create")
    public JobLog create(@Valid @RequestBody @Parameter(description = "定时任务调度日志表创建参数") JobLogCreateDto createDto) {
        JobLog jobLog = createDto.toEntity();
        return jobLogService.createEntity(jobLog);
    }

    /**
     * 删除定时任务调度日志表
     *
     * @param id 定时任务调度日志表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务调度日志表")
    @SaCheckPermission("job:jobLog:delete")
    public boolean remove(@PathVariable @Parameter(description = "定时任务调度日志表ID") UUID id) {
        return jobLogService.deleteEntity(id);
    }

    /**
     * 批量删除定时任务调度日志表
     *
     * @param ids 定时任务调度日志表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除定时任务调度日志表")
    @SaCheckPermission("job:jobLog:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "定时任务调度日志表ID列表") List<UUID> ids) {
        return jobLogService.batchDeleteEntity(ids);
    }

    /**
     * 更新定时任务调度日志表信息
     *
     * @param updateDto 定时任务调度日志表更新参数
     * @return 更新后的定时任务调度日志表
     */
    @PutMapping
    @Operation(summary = "更新定时任务调度日志表信息")
    @SaCheckPermission("job:jobLog:update")
    public JobLog update(@Valid @RequestBody @Parameter(description = "定时任务调度日志表更新参数") JobLogUpdateDto updateDto) {
        JobLog existingJobLog = jobLogService.getEntityById(updateDto.id());
        JobLog jobLog = updateDto.toEntity(existingJobLog);
        return jobLogService.updateEntity(jobLog);
    }

    /**
     * 分页查询定时任务调度日志表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询定时任务调度日志表列表")
    @SaCheckPermission("job:jobLog:view")
    public Page<JobLog> page(@Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        Page<JobLog> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        return jobLogService.pageWithQuery(page, queryDto);
    }

    /**
     * 根据ID获取定时任务调度日志表详情
     *
     * @param id 定时任务调度日志表ID
     * @return 定时任务调度日志表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取定时任务调度日志表详情")
    @SaCheckPermission("job:jobLog:view")
    public JobLog getInfo(@PathVariable @Parameter(description = "定时任务调度日志表ID") UUID id) {
        return jobLogService.getEntityById(id);
    }

    /**
     * 获取定时任务调度日志表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 定时任务调度日志表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取定时任务调度日志表列表")
    @SaCheckPermission("job:jobLog:view")
    public List<JobLog> list(@Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        return jobLogService.listWithQuery(queryDto);
    }

    /**
     * 导出定时任务调度日志表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出定时任务调度日志表数据")
    @SaCheckPermission("job:jobLog:export")
    public List<JobLog> export(@Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        return jobLogService.exportData(queryDto);
    }

    /**
     * 统计定时任务调度日志表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计定时任务调度日志表数量")
    @SaCheckPermission("job:jobLog:count")
    public long count(@Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        return jobLogService.countWithQuery(queryDto);
    }

}
