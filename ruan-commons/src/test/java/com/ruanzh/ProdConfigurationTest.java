package com.ruanzh;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 生产配置基线：邮件 Mock 默认关闭、邮箱凭据只走环境变量、不设默认 profile。
 *
 * @author ruanzh
 * @since 1.0
 */
class ProdConfigurationTest {

    @Test
    void prodEmailMockDefaultsToFalse() throws IOException {
        PropertySource<?> source = source("application-prod.yml");
        ConfigurableEnvironment env = new StandardEnvironment();
        env.getPropertySources().addFirst(source);

        assertEquals("false", env.getProperty("app.email.mock-enabled"));
        assertNotNull(source.getProperty("spring.mail.host"));
    }

    @Test
    void devFrontendUrlPointsToFrontendPortNotBackendHost() throws IOException {
        PropertySource<?> source = source("application-dev.yml");
        // 原始值是占位符形式（默认值 http://localhost:3000，可用 APP_FRONTEND_URL 覆盖）；
        // 前端 dev 端口 3000、后端 8000，app.host 的 8080 谁都不是 → 激活链接必须用前端 origin
        assertEquals("${APP_FRONTEND_URL:http://localhost:3000}", source.getProperty("app.frontend-url"));
    }

    @Test
    void prodSensitivePropertiesUseRequiredPlaceholders() throws IOException {
        PropertySource<?> source = source("application-prod.yml");
        assertRequired(source, "spring.datasource.url", "DB_URL");
        assertRequired(source, "spring.datasource.password", "DB_PASSWORD");
        assertRequired(source, "spring.data.redis.host", "REDIS_HOST");
        assertRequired(source, "spring.data.redis.password", "REDIS_PASSWORD");
        assertRequired(source, "spring.mail.host", "MAIL_HOST");
        assertRequired(source, "spring.mail.username", "MAIL_USERNAME");
        assertRequired(source, "spring.mail.password", "MAIL_PASSWORD");
        assertRequired(source, "app.host", "APP_HOST");
        assertRequired(source, "app.frontend-url", "APP_FRONTEND_URL");
        assertRequired(source, "app.bootstrap-admin.password", "BOOTSTRAP_ADMIN_PASSWORD");
    }

    @Test
    void prodSensitivePropertiesHaveNoWeakDefaults() throws IOException {
        ConfigurableEnvironment env = new StandardEnvironment();
        env.getPropertySources().addFirst(source("application-prod.yml"));

        assertFalse(env.getProperty("spring.datasource.password").contains("your_password"));
        assertFalse(env.getProperty("spring.datasource.url").contains("localhost"));
        assertFalse(env.getProperty("spring.data.redis.host").contains("localhost"));
        assertFalse(env.getProperty("app.host").contains("your-domain"));
        assertFalse(env.getProperty("app.frontend-url").contains("your-domain"));
    }

    @Test
    void prodHasNoHardcodedLocalhostOrPlaceholderDomain() throws IOException {
        PropertySource<?> source = source("application-prod.yml");
        for (String key : List.of("spring.datasource.url", "spring.data.redis.host", "app.host",
                "app.frontend-url", "spring.mail.host")) {
            Object value = source.getProperty(key);
            assertNotNull(value, key);
            assertFalse(value.toString().contains("localhost"), key);
            assertFalse(value.toString().contains("your-domain"), key);
        }
    }

    private static void assertRequired(PropertySource<?> source, String key, String envName) {
        assertEquals("${" + envName + ":?" + envName + " is required for prod}", source.getProperty(key));
    }

    @Test
    void noDefaultProfileIsDeclared() throws IOException {
        assertNull(source("application.yml").getProperty("spring.profiles.active"));
    }

    private static PropertySource<?> source(String name) throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load(name, new FileSystemResource(locate(name)));
        assertEquals(1, sources.size());
        return sources.get(0);
    }

    /** 配置文件在 ruan-starter 模块，测试可能从仓库根或任一模块目录启动。 */
    private static Path locate(String name) {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 5 && dir != null; i++) {
            Path candidate = dir.resolve("ruan-starter/src/main/resources").resolve(name);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未找到配置文件: " + name);
    }
}
