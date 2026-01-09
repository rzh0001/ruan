package com.ruanzh.base;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.web.domain.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 控制器基类
 * 提供通用的控制器功能和工具方法
 *
 * @author ruanzh
 * @since 1.0
 */
public class BaseController {

    protected final Logger logger = LoggerFactory.getLogger(this.getClass());

    /**
     * 获取当前请求对象
     *
     * @return HttpServletRequest
     */
    protected HttpServletRequest getRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }

    /**
     * 获取当前响应对象
     *
     * @return HttpServletResponse
     */
    protected HttpServletResponse getResponse() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getResponse() : null;
    }

    /**
     * 获取当前登录用户ID
     *
     * @return 用户ID，未登录返回null
     */
    protected Long getCurrentUserId() {
        if (StpUtil.isLogin()) {
            return StpUtil.getLoginIdAsLong();
        }
        return null;
    }

    /**
     * 检查当前用户是否已登录
     *
     * @return true-已登录，false-未登录
     */
    protected boolean isLogin() {
        return StpUtil.isLogin();
    }

    /**
     * 获取客户端IP地址
     *
     * @return IP地址
     */
    protected String getClientIp() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return "unknown";
        }

        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 处理多个IP的情况，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }

    /**
     * 获取用户代理信息
     *
     * @return User-Agent字符串
     */
    protected String getUserAgent() {
        HttpServletRequest request = getRequest();
        return request != null ? request.getHeader("User-Agent") : "";
    }

    /**
     * 成功响应（无数据）
     *
     * @return Result
     */
    protected <T> Result<T> success() {
        return Result.success();
    }

    /**
     * 成功响应（带数据）
     *
     * @param data 响应数据
     * @return Result
     */
    protected <T> Result<T> success(T data) {
        return Result.success(data);
    }

    /**
     * 成功响应（带消息和数据）
     *
     * @param message 响应消息
     * @param data    响应数据
     * @return Result
     */
    protected <T> Result<T> success(String message,
                                    T data) {
        return Result.success(message, data);
    }

    /**
     * 错误响应
     *
     * @param message 错误消息
     * @return Result
     */
    protected <T> Result<T> error(String message) {
        return Result.error(message);
    }

    /**
     * 错误响应（带错误码）
     *
     * @param code    错误码
     * @param message 错误消息
     * @return Result
     */
    protected <T> Result<T> error(int code,
                                  String message) {
        return Result.error(code, message);
    }

    /**
     * 参数验证失败响应
     *
     * @param message 验证失败消息
     * @return Result
     */
    protected <T> Result<T> validateError(String message) {
        return Result.error(400, "参数验证失败: " + message);
    }

    /**
     * 权限不足响应
     *
     * @return Result
     */
    protected <T> Result<T> forbidden() {
        return Result.error(403, "权限不足");
    }

    /**
     * 权限不足响应（带消息）
     *
     * @param message 权限不足消息
     * @return Result
     */
    protected <T> Result<T> forbidden(String message) {
        return Result.error(403, message);
    }

    /**
     * 未登录响应
     *
     * @return Result
     */
    protected <T> Result<T> unauthorized() {
        return Result.error(401, "用户未登录");
    }

    /**
     * 资源不存在响应
     *
     * @param resource 资源名称
     * @return Result
     */
    protected <T> Result<T> notFound(String resource) {
        return Result.error(404, resource + "不存在");
    }

    /**
     * 记录操作日志
     *
     * @param operation 操作名称
     * @param details   操作详情
     */
    protected void logOperation(String operation,
                                String details) {
        Long userId = getCurrentUserId();
        String ip = getClientIp();
        logger.info("用户操作 - 用户ID: {}, IP: {}, 操作: {}, 详情: {}",
                userId, ip, operation, details);
    }

    /**
     * 记录操作日志（简化版）
     *
     * @param operation 操作名称
     */
    protected void logOperation(String operation) {
        logOperation(operation, "");
    }
}
