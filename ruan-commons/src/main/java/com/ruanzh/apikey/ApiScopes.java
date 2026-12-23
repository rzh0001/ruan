package com.ruanzh.apikey;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * {@link ApiScope} 的可重复容器注解。
 *
 * @author ruanzh
 * @since 1.0
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiScopes {

    /** 同一 handler 上声明的全部 scope。 */
    ApiScope[] value();
}
