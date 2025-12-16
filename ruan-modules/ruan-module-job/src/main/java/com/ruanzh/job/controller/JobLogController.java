package com.ruanzh.job.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobLogService;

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
 * 定时任务调度日志表管理控制层。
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
     * 创建定时任务调度日志表。
     *
     * @param createDto 定时任务调度日志表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建定时任务调度日志表")
    public boolean add(@Valid @RequestBody @Parameter(description = "定时任务调度日志表创建参数") JobLogCreateDto createDto) {
        JobLog jobLog = new JobLog();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, jobLog); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return jobLogService.save(jobLog);
    }

    /**
     * 删除定时任务调度日志表。
     *
     * @param id 定时任务调度日志表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务调度日志表")
    public boolean remove(@PathVariable @Parameter(description = "定时任务调度日志表ID") Long id) {
        return jobLogService.removeById(id);
    }

    /**
     * 更新定时任务调度日志表信息。
     *
     * @param updateDto 定时任务调度日志表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新定时任务调度日志表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "定时任务调度日志表更新参数") JobLogUpdateDto updateDto) {

        JobLog jobLog = new JobLog();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, jobLog); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return jobLogService.updateById(jobLog);
    }

    /**
     * 获取定时任务调度日志表列表。
     *
     * @param queryDto 查询参数
     * @return 定时任务调度日志表列表
     */
    @GetMapping
    @Operation(summary = "获取定时任务调度日志表列表")
    public List<JobLog> list(@Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        return jobLogService.list();
    }

    /**
     * 根据ID获取定时任务调度日志表详情。
     *
     * @param id 定时任务调度日志表ID
     * @return 定时任务调度日志表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取定时任务调度日志表详情")
    public JobLog getInfo(@PathVariable @Parameter(description = "定时任务调度日志表ID") Long id) {
        return jobLogService.getById(id);
    }

    /**
     * 分页查询定时任务调度日志表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询定时任务调度日志表列表")
    public Page<JobLog> page(@Parameter(description = "分页信息") Page<JobLog> page, @Parameter(description = "查询参数") JobLogQueryDto queryDto) {
        return jobLogService.page(page);
    }

}
