package com.ruanzh.job.util;
import java.util.UUID;

import com.ruanzh.web.domain.Result;
import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.context.SystemContext;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobLogService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 抽象Quartz任务基类
 * 
 * 所有定时任务都应该继承此类并实现 execute() 和 getTaskName() 方法
 *
 * @author ruanzh
 * @since 1.0
 */
public abstract class AbstractQuartzJob implements Job {
    private static final Logger log = LoggerFactory.getLogger(AbstractQuartzJob.class);

    /**
     * 线程本地变量，用于记录任务开始时间
     */
    private static final ThreadLocal<LocalDateTime> threadLocal = new ThreadLocal<>();

    @Override
    public final void execute(JobExecutionContext context) {
        String traceId = UUID.randomUUID().toString().replace("-", "");
        MDC.put(Result.TRACE_ID_KEY, traceId);
        try {
            UUID jobId = (UUID) context.getMergedJobDataMap().get(ScheduleConstants.TASK_ID);
            JobInfo job = SpringUtil.getBean(com.ruanzh.job.service.JobInfoService.class).getById(jobId);

            log.debug("Quartz任务开始执行: {} - {}", job.getJobName(), getTaskName());

            try {
                before(context, job);
                executeTask();
                after(context, job, null);
            } catch (Exception e) {
                log.error("任务执行异常: {} - {}", job.getJobName(), getTaskName(), e);
                onError(e);
                after(context, job, e);
            }
        } finally {
            MDC.remove(Result.TRACE_ID_KEY);
        }
    }

    /**
     * 执行任务的模板方法
     */
    private void executeTask() {
        beforeExecute();
        execute();
        afterExecute();
    }

    /**
     * 执行前的准备工作
     *
     * @param context 工作执行上下文对象
     * @param job     系统计划任务
     */
    protected void before(JobExecutionContext context, JobInfo job) {
        threadLocal.set(LocalDateTime.now());
        SystemContext.setTask(true);
    }

    /**
     * 执行后的清理工作
     *
     * @param context 工作执行上下文对象
     * @param job     系统计划任务
     * @param e       执行异常（如果有）
     */
    protected void after(JobExecutionContext context, JobInfo job, Exception e) {
        LocalDateTime startTime = threadLocal.get();
        threadLocal.remove();

        final JobLog jobLog = new JobLog();
        jobLog.setJobName(job.getJobName());
        jobLog.setJobGroup(job.getJobGroup());
        jobLog.setInvokeTarget(job.getInvokeTarget());
        jobLog.setJobParams(job.getJobParams());
        jobLog.setTraceId(MDC.get(Result.TRACE_ID_KEY));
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

    // ==================== 子类需要实现的抽象方法 ====================

    /**
     * 执行任务的具体业务逻辑
     * 子类必须实现此方法
     */
    protected abstract void execute();

    /**
     * 获取任务名称
     * 用于日志记录和监控
     *
     * @return 任务名称
     */
    protected abstract String getTaskName();

    // ==================== 可选的生命周期钩子方法 ====================

    /**
     * 任务执行前的准备工作
     * 子类可以重写此方法来实现自定义的前置逻辑
     */
    protected void beforeExecute() {
        log.info("开始执行任务: {}", getTaskName());
    }

    /**
     * 任务执行后的清理工作
     * 子类可以重写此方法来实现自定义的后置逻辑
     */
    protected void afterExecute() {
        log.info("任务执行完成: {}", getTaskName());
    }

    /**
     * 任务执行异常时的处理
     * 子类可以重写此方法来实现自定义的异常处理逻辑
     *
     * @param e 异常信息
     */
    protected void onError(Exception e) {
        log.error("任务执行失败: {}", getTaskName(), e);
    }
}
