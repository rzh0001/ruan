package com.ruanzh;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.util.PropertyPlaceholderHelper;
import org.springframework.core.io.FileSystemResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 平台/独立测试部署 profile 配置基线：数据源与 Redis 必须环境变量注入，
 * 非 prod 以允许 V2 bot 种子在全新 schema 中加载；禁止硬编码主机或通配 CORS。
 */
class PlatformConfigurationTest {

    @Test
    void platformDatasourceAndRedisRequireEnvInjection() throws IOException {
        PropertySource<?> platform = source("application-platform.yml");

        assertEquals("${DB_URL:${SPRING_DATASOURCE_URL:}}",
                platform.getProperty("spring.datasource.url"));
        assertEquals("${DB_PASSWORD:${SPRING_DATASOURCE_PASSWORD:}}",
                platform.getProperty("spring.datasource.password"));
        assertEquals("${REDIS_HOST:${SPRING_DATA_REDIS_HOST:}}",
                platform.getProperty("spring.data.redis.host"));
        assertEquals("${REDIS_PASSWORD:${SPRING_DATA_REDIS_PASSWORD:}}",
                platform.getProperty("spring.data.redis.password"));
        assertEquals("${BOOTSTRAP_ADMIN_PASSWORD:}",
                platform.getProperty("app.bootstrap-admin.password"));
        assertFalse(Files.readString(locate("application-platform.yml")).contains(":?"),
                "Spring 占位符不支持 Bash ${VAR:?} 语法，必填校验由 PlatformConfigurationGuard 执行");
    }

    @Test
    void platformHasNoHardcodedHostOrWildcardCors() throws IOException {
        PropertySource<?> platform = source("application-platform.yml");
        for (String key : List.of("spring.datasource.url", "spring.data.redis.host")) {
            Object value = platform.getProperty(key);
            assertNotNull(value, key);
            assertFalse(value.toString().contains("127.0.0.1"), key + " 不得硬编码本地地址");
            assertFalse(value.toString().contains("localhost"), key + " 不得硬编码本地地址");
        }
        assertEquals("false", String.valueOf(platform.getProperty("app.register.auto-activate")));
        Object origins = platform.getProperty("app.cors.allowed-origins[0]");
        Object rawOrigins = platform.getProperty("app.cors.allowed-origins");
        assertFalse(origins == null ? "*".equals(String.valueOf(rawOrigins).trim())
                : "*".equals(String.valueOf(origins).trim()), "禁止通配 CORS 来源");
    }

    @Test
    void platformIsNonProdWithSafeFlywayAndMockMail() throws IOException {
        PropertySource<?> platform = source("application-platform.yml");
        assertEquals("false", String.valueOf(platform.getProperty("spring.flyway.baseline-on-migrate")));
        assertEquals("true", String.valueOf(platform.getProperty("spring.flyway.clean-disabled")));
        assertEquals("true", String.valueOf(platform.getProperty("app.email.mock-enabled")));
        assertEquals("classpath:db/migration", platform.getProperty("spring.flyway.locations"));
    }

    @Test
    void platformPlaceholdersResolveRealEnvValuesAndEmptyWhenMissing() throws IOException {
        PropertySource<?> platform = source("application-platform.yml");
        PropertyPlaceholderHelper helper = new PropertyPlaceholderHelper("${", "}", ":", null, true);
        String urlTemplate = String.valueOf(platform.getProperty("spring.datasource.url"));
        String adminTemplate = String.valueOf(platform.getProperty("app.bootstrap-admin.password"));

        assertEquals("jdbc:mysql://db:3306/ruan_test_applayout",
                helper.replacePlaceholders(urlTemplate, key -> Map.of("DB_URL", "jdbc:mysql://db:3306/ruan_test_applayout").get(key)));
        assertEquals("jdbc:mysql://db:3306/ruan_test_applayout",
                helper.replacePlaceholders(urlTemplate,
                        key -> Map.of("SPRING_DATASOURCE_URL", "jdbc:mysql://db:3306/ruan_test_applayout").get(key)));
        assertEquals("", helper.replacePlaceholders(urlTemplate, key -> null),
                "缺 DB_URL 与 SPRING_DATASOURCE_URL 时必须解析为空字符串并由 guard fail-fast，不得落地字面量");
        assertEquals("VerifyAdmin123!",
                helper.replacePlaceholders(adminTemplate, key -> Map.of("BOOTSTRAP_ADMIN_PASSWORD", "VerifyAdmin123!").get(key)));
        assertEquals("", helper.replacePlaceholders(adminTemplate, key -> null),
                "缺 BOOTSTRAP_ADMIN_PASSWORD 时必须解析为空字符串，不得写入公开占位字面量");
    }

    @Test
    void devDatasourceUrlIsEnvInjectable() throws IOException {
        String raw = Files.readString(locate("application-dev.yml"));
        assertTrue(raw.contains("${DB_URL:${SPRING_DATASOURCE_URL:"),
                "dev profile 数据源 URL 必须支持环境变量注入，避免容器部署被硬编码 127.0.0.1 锁死");
        assertTrue(raw.contains("${REDIS_HOST:${SPRING_DATA_REDIS_HOST:"),
                "dev profile Redis host 必须支持环境变量注入");
    }

    private static PropertySource<?> source(String name) throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load(name, new FileSystemResource(locate(name)));
        assertEquals(1, sources.size());
        return sources.get(0);
    }

    private static Path locate(String name) {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 10 && dir != null; i++) {
            Path candidate = dir.resolve("ruan-starter/src/main/resources").resolve(name);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未找到配置文件: " + name);
    }
}
