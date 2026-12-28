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
 * platform profile 必填配置防呆。
 *
 * <p>Spring 的 {@code ${VAR:}} 只支持默认值语法（不支持 Bash 的 {@code :?} 报错语法），
 * 因此在启动期显式检查数据源、Redis 与出厂超管初始口令是否已注入，缺失即 fail-fast，
 * 避免空 URL / 公开占位字面量被当作有效配置启动。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
@Profile("platform")
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class PlatformConfigurationGuard implements ApplicationRunner {

    private static final List<String> REQUIRED_PROPERTIES = List.of(
            "spring.datasource.url",
            "spring.datasource.password",
            "spring.data.redis.host",
            "spring.data.redis.password",
            "app.bootstrap-admin.password");

    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = REQUIRED_PROPERTIES.stream()
                .filter(key -> !StringUtils.hasText(environment.getProperty(key)))
                .toList();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "platform profile 缺少必填配置（请通过 DB_URL/SPRING_DATASOURCE_URL、DB_PASSWORD、"
                            + "REDIS_HOST/SPRING_DATA_REDIS_HOST、REDIS_PASSWORD、BOOTSTRAP_ADMIN_PASSWORD 注入）: "
                            + missing);
        }
    }
}
