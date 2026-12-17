package com.ruanzh.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Quartz 6/7 位 cron 表达式约束：秒 分 时 日 月 周 [年]。
 *
 * @author ruanzh
 * @since 1.0
 */
@Documented
@Constraint(validatedBy = CronExpressionValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCron {

    /** 默认校验失败消息。 */
    String message() default "Cron 表达式格式非法";

    /** 校验分组。 */
    Class<?>[] groups() default {};

    /** 负载。 */
    Class<? extends Payload>[] payload() default {};
}
