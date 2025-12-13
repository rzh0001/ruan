package com.ruanzh.job.controller;

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.manager.TaskManager;
import com.ruanzh.job.service.JobInfoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.util.Map;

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
    private final TaskManager taskManager;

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

    // ==================== 新增的任务管理功能 ====================

    /**
     * 获取所有可用的任务类
     *
     * @return 任务类映射
     */
    @GetMapping("available-tasks")
    @Operation(description = "获取所有可用的任务类")
    public Map<String, Class<?>> getAvailableTasks() {
        return taskManager.getAvailableTasks();
    }

    /**
     * 获取任务详细信息
     *
     * @param beanName Bean名称
     * @return 任务信息
     */
    @GetMapping("task-info/{beanName}")
    @Operation(description = "获取任务详细信息")
    public TaskManager.TaskInfo getTaskInfo(@PathVariable @Parameter(description = "任务Bean名称") String beanName) {
        return taskManager.getTaskInfo(beanName);
    }

    /**
     * 验证所有任务配置
     *
     * @return 验证结果
     */
    @GetMapping("validate-tasks")
    @Operation(description = "验证所有任务配置")
    public TaskManager.ValidationResult validateTasks() {
        List<JobInfo> jobs = jobInfoService.list();
        return taskManager.validateTasks(jobs);
    }

    // ==================== 任务控制功能 ====================

    /**
     * 暂停任务
     *
     * @param id 任务ID
     * @return 操作结果
     */
    @PostMapping("pause/{id}")
    @Operation(description = "暂停任务")
    public boolean pauseJob(@PathVariable @Parameter(description = "任务ID") Integer id) {
        try {
            JobInfo job = jobInfoService.getById(id);
            if (job != null) {
                jobInfoService.pauseJob(job);
                return true;
            }
            return false;
        } catch (Exception e) {
            throw new RuntimeException("暂停任务失败", e);
        }
    }

    /**
     * 恢复任务
     *
     * @param id 任务ID
     * @return 操作结果
     */
    @PostMapping("resume/{id}")
    @Operation(description = "恢复任务")
    public boolean resumeJob(@PathVariable @Parameter(description = "任务ID") Integer id) {
        try {
            JobInfo job = jobInfoService.getById(id);
            if (job != null) {
                jobInfoService.resumeJob(job);
                return true;
            }
            return false;
        } catch (Exception e) {
            throw new RuntimeException("恢复任务失败", e);
        }
    }

    /**
     * 立即执行任务
     *
     * @param id 任务ID
     * @return 操作结果
     */
    @PostMapping("run/{id}")
    @Operation(description = "立即执行任务")
    public boolean runJob(@PathVariable @Parameter(description = "任务ID") Integer id) {
        try {
            JobInfo job = jobInfoService.getById(id);
            if (job != null) {
                jobInfoService.run(job);
                return true;
            }
            return false;
        } catch (Exception e) {
            throw new RuntimeException("执行任务失败", e);
        }
    }

}
