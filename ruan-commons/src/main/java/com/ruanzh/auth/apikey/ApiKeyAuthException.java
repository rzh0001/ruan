package com.ruanzh.auth.apikey;

/**
 * API Key 认证失败异常：携带 HTTP 状态码（401/403/413/429/503），由拦截器统一写出 {@code Result} 响应。
 *
 * @author ruanzh
 * @since 1.0
 */
public class ApiKeyAuthException extends RuntimeException {

    private final int status;

    public ApiKeyAuthException(int status, String message) {
        super(message);
        this.status = status;
    }

    /** HTTP 状态码（也是响应体 Result.code）。 */
    public int getStatus() {
        return status;
    }

    public static ApiKeyAuthException unauthorized(String message) {
        return new ApiKeyAuthException(ApiKeyAuth.CODE_UNAUTHORIZED, message);
    }

    public static ApiKeyAuthException forbidden(String message) {
        return new ApiKeyAuthException(ApiKeyAuth.CODE_FORBIDDEN, message);
    }

    public static ApiKeyAuthException tooManyRequests(String message) {
        return new ApiKeyAuthException(ApiKeyAuth.CODE_TOO_MANY_REQUESTS, message);
    }

    public static ApiKeyAuthException serviceUnavailable(String message) {
        return new ApiKeyAuthException(ApiKeyAuth.CODE_SERVICE_UNAVAILABLE, message);
    }
}
