package com.ruanzh.web.config;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.exception.DisableServiceException;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import com.mybatisflex.core.exception.MybatisFlexException;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.stream.Collectors;

/**
 * GlobalExceptionHandler 全局异常处理器
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotLoginException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Object> notLoginException(NotLoginException e) {
        log.warn("用户未登录或token已过期: {}", e.getMessage());
        
        // 根据异常类型返回更具体的错误信息
        String message = switch (e.getType()) {
            case NotLoginException.NOT_TOKEN -> "未提供登录凭证";
            case NotLoginException.INVALID_TOKEN -> "登录凭证无效";
            case NotLoginException.TOKEN_TIMEOUT -> "登录已过期，请重新登录";
            case NotLoginException.BE_REPLACED -> "账号已在其他地方登录";
            case NotLoginException.KICK_OUT -> "账号已被强制下线";
            default -> "用户未登录";
        };
        
        return Result.error(ErrorCode.UNAUTHORIZED.getCode(), message);
    }

    /**
     * 处理 API Key 认证/权限异常（{@code ApiKeyAuthException}，由 {@code RequirePermissionInterceptor}
     * 等拦截器在 controller 之前抛出，携带 HTTP 状态码 401/403/413/429/503）。
     *
     * <p>按异常自带状态码写响应体（HTTP 状态码 = {@code Result.code}），避免落入兜底
     * {@code handleGlobalException} 被当作 500；无快照/无权限等 {@code @RequirePermission} 拒绝因此返回 403。</p>
     */
    @ExceptionHandler(ApiKeyAuthException.class)
    public ResponseEntity<Result<Object>> handleApiKeyAuthException(ApiKeyAuthException e,
            HttpServletRequest request) {
        int status = e.getStatus();
        HttpStatus httpStatus = HttpStatus.resolve(status) == null
                ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.valueOf(status);
        log.warn("API Key 认证/权限校验失败: {} {} - status={} message={}",
                request == null ? "-" : request.getMethod(),
                request == null ? "-" : request.getRequestURI(), status, e.getMessage());
        return ResponseEntity.status(httpStatus).body(Result.error(status, e.getMessage()));
    }

    /**
     * 处理无权限异常（@SaCheckPermission 等注解抛出）
     */
    @ExceptionHandler(NotPermissionException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Object> handleNotPermission(NotPermissionException e,
            HttpServletRequest request) {
        log.warn("无权访问: {} - {}", request.getRequestURI(), e.getMessage());
        return Result.error(ErrorCode.FORBIDDEN.getCode(), "无操作权限: " + e.getMessage());
    }

    /**
     * 处理无角色异常（@SaCheckRole 等注解抛出）
     */
    @ExceptionHandler(NotRoleException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Object> handleNotRole(NotRoleException e,
            HttpServletRequest request) {
        log.warn("无角色访问: {} - {}", request.getRequestURI(), e.getMessage());
        return Result.error(ErrorCode.FORBIDDEN.getCode(), "无访问角色: " + e.getMessage());
    }

    /**
     * 处理账号封禁异常
     */
    @ExceptionHandler(DisableServiceException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Object> handleDisableService(DisableServiceException e,
            HttpServletRequest request) {
        log.warn("账号已封禁: {} - {}", request.getRequestURI(), e.getMessage());
        return Result.error(ErrorCode.FORBIDDEN.getCode(), "账号已被封禁");
    }

    /**
     * 处理无效资源访问
     */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<Object> handleNoResourceFoundException(NoResourceFoundException e) {
        return Result.error(ErrorCode.NOT_FOUND);
    }

    /**
     * 处理请求体缺失或格式错误异常
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpServletRequest request) {
        String message = "请求体格式错误或缺失";
        
        // 更具体的错误信息
        if (e.getMessage().contains("Required request body is missing")) {
            message = "请求体不能为空";
        } else if (e.getMessage().contains("JSON parse error")) {
            message = "JSON格式错误";
        }
        
        log.warn("请求体解析失败: {} - {}", request.getRequestURI(), message);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理参数验证异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpServletRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("参数验证失败: {}", message);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理参数绑定异常
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleBindException(BindException e,
            HttpServletRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));

        log.warn("参数绑定失败: {}", message);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理约束违反异常
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleConstraintViolation(ConstraintViolationException e,
            HttpServletRequest request) {
        String message = e.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));

        log.warn("约束违反: {}", message);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理MyBatis-Flex异常（包括乐观锁异常）
     *
     * <p>对外只返回通用文案，不暴露 SQL/表名/字段等内部细节；完整异常与堆栈只进日志。</p>
     */
    @ExceptionHandler(MybatisFlexException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Result<Object> handleMybatisFlexException(MybatisFlexException e,
            HttpServletRequest request) {
        String message = "数据操作失败";
        
        // 处理乐观锁异常
        if (e.getMessage() != null && e.getMessage().contains("乐观锁")) {
            message = "数据已被其他用户修改，请刷新后重试";
            log.warn("乐观锁冲突: {}", e.getMessage());
        } 
        // 处理其他MyBatis-Flex异常：对外统一「数据库操作失败」，内部细节（含 SQL/表名）只记日志
        else {
            message = "数据库操作失败";
            log.error("MyBatis-Flex异常: {} - {}", request == null ? "" : request.getRequestURI(), message, e);
        }
        
        return Result.error(ErrorCode.CONFLICT.getCode(), message);
    }

    /**
     * 处理业务异常。
     *
     * <p><b>HTTP 状态与业务码统一</b>：标准 4xx/5xx 业务码直接作为 HTTP 状态码返回；
     * 历史非 HTTP 业务码按语义映射（1001/2001→404、1002/2002/4009→409、1003/2003→400、
     * 1004→401、1005/1006→403），body 仍保留原业务码 {@code Result{code, message}}。
     * 例如 {@code BusinessException(ErrorCode.NOT_FOUND)} 返回 HTTP 404 + body.code=404，
     * {@code BusinessException(ErrorCode.CONFLICT)} 返回 HTTP 409 + body.code=409，
     * {@code BusinessException(ErrorCode.REPEAT_REQUEST)} 返回 HTTP 409 + body.code=4009，
     * {@code BusinessException(503, ...)} 返回 HTTP 503 + body.code=503。</p>
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Object>> handleBusinessException(BusinessException e,
            HttpServletRequest request) {
        log.warn("业务异常: {}", e.getMessage());
        log.debug("业务异常: ", e);
        Result<Object> body = Result.error(e.getCode(), e.getMessage());
        return ResponseEntity.status(resolveBusinessHttpStatus(e.getCode())).body(body);
    }

    /**
     * 业务码 → HTTP 状态码（标准 4xx/5xx 直接映射，历史业务码按语义映射）。
     *
     * @param code 业务码（可空）
     * @return 非 2xx 的 HTTP 状态
     */
    static HttpStatus resolveBusinessHttpStatus(Integer code) {
        if (code == null) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        HttpStatus standard = HttpStatus.resolve(code);
        if (standard != null && standard.isError()) {
            return standard;
        }
        return switch (code) {
            case 1001 -> HttpStatus.NOT_FOUND;
            case 1002 -> HttpStatus.CONFLICT;
            case 1003 -> HttpStatus.BAD_REQUEST;
            case 1004 -> HttpStatus.UNAUTHORIZED;
            case 1005, 1006 -> HttpStatus.FORBIDDEN;
            case 2001 -> HttpStatus.NOT_FOUND;
            case 2002 -> HttpStatus.CONFLICT;
            case 2003 -> HttpStatus.BAD_REQUEST;
            case 4009 -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
    }

    /**
     * 处理数据完整性违反异常(唯一键冲突、外键约束等)
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Result<Object> handleDataIntegrityViolation(DataIntegrityViolationException e,
            HttpServletRequest request) {
        String message = "数据操作失败";

        // 获取根异常
        Throwable rootCause = e.getRootCause();

        if (rootCause instanceof SQLIntegrityConstraintViolationException) {
            SQLIntegrityConstraintViolationException sqlEx = (SQLIntegrityConstraintViolationException) rootCause;
            String sqlMessage = sqlEx.getMessage();

            // 解析唯一键冲突
            if (sqlMessage.contains("Duplicate entry")) {
                message = parseUniqueKeyError(sqlMessage);
            }
            // 解析外键约束
            else if (sqlMessage.contains("foreign key constraint")) {
                message = "数据存在关联,无法删除或修改";
            }
            // 解析非空约束
            else if (sqlMessage.contains("cannot be null")) {
                message = "必填字段不能为空";
            } else {
                message = "数据约束违反";
            }
        }

        log.warn("数据完整性违反: {}", message);
        log.debug("数据完整性违反详情: ", e);
        return Result.error(ErrorCode.CONFLICT.getCode(), message);
    }

    /**
     * 解析唯一键冲突错误信息
     */
    private String parseUniqueKeyError(String sqlMessage) {
        // 示例: Duplicate entry 'xxx' for key 'table_name.uk_xxx'
        try {
            // 提取重复的值
            int entryStart = sqlMessage.indexOf("'") + 1;
            int entryEnd = sqlMessage.indexOf("'", entryStart);
            String duplicateValue = sqlMessage.substring(entryStart, entryEnd);

            return "数据已存在: " + duplicateValue;
        } catch (Exception ex) {
            return "数据已存在,请勿重复添加";
        }
    }

    /**
     * 处理404异常
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<Object> handleNoHandlerFound(NoHandlerFoundException e,
            HttpServletRequest request) {
        log.warn("接口不存在: {} {}", e.getHttpMethod(), e.getRequestURL());
        return Result.error(ErrorCode.NOT_FOUND.getCode(), "接口不存在");
    }

    /**
     * 处理请求方法不支持异常（405）
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public Result<Object> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
            HttpServletRequest request) {
        String message = String.format("请求方法 %s 不支持，请使用 %s", e.getMethod(),
                String.join(", ", e.getSupportedMethods()));
        log.warn("请求方法不支持: {} {} - {}", request.getMethod(), request.getRequestURI(), message);
        return Result.error(HttpStatus.METHOD_NOT_ALLOWED.value(), message);
    }

    /**
     * 处理缺少必填请求参数异常
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException e,
            HttpServletRequest request) {
        String message = String.format("缺少必填参数: %s (%s)", e.getParameterName(), e.getParameterType());
        log.warn("缺少请求参数: {} - {}", request.getRequestURI(), message);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理缺少 multipart 请求 part 异常（如上传接口缺 file 文件参数）。
     *
     * <p>统一返回 HTTP 400 + {@code Result{code:400}}，不进入兜底 500 分支、不打印 ERROR 堆栈。</p>
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleMissingServletRequestPart(MissingServletRequestPartException e,
            HttpServletRequest request) {
        String partName = e.getRequestPartName();
        String message = String.format("缺少必填参数: %s",
                partName == null || partName.isBlank() ? "文件" : partName);
        log.warn("缺少请求体参数: {} - {}", request == null ? "" : request.getRequestURI(), message);
        log.debug("缺少请求体参数详情: ", e);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理上传文件超出大小限制异常（{@link MaxUploadSizeExceededException} 是
     * {@link MultipartException} 子类，作为更具体的异常类型优先匹配，避免被误判为 400 格式错误）。
     *
     * <p>返回 HTTP 413 + {@code Result{code:413}}，仅 warn 日志、不打印 ERROR 全栈。</p>
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public Result<Object> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e,
            HttpServletRequest request) {
        log.warn("上传文件超出大小限制: {}", request == null ? "" : request.getRequestURI());
        log.debug("上传文件超出大小限制详情: ", e);
        return Result.error(HttpStatus.PAYLOAD_TOO_LARGE.value(), "上传文件超出大小限制");
    }

    /**
     * 处理 multipart 请求解析异常（如请求不是 multipart/form-data）。
     *
     * <p>返回 HTTP 400 + {@code Result{code:400}}，不把客户端请求格式问题记成服务端 ERROR 堆栈。</p>
     */
    @ExceptionHandler(MultipartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleMultipartException(MultipartException e,
            HttpServletRequest request) {
        log.warn("文件上传请求解析失败: {} - {}",
                request == null ? "" : request.getRequestURI(), e.getClass().getSimpleName());
        log.debug("文件上传请求解析失败详情: ", e);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), "文件上传请求格式错误，请使用 multipart/form-data 并携带文件");
    }

    /**
     * 处理路径/查询参数类型转换异常（如 UUID 路径参数格式非法）。
     *
     * <p>返回 HTTP 400 + {@code Result{code:400}}，只回显参数名，不回显非法原值，不打印 ERROR 堆栈。</p>
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException e,
            HttpServletRequest request) {
        String name = e.getName() == null || e.getName().isBlank() ? "参数" : e.getName();
        String message = "参数格式不正确: " + name;
        log.warn("请求参数类型不匹配: {} - {}",
                request == null ? "" : request.getRequestURI(), message);
        log.debug("请求参数类型不匹配详情: ", e);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), message);
    }

    /**
     * 处理响应序列化异常
     */
    @ExceptionHandler(HttpMessageNotWritableException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleHttpMessageNotWritable(HttpMessageNotWritableException e,
            HttpServletRequest request) {
        log.error("响应序列化失败: {} - {}", request.getRequestURI(), e.getMessage());
        return Result.error(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), "响应数据格式错误");
    }

    /**
     * 处理参数非法异常。
     *
     * <p>对外统一返回通用文案，不直接回显 {@code e.getMessage()}（可能来自底层库/SQL/框架，含内部细节）；
     * 详细消息与堆栈只进日志。</p>
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Object> handleIllegalArgument(IllegalArgumentException e,
            HttpServletRequest request) {
        log.warn("非法参数: {} - {}", request == null ? "" : request.getRequestURI(), e.getMessage(), e);
        return Result.error(ErrorCode.BAD_REQUEST.getCode(), "请求参数不合法");
    }

    /**
     * 处理其他所有异常
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Object> handleGlobalException(Exception e,
            HttpServletRequest request) {
        log.error("系统异常: ", e);
        return Result.error(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), "系统繁忙，请稍后再试");
    }
}
