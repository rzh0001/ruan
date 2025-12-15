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
import com.ruanzh.job.entity.dto.JobInfoCR;
import com.ruanzh.job.entity.dto.JobInfoUR;
import jakarta.validation.Valid;

/**
 * 定时任务调度表 控制层。
 *
 * @author ruanzh
 * @since 1.0
 */
@RestController
@Tag(name = "定时任务调度表接口")
@RequestMapping("/api/jobInfo")
@RequiredArgsConstructor
public class JobInfoController {

    private final JobInfoService jobInfoService;

    /**
     * 保存定时任务调度表。
     *
     * @param cr 创建请求体
     * @return {@code true} 保存成功，{@code false} 保存失败
     */
    @PostMapping("add")
    @Operation(description = "新增定时任务调度表")
    public boolean add(@Valid @RequestBody @Parameter(description = "定时任务调度表") JobInfoCR cr) {
        JobInfo jobInfo = new JobInfo();
        BeanUtils.copyProperties(cr, jobInfo);
        return jobInfoService.save(jobInfo);
    }

    /**
     * 根据主键删除定时任务调度表。
     *
     * @param id 主键
     * @return {@code true} 删除成功，{@code false} 删除失败
     */
    @DeleteMapping("remove/{id}")
    @Operation(description = "根据主键删除定时任务调度表")
    public boolean remove(@PathVariable @Parameter(description = "定时任务调度表主键") Integer id) {
        return jobInfoService.removeById(id);
    }

    /**
     * 根据主键更新定时任务调度表。
     *
     * @param ur 更新请求体
     * @return {@code true} 更新成功，{@code false} 更新失败
     */
    @PutMapping("update")
    @Operation(description = "根据主键更新定时任务调度表")
    public boolean update(@Valid @RequestBody @Parameter(description = "定时任务调度表") JobInfoUR ur) {

        JobInfo jobInfo = new JobInfo();
        BeanUtils.copyProperties(ur, jobInfo);
        return jobInfoService.updateById(jobInfo);
    }

    /**
     * 查询所有定时任务调度表。
     *
     * @return 所有数据
     */
    @GetMapping("list")
    @Operation(description = "查询所有定时任务调度表")
    public List<JobInfo> list() {
        return jobInfoService.list();
    }

    /**
     * 根据主键获取定时任务调度表。
     *
     * @param id 定时任务调度表主键
     * @return 定时任务调度表详情
     */
    @GetMapping("getInfo/{id}")
    @Operation(description = "根据主键获取定时任务调度表")
    public JobInfo getInfo(@PathVariable @Parameter(description = "定时任务调度表主键") Integer id) {
        return jobInfoService.getById(id);
    }

    /**
     * 分页查询定时任务调度表。
     *
     * @param page 分页对象
     * @return 分页对象
     */
    @GetMapping("page")
    @Operation(description = "分页查询定时任务调度表")
    public Page<JobInfo> page(@Parameter(description = "分页信息") Page<JobInfo> page) {
        return jobInfoService.page(page);
    }

}
