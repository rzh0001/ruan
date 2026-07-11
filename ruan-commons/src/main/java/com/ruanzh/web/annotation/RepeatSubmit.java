package com.ruanzh.web.annotation;

import java.lang.annotation.*;

/**
 * 防重复提交注解
 * <p>
 * 标记在 Controller 方法上，防止用户在短时间内重复提交同一请求。
 * 基于请求 URI + 已登录用户 ID + 请求体哈希生成唯一键，
 * 在指定时间内相同的请求会被拦截并返回错误提示。
 * </p>
 *
 * <pre>{@code
 * @PostMapping("/create")
 * @RepeatSubmit(value = 3, message = "请勿重复提交")
 * public Result<Void> create(@RequestBody CreateReq req) { ... }
 * }</pre>
 *
 * @author ruanzh
 * @since 1.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RepeatSubmit {

    /**
     * 锁定时间（秒）
     * <p>同一个请求在此时间内重复提交会被拦截，默认 3 秒。</p>
     */
    long value() default 3;

    /**
     * 提示消息
     */
    String message() default "请勿重复提交";
}
