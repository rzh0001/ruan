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
import com.ruanzh.job.entity.dto.JobLogCR;
import com.ruanzh.job.entity.dto.JobLogUR;
import jakarta.validation.Valid;

/**
 * 定时任务调度日志表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "定时任务调度日志表接口")
@RequestMapping("/api/jobLog")
@RequiredArgsConstructor
public class JobLogController {

    private final JobLogService jobLogService;

    /**
     * 保存定时任务调度日志表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增定时任务调度日志表")
    public boolean add(@Valid @RequestBody @Parameter(description = "定时任务调度日志表") JobLogCR cr) {
        JobLog jobLog = new JobLog();
        BeanUtils.copyProperties(cr, jobLog);
        return jobLogService.save(jobLog);
    }

    /**
     * 根据主键删除定时任务调度日志表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除定时任务调度日志表")
    public boolean remove(@PathVariable @Parameter(description = "定时任务调度日志表主键") Long id) {
        return jobLogService.removeById(id);
    }

    /**
     * 根据主键更新定时任务调度日志表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新定时任务调度日志表")
    public boolean update(@Valid @RequestBody @Parameter(description = "定时任务调度日志表") JobLogUR ur) {

        JobLog jobLog = new JobLog();
        BeanUtils.copyProperties(ur, jobLog);
        return jobLogService.updateById(jobLog);
    }

    /**
     * 查询所有定时任务调度日志表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有定时任务调度日志表")
    public List<JobLog> list() {
        return jobLogService.list();
    }

    /**
     * 根据主键获取定时任务调度日志表。
     *
     * @param id 定时任务调度日志表主键
     * @return 定时任务调度日志表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取定时任务调度日志表")
    public JobLog getInfo(@PathVariable @Parameter(description = "定时任务调度日志表主键") Long id) {
        return jobLogService.getById(id);
    }

    /**
     * 分页查询定时任务调度日志表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询定时任务调度日志表")
    public Page<JobLog> page(@Parameter(description = "分页信息") Page<JobLog> page) {
        return jobLogService.page(page);
    }

}
