package com.ruanzh.sys.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.sys.service.SysOperationLogService;
import com.ruanzh.util.IpUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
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
        LoginAccountContext.clear();
        MDC.clear();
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

    // ---------- §5 审计三列：auth_type / api_key / trace_id ----------

    @Test
    void auditColumns_webRequest_authTypeWeb_apiKeyNull_traceIdFromMdc() throws Throwable {
        MDC.put(com.ruanzh.web.domain.Result.TRACE_ID_KEY, "trace-web-123");
        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{}, "noParamsMethod");
        when(joinPoint.proceed()).thenReturn(null);

        aspect.around(joinPoint, annotation("noParamsMethod"));

        SysOperationLog log = capturedLog();
        assertEquals("web", log.getAuthType(), "web 请求（无 AUTH_TYPE 属性）记 web");
        assertNull(log.getApiKey(), "web 请求 api_key 为 NULL");
        assertEquals("trace-web-123", log.getTraceId(), "trace_id 取 MDC traceId");
    }

    @Test
    void auditColumns_apiKeyRequest_authTypeApikey_apiKeyPublic_operatorFromSnapshot() throws Throwable {
        MDC.put(com.ruanzh.web.domain.Result.TRACE_ID_KEY, "trace-apikey-456");
        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_PUBLIC, "pk_8f3a1b2c");
        LoginAccount account = new LoginAccount();
        account.setId(java.util.UUID.randomUUID());
        account.setLoginName("agent-bot");
        account.setNickname("Agent Bot");
        // API Key 请求：LoginAccountContextInterceptor 已按快照 bind（不建 Sa-Token 会话）
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));

        ProceedingJoinPoint joinPoint = joinPoint(new Object[]{}, "noParamsMethod");
        when(joinPoint.proceed()).thenReturn(null);
        try (org.mockito.MockedStatic<StpUtil> stp = org.mockito.Mockito.mockStatic(StpUtil.class)) {
            aspect.around(joinPoint, annotation("noParamsMethod"));
            stp.verifyNoInteractions(); // 快照优先：不得调用 StpUtil
        }

        SysOperationLog log = capturedLog();
        assertEquals("apikey", log.getAuthType());
        assertEquals("pk_8f3a1b2c", log.getApiKey());
        assertEquals("trace-apikey-456", log.getTraceId());
        assertEquals(account.getId(), log.getOperatorId(), "操作人优先读快照");
        assertEquals("Agent Bot", log.getOperatorName());
    }

    @Test
    void auditColumns_emailLoginRecordsWeb_deviceMappingDefaultToWeb() throws Throwable {
        // §5：email 登录与普通登录共用 doFinishLogin，统一记 web（AUTH_TYPE 属性不存在 → Sa device 映射）
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_PUBLIC, "pk_should_be_ignored_for_web");
        try (org.mockito.MockedStatic<StpUtil> stp = org.mockito.Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginDevice).thenReturn("default");
            com.ruanzh.common.LoginAccount webAccount = new com.ruanzh.common.LoginAccount();
            webAccount.setId(java.util.UUID.randomUUID());
            webAccount.setLoginName("user-web");
            LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, webAccount));
            ProceedingJoinPoint joinPoint = joinPoint(new Object[]{}, "noParamsMethod");
            when(joinPoint.proceed()).thenReturn(null);
            aspect.around(joinPoint, annotation("noParamsMethod"));
        }
        SysOperationLog log = capturedLog();
        assertEquals("web", log.getAuthType(), "device default 映射 web");
        assertNull(log.getApiKey(), "非 apikey 认证 api_key 恒 NULL");
        assertNotNull(log.getOperatorId());
        assertEquals("user-web", log.getOperatorName());
    }

    @Test
    void auditColumns_nonWebDevice_mapsAsIs_andAnonymousSnapshot() throws Throwable {
        try (org.mockito.MockedStatic<StpUtil> stp = org.mockito.Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginDevice).thenReturn("app");
            ProceedingJoinPoint joinPoint = joinPoint(new Object[]{}, "noParamsMethod");
            when(joinPoint.proceed()).thenReturn(null);
            aspect.around(joinPoint, annotation("noParamsMethod"));
        }
        SysOperationLog log = capturedLog();
        assertEquals("app", log.getAuthType(), "非 web device 原样小写记录");
        assertNull(log.getTraceId(), "MDC 无 traceId 时 trace_id 为 null");
        assertEquals("匿名", log.getOperatorName(), "无快照且未登录 → 匿名");

        // 匿名快照（web 未登录）：操作人走快照「匿名」，不读会话；AUTH_TYPE 无属性时仍按 device 映射（canonical device 为空 → web）
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        ProceedingJoinPoint anon = joinPoint(new Object[]{}, "noParamsMethod");
        when(anon.proceed()).thenReturn(null);
        try (org.mockito.MockedStatic<StpUtil> stp = org.mockito.Mockito.mockStatic(StpUtil.class)) {
            aspect.around(anon, annotation("noParamsMethod"));
        }
        ArgumentCaptor<SysOperationLog> anonCaptor = ArgumentCaptor.forClass(SysOperationLog.class);
        org.mockito.Mockito.verify(operationLogService, org.mockito.Mockito.times(2)).saveAsync(anonCaptor.capture());
        SysOperationLog anonLog = anonCaptor.getAllValues().get(1);
        assertEquals("匿名", anonLog.getOperatorName());
        assertEquals("web", anonLog.getAuthType(), "匿名 web 默认记 web");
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
