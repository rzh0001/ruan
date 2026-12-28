package com.ruanzh.sys.service.biz;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * prod profile 必填配置防呆。
 *
 * <p>Spring 占位符仅支持 {@code ${VAR:}} 默认值语法，不支持 Bash 的 {@code :?} 报错语法；
 * 因此启动期显式校验所有敏感配置已由环境变量注入，缺失即 fail-fast。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
@Profile("prod")
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class ProdConfigurationGuard implements ApplicationRunner {

    private static final List<String> REQUIRED_PROPERTIES = List.of(
            "spring.datasource.url",
            "spring.datasource.password",
            "spring.data.redis.host",
            "spring.data.redis.password",
            "spring.mail.host",
            "spring.mail.username",
            "spring.mail.password",
            "app.host",
            "app.frontend-url",
            "app.bootstrap-admin.password");

    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = REQUIRED_PROPERTIES.stream()
                .filter(key -> !StringUtils.hasText(environment.getProperty(key)))
                .toList();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "prod profile 缺少必填环境变量（DB_URL/DB_PASSWORD/REDIS_HOST/REDIS_PASSWORD/"
                            + "MAIL_HOST/MAIL_USERNAME/MAIL_PASSWORD/APP_HOST/APP_FRONTEND_URL/"
                            + "BOOTSTRAP_ADMIN_PASSWORD）: " + missing);
        }
    }
}
