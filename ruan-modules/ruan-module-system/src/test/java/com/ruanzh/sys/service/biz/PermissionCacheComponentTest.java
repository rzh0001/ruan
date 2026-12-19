package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.web.config.CacheConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PermissionCacheComponent} 两级缓存行为：
 * 空结果进短 TTL 哨兵缓存不污染正常缓存、非空结果进正常缓存、并发未命中去重（击穿防护）、异常透传。
 */
@ExtendWith(MockitoExtension.class)
class PermissionCacheComponentTest {

    @Mock
    private SysPermissionMapper sysPermissionMapper;

    private ConcurrentMapCacheManager cacheManager;
    private PermissionCacheComponent component;

    @BeforeEach
    void setUp() {
        cacheManager = new ConcurrentMapCacheManager(
                CacheConfig.CACHE_PERMISSION_CODES, CacheConfig.CACHE_PERMISSION_CODES_EMPTY);
        component = new PermissionCacheComponent(sysPermissionMapper, cacheManager);
    }

    @Test
    void emptyResult_isCachedInShortEmptyCache_andDoesNotPolluteCodesCache() {
        UUID userId = UUID.randomUUID();
        when(sysPermissionMapper.selectPermissionCodesByAccountId(userId)).thenReturn(Collections.emptyList());

        List<String> first = component.getUserPermissionCodes(userId);
        List<String> second = component.getUserPermissionCodes(userId);

        assertTrue(first.isEmpty());
        assertTrue(second.isEmpty());
        verify(sysPermissionMapper, times(1)).selectPermissionCodesByAccountId(userId);

        Cache emptyCache = cacheManager.getCache(CacheConfig.CACHE_PERMISSION_CODES_EMPTY);
        Cache codesCache = cacheManager.getCache(CacheConfig.CACHE_PERMISSION_CODES);
        assertNotNull(emptyCache.get(userId), "空结果哨兵必须写入短 TTL 缓存");
        assertNull(codesCache.get(userId), "空结果不得写入正常缓存（避免长 TTL 空值）");
    }

    @Test
    void nonEmptyResult_isCachedInNormalCodesCache() {
        UUID userId = UUID.randomUUID();
        when(sysPermissionMapper.selectPermissionCodesByAccountId(userId))
                .thenReturn(List.of("system:account:view", "job:jobInfo:view"));

        List<String> first = component.getUserPermissionCodes(userId);
        List<String> second = component.getUserPermissionCodes(userId);

        assertEquals(List.of("system:account:view", "job:jobInfo:view"), first);
        assertEquals(first, second);
        verify(sysPermissionMapper, times(1)).selectPermissionCodesByAccountId(userId);

        Cache codesCache = cacheManager.getCache(CacheConfig.CACHE_PERMISSION_CODES);
        assertNotNull(codesCache.get(userId));
        assertEquals(List.of("system:account:view", "job:jobInfo:view"), codesCache.get(userId).get());
    }

    @Test
    void concurrentMisses_loadDatabaseOnlyOnce() throws Exception {
        UUID userId = UUID.randomUUID();
        AtomicInteger dbCalls = new AtomicInteger();
        when(sysPermissionMapper.selectPermissionCodesByAccountId(userId)).thenAnswer(inv -> {
            dbCalls.incrementAndGet();
            Thread.sleep(100);
            return List.of("system:account:view");
        });

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<List<String>> f1 = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return component.getUserPermissionCodes(userId);
            });
            Future<List<String>> f2 = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return component.getUserPermissionCodes(userId);
            });
            start.countDown();
            assertEquals(List.of("system:account:view"), f1.get(5, TimeUnit.SECONDS));
            assertEquals(List.of("system:account:view"), f2.get(5, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, dbCalls.get(), "同一 key 并发未命中只允许回源一次（Cache.get(key, Callable) 单飞）");
    }

    @Test
    void databaseFailure_propagatesOriginalRuntimeException() {
        UUID userId = UUID.randomUUID();
        when(sysPermissionMapper.selectPermissionCodesByAccountId(userId))
                .thenThrow(new IllegalStateException("db down"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> component.getUserPermissionCodes(userId));
        assertEquals("db down", ex.getMessage(), "ValueRetrievalException 必须解包回原始业务异常");
    }

    @Test
    void missingCodesCache_fallsBackToDatabase() {
        // 缓存不可用（getCache 返回 null）时退化直查数据库，保持可用性
        org.springframework.cache.CacheManager nullCacheManager =
                org.mockito.Mockito.mock(org.springframework.cache.CacheManager.class);
        PermissionCacheComponent fallback = new PermissionCacheComponent(sysPermissionMapper, nullCacheManager);
        UUID userId = UUID.randomUUID();
        when(sysPermissionMapper.selectPermissionCodesByAccountId(userId)).thenReturn(List.of("a"), List.of("b"));

        assertEquals(List.of("a"), fallback.getUserPermissionCodes(userId));
        assertEquals(List.of("b"), fallback.getUserPermissionCodes(userId), "无缓存应每次直查");
        verify(sysPermissionMapper, times(2)).selectPermissionCodesByAccountId(userId);
    }
}
