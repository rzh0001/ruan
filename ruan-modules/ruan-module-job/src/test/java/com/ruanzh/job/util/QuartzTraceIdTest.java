package com.ruanzh.job.util;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.hutool.extra.spring.SpringUtil;
import com.ruanzh.job.entity.JobInfo;
import com.ruanzh.job.service.JobInfoService;
import com.ruanzh.job.service.JobLogService;
import com.ruanzh.web.config.TraceIdFilter;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.slf4j.MDC;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** Quartz 任务执行期间的 traceId 注入与线程本地清理。 */
@ExtendWith(MockitoExtension.class)
class QuartzTraceIdTest {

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

    private void mockContext(UUID jobId) {
        JobInfo job = new JobInfo();
        job.setId(jobId);
        job.setJobName("traceId任务");
        job.setJobGroup("system");
        job.setInvokeTarget("sampleLogTask");
        when(jobInfoService.getById(jobId)).thenReturn(job);
        JobDataMap dataMap = new JobDataMap();
        dataMap.put(ScheduleConstants.TASK_ID, jobId);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);
    }

    @Test
    void execute_setsTraceIdDuringRunAndClearsAfterSuccess() {
        UUID jobId = UUID.randomUUID();
        mockContext(jobId);
        AtomicReference<String> duringExecution = new AtomicReference<>();

        AbstractQuartzJob job = new AbstractQuartzJob() {
            @Override
            protected void execute() {
                duringExecution.set(MDC.get(TraceIdFilter.TRACE_ID_KEY));
            }

            @Override
            protected String getTaskName() {
                return "traceId测试任务";
            }
        };

        job.execute(context);

        String traceId = duringExecution.get();
        assertNotNull(traceId);
        assertEquals(32, traceId.length());
        assertFalse(traceId.contains("-"));
        assertNull(MDC.get(TraceIdFilter.TRACE_ID_KEY));
        verify(jobLogService).saveAsync(argThat(log -> traceId.equals(log.getTraceId())));
    }

    @Test
    void execute_clearsTraceIdAfterFailure() {
        UUID jobId = UUID.randomUUID();
        mockContext(jobId);

        AbstractQuartzJob job = new AbstractQuartzJob() {
            @Override
            protected void execute() {
                throw new IllegalStateException("模拟任务失败");
            }

            @Override
            protected String getTaskName() {
                return "traceId异常任务";
            }
        };

        assertDoesNotThrow(() -> job.execute(context));
        assertNull(MDC.get(TraceIdFilter.TRACE_ID_KEY));
        verify(jobLogService).saveAsync(argThat(log ->
                log.getStatus() == 1 && log.getTraceId() != null && log.getTraceId().length() == 32));
    }
}
