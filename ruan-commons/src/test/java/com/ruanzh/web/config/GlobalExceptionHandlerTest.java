package com.ruanzh.web.config;

import cn.dev33.satoken.exception.DisableServiceException;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.mybatisflex.core.exception.MybatisFlexException;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * {@link GlobalExceptionHandler} 各类异常到统一 {@link Result} 的映射行为。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private void mockUri() {
        when(request.getRequestURI()).thenReturn("/api/test");
    }

    @Test
    void notLoginException_mapsAllTypesToSpecificMessages() {
        NotLoginException e = mock(NotLoginException.class);
        when(e.getType()).thenReturn(
                NotLoginException.NOT_TOKEN,
                NotLoginException.INVALID_TOKEN,
                NotLoginException.TOKEN_TIMEOUT,
                NotLoginException.BE_REPLACED,
                NotLoginException.KICK_OUT,
                "UNKNOWN_TYPE");

        assertEquals("未提供登录凭证", handler.notLoginException(e).getMessage());
        assertEquals("登录凭证无效", handler.notLoginException(e).getMessage());
        assertEquals("登录已过期，请重新登录", handler.notLoginException(e).getMessage());
        assertEquals("账号已在其他地方登录", handler.notLoginException(e).getMessage());
        assertEquals("账号已被强制下线", handler.notLoginException(e).getMessage());
        Result<Object> fallback = handler.notLoginException(e);
        assertEquals(401, fallback.getCode());
        assertEquals("用户未登录", fallback.getMessage());
    }

    @Test
    void notPermissionAndNotRoleAndDisableService() {
        mockUri();
        NotPermissionException permission = mock(NotPermissionException.class);
        when(permission.getMessage()).thenReturn("user:delete");
        Result<Object> r1 = handler.handleNotPermission(permission, request);
        assertEquals(403, r1.getCode());
        assertEquals("无操作权限: user:delete", r1.getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        NotRoleException role = mock(NotRoleException.class);
        when(role.getMessage()).thenReturn("ROLE_ADMIN");
        Result<Object> r2 = handler.handleNotRole(role, request);
        assertEquals("无访问角色: ROLE_ADMIN", r2.getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        DisableServiceException disabled = mock(DisableServiceException.class);
        Result<Object> r3 = handler.handleDisableService(disabled, request);
        assertEquals(403, r3.getCode());
        assertEquals("账号已被封禁", r3.getMessage());
    }

    @Test
    void noResourceFound() {
        Result<Object> result = handler.handleNoResourceFoundException(mock(NoResourceFoundException.class));
        assertEquals(404, result.getCode());
        assertEquals("资源不存在", result.getMessage());
    }

    @Test
    void httpMessageNotReadable_mapsKnownAndGenericMessages() {
        mockUri();
        HttpMessageNotReadableException e = mock(HttpMessageNotReadableException.class);
        when(e.getMessage()).thenReturn("Required request body is missing");
        assertEquals("请求体不能为空", handler.handleHttpMessageNotReadable(e, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getMessage()).thenReturn("JSON parse error: unexpected token");
        assertEquals("JSON格式错误", handler.handleHttpMessageNotReadable(e, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getMessage()).thenReturn("other issue");
        Result<Object> result = handler.handleHttpMessageNotReadable(e, request);
        assertEquals(400, result.getCode());
        assertEquals("请求体格式错误或缺失", result.getMessage());
    }

    @Test
    void methodArgumentNotValid_joinsFieldMessages() {
        mockUri();
        MethodArgumentNotValidException e = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(e.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("obj", "name", "不能为空"),
                new FieldError("obj", "age", "必须为正")));

        Result<Object> result = handler.handleMethodArgumentNotValid(e, request);
        assertEquals(400, result.getCode());
        assertEquals("name: 不能为空; age: 必须为正", result.getMessage());
    }

    @Test
    void bindException_joinsDefaultMessages() {
        mockUri();
        BindException e = mock(BindException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(e.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("obj", "name", "名称非法"),
                new FieldError("obj", "code", "编码非法")));

        Result<Object> result = handler.handleBindException(e, request);
        assertEquals("名称非法; 编码非法", result.getMessage());
    }

    @Test
    void constraintViolation_joinsPropertyMessages() {
        mockUri();
        jakarta.validation.ConstraintViolationException e =
                mock(jakarta.validation.ConstraintViolationException.class);
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("name");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("不能为空");
        when(e.getConstraintViolations()).thenReturn(Set.of(violation));

        Result<Object> result = handler.handleConstraintViolation(e, request);
        assertEquals(400, result.getCode());
        assertEquals("name: 不能为空", result.getMessage());
    }

    @Test
    void mybatisFlexException_optimisticLockAndGeneric() {
        mockUri();
        MybatisFlexException e = mock(MybatisFlexException.class);
        when(e.getMessage()).thenReturn("乐观锁异常");
        Result<Object> locked = handler.handleMybatisFlexException(e, request);
        assertEquals(409, locked.getCode());
        assertEquals("数据已被其他用户修改，请刷新后重试", locked.getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getMessage()).thenReturn("SQL 语法错误 near 'sys_account'");
        Result<Object> generic = handler.handleMybatisFlexException(e, request);
        assertEquals("数据库操作失败", generic.getMessage());
        assertFalse(generic.getMessage().contains("SQL"), "对外不得回显 SQL 等内部细节");
        assertFalse(generic.getMessage().contains("sys_account"), "对外不得回显表名");
    }

    @Test
    void genericMybatisAndIllegalArgument_detailOnlyInLogsWithStackTrace() {
        mockUri();
        Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            MybatisFlexException db = mock(MybatisFlexException.class);
            when(db.getMessage()).thenReturn("SELECT * FROM sys_account WHERE x = 'secret'");
            Result<Object> dbResult = handler.handleMybatisFlexException(db, request);
            assertEquals("数据库操作失败", dbResult.getMessage());
            assertTrue(appender.list.stream().anyMatch(ev -> ev.getThrowableProxy() != null
                            && ev.getThrowableProxy().getMessage() != null
                            && ev.getThrowableProxy().getMessage().contains("sys_account")),
                    "数据库异常细节必须带堆栈进日志");

            Result<Object> argResult = handler.handleIllegalArgument(
                    new IllegalArgumentException("Column 'secret_col' cannot be null"), request);
            assertEquals("请求参数不合法", argResult.getMessage());
            assertTrue(appender.list.stream().anyMatch(ev -> ev.getThrowableProxy() != null
                            && ev.getFormattedMessage().contains("secret_col")),
                    "IllegalArgumentException 细节必须带堆栈进日志");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void businessException_usesExceptionCode() {
        mockUri();
        org.springframework.http.ResponseEntity<Result<Object>> response = handler.handleBusinessException(
                new BusinessException(ErrorCode.DATA_NOT_FOUND, "记录不存在"), request);
        assertEquals(404, response.getStatusCode().value(), "DATA_NOT_FOUND(2001) 按语义返回 HTTP 404");
        assertEquals(2001, response.getBody().getCode());
        assertEquals("记录不存在", response.getBody().getMessage());
    }

    @Test
    void businessException_httpStatusMatchesStandardCodes_andLegacyCodesKeepBusinessCode() {
        mockUri();
        assertEquals(400, businessResponse(new BusinessException(ErrorCode.BAD_REQUEST, "参数错误")).getStatusCode().value());
        assertEquals(401, businessResponse(new BusinessException(ErrorCode.UNAUTHORIZED, "未登录")).getStatusCode().value());
        assertEquals(403, businessResponse(new BusinessException(ErrorCode.FORBIDDEN, "无权限")).getStatusCode().value());
        assertEquals(404, businessResponse(new BusinessException(ErrorCode.NOT_FOUND, "不存在")).getStatusCode().value());
        assertEquals(409, businessResponse(new BusinessException(ErrorCode.CONFLICT, "冲突")).getStatusCode().value());
        assertEquals(422, businessResponse(new BusinessException(422, "语义错误")).getStatusCode().value());

        org.springframework.http.ResponseEntity<Result<Object>> repeat =
                businessResponse(new BusinessException(ErrorCode.REPEAT_REQUEST, "请勿重复提交"));
        assertEquals(409, repeat.getStatusCode().value(), "4009 重复提交按冲突返回 HTTP 409");
        assertEquals(4009, repeat.getBody().getCode(), "响应体保留原业务码 4009");

        org.springframework.http.ResponseEntity<Result<Object>> legacyNotFound =
                businessResponse(new BusinessException(ErrorCode.DATA_NOT_FOUND, "数据不存在"));
        assertEquals(404, legacyNotFound.getStatusCode().value());
        assertEquals(2001, legacyNotFound.getBody().getCode());

        assertEquals(404, businessResponse(new BusinessException(ErrorCode.USER_NOT_EXIST, "用户不存在")).getStatusCode().value());
        assertEquals(409, businessResponse(new BusinessException(ErrorCode.USER_EXISTS, "用户已存在")).getStatusCode().value());
        assertEquals(400, businessResponse(new BusinessException(ErrorCode.INVALID_PASSWORD, "密码错误")).getStatusCode().value());
        assertEquals(401, businessResponse(new BusinessException(ErrorCode.TOKEN_EXPIRED, "Token已过期")).getStatusCode().value());
        assertEquals(403, businessResponse(new BusinessException(ErrorCode.PERMISSION_DENIED, "权限不足")).getStatusCode().value());
        assertEquals(403, businessResponse(new BusinessException(ErrorCode.USER_BLOCKED, "用户已被禁用")).getStatusCode().value());
        assertEquals(409, businessResponse(new BusinessException(ErrorCode.DATA_EXISTS, "数据已存在")).getStatusCode().value());
        assertEquals(400, businessResponse(new BusinessException(ErrorCode.DATA_INVALID, "数据格式错误")).getStatusCode().value());
        assertEquals(400, businessResponse(new BusinessException(9999, "未知业务码")).getStatusCode().value(),
                "未登记的非 HTTP 业务码按 400 返回，不再返回 HTTP 200");
    }

    private org.springframework.http.ResponseEntity<Result<Object>> businessResponse(BusinessException e) {
        return handler.handleBusinessException(e, request);
    }

    @Test
    void businessException_503_returnsHttp503_toMatchAuthInterceptorContract() {
        mockUri();
        // 小项 3：Key 管理契约的依赖不可用（BusinessException(503)）与认证拦截器的 HTTP 503 统一
        org.springframework.http.ResponseEntity<Result<Object>> response = handler.handleBusinessException(
                new BusinessException(503, "吊销黑名单写入失败，操作未生效"), request);
        assertEquals(503, response.getStatusCode().value(), "503 业务异常必须返回 HTTP 503");
        assertEquals(503, response.getBody().getCode());
        assertEquals("吊销黑名单写入失败，操作未生效", response.getBody().getMessage());
    }

    @Test
    void missingServletRequestPart_returns400WithWarnOnly() {
        Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            mockUri();
            Result<Object> result = handler.handleMissingServletRequestPart(
                    new MissingServletRequestPartException("file"), request);
            assertEquals(400, result.getCode());
            assertEquals("缺少必填参数: file", result.getMessage());
            assertTrue(appender.list.stream().noneMatch(ev -> ev.getLevel() == Level.ERROR),
                    "参数异常不应打印 ERROR 日志");
            assertTrue(appender.list.stream().noneMatch(ev -> ev.getThrowableProxy() != null),
                    "参数异常不应打印全栈");
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void multipartException_returns400WithoutRawMessage() {
        mockUri();
        Result<Object> result = handler.handleMultipartException(
                new MultipartException("Current request is not a multipart request"), request);
        assertEquals(400, result.getCode());
        assertEquals("文件上传请求格式错误，请使用 multipart/form-data 并携带文件", result.getMessage());
        assertFalse(result.getMessage().contains("Current request"));
    }

    @Test
    void maxUploadSizeExceeded_returns413Not400() throws Exception {
        mockUri();
        Result<Object> result = handler.handleMaxUploadSizeExceeded(
                new MaxUploadSizeExceededException(1024L), request);
        assertEquals(413, result.getCode());
        assertEquals("上传文件超出大小限制", result.getMessage());
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE,
                GlobalExceptionHandler.class.getMethod("handleMaxUploadSizeExceeded",
                        MaxUploadSizeExceededException.class, HttpServletRequest.class)
                        .getAnnotation(org.springframework.web.bind.annotation.ResponseStatus.class).value());
    }

    @Test
    void methodArgumentTypeMismatch_returns400OnlyParameterName() {
        mockUri();
        MethodArgumentTypeMismatchException e = new MethodArgumentTypeMismatchException(
                "not-a-uuid", java.util.UUID.class, "id", null, new IllegalArgumentException("bad uuid"));
        Result<Object> result = handler.handleMethodArgumentTypeMismatch(e, request);
        assertEquals(400, result.getCode());
        assertEquals("参数格式不正确: id", result.getMessage());
        assertFalse(result.getMessage().contains("not-a-uuid"), "不得回显非法原值");
    }

    @Test
    void dataIntegrityViolation_parsesSqlErrors() {
        mockUri();
        DataIntegrityViolationException e = mock(DataIntegrityViolationException.class);

        when(e.getRootCause()).thenReturn(
                new SQLIntegrityConstraintViolationException("Duplicate entry 'alice' for key 'uk_name'"));
        assertEquals("数据已存在: alice", handler.handleDataIntegrityViolation(e, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getRootCause()).thenReturn(new SQLIntegrityConstraintViolationException(
                "Cannot delete or update a parent row: a foreign key constraint fails"));
        assertEquals("数据存在关联,无法删除或修改", handler.handleDataIntegrityViolation(e, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getRootCause()).thenReturn(new SQLIntegrityConstraintViolationException("Column cannot be null"));
        assertEquals("必填字段不能为空", handler.handleDataIntegrityViolation(e, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getRootCause()).thenReturn(new SQLIntegrityConstraintViolationException("check constraint failed"));
        assertEquals("数据约束违反", handler.handleDataIntegrityViolation(e, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(e.getRootCause()).thenReturn(new IllegalStateException("unknown"));
        Result<Object> fallback = handler.handleDataIntegrityViolation(e, request);
        assertEquals(409, fallback.getCode());
        assertEquals("数据操作失败", fallback.getMessage());
    }

    @Test
    void dataIntegrityViolation_malformedDuplicateEntry_fallsBack() {
        mockUri();
        DataIntegrityViolationException e = mock(DataIntegrityViolationException.class);
        when(e.getRootCause()).thenReturn(
                new SQLIntegrityConstraintViolationException("Duplicate entry for key"));
        assertEquals("数据已存在,请勿重复添加", handler.handleDataIntegrityViolation(e, request).getMessage());
    }

    @Test
    void noHandlerFoundAndMethodNotSupported() {
        mockUri();
        NoHandlerFoundException missing = mock(NoHandlerFoundException.class);
        when(missing.getHttpMethod()).thenReturn("GET");
        when(missing.getRequestURL()).thenReturn("/missing");
        Result<Object> r1 = handler.handleNoHandlerFound(missing, request);
        assertEquals(404, r1.getCode());
        assertEquals("接口不存在", r1.getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        when(request.getMethod()).thenReturn("PATCH");
        HttpRequestMethodNotSupportedException method = mock(HttpRequestMethodNotSupportedException.class);
        when(method.getMethod()).thenReturn("PATCH");
        when(method.getSupportedMethods()).thenReturn(new String[]{"GET", "POST"});
        Result<Object> r2 = handler.handleHttpRequestMethodNotSupported(method, request);
        assertEquals(405, r2.getCode());
        assertEquals("请求方法 PATCH 不支持，请使用 GET, POST", r2.getMessage());
    }

    @Test
    void missingParameterAndNotWritableAndIllegalArgument() {
        mockUri();
        MissingServletRequestParameterException missing = mock(MissingServletRequestParameterException.class);
        when(missing.getParameterName()).thenReturn("id");
        when(missing.getParameterType()).thenReturn("Long");
        assertEquals("缺少必填参数: id (Long)",
                handler.handleMissingServletRequestParameter(missing, request).getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        HttpMessageNotWritableException notWritable = mock(HttpMessageNotWritableException.class);
        Result<Object> r2 = handler.handleHttpMessageNotWritable(notWritable, request);
        assertEquals(500, r2.getCode());
        assertEquals("响应数据格式错误", r2.getMessage());

        when(request.getRequestURI()).thenReturn("/api/test");
        Result<Object> r3 = handler.handleIllegalArgument(
                new IllegalArgumentException("Column 'secret_col' cannot be null"), request);
        assertEquals(400, r3.getCode());
        assertEquals("请求参数不合法", r3.getMessage());
        assertFalse(r3.getMessage().contains("secret_col"), "对外不得回显异常原始细节");
    }

    @Test
    void globalException_fallsBackToBusyMessage() {
        mockUri();
        Result<Object> result = handler.handleGlobalException(new RuntimeException("boom"), request);
        assertEquals(500, result.getCode());
        assertEquals("系统繁忙，请稍后再试", result.getMessage());
    }
}
