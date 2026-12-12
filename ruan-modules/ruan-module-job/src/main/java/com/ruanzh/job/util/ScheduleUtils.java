package com.ruanzh.job.util;
import java.util.UUID;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.factory.TaskFactory;
import org.quartz.*;


/**
 * 定时任务工具类
 *
 * @author ruanzh
 */
public class ScheduleUtils {
    
    /**
     * 得到quartz任务类
     *
     * @param job 执行计划
     * @return 具体执行任务类
     */
    private static Class<? extends Job> getQuartzJobClass(JobInfo job) {
        TaskFactory taskFactory = SpringUtil.getBean(TaskFactory.class);
        return taskFactory.getTaskClass(job);
    }

    /**
     * 构建任务触发对象
     */
    public static TriggerKey getTriggerKey(UUID jobId,
                                           String jobGroup) {
        return TriggerKey.triggerKey(ScheduleConstants.TASK_CLASS_NAME + jobId, jobGroup);
    }

    /**
     * 构建任务键对象
     */
    public static JobKey getJobKey(UUID jobId,
                                   String jobGroup) {
        return JobKey.jobKey(ScheduleConstants.TASK_CLASS_NAME + jobId, jobGroup);
    }

    /**
     * 创建定时任务
     */
    public static void createScheduleJob(Scheduler scheduler,
                                         JobInfo job) throws SchedulerException {
        Class<? extends Job> jobClass = getQuartzJobClass(job);
        // 构建job信息
        UUID jobId = job.getId();
        String jobGroup = job.getJobGroup();
        JobDetail jobDetail = JobBuilder.newJob(jobClass).withIdentity(getJobKey(jobId, jobGroup)).build();

        // 表达式调度构建器
        if (job.getCronExpression() == null || job.getCronExpression().isBlank()) {
            throw new IllegalArgumentException("cron表达式不能为空");
        }
        CronScheduleBuilder cronScheduleBuilder = CronScheduleBuilder.cronSchedule(job.getCronExpression());
        cronScheduleBuilder = handleCronScheduleMisfirePolicy(job, cronScheduleBuilder);

        // 按新的cronExpression表达式构建一个新的trigger
        CronTrigger trigger = TriggerBuilder.newTrigger().withIdentity(getTriggerKey(jobId, jobGroup))
                                            .withSchedule(cronScheduleBuilder).build()
                ;

        // 放入参数，运行时的方法可以获取
        jobDetail.getJobDataMap().put(ScheduleConstants.TASK_ID, job.getId());

        // 判断是否存在
        if (scheduler.checkExists(getJobKey(jobId, jobGroup))) {
            // 防止创建时存在数据问题 先移除，然后在执行创建操作
            scheduler.deleteJob(getJobKey(jobId, jobGroup));
        }

        scheduler.scheduleJob(jobDetail, trigger);

        // 暂停任务
        if (job.getStatus() != null && job.getStatus() == 1) { // status: 0正常, 1暂停
            scheduler.pauseJob(getJobKey(jobId, jobGroup));
        }
    }

    /**
     * 更新定时任务
     */
    public static void updateScheduleJob(Scheduler scheduler,
                                         JobInfo job) throws SchedulerException {
        createScheduleJob(scheduler, job);
    }

    /**
     * 立即执行任务
     */
    public static void run(Scheduler scheduler,
                           JobInfo job) throws SchedulerException {
        // 参数
        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_ID, job.getId());
        scheduler.triggerJob(getJobKey(job.getId(), job.getJobGroup()), dataMap);
    }

    /**
     * 暂停任务
     */
    public static void pauseJob(Scheduler scheduler,
                                UUID jobId,
                                String jobGroup) throws SchedulerException {
        scheduler.pauseJob(getJobKey(jobId, jobGroup));
    }

    /**
     * 恢复任务
     */
    public static void resumeJob(Scheduler scheduler,
                                 UUID jobId,
                                 String jobGroup) throws SchedulerException {
        scheduler.resumeJob(getJobKey(jobId, jobGroup));
    }

    /**
     * 删除定时任务
     */
    public static void deleteScheduleJob(Scheduler scheduler,
                                         UUID jobId,
                                         String jobGroup) throws SchedulerException {
        scheduler.deleteJob(getJobKey(jobId, jobGroup));
    }

    /**
     * 设置定时任务策略
     */
    public static CronScheduleBuilder handleCronScheduleMisfirePolicy(JobInfo job,
                                                                      CronScheduleBuilder cb) {
        Integer policy = job.getMisfirePolicy();
        if (policy == null) {
            return cb;
        }
        switch (policy) {
            case ScheduleConstants.MISFIRE_DEFAULT:
                return cb;
            case ScheduleConstants.MISFIRE_IGNORE_MISFIRES:
                return cb.withMisfireHandlingInstructionIgnoreMisfires();
            case ScheduleConstants.MISFIRE_FIRE_AND_PROCEED:
                return cb.withMisfireHandlingInstructionFireAndProceed();
            case ScheduleConstants.MISFIRE_DO_NOTHING:
                return cb.withMisfireHandlingInstructionDoNothing();
            default:
                return cb;
        }
    }

    public static final String TASK_PROPERTIES = "TASK_PROPERTIES";
}
