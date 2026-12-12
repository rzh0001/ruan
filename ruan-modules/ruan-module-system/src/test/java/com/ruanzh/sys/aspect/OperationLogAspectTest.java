package com.ruanzh.sys.aspect;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.service.SysOperationLogService;
import com.ruanzh.util.IpUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 操作审计切面在成功 / 失败 / 自身异常路径下的行为测试。
 */
class OperationLogAspectTest {

    private SysOperationLogService operationLogService;
    private IpUtil ipUtil;
    private OperationLogAspect aspect;
    private MockHttpServletRequest request;

    @OperationLog(module = "账号管理", action = "删除", description = "删除指定账号", recordParams = true)
    void annotatedMethod() {
    }

    @OperationLog(module = "操作审计", action = "清理", recordParams = false)
    void noParamsMethod() {
    }

    @BeforeEach
    void setUp() {
        operationLogService = mock(SysOperationLogService.class);
        ipUtil = mock(IpUtil.class);

        request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/system/account");
        request.setQueryString("id=1");

        when(ipUtil.getRequest()).thenReturn(request);
        when(ipUtil.getIp()).thenReturn("10.0.0.1");

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        aspect = new OperationLogAspect(operationLogService, ipUtil);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private OperationLog annotation(String methodName) throws Exception {
        return OperationLogAspectTest.class.getDeclaredMethod(methodName).getAnnotation(OperationLog.class);
    }

    private ProceedingJoinPoint joinPoint(Object[] args, String methodName) throws Exception {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(args);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(OperationLogAspectTest.class.getDeclaredMethod(methodName));
        when(joinPoint.getSignature()).thenReturn(signature);
        return joinPoint;
    }

    private SysOperationLog capturedLog() {
        ArgumentCaptor<SysOperationLog> captor = ArgumentCaptor.forClass(SysOperationLog.class);
        verify(operationLogService).saveAsync(captor.capture());
        return captor.getValue();
    }

    @Test
    void shouldSaveAuditLogWithMaskedParamsOnSuccess() throws Throwable {
        Map<String, Object> args = new LinkedHashMap<>();
        args.put("username", "alice");
        args.put("password", "s3cret");
        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{args}, "annotatedMethod");
        when(joinPoint.proceed()).thenReturn("ok");

        Object result = aspect.around(joinPoint, annotation("annotatedMethod"));

        assertEquals("ok", result);
        SysOperationLog log = capturedLog();
        assertEquals("账号管理", log.getModule());
        assertEquals("删除", log.getAction());
        assertEquals("删除指定账号", log.getDescription());
        assertEquals("匿名", log.getOperatorName());
        assertNull(log.getOperatorId());
        assertEquals("POST", log.getRequestMethod());
        assertEquals("/api/system/account?id=1", log.getRequestUrl());
        assertEquals("10.0.0.1", log.getIp());
        assertEquals(1, log.getStatus());
        assertNull(log.getErrorInfo());
        assertNotNull(log.getOperationTime());
        assertNotNull(log.getCostMs());
        assertTrue(log.getCostMs() >= 0);
        assertNotNull(log.getParams());
        assertTrue(log.getParams().contains("username=alice"));
        assertTrue(log.getParams().contains("password=" + com.ruanzh.util.SensitiveDataMasker.MASK));
        assertFalse(log.getParams().contains("s3cret"));
    }

    @Test
    void shouldSaveLogThenRethrowOriginalBusinessException() throws Throwable {
        IllegalStateException boom = new IllegalStateException("业务失败");
        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{"arg"}, "annotatedMethod");
        when(joinPoint.proceed()).thenThrow(boom);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> aspect.around(joinPoint, annotation("annotatedMethod")));

        assertSame(boom, thrown);
        SysOperationLog log = capturedLog();
        assertEquals(0, log.getStatus());
        assertNotNull(log.getErrorInfo());
        assertTrue(log.getErrorInfo().contains("IllegalStateException"));
        assertTrue(log.getErrorInfo().contains("业务失败"));
    }

    @Test
    void shouldNotRecordParamsWhenDisabled() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{"secret-value"}, "noParamsMethod");
        when(joinPoint.proceed()).thenReturn(null);

        aspect.around(joinPoint, annotation("noParamsMethod"));

        SysOperationLog log = capturedLog();
        assertEquals("操作审计", log.getModule());
        assertEquals("清理", log.getAction());
        assertNull(log.getParams());
    }

    @Test
    void shouldIgnoreAspectOwnFailureOnSuccessPath() throws Throwable {
        doThrow(new RuntimeException("落库失败")).when(operationLogService).saveAsync(any());
        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{}, "annotatedMethod");
        when(joinPoint.proceed()).thenReturn("business-result");

        Object result = aspect.around(joinPoint, annotation("annotatedMethod"));

        assertEquals("business-result", result);
    }

    @Test
    void shouldNotSwallowBusinessExceptionWhenAuditSaveFails() throws Throwable {
        doThrow(new RuntimeException("落库失败")).when(operationLogService).saveAsync(any());
        IllegalStateException boom = new IllegalStateException("业务异常必须透传");
        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{}, "annotatedMethod");
        when(joinPoint.proceed()).thenThrow(boom);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> aspect.around(joinPoint, annotation("annotatedMethod")));

        assertSame(boom, thrown);
    }
}
