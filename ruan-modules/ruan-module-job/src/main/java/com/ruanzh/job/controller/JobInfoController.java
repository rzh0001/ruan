package com.ruanzh.job.controller;

import com.ruanzh.util.PageUtils;
import java.util.UUID;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.base.BaseController;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.quartz.SchedulerException;

import com.ruanzh.job.entity.dto.JobInfoCreateDto;
import com.ruanzh.job.entity.dto.JobInfoUpdateDto;
import com.ruanzh.job.entity.dto.JobInfoQueryDto;
import com.ruanzh.job.entity.dto.JobStatusChangeReq;
import jakarta.validation.Valid;

/**
 * 定时任务调度表管理控制层
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "定时任务调度表管理接口")
@RequestMapping("/api/job/job-info")
@RequiredArgsConstructor
public class JobInfoController extends BaseController {

    private final JobInfoService jobInfoService;

    /**
     * 创建定时任务调度表
     *
     * @param createDto 定时任务调度表创建参数
     * @return 创建的定时任务调度表
     */
    @PostMapping
    @Operation(summary = "创建定时任务调度表")
    @SaCheckPermission("job:jobInfo:create")
    public JobInfo create(@Valid @RequestBody @Parameter(description = "定时任务调度表创建参数") JobInfoCreateDto createDto) {
        JobInfo jobInfo = createDto.toEntity();
        return jobInfoService.createEntity(jobInfo);
    }

    /**
     * 删除定时任务调度表
     *
     * @param id 定时任务调度表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务调度表")
    @SaCheckPermission("job:jobInfo:delete")
    public boolean remove(@PathVariable @Parameter(description = "定时任务调度表ID") UUID id) {
        return jobInfoService.deleteEntity(id);
    }

    /**
     * 批量删除定时任务调度表
     *
     * @param ids 定时任务调度表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除定时任务调度表")
    @SaCheckPermission("job:jobInfo:delete")
    public boolean removeBatch(@RequestBody @Parameter(description = "定时任务调度表ID列表") List<UUID> ids) {
        return jobInfoService.batchDeleteEntity(ids);
    }

    /**
     * 更新定时任务调度表信息
     *
     * @param updateDto 定时任务调度表更新参数
     * @return 更新后的定时任务调度表
     */
    @PutMapping
    @Operation(summary = "更新定时任务调度表信息")
    @SaCheckPermission("job:jobInfo:update")
    public JobInfo update(@Valid @RequestBody @Parameter(description = "定时任务调度表更新参数") JobInfoUpdateDto updateDto) {
        JobInfo existingJobInfo = jobInfoService.getEntityById(updateDto.id());
        JobInfo jobInfo = updateDto.toEntity(existingJobInfo);
        return jobInfoService.updateEntity(jobInfo);
    }

    /**
     * 分页查询定时任务调度表列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询定时任务调度表列表")
    @SaCheckPermission("job:jobInfo:view")
    public Page<JobInfo> page(@Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        Page<JobInfo> page = PageUtils.of(queryDto.pageNum(), queryDto.pageSize());
        return jobInfoService.pageWithQuery(page, queryDto);
    }

    /**
     * 根据ID获取定时任务调度表详情
     *
     * @param id 定时任务调度表ID
     * @return 定时任务调度表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取定时任务调度表详情")
    @SaCheckPermission("job:jobInfo:view")
    public JobInfo getInfo(@PathVariable @Parameter(description = "定时任务调度表ID") UUID id) {
        return jobInfoService.getEntityById(id);
    }

    /**
     * 获取定时任务调度表列表（不分页）
     *
     * @param queryDto 查询参数
     * @return 定时任务调度表列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取定时任务调度表列表")
    @SaCheckPermission("job:jobInfo:view")
    public List<JobInfo> list(@Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        return jobInfoService.listWithQuery(queryDto);
    }

    /**
     * 导出定时任务调度表数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    @Operation(summary = "导出定时任务调度表数据")
    @SaCheckPermission("job:jobInfo:export")
    public List<JobInfo> export(@Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        return jobInfoService.exportData(queryDto);
    }

    /**
     * 立即执行定时任务
     *
     * @param id 定时任务调度表ID
     * @return 执行结果
     */
    @PostMapping("/{id}/run")
    @Operation(summary = "立即执行定时任务")
    @SaCheckPermission("job:jobInfo:update")
    public boolean run(@PathVariable @Parameter(description = "定时任务调度表ID") UUID id) throws SchedulerException {
        JobInfo jobInfo = new JobInfo();
        jobInfo.setId(id);
        jobInfoService.run(jobInfo);
        return true;
    }

    /**
     * 暂停定时任务
     *
     * @param id 定时任务调度表ID
     * @return 更新后的定时任务调度表
     */
    @PostMapping("/{id}/pause")
    @Operation(summary = "暂停定时任务")
    @SaCheckPermission("job:jobInfo:update")
    public JobInfo pause(@PathVariable @Parameter(description = "定时任务调度表ID") UUID id) throws SchedulerException {
        JobInfo jobInfo = jobInfoService.getEntityById(id);
        jobInfoService.pauseJob(jobInfo);
        return jobInfo;
    }

    /**
     * 恢复定时任务
     *
     * @param id 定时任务调度表ID
     * @return 更新后的定时任务调度表
     */
    @PostMapping("/{id}/resume")
    @Operation(summary = "恢复定时任务")
    @SaCheckPermission("job:jobInfo:update")
    public JobInfo resume(@PathVariable @Parameter(description = "定时任务调度表ID") UUID id) throws SchedulerException {
        JobInfo jobInfo = jobInfoService.getEntityById(id);
        jobInfoService.resumeJob(jobInfo);
        return jobInfo;
    }

    /**
     * 切换定时任务状态
     *
     * @param id  定时任务调度表ID
     * @param req 目标状态
     * @return 更新后的定时任务调度表
     */
    @PostMapping("/{id}/change-status")
    @Operation(summary = "切换定时任务状态")
    @SaCheckPermission("job:jobInfo:update")
    public JobInfo changeStatus(@PathVariable @Parameter(description = "定时任务调度表ID") UUID id,
                                @Valid @RequestBody @Parameter(description = "状态变更参数") JobStatusChangeReq req) throws SchedulerException {
        JobInfo jobInfo = new JobInfo();
        jobInfo.setId(id);
        jobInfo.setStatus(req.status());
        jobInfoService.changeStatus(jobInfo);
        return jobInfoService.getEntityById(id);
    }

    /**
     * 统计定时任务调度表数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    @Operation(summary = "统计定时任务调度表数量")
    @SaCheckPermission("job:jobInfo:count")
    public long count(@Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        return jobInfoService.countWithQuery(queryDto);
    }

}
