package com.ruanzh.job.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.service.JobInfoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import com.ruanzh.job.entity.dto.JobInfoCreateDto;
import com.ruanzh.job.entity.dto.JobInfoUpdateDto;
import com.ruanzh.job.entity.dto.JobInfoQueryDto;
import jakarta.validation.Valid;

/**
 * 定时任务调度表管理控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "定时任务调度表管理接口")
@RequestMapping("/api/jobInfo")
@RequiredArgsConstructor
public class JobInfoController {

    private final JobInfoService jobInfoService;

    /**
     * 创建定时任务调度表。
     *
     * @param createDto 定时任务调度表创建参数
     * @return {@code true} 创建成功，{@code false} 创建失败
     */
    @PostMapping
    @Operation(summary = "创建定时任务调度表")
    public boolean add(@Valid @RequestBody @Parameter(description = "定时任务调度表创建参数") JobInfoCreateDto createDto) {
        JobInfo jobInfo = new JobInfo();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(createDto, jobInfo); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return jobInfoService.save(jobInfo);
    }

    /**
     * 删除定时任务调度表。
     *
     * @param id 定时任务调度表ID
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务调度表")
    public boolean remove(@PathVariable @Parameter(description = "定时任务调度表ID") Integer id) {
        return jobInfoService.removeById(id);
    }

    /**
     * 更新定时任务调度表信息。
     *
     * @param updateDto 定时任务调度表更新参数
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping
    @Operation(summary = "更新定时任务调度表信息")
    public boolean update(@Valid @RequestBody @Parameter(description = "定时任务调度表更新参数") JobInfoUpdateDto updateDto) {

        JobInfo jobInfo = new JobInfo();
        // Record DTO转换：手动设置字段或使用MapStruct
        // BeanUtils.copyProperties(updateDto, jobInfo); // Record不支持BeanUtils
        // TODO: 实现Record到Entity的转换逻辑
        return jobInfoService.updateById(jobInfo);
    }

    /**
     * 获取定时任务调度表列表。
     *
     * @param queryDto 查询参数
     * @return 定时任务调度表列表
     */
    @GetMapping
    @Operation(summary = "获取定时任务调度表列表")
    public List<JobInfo> list(@Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        return jobInfoService.list();
    }

    /**
     * 根据ID获取定时任务调度表详情。
     *
     * @param id 定时任务调度表ID
     * @return 定时任务调度表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取定时任务调度表详情")
    public JobInfo getInfo(@PathVariable @Parameter(description = "定时任务调度表ID") Integer id) {
        return jobInfoService.getById(id);
    }

    /**
     * 分页查询定时任务调度表列表。
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询定时任务调度表列表")
    public Page<JobInfo> page(@Parameter(description = "分页信息") Page<JobInfo> page, @Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        return jobInfoService.page(page);
    }

}
