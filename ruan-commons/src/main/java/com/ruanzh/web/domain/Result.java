package com.ruanzh.web.domain;

import com.ruanzh.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 统一返回结果封装类
 *
 * @param <T> 数据类型
 * @author ruanzh
 * @since 2025-10-16
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "统一返回结果")
public class Result<T> {

    /**
     * 链路追踪编号常量：MDC、响应头与响应体统一使用此键名。
     *
     * @author ruanzh
     * @since 1.0
     */
    public static final String TRACE_ID_KEY = "traceId";


    /**
     * 状态码
     */
    @Schema(description = "状态码：200-成功，其他-失败", example = "200")
    private Integer code;
    
    /**
     * 返回消息
     */
    @Schema(description = "返回消息", example = "操作成功")
    private String message;
    
    /**
     * 返回数据
     */
    @Schema(description = "返回数据")
    private T data;
    
    /**
     * 时间戳
     */
    @Schema(description = "时间戳")
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    /**
     * 链路追踪编号，由全局响应包装器从 MDC 注入；未开启链路追踪时可为空。
     */
    @Schema(description = "链路追踪编号")
    private String traceId;

    /**
     * 成功返回（无数据）
     */
    public static <T> Result<T> success() {
        return Result.<T>builder()
                     .code(ErrorCode.SUCCESS.getCode())
                     .message("操作成功")
                     .build();
    }

    /**
     * 成功返回（有数据）
     */
    public static <T> Result<T> success(T data) {
        return Result.<T>builder()
                     .code(ErrorCode.SUCCESS.getCode())
                     .message("操作成功")
                     .data(data)
                     .build();
    }

    /**
     * 成功返回（自定义消息）
     */
    public static <T> Result<T> success(String message,
                                        T data) {
        return Result.<T>builder()
                     .code(ErrorCode.SUCCESS.getCode())
                     .message(message)
                     .data(data)
                     .build();
    }

    /**
     * 失败返回（默认消息）
     */
    public static <T> Result<T> error() {
        return Result.<T>builder()
                     .code(ErrorCode.INTERNAL_SERVER_ERROR.getCode())
                     .message(ErrorCode.INTERNAL_SERVER_ERROR.getMessage())
                     .build();
    }

    /**
     * 失败返回（自定义消息）
     */
    public static <T> Result<T> error(String message) {
        return Result.<T>builder()
                     .code(ErrorCode.INTERNAL_SERVER_ERROR.getCode())
                     .message(message)
                     .build();
    }

    /**
     * 失败返回（自定义状态码和消息）
     */
    public static <T> Result<T> error(Integer code,
                                      String message) {
        return Result.<T>builder()
                     .code(code)
                     .message(message)
                     .build();
    }

    public static <T> Result<T> error(ErrorCode errorCode) {
        return error(errorCode.getCode(), errorCode.getMessage());
    }
}
