package com.ruanzh.job.task;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.job.service.JobLogService;
import com.ruanzh.job.util.AbstractQuartzJob;
import com.ruanzh.job.util.ScheduleConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobKey;
import org.quartz.impl.JobDetailImpl;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 示例任务作为真实 Quartz Job 的可执行性与日志落库行为。 */
@ExtendWith(MockitoExtension.class)
class SampleLogTaskTest {

    @Mock
    private JobInfoService jobInfoService;

    @Mock
    private JobLogService jobLogService;

    @Mock
    private JobExecutionContext context;

    private MockedStatic<SpringUtil> springUtil;

    @BeforeEach
    void setUp() {
        springUtil = mockStatic(SpringUtil.class);
        springUtil.when(() -> SpringUtil.getBean(JobInfoService.class)).thenReturn(jobInfoService);
        springUtil.when(() -> SpringUtil.getBean(JobLogService.class)).thenReturn(jobLogService);
    }

    @AfterEach
    void tearDown() {
        springUtil.close();
    }

    private JobInfo job(UUID id) {
        JobInfo job = new JobInfo();
        job.setId(id);
        job.setJobName("示例日志任务");
        job.setJobGroup("system");
        job.setInvokeTarget("sampleLogTask");
        job.setStatus(0);
        job.setConcurrent(1);
        return job;
    }

    @Test
    void sampleTaskIsSpringBeanWithDisallowConcurrentExecution() {
        assertTrue(AbstractQuartzJob.class.isAssignableFrom(SampleLogTask.class));
        org.springframework.stereotype.Component component =
                SampleLogTask.class.getAnnotation(org.springframework.stereotype.Component.class);
        assertNotNull(component);
        assertEquals("sampleLogTask", component.value());
        assertNotNull(SampleLogTask.class.getAnnotation(DisallowConcurrentExecution.class));
    }

    @Test
    void execute_writesSuccessJobLog() {
        UUID id = UUID.randomUUID();
        JobInfo job = job(id);
        when(jobInfoService.getById(id)).thenReturn(job);

        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_ID, id);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);

        new SampleLogTask().execute(context);

        ArgumentCaptor<JobLog> logCaptor = ArgumentCaptor.forClass(JobLog.class);
        verify(jobLogService).saveAsync(logCaptor.capture());
        JobLog saved = logCaptor.getValue();
        assertEquals("示例日志任务", saved.getJobName());
        assertEquals(0, saved.getStatus());
        assertNotNull(saved.getStartTime());
        assertNotNull(saved.getStopTime());
        assertFalse(saved.getStopTime().isBefore(saved.getStartTime()));
    }
}
