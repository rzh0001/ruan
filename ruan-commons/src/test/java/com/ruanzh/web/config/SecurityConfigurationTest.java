package com.ruanzh.web.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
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
 * 安全配置基线：CORS 按环境显式白名单（无通配 + 凭证）、可信代理环境变量、禁用 Boot 内置 forwarded headers 改写。
 */
class SecurityConfigurationTest {

    @Test
    void forwardHeadersStrategyIsDisabledSoOnlyTrustedProxyLogicParsesXff() throws IOException {
        PropertySource<?> shared = source("application.yml");
        assertEquals("none", String.valueOf(shared.getProperty("server.forward-headers-strategy")),
                "必须关闭 Boot 内置 forwarded headers 处理，避免绕过可信代理白名单");
    }

    @Test
    void prodCorsOriginsComeFromEnvAndNoWildcard() throws IOException {
        PropertySource<?> prod = source("application-prod.yml");
        assertEquals("${CORS_ALLOWED_ORIGINS:}", prod.getProperty("app.cors.allowed-origins"));
        Object patterns = prod.getProperty("app.cors.allowed-origin-patterns");
        assertTrue(patterns == null, "生产不得配置 CORS origin pattern（避免通配）");
    }

    @Test
    void prodTrustedProxiesComeFromEnv() throws IOException {
        PropertySource<?> prod = source("application-prod.yml");
        assertEquals("${TRUSTED_PROXIES:}", prod.getProperty("app.security.trusted-proxies"));
    }

    @Test
    void devCorsOnlyLocalhostWhitelistAndNoWildcard() throws IOException {
        PropertySource<?> dev = source("application-dev.yml");
        // YamlPropertySourceLoader 会把列表展开为 app.cors.allowed-origin-patterns[0]、[1]...
        List<String> patterns = new java.util.ArrayList<>();
        for (int i = 0; ; i++) {
            Object value = dev.getProperty("app.cors.allowed-origin-patterns[" + i + "]");
            if (value == null) {
                break;
            }
            patterns.add(String.valueOf(value));
        }
        assertFalse(patterns.isEmpty(), "开发环境应配置 localhost 白名单");
        for (String pattern : patterns) {
            assertFalse("*".equals(pattern.trim()), "开发环境也不得使用通配 *");
            assertTrue(pattern.contains("localhost") || pattern.contains("127.0.0.1"),
                    "开发环境白名单只能是 localhost/127.0.0.1: " + pattern);
        }
    }

    @Test
    void noEnvironmentYamlDeclaresWildcardCredentialCors() throws IOException {
        for (String name : List.of("application.yml", "application-dev.yml", "application-prod.yml",
                "application-test.yml", "application-platform.yml")) {
            PropertySource<?> source = source(name);
            Object origins = source.getProperty("app.cors.allowed-origins");
            Object patterns = source.getProperty("app.cors.allowed-origin-patterns");
            for (Object value : new Object[]{origins, patterns}) {
                if (value instanceof String s) {
                    assertFalse("*".equals(s.trim()), name + " 不得配置通配 CORS 来源");
                }
                if (value instanceof List<?> list) {
                    for (Object item : list) {
                        assertFalse("*".equals(String.valueOf(item).trim()), name + " 不得配置通配 CORS 来源");
                    }
                }
            }
        }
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
