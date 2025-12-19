package com.ruanzh.job.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.web.domain.Result;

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
 * 定时任务调度表管理控制层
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
     * 创建定时任务调度表
     *
     * @param createDto 定时任务调度表创建参数
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建定时任务调度表")
    public Result<Boolean> add(@Valid @RequestBody @Parameter(description = "定时任务调度表创建参数") JobInfoCreateDto createDto) {
        JobInfo jobInfo = new JobInfo();
        BeanUtils.copyProperties(createDto, jobInfo);
        boolean success = jobInfoService.save(jobInfo);
        return success ? Result.success(true) : Result.error("创建失败");
    }

    /**
     * 删除定时任务调度表
     *
     * @param id 定时任务调度表ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务调度表")
    public Result<Boolean> remove(@PathVariable @Parameter(description = "定时任务调度表ID") Integer id) {
        boolean success = jobInfoService.removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
    }

    /**
     * 批量删除定时任务调度表
     *
     * @param ids 定时任务调度表ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除定时任务调度表")
    public Result<Boolean> removeBatch(@RequestBody @Parameter(description = "定时任务调度表ID列表") List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = jobInfoService.removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新定时任务调度表信息
     *
     * @param updateDto 定时任务调度表更新参数
     * @return 更新结果
     */
    @PutMapping
    @Operation(summary = "更新定时任务调度表信息")
    public Result<Boolean> update(@Valid @RequestBody @Parameter(description = "定时任务调度表更新参数") JobInfoUpdateDto updateDto) {

        JobInfo jobInfo = new JobInfo();
        BeanUtils.copyProperties(updateDto, jobInfo);
        boolean success = jobInfoService.updateById(jobInfo);
        return success ? Result.success(true) : Result.error("更新失败");
    }

    /**
     * 获取定时任务调度表列表
     *
     * @param queryDto 查询参数
     * @return 定时任务调度表列表
     */
    @GetMapping
    @Operation(summary = "获取定时任务调度表列表")
    public Result<List<JobInfo>> list(@Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        List<JobInfo> list = jobInfoService.list();
        return Result.success(list);
    }

    /**
     * 根据ID获取定时任务调度表详情
     *
     * @param id 定时任务调度表ID
     * @return 定时任务调度表详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取定时任务调度表详情")
    public Result<JobInfo> getInfo(@PathVariable @Parameter(description = "定时任务调度表ID") Integer id) {
        JobInfo entity = jobInfoService.getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询定时任务调度表列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询定时任务调度表列表")
    public Result<Page<JobInfo>> page(@Parameter(description = "分页信息") Page<JobInfo> page, @Parameter(description = "查询参数") JobInfoQueryDto queryDto) {
        Page<JobInfo> pageResult = jobInfoService.page(page);
        return Result.success(pageResult);
    }

}
