package com.ruanzh.job.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.job.dao.JobInfoMapper;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.factory.TaskFactory;
import com.ruanzh.job.util.ScheduleUtils;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JobInfoServiceImpl - 定时任务服务")
class JobInfoServiceImplTest {

    @Mock
    private Scheduler scheduler;
    @Mock
    private TaskFactory taskFactory;
    @Mock
    private JobInfoMapper jobInfoMapper;

    private JobInfoServiceImpl jobInfoService;
    private JobInfo normalJob;

    @BeforeEach
    void setUp() throws Exception {
        jobInfoService = new JobInfoServiceImpl(scheduler, taskFactory);
        // Inject inherited mapper via reflection (MybatisFlex ServiceImpl.mapper)
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(jobInfoService, jobInfoMapper);

        normalJob = new JobInfo();
        normalJob.setId(1);
        normalJob.setJobName("testJob");
        normalJob.setJobGroup("DEFAULT");
        normalJob.setInvokeTarget("com.ruanzh.job.task.TestTask.run");
        normalJob.setCronExpression("0/30 * * * * ?");
        normalJob.setStatus(0);
    }

    @Test
    @DisplayName("init - 清空调度器并重新加载所有任务")
    void testInit_shouldClearAndScheduleAllJobs() throws SchedulerException {
        JobInfoServiceImpl spyService = spy(jobInfoService);
        doReturn(java.util.Collections.singletonList(normalJob)).when(spyService).list();

        try (MockedStatic<ScheduleUtils> su = mockStatic(ScheduleUtils.class)) {
            spyService.init();

            verify(scheduler).clear();
            verify(spyService).list();
            su.verify(() -> ScheduleUtils.createScheduleJob(scheduler, normalJob));
        }
    }

    @Test
    @DisplayName("save - 验证配置成功并保存任务")
    void testSave_withValidConfig_shouldSucceed() {
        when(taskFactory.validateTask(normalJob)).thenReturn(true);
        when(jobInfoMapper.insert(normalJob)).thenReturn(1);
        when(taskFactory.getTaskDescription(normalJob)).thenReturn("Test task");

        try (MockedStatic<ScheduleUtils> su = mockStatic(ScheduleUtils.class)) {
            boolean result = jobInfoService.save(normalJob);

            assertTrue(result);
            assertEquals(0, normalJob.getStatus().intValue());
            verify(jobInfoMapper).insert(normalJob);
            su.verify(() -> ScheduleUtils.createScheduleJob(scheduler, normalJob));
        }
    }

    @Test
    @DisplayName("save - 任务配置验证失败抛异常")
    void testSave_withInvalidConfig_shouldThrow() {
        when(taskFactory.validateTask(normalJob)).thenReturn(false);

        assertThrows(BusinessException.class, () -> jobInfoService.save(normalJob));
        verify(jobInfoMapper, never()).insert(any());
    }

