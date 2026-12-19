package com.ruanzh.job.service.impl;

import com.ruanzh.job.dao.JobLogMapper;
import com.ruanzh.job.entity.JobLog;
import com.ruanzh.web.domain.Result;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link JobLogServiceImpl#saveAsync(JobLog)} 行为：异步入口直接落库、失败只记日志不外抛、traceId 透传 MDC。
 */
@ExtendWith(MockitoExtension.class)
class JobLogServiceImplTest {

    @Mock
    private JobLogMapper mapper;

    private JobLogServiceImpl service;

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        service = new JobLogServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        MDC.clear();
        logger = (Logger) LoggerFactory.getLogger(JobLogServiceImpl.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        appender.stop();
        MDC.clear();
    }

    @Test
    void saveAsync_persistsJobLogAndPropagatesTraceIdIntoMdcDuringSave() {
        JobLog jobLog = new JobLog();
        jobLog.setJobName("demoTask");
        jobLog.setTraceId("trace-123");
        AtomicReference<String> mdcDuringInsert = new AtomicReference<>();
        when(mapper.insert(any(JobLog.class))).thenAnswer(inv -> {
            mdcDuringInsert.set(MDC.get(Result.TRACE_ID_KEY));
            return 1;
        });

        service.saveAsync(jobLog);

        verify(mapper).insert(jobLog);
        assertEquals("trace-123", mdcDuringInsert.get(), "异步落库期间 MDC 应带同一 traceId");
        assertNull(MDC.get(Result.TRACE_ID_KEY), "保存结束必须清理异步线程 MDC，避免线程复用串号");
    }

    @Test
    void saveAsync_databaseFailureIsCaughtAndLoggedWithStackTrace() {
        JobLog jobLog = new JobLog();
        jobLog.setJobName("failTask");
        jobLog.setTraceId("trace-err");
        when(mapper.insert(any(JobLog.class))).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> service.saveAsync(jobLog));

        assertTrue(appender.list.stream().anyMatch(event ->
                        event.getFormattedMessage().contains("异步保存任务执行日志失败")
                                && event.getFormattedMessage().contains("failTask")
                                && event.getThrowableProxy() != null),
                "落库失败必须记录带异常堆栈的错误日志");
        assertNull(MDC.get(Result.TRACE_ID_KEY));
    }

    @Test
    void saveAsync_nullAndBlankTraceIdAreSafe() {
        service.saveAsync(null);
        verify(mapper, never()).insert(any());

        JobLog jobLog = new JobLog();
        jobLog.setJobName("noTrace");
        jobLog.setTraceId("  ");
        when(mapper.insert(jobLog)).thenReturn(1);
        service.saveAsync(jobLog);
        verify(mapper).insert(jobLog);
        assertNull(MDC.get(Result.TRACE_ID_KEY));
    }
}
