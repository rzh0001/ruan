package com.ruanzh;

import lombok.Getter;

/**
 * 业务错误码枚举
 * <p>
 * 定义了系统中所有通用的业务错误码，包含 HTTP 状态码映射和业务专用错误码。
 * 所有 Controller 和 Service 层抛出的业务异常应使用此处定义的错误码。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
public enum ErrorCode {

    // 通用错误码
    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "数据冲突：已存在"),
    INTERNAL_SERVER_ERROR(500, "服务器内部错误"),

    // 业务错误码
    USER_NOT_EXIST(1001, "用户不存在"),
    USER_EXISTS(1002, "用户已存在"),
    USER_BLOCKED(1006, "用户已被禁用"),
    INVALID_PASSWORD(1003, "密码错误"),
    TOKEN_EXPIRED(1004, "Token已过期"),
    PERMISSION_DENIED(1005, "权限不足"),

    // 数据错误码
    DATA_NOT_FOUND(2001, "数据不存在"),
    DATA_EXISTS(2002, "数据已存在"),
    DATA_INVALID(2003, "数据格式错误"),

    // 防重复提交（@Idempotent）
    REPEAT_REQUEST(4009, "重复请求，请勿重复提交");

    private final Integer code;
    private final String message;

    ErrorCode(Integer code,
            String message) {
        this.code = code;
        this.message = message;
    }

}
