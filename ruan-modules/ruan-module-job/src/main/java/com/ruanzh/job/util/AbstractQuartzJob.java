package com.ruanzh.job.util;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.context.SystemContext;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobLogService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 抽象quartz调用
 *
 * @author ruanzh
 */
public abstract class AbstractQuartzJob implements Job {
    private static final Logger log = LoggerFactory.getLogger(AbstractQuartzJob.class);

    /**
     * 线程本地变量
     */
    private static final ThreadLocal<LocalDateTime> threadLocal = new ThreadLocal<>();

    @Override
    public void execute(JobExecutionContext context) {
        Integer jobId = context.getMergedJobDataMap().getInt(ScheduleConstants.TASK_ID);
        JobInfo job = SpringUtil.getBean(com.ruanzh.job.service.JobInfoService.class).getById(jobId);

        System.out.println("Quartz Job Execution: " + job.getJobName() + " triggered.");

        try {
            before(context, job);
            doExecute(context, job);
            after(context, job, null);
        } catch (Exception e) {
            log.error("任务执行异常  - ：", e);
            after(context, job, e);
        }
    }

    /**
     * 执行前
     *
     * @param context 工作执行上下文对象
     * @param job     系统计划任务
     */
    protected void before(JobExecutionContext context,
                          JobInfo job) {
        threadLocal.set(LocalDateTime.now());
        SystemContext.setTask(true);
    }

    /**
     * 执行后
     *
     * @param context 工作执行上下文对象
     * @param job     系统计划任务
     */
    protected void after(JobExecutionContext context,
                         JobInfo job,
                         Exception e) {
        LocalDateTime startTime = threadLocal.get();
        threadLocal.remove();

        final JobLog jobLog = new JobLog();
        jobLog.setJobName(job.getJobName());
        jobLog.setJobGroup(job.getJobGroup());
        jobLog.setInvokeTarget(job.getInvokeTarget());
        jobLog.setJobParams(job.getJobParams());
        jobLog.setStartTime(startTime);
        jobLog.setStopTime(LocalDateTime.now());
        long runMs = ChronoUnit.MILLIS.between(jobLog.getStartTime(), jobLog.getStopTime());
        jobLog.setCostTime(runMs);
        jobLog.setStatus(e != null ? 1 : 0); // 0正常, 1失败
        jobLog.setExceptionInfo(e != null ? e.getMessage() : "");

        // 写入数据库
        SpringUtil.getBean(JobLogService.class).save(jobLog);
        SystemContext.clear();
    }

    /**
     * 执行方法，由子类重载
     *
     * @param context 工作执行上下文对象
     * @param job     系统计划任务
     * @throws Exception 执行过程中的异常
     */
    protected abstract void doExecute(JobExecutionContext context,
                                      JobInfo job) throws Exception;
}
