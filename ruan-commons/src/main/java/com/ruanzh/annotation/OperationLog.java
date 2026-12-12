package com.ruanzh.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作审计日志标记注解。
 *
 * <p>标记在 Controller（或 Service）方法上，由 {@code OperationLogAspect} 拦截并记录一次操作审计：
 * 操作人、业务模块、动作、描述、请求方法/URL、IP、脱敏后的请求参数、执行耗时、成功/失败状态与异常简要信息。
 * 日志先于业务异常落库，业务异常会原样抛出，切面自身异常只记录 error 日志，绝不影响业务。</p>
 *
 * <p>只描述"要记录什么"，不引入任何权限码，避免触碰权限码契约。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {

    /**
     * 业务模块，例如"账号管理"、"角色管理"。
     */
    String module() default "";

    /**
     * 操作动作，例如"创建"、"修改"、"删除"、"导出"。
     */
    String action() default "";

    /**
     * 操作描述，用于补充说明本次操作的目的。
     */
    String description() default "";

    /**
     * 是否记录请求参数。敏感字段（password/token/code 等）会由脱敏工具统一掩码。
     */
    boolean recordParams() default true;
}
