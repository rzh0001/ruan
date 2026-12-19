package com.ruanzh.web.config;

import org.junit.jupiter.api.Test;
import com.ruanzh.AppProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 连接池/线程池/缓存配置收敛基线：Tomcat 线程与 Hikari 池匹配、Redis 等待有界、未启用虚拟线程。
 */
class PoolAndCacheConfigurationTest {

    @Test
    void tomcatThreadsAreBoundedAndMatchHikariPool() throws IOException {
        PropertySource<?> shared = source("application.yml");
        PropertySource<?> prod = source("application-prod.yml");

        int maxThreads = Integer.parseInt(String.valueOf(shared.getProperty("server.tomcat.threads.max")));
        int minSpare = Integer.parseInt(String.valueOf(shared.getProperty("server.tomcat.threads.min-spare")));
        int prodPool = Integer.parseInt(String.valueOf(prod.getProperty("spring.datasource.hikari.maximum-pool-size")));

        assertEquals(200, maxThreads, "Tomcat 最大线程数应收敛到 200");
        assertEquals(20, minSpare, "Tomcat 最小空闲线程数应随之收敛到 20");
        assertEquals(50, prodPool, "prod Hikari 池应提升到 50");
        // 线程:连接 比例不应超过 5:1（原 800:20 = 40:1，大量线程阻塞在 connection-timeout）
        assertTrue(maxThreads <= prodPool * 5,
                "Tomcat 线程数（" + maxThreads + "）与 prod 连接池（" + prodPool + "）必须匹配");
    }

    @Test
    void prodHikariConnectionTimeoutAndIdleAreConverged() throws IOException {
        PropertySource<?> prod = source("application-prod.yml");
        assertEquals(5000, Integer.parseInt(String.valueOf(prod.getProperty("spring.datasource.hikari.connection-timeout"))),
                "prod 获取连接超时应从 30s 收敛到 5s");
        assertEquals(10, Integer.parseInt(String.valueOf(prod.getProperty("spring.datasource.hikari.minimum-idle"))));
    }

    @Test
    void prodRedisPoolWaitIsBounded() throws IOException {
        PropertySource<?> prod = source("application-prod.yml");
        assertEquals("1500ms", String.valueOf(prod.getProperty("spring.data.redis.lettuce.pool.max-wait")),
                "Redis 连接池 max-wait 不能是 -1ms（无界等待会挂死）");
        assertEquals(50, Integer.parseInt(String.valueOf(prod.getProperty("spring.data.redis.lettuce.pool.max-active"))));
    }

    @Test
    void prodNoLongerUsesCaffeineSpringCacheAutoConfig() throws IOException {
        PropertySource<?> prod = source("application-prod.yml");
        assertNull(prod.getProperty("spring.cache.type"),
                "缓存已统一由 CacheConfig.redisCacheManager 管理，不再声明 spring.cache.type=caffeine");
    }

    @Test
    void testProfileHasNoDeadCaffeineCacheConfig() throws IOException {
        PropertySource<?> test = source("application-test.yml");
        assertNull(test.getProperty("spring.cache.type"),
                "缓存已统一由 CacheConfig.redisCacheManager 管理，test profile 的 spring.cache.type=caffeine 是死配置");
        assertNull(test.getProperty("spring.cache.caffeine.spec"));
    }

    @Test
    void testProfileMockEmailBindsToTrueWithSingleKey() throws IOException {
        // 修复前同一 yml 同时写 mock-enabled:false 与 mockEnabled:true，relaxed binding 后后者把真值覆盖为 true
        String raw = Files.readString(locate("application-test.yml"));
        assertTrue(raw.contains("mock-enabled: true"), "测试环境应显式开启 Mock 邮件");
        assertTrue(!java.util.regex.Pattern.compile("(?m)^\\s*mockEnabled\\s*:")
                .matcher(raw).find(), "不得再出现 camelCase 重复键（relaxed binding 会与 kebab-case 冲突）");

        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().addFirst(source("application-test.yml"));
        AppProperties.Email email = Binder.get(env).bind("app.email", AppProperties.Email.class).get();
        assertTrue(email.isMockEnabled(), "绑定结果应为 true（Mock 邮件服务）");
    }

    @Test
    void virtualThreadsNotGloballyEnabledYet() throws IOException {
        PropertySource<?> shared = source("application.yml");
        Object enabled = shared.getProperty("spring.threads.virtual.enabled");
        assertTrue(enabled == null || "false".equalsIgnoreCase(String.valueOf(enabled)),
                "暂不启用全局虚拟线程（synchronized 锁/第三方库载体线程风险，MinIO 锁后续专项处理）");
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
        throw new IllegalStateException("未找到配置文件: " + name + "（user.dir=" + System.getProperty("user.dir") + "）");
    }
}
