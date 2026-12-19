package com.ruanzh.web.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * {@link CacheConfig} 装配验证：默认/空结果哨兵缓存的 TTL 抖动区间，以及锁定 writer 让 sync=true 真正生效。
 */
class CacheConfigTest {

    private static CacheManager manager() {
        RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
        CacheManager manager = new CacheConfig().redisCacheManager(connectionFactory, new ObjectMapper());
        // 单元测试直接 new 出来的 CacheManager 没有 Spring 生命周期，手动触发表单初始化（loadCaches 应用 initialCacheConfiguration）
        try {
            ((org.springframework.beans.factory.InitializingBean) manager).afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return manager;
    }

    @Test
    void defaultCache_ttlIsJitteredWithinBasePlus20Percent() {
        CacheManager cm = manager();
        Cache codes = cm.getCache(CacheConfig.CACHE_PERMISSION_CODES);
        assertNotNull(codes);
        RedisCacheConfiguration cfg = ((RedisCache) codes).getCacheConfiguration();
        RedisCacheWriter.TtlFunction ttl = cfg.getTtlFunction();

        long base = CacheTtl.DEFAULT_TTL.toMillis();
        Set<Long> values = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            long ms = ttl.getTimeToLive("k", null).toMillis();
            assertTrue(ms >= base && ms <= base + (long) Math.floor(base * CacheTtl.JITTER_RATIO),
                    "默认 TTL 必须在 [base, base+20%] 内: " + ms);
            values.add(ms);
        }
        assertTrue(values.size() > 1, "TTL 抖动必须生效（不同写入时刻得到不同 TTL），防止同时过期雪崩");
    }

    @Test
    void emptySentinelCache_usesShortJitteredTtl() {
        CacheManager cm = manager();
        Cache empty = cm.getCache(CacheConfig.CACHE_PERMISSION_CODES_EMPTY);
        assertNotNull(empty, "空结果哨兵缓存必须在 CacheConfig 显式配置短 TTL");
        RedisCacheConfiguration cfg = ((RedisCache) empty).getCacheConfiguration();
        RedisCacheWriter.TtlFunction ttl = cfg.getTtlFunction();

        long base = CacheTtl.SHORT_EMPTY_TTL.toMillis();
        for (int i = 0; i < 20; i++) {
            long ms = ttl.getTimeToLive("k", null).toMillis();
            assertTrue(ms >= base && ms <= base + (long) Math.floor(base * CacheTtl.JITTER_RATIO),
                    "空结果哨兵 TTL 必须远短于默认 TTL: " + ms);
            assertTrue(Duration.ofMillis(ms).compareTo(CacheTtl.DEFAULT_TTL) < 0);
        }
    }

    @Test
    void redisCacheManager_usesLockingWriterSoSyncTrueSerializesLoads() throws Exception {
        CacheManager cm = manager();
        RedisCache cache = (RedisCache) cm.getCache(CacheConfig.CACHE_PERMISSION_CODES);
        assertNotNull(cache);
        RedisCacheWriter writer = (RedisCacheWriter) cache.getNativeCache();

        Method isLocking = writer.getClass().getDeclaredMethod("isLockingCacheWriter");
        isLocking.setAccessible(true);
        assertEquals(Boolean.TRUE, isLocking.invoke(writer),
                "@Cacheable(sync=true) 只有在锁定 RedisCacheWriter 下才会串行化并发加载");
    }
}
