package com.ruanzh.job.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobLogService;
import com.ruanzh.web.domain.Result;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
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
@RequestMapping("/api/jobLog")
@RequiredArgsConstructor
public class JobLogController {

    private final JobLogService jobLogService;

    /**
     * 创建定时任务调度日志表
     *
     * @param createDto 定时任务调度日志表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建定时任务调度日志表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "定时任务调度日志表创建参数") JobLogCreateDto createDto) {
        JobLog jobLog = new JobLog();
        BeanUtils.copyProperties(createDto, jobLog);
        boolean success = jobLogService.save(jobLog);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除定时任务调度日志表
     *
     * @param id 定时任务调度日志表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务调度日志表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "定时任务调度日志表ID") Long id) {
        boolean success = jobLogService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除定时任务调度日志表
     *
     * @param ids 定时任务调度日志表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除定时任务调度日志表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "定时任务调度日志表ID列表") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = jobLogService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新定时任务调度日志表信息
     *
     * @param updateDto 定时任务调度日志表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新定时任务调度日志表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "定时任务调度日志表更新参数") JobLogUpdateDto updateDto) {

        JobLog jobLog = new JobLog();
        BeanUtils.copyProperties(updateDto, jobLog);
        boolean success = jobLogService.updateById(jobLog);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取定时任务调度日志表列表
     *
     * @param queryDto 查询参数
     * @return 定时任务调度日志表列表
     */
    @GetMapping
    @Operation(summary = "获取定时任务调度日志表列表")
    public Result<List<JobLog>> list(@Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        List<JobLog> list = jobLogService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取定时任务调度日志表详情
     *
     * @param id 定时任务调度日志表ID
     * @return 定时任务调度日志表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取定时任务调度日志表详情")
    public Result<JobLog> getInfo(@PathVariable @Parameter(description = "定时任务调度日志表ID") Long id) {
        JobLog entity = jobLogService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询定时任务调度日志表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询定时任务调度日志表列表")
    public Result<Page<JobLog>> page(@Parameter(description = "分页信息") Page<JobLog> page, @Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        Page<JobLog> pageResult = jobLogService.page(page);
        return Result.success(pageResult);
    }

}
