package com.ruanzh.job.service;

import com.mybatisflex.core.service.IService;
import com.ruanzh.job.entity.JobInfo;
import org.quartz.SchedulerException;

/**
 * 定时任务调度表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface JobInfoService extends IService<JobInfo> {
    /**
     * 暂停任务
     *
     * @param job 调度信息
     */
    void pauseJob(JobInfo job) throws SchedulerException;

    /**
     * 恢复任务
     *
     * @param job 调度信息
     */
    void resumeJob(JobInfo job) throws SchedulerException;

    /**
     * 立即运行任务
     *
     * @param job 调度信息
     */
    void run(JobInfo job) throws SchedulerException;

    /**
     * 任务调度状态修改
     *
     * @param job 调度信息
     */
    void changeStatus(JobInfo job) throws SchedulerException;

    /**
     * 项目启动时，初始化定时器
     */
    void init() throws SchedulerException;
}
