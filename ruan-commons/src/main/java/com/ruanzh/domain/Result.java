package com.ruanzh.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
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
@SuppressWarnings("unused")
public class Result<T> implements Serializable {

    /**
     * 成功状态码
     */
    public static final Integer SUCCESS_CODE = 200;
    /**
     * 失败状态码
     */
    public static final Integer ERROR_CODE = 500;
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 状态码
     */
    private Integer code;
    /**
     * 返回消息
     */
    private String message;
    /**
     * 返回数据
     */
    private T data;
    /**
     * 时间戳
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime timestamp;
//
//    /**
//     * 成功返回（无数据）
//     */
//    public static <T> Result<T> success() {
//        return new Result<>(SUCCESS_CODE, "操作成功", null, LocalDateTime.now());
//    }
//
//    /**
//     * 成功返回（有数据）
//     */
//    public static <T> Result<T> success(T data) {
//        return new Result<>(SUCCESS_CODE, "操作成功", data, LocalDateTime.now());
//    }
//
//    /**
//     * 成功返回（自定义消息）
//     */
//    public static <T> Result<T> success(String message, T data) {
//        return new Result<>(SUCCESS_CODE, message, data, LocalDateTime.now());
//    }
//
//    /**
//     * 失败返回（默认消息）
//     */
//    public static <T> Result<T> error() {
//        return new Result<>(ERROR_CODE, "操作失败", null, LocalDateTime.now());
//    }
//
//    /**
//     * 失败返回（自定义消息）
//     */
//    public static <T> Result<T> error(String message) {
//        return new Result<>(ERROR_CODE, message, null, LocalDateTime.now());
//    }
//
//    /**
//     * 失败返回（自定义状态码和消息）
//     */
//    public static <T> Result<T> error(Integer code, String message) {
//        return new Result<>(code, message, null, LocalDateTime.now());
//    }
//
//    /**
//     * 失败返回（自定义状态码、消息和数据）
//     */
//    public static <T> Result<T> error(Integer code, String message, T data) {
//        return new Result<>(code, message, data, LocalDateTime.now());
//    }

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return SUCCESS_CODE.equals(this.code);
    }
}
