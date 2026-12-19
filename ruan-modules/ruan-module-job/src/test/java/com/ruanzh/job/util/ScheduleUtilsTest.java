package com.ruanzh.job.util;

import com.ruanzh.job.entity.JobInfo;
import org.junit.jupiter.api.Test;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobDataMap;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.TriggerKey;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** {@link ScheduleUtils} 任务键构造、misfire 策略与调度器委派。 */
class ScheduleUtilsTest {

    private JobInfo job(UUID id, String group) {
        JobInfo job = new JobInfo();
        job.setId(id);
        job.setJobGroup(group);
        return job;
    }

    @Test
    void jobAndTriggerKeys_useTaskPrefixIdAndGroup() {
        UUID id = UUID.randomUUID();
        JobKey jobKey = ScheduleUtils.getJobKey(id, "group-a");
        TriggerKey triggerKey = ScheduleUtils.getTriggerKey(id, "group-a");
        assertEquals(ScheduleConstants.TASK_CLASS_NAME + id, jobKey.getName());
        assertEquals("group-a", jobKey.getGroup());
        assertEquals(triggerKey.getName(), jobKey.getName());
        assertEquals("group-a", triggerKey.getGroup());
    }

    @Test
    void handleCronScheduleMisfirePolicy_returnsBuilderForEveryPolicy() {
        CronScheduleBuilder builder = CronScheduleBuilder.cronSchedule("0 0/5 * * * ?");
        JobInfo job = job(UUID.randomUUID(), "g");

        job.setMisfirePolicy(ScheduleConstants.MISFIRE_DEFAULT);
        assertSame(builder, ScheduleUtils.handleCronScheduleMisfirePolicy(job, builder));

        job.setMisfirePolicy(ScheduleConstants.MISFIRE_IGNORE_MISFIRES);
        assertNotNull(ScheduleUtils.handleCronScheduleMisfirePolicy(job, builder));
        job.setMisfirePolicy(ScheduleConstants.MISFIRE_FIRE_AND_PROCEED);
        assertNotNull(ScheduleUtils.handleCronScheduleMisfirePolicy(job, builder));
        job.setMisfirePolicy(ScheduleConstants.MISFIRE_DO_NOTHING);
        assertNotNull(ScheduleUtils.handleCronScheduleMisfirePolicy(job, builder));

        job.setMisfirePolicy(999);
        assertSame(builder, ScheduleUtils.handleCronScheduleMisfirePolicy(job, builder));
    }

    @Test
    void run_pause_resume_delete_delegateToScheduler() throws SchedulerException {
        Scheduler scheduler = mock(Scheduler.class);
        UUID id = UUID.randomUUID();
        JobInfo job = job(id, "group-b");
        job.setJobName("demo任务");
        job.setInvokeTarget("demoTask");
        job.setJobParams("k=v");

        ScheduleUtils.run(scheduler, job);
        org.mockito.ArgumentCaptor<JobDataMap> captor =
                org.mockito.ArgumentCaptor.forClass(JobDataMap.class);
        verify(scheduler).triggerJob(
                org.mockito.ArgumentMatchers.eq(ScheduleUtils.getJobKey(id, "group-b")), captor.capture());
        assertEquals(id, captor.getValue().get(ScheduleConstants.TASK_ID));
        // 手动触发也必须携带任务元数据快照，执行期无需回查 job_info
        assertEquals("demo任务", captor.getValue().get(ScheduleConstants.JOB_NAME));
        assertEquals("group-b", captor.getValue().get(ScheduleConstants.JOB_GROUP));
        assertEquals("demoTask", captor.getValue().get(ScheduleConstants.INVOKE_TARGET));
        assertEquals("k=v", captor.getValue().get(ScheduleConstants.JOB_PARAMS));

        ScheduleUtils.pauseJob(scheduler, id, "group-b");
        verify(scheduler).pauseJob(ScheduleUtils.getJobKey(id, "group-b"));

        ScheduleUtils.resumeJob(scheduler, id, "group-b");
        verify(scheduler).resumeJob(ScheduleUtils.getJobKey(id, "group-b"));

        ScheduleUtils.deleteScheduleJob(scheduler, id, "group-b");
        verify(scheduler).deleteJob(ScheduleUtils.getJobKey(id, "group-b"));
    }

    @Test
    void createScheduleJob_persistsJobMetadataSnapshotInJobDataMap() throws SchedulerException {
        Scheduler scheduler = mock(Scheduler.class);
        UUID id = UUID.randomUUID();
        JobInfo job = job(id, "system");
        job.setJobName("快照任务");
        job.setInvokeTarget("sampleLogTask");
        job.setJobParams("p=1");
        job.setCronExpression("0 0/5 * * * ?");

        com.ruanzh.job.factory.TaskFactory taskFactory = mock(com.ruanzh.job.factory.TaskFactory.class);
        doReturn(NoopJob.class).when(taskFactory).getTaskClass(any());
        try (org.mockito.MockedStatic<cn.hutool.extra.spring.SpringUtil> springUtil =
                     org.mockito.Mockito.mockStatic(cn.hutool.extra.spring.SpringUtil.class)) {
            springUtil.when(() -> cn.hutool.extra.spring.SpringUtil.getBean(
                    com.ruanzh.job.factory.TaskFactory.class)).thenReturn(taskFactory);

            ScheduleUtils.createScheduleJob(scheduler, job);
        }

        org.mockito.ArgumentCaptor<org.quartz.JobDetail> captor =
                org.mockito.ArgumentCaptor.forClass(org.quartz.JobDetail.class);
        verify(scheduler).scheduleJob(captor.capture(), any(org.quartz.Trigger.class));
        JobDataMap dataMap = captor.getValue().getJobDataMap();
        assertEquals(id, dataMap.get(ScheduleConstants.TASK_ID));
        assertEquals("快照任务", dataMap.get(ScheduleConstants.JOB_NAME));
        assertEquals("system", dataMap.get(ScheduleConstants.JOB_GROUP));
        assertEquals("sampleLogTask", dataMap.get(ScheduleConstants.INVOKE_TARGET));
        assertEquals("p=1", dataMap.get(ScheduleConstants.JOB_PARAMS));
    }

    /** 仅用于测试的占位 Job 类。 */
    public static class NoopJob implements org.quartz.Job {
        @Override
        public void execute(org.quartz.JobExecutionContext context) {
        }
    }
}
