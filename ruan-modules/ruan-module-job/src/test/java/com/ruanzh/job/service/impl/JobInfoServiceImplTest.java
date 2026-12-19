package com.ruanzh.job.service.impl;

import cn.hutool.extra.spring.SpringUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.job.dao.JobInfoMapper;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.factory.TaskFactory;
import com.ruanzh.job.util.ScheduleUtils;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.slf4j.LoggerFactory;
import org.springframework.test.util.ReflectionTestUtils;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** {@link JobInfoServiceImpl} 定时任务 CRUD 与 Quartz 调度同步。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JobInfoServiceImplTest {

    @Mock
    private Scheduler scheduler;

    @Mock
    private TaskFactory taskFactory;

    @Mock
    private JobInfoMapper mapper;

    private JobInfoServiceImpl service;

    private MockedStatic<SpringUtil> springUtil;

    /** Quartz 需要的具体任务类（仅用于构建 JobDetail）。 */
    public static class DemoJob implements Job {
        @Override
        public void execute(JobExecutionContext context) {
        }
    }

    @BeforeEach
    void setUp() {
        service = new JobInfoServiceImpl(scheduler, taskFactory);
        ReflectionTestUtils.setField(service, "mapper", mapper);
        when(mapper.insert(any(JobInfo.class))).thenReturn(1);
        when(mapper.update(any(JobInfo.class))).thenReturn(1);
        when(mapper.deleteById(any())).thenReturn(1);
        org.mockito.Mockito.doReturn(DemoJob.class).when(taskFactory).getTaskClass(any(JobInfo.class));
        when(taskFactory.validateTask(any(JobInfo.class))).thenReturn(true);
        springUtil = mockStatic(SpringUtil.class);
        springUtil.when(() -> SpringUtil.getBean(TaskFactory.class)).thenReturn(taskFactory);
    }

    @AfterEach
    void tearDown() {
        springUtil.close();
    }

    private JobInfo job() {
        JobInfo job = new JobInfo();
        job.setId(UUID.randomUUID());
        job.setJobName("demoJob");
        job.setJobGroup("system");
        job.setInvokeTarget("demoTask");
        job.setConcurrent(1);
        job.setStatus(0);
        job.setCronExpression("0 0/5 * * * ?");
        job.setMisfirePolicy(1);
        return job;
    }

    @Test
    void init_doesNotClearSchedulerButUpsertsAllPersistedJobs() throws Exception {
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(job(), job()));
        service.init();
        verify(scheduler, never()).clear();
        verify(scheduler, times(2)).scheduleJob(any(org.quartz.JobDetail.class), any(org.quartz.Trigger.class));
    }

    @Test
    void init_skipsInvalidCronJobsAndSchedulesValidJobs() throws Exception {
        JobInfo valid = job();
        valid.setJobName("validJob");
        JobInfo invalid = job();
        invalid.setId(UUID.randomUUID());
        invalid.setJobName("dirtyCronJob");
        invalid.setCronExpression("0 60 * * * ?");
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(invalid, valid));
        Logger logger = (Logger) LoggerFactory.getLogger(JobInfoServiceImpl.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            assertDoesNotThrow(() -> service.init());
            assertTrue(appender.list.stream().anyMatch(event -> event.getLevel().isGreaterOrEqual(ch.qos.logback.classic.Level.WARN)
                    && event.getFormattedMessage().contains(invalid.getId().toString())
                    && event.getFormattedMessage().contains(invalid.getJobName())
                    && event.getFormattedMessage().contains(invalid.getCronExpression())),
                    "非法 cron 应记录包含任务 id/name/cron 的 WARN 日志");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }

        verify(scheduler, never()).clear();
        verify(scheduler, times(1)).scheduleJob(any(org.quartz.JobDetail.class), any(org.quartz.Trigger.class));
        verify(scheduler).scheduleJob(argThat(detail -> detail.getKey().equals(ScheduleUtils.getJobKey(valid.getId(), valid.getJobGroup()))),
                any(org.quartz.Trigger.class));
        verify(scheduler, never()).scheduleJob(argThat(detail -> detail.getKey().equals(ScheduleUtils.getJobKey(invalid.getId(), invalid.getJobGroup()))),
                any(org.quartz.Trigger.class));
    }

    @Test
    void init_skipsInvalidInvokeTargetAndSchedulerFailures() throws Exception {
        JobInfo badTarget = job();
        badTarget.setJobName("badTarget");
        badTarget.setInvokeTarget("notExistingBean");
        JobInfo schedulerFailure = job();
        schedulerFailure.setJobName("schedulerFailure");
        JobInfo valid = job();
        valid.setJobName("validJob");

        when(taskFactory.getTaskClass(argThat(j -> "notExistingBean".equals(j.getInvokeTarget()))))
                .thenThrow(new IllegalArgumentException("任务 Bean 不存在"));
        doThrow(new SchedulerException("调度器故障"))
                .when(scheduler).scheduleJob(argThat((org.quartz.JobDetail detail) ->
                        detail.getKey().equals(ScheduleUtils.getJobKey(schedulerFailure.getId(), schedulerFailure.getJobGroup()))),
                        any(org.quartz.Trigger.class));
        when(mapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(badTarget, schedulerFailure, valid));

        Logger logger = (Logger) LoggerFactory.getLogger(JobInfoServiceImpl.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            assertDoesNotThrow(() -> service.init());
            assertTrue(appender.list.stream().anyMatch(event -> event.getLevel().isGreaterOrEqual(ch.qos.logback.classic.Level.WARN)
                    && event.getFormattedMessage().contains(badTarget.getId().toString())
                    && event.getFormattedMessage().contains(badTarget.getInvokeTarget())));
            assertTrue(appender.list.stream().anyMatch(event -> event.getLevel().isGreaterOrEqual(ch.qos.logback.classic.Level.WARN)
                    && event.getFormattedMessage().contains(schedulerFailure.getId().toString())
                    && event.getFormattedMessage().contains(schedulerFailure.getCronExpression())));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }

        verify(scheduler, never()).clear();
        verify(scheduler).scheduleJob(argThat((org.quartz.JobDetail detail) ->
                        detail.getKey().equals(ScheduleUtils.getJobKey(valid.getId(), valid.getJobGroup()))),
                any(org.quartz.Trigger.class));
    }

    @Test
    void save_rejectsInvalidTaskConfiguration() throws Exception {
        JobInfo job = job();
        when(taskFactory.validateTask(job)).thenReturn(false);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.save(job));
        assertTrue(ex.getMessage().contains("任务配置验证失败"), ex.getMessage());
        verify(scheduler, never()).scheduleJob(any(org.quartz.JobDetail.class), any(org.quartz.Trigger.class));
    }

    @Test
    void save_persistsAndSchedulesValidTask() throws Exception {
        JobInfo job = job();
        job.setStatus(1);
        when(taskFactory.getTaskDescription(job)).thenReturn("demo");
        assertTrue(service.save(job));
        assertEquals(0, job.getStatus());
        verify(scheduler).scheduleJob(any(org.quartz.JobDetail.class), any(org.quartz.Trigger.class));
    }

    @Test
    void updateById_persistsAndUpdatesSchedule() throws Exception {
        JobInfo job = job();
        assertTrue(service.updateById(job));
        verify(scheduler).scheduleJob(any(org.quartz.JobDetail.class), any(org.quartz.Trigger.class));
    }

    @Test
    void removeById_deletesPersistedJobAndSchedule() throws Exception {
        JobInfo job = job();
        when(mapper.selectOneById(job.getId())).thenReturn(job);
        assertTrue(service.removeById(job.getId()));
        verify(scheduler).deleteJob(ScheduleUtils.getJobKey(job.getId(), job.getJobGroup()));
    }

    @Test
    void pauseAndResumeJob_updateStatusAndDelegateToScheduler() throws Exception {
        JobInfo job = job();
        service.pauseJob(job);
        assertEquals(1, job.getStatus());
        verify(scheduler).pauseJob(ScheduleUtils.getJobKey(job.getId(), job.getJobGroup()));

        service.resumeJob(job);
        assertEquals(0, job.getStatus());
        verify(scheduler).resumeJob(ScheduleUtils.getJobKey(job.getId(), job.getJobGroup()));
    }

    @Test
    void run_delegatesWithPersistedJob() throws Exception {
        JobInfo job = job();
        when(mapper.selectOneById(job.getId())).thenReturn(job);
        service.run(job);
        verify(scheduler).triggerJob(
                org.mockito.ArgumentMatchers.eq(eqKey(job)), any(org.quartz.JobDataMap.class));
    }

    private org.quartz.JobKey eqKey(JobInfo job) {
        return ScheduleUtils.getJobKey(job.getId(), job.getJobGroup());
    }

    @Test
    void changeStatus_ignoresMissingJobAndRoutesPauseResume() throws Exception {
        JobInfo request = job();
        when(mapper.selectOneById(request.getId())).thenReturn(null);
        service.changeStatus(request);
        verify(scheduler, never()).pauseJob(any(org.quartz.JobKey.class));

        JobInfo persisted = job();
        persisted.setId(request.getId());
        persisted.setStatus(0);
        when(mapper.selectOneById(persisted.getId())).thenReturn(persisted);
        request.setStatus(1);
        service.changeStatus(request);
        assertEquals(1, persisted.getStatus());
        verify(scheduler).pauseJob(any(org.quartz.JobKey.class));

        request.setStatus(0);
        service.changeStatus(request);
        assertEquals(0, persisted.getStatus());
        verify(scheduler).resumeJob(any(org.quartz.JobKey.class));
    }
}
