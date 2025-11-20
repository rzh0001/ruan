package com.ruanzh.web.config;

import cn.dev33.satoken.exception.NotLoginException;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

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
        return Result.error(ErrorCode.UNAUTHORIZED);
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
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Object> handleBusinessException(BusinessException e,
                                                  HttpServletRequest request) {
        log.warn("业务异常: {}", e.getMessage());
        log.debug("业务异常: ", e);
        return Result.error(e.getCode(), e.getMessage());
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
