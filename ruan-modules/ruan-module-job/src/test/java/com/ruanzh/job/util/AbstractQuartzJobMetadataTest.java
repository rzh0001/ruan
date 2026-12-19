package com.ruanzh.job.util;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.job.service.JobLogService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.slf4j.MDC;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AbstractQuartzJob} 任务元数据来源：
 * JobDataMap 中随调度持久化的快照优先（不再每执行一次 getById），快照缺失才回退查库。
 * 同时验证执行结束走异步落日志（saveAsync），traceId 仍固化在 jobLog 对象中。
 */
@ExtendWith(MockitoExtension.class)
class AbstractQuartzJobMetadataTest {

    @Mock
    private JobInfoService jobInfoService;
    @Mock
    private JobLogService jobLogService;
    @Mock
    private JobExecutionContext context;

    private MockedStatic<SpringUtil> springUtil;

    @BeforeEach
    void setUp() {
        MDC.clear();
        springUtil = mockStatic(SpringUtil.class);
        springUtil.when(() -> SpringUtil.getBean(JobInfoService.class)).thenReturn(jobInfoService);
        springUtil.when(() -> SpringUtil.getBean(JobLogService.class)).thenReturn(jobLogService);
    }

    @AfterEach
    void tearDown() {
        springUtil.close();
        MDC.clear();
    }

    @Test
    void execute_usesJobDataMapSnapshotAndSkipsPerExecutionGetById() {
        UUID jobId = UUID.randomUUID();
        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_ID, jobId);
        dataMap.put(ScheduleConstants.JOB_NAME, "快照任务");
        dataMap.put(ScheduleConstants.JOB_GROUP, "system");
        dataMap.put(ScheduleConstants.INVOKE_TARGET, "sampleLogTask");
        dataMap.put(ScheduleConstants.JOB_PARAMS, "a=1");
        when(context.getMergedJobDataMap()).thenReturn(dataMap);

        AtomicReference<String> traceDuringRun = new AtomicReference<>();
        AbstractQuartzJob job = new AbstractQuartzJob() {
            @Override
            protected void execute() {
                traceDuringRun.set(MDC.get(Result.TRACE_ID_KEY));
            }

            @Override
            protected String getTaskName() {
                return "快照元数据任务";
            }
        };
        job.execute(context);

        // 关键：从 JobDataMap 快照解析，不再每次执行查 job_info
        verify(jobInfoService, never()).getById(any());

        ArgumentCaptor<JobLog> captor = ArgumentCaptor.forClass(JobLog.class);
        verify(jobLogService).saveAsync(captor.capture());
        JobLog saved = captor.getValue();
        assertEquals("快照任务", saved.getJobName());
        assertEquals("system", saved.getJobGroup());
        assertEquals("sampleLogTask", saved.getInvokeTarget());
        assertEquals("a=1", saved.getJobParams());
        assertNotNull(saved.getTraceId());
        assertEquals(traceDuringRun.get(), saved.getTraceId(), "traceId 链路保持：MDC -> jobLog.traceId");
        assertNull(MDC.get(Result.TRACE_ID_KEY));
    }

    @Test
    void execute_withoutSnapshot_fallsBackToGetById() {
        UUID jobId = UUID.randomUUID();
        JobInfo dbJob = new JobInfo();
        dbJob.setId(jobId);
        dbJob.setJobName("数据库任务");
        dbJob.setJobGroup("system");
        dbJob.setInvokeTarget("sampleLogTask");
        when(jobInfoService.getById(jobId)).thenReturn(dbJob);

        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_ID, jobId);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);

        AbstractQuartzJob job = new AbstractQuartzJob() {
            @Override
            protected void execute() {
            }

            @Override
            protected String getTaskName() {
                return "回退查询任务";
            }
        };
        job.execute(context);

        verify(jobInfoService).getById(jobId);
        ArgumentCaptor<JobLog> captor = ArgumentCaptor.forClass(JobLog.class);
        verify(jobLogService).saveAsync(captor.capture());
        assertEquals("数据库任务", captor.getValue().getJobName());
    }

    @Test
    void execute_failedTaskStillWritesAsyncLogWithFailureStatus() {
        UUID jobId = UUID.randomUUID();
        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_ID, jobId);
        dataMap.put(ScheduleConstants.JOB_NAME, "失败任务");
        when(context.getMergedJobDataMap()).thenReturn(dataMap);

        AbstractQuartzJob job = new AbstractQuartzJob() {
            @Override
            protected void execute() {
                throw new IllegalStateException("boom");
            }

            @Override
            protected String getTaskName() {
                return "失败任务";
            }
        };
        job.execute(context);

        ArgumentCaptor<JobLog> captor = ArgumentCaptor.forClass(JobLog.class);
        verify(jobLogService).saveAsync(captor.capture());
        assertEquals(1, captor.getValue().getStatus());
        assertEquals("boom", captor.getValue().getExceptionInfo());
        verify(jobInfoService, never()).getById(any());
    }
}