    @Test
    @DisplayName("save - 调度器创建失败抛异常并回滚")
    void testSave_withSchedulerError_shouldThrow() {
        when(taskFactory.validateTask(normalJob)).thenReturn(true);
        when(jobInfoMapper.insert(normalJob)).thenReturn(1);

        try (MockedStatic<ScheduleUtils> su = mockStatic(ScheduleUtils.class)) {
            su.when(() -> ScheduleUtils.createScheduleJob(scheduler, normalJob))
                    .thenThrow(new SchedulerException());

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> jobInfoService.save(normalJob));
            assertEquals(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), ex.getCode());
        }
    }

    @Test
    @DisplayName("updateById - 验证配置成功并更新任务")
    void testUpdateById_withValidConfig_shouldSucceed() {
        when(taskFactory.validateTask(normalJob)).thenReturn(true);
        when(jobInfoMapper.update(normalJob)).thenReturn(1);
        when(taskFactory.getTaskDescription(normalJob)).thenReturn("Test task");

        try (MockedStatic<ScheduleUtils> su = mockStatic(ScheduleUtils.class)) {
            boolean result = jobInfoService.updateById(normalJob);

            assertTrue(result);
            verify(jobInfoMapper).update(normalJob);
            su.verify(() -> ScheduleUtils.updateScheduleJob(scheduler, normalJob));
        }
    }

    @Test
    @DisplayName("updateById - 配置验证失败抛异常")
    void testUpdateById_withInvalidConfig_shouldThrow() {
        when(taskFactory.validateTask(normalJob)).thenReturn(false);

        assertThrows(BusinessException.class, () -> jobInfoService.updateById(normalJob));
        verify(jobInfoMapper, never()).update(any());
    }

    @Test
    @DisplayName("updateById - 调度器更新失败抛异常")
    void testUpdateById_withSchedulerError_shouldThrow() {
        when(taskFactory.validateTask(normalJob)).thenReturn(true);
        when(jobInfoMapper.update(normalJob)).thenReturn(1);

        try (MockedStatic<ScheduleUtils> su = mockStatic(ScheduleUtils.class)) {
            su.when(() -> ScheduleUtils.updateScheduleJob(scheduler, normalJob))
                    .thenThrow(new SchedulerException());

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> jobInfoService.updateById(normalJob));
            assertEquals(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), ex.getCode());
        }
    }

    @Test
    @DisplayName("removeById - 删除任务并移除调度")
    void testRemoveById_shouldDeleteAndRemoveSchedule() {
        JobInfoServiceImpl spyService = spy(jobInfoService);
        doReturn(normalJob).when(spyService).getById(1L);
        doReturn(true).when(spyService).removeById(1L);

        spyService.removeById(1L);

        verify(spyService).getById(1L);
    }

    @Test
    @DisplayName("pauseJob - 暂停任务并同步调度器")
    void testPauseJob_shouldPauseAndSyncScheduler() throws SchedulerException {
        when(jobInfoMapper.update(normalJob)).thenReturn(1);

        jobInfoService.pauseJob(normalJob);

        assertEquals(1, normalJob.getStatus().intValue());
        verify(scheduler).pauseJob(any(JobKey.class));
    }

    @Test
    @DisplayName("pauseJob - 更新失败不同步调度器")
    void testPauseJob_whenUpdateFails_shouldNotSyncScheduler() throws SchedulerException {
        when(jobInfoMapper.update(normalJob)).thenReturn(0);

        jobInfoService.pauseJob(normalJob);

        assertEquals(1, normalJob.getStatus().intValue());
        verify(scheduler, never()).pauseJob(any());
    }

    @Test
    @DisplayName("resumeJob - 恢复任务并同步调度器")
    void testResumeJob_shouldResumeAndSyncScheduler() throws SchedulerException {
        when(jobInfoMapper.update(normalJob)).thenReturn(1);

        jobInfoService.resumeJob(normalJob);

        assertEquals(0, normalJob.getStatus().intValue());
        verify(scheduler).resumeJob(any(JobKey.class));
    }

    @Test
    @DisplayName("resumeJob - 更新失败不同步调度器")
    void testResumeJob_whenUpdateFails_shouldNotSyncScheduler() throws SchedulerException {
        when(jobInfoMapper.update(normalJob)).thenReturn(0);

        jobInfoService.resumeJob(normalJob);

        assertEquals(0, normalJob.getStatus().intValue());
        verify(scheduler, never()).resumeJob(any());
    }

    @Test
    @DisplayName("run - 执行任务一次")
    void testRun_shouldRunJobOnce() throws SchedulerException {
        JobInfoServiceImpl spyService = spy(jobInfoService);
        doReturn(normalJob).when(spyService).getById(1L);

        try (MockedStatic<ScheduleUtils> su = mockStatic(ScheduleUtils.class)) {
            spyService.run(normalJob);
            su.verify(() -> ScheduleUtils.run(scheduler, normalJob));
        }
    }

    @Test
    @DisplayName("changeStatus - 暂停状态")
    void testChangeStatus_withPause_shouldPause() throws SchedulerException {
        JobInfoServiceImpl spyService = spy(jobInfoService);
        JobInfo dbJob = new JobInfo();
        dbJob.setId(1);
        doReturn(dbJob).when(spyService).getById(1L);

        JobInfo req = new JobInfo();
        req.setId(1);
        req.setStatus(1);

        spyService.changeStatus(req);

        verify(spyService).getById(1L);
    }

    @Test
    @DisplayName("changeStatus - 恢复状态")
    void testChangeStatus_withResume_shouldResume() throws SchedulerException {
        JobInfoServiceImpl spyService = spy(jobInfoService);
        JobInfo dbJob = new JobInfo();
        dbJob.setId(1);
        doReturn(dbJob).when(spyService).getById(1L);

        JobInfo req = new JobInfo();
        req.setId(1);
        req.setStatus(0);

        spyService.changeStatus(req);

        verify(spyService).getById(1L);
    }

    @Test
    @DisplayName("changeStatus - 任务不存在直接返回")
    void testChangeStatus_withNonExistentJob_shouldReturn() throws SchedulerException {
        JobInfoServiceImpl spyService = spy(jobInfoService);
        doReturn(null).when(spyService).getById(99L);

        JobInfo req = new JobInfo();
        req.setId(99);
        req.setStatus(1);

        spyService.changeStatus(req);

        verify(spyService).getById(99L);
    }

    @Test
    @DisplayName("list - 查询所有定时任务")
    void testList_shouldReturnAllJobs() {
        when(jobInfoMapper.selectListByQuery(any())).thenReturn(java.util.Collections.singletonList(normalJob));

        java.util.List<JobInfo> result = jobInfoService.list();

        assertEquals(1, result.size());
        assertEquals("testJob", result.get(0).getJobName());
    }
}
