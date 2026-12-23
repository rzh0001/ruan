package com.ruanzh.sys.service.biz;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权限缓存清理必须覆盖空结果哨兵缓存，否则「空权限」用户清缓存后仍被哨兵挡住。
 */
@ExtendWith(MockitoExtension.class)
class PermissionCacheClearTest {

    @Mock
    private CacheManager cacheManager;

    @Test
    void clearAllUsersPermissionCache_clearsEmptySentinelCacheToo() {
        Map<String, Cache> caches = new HashMap<>();
        List<String> names = List.of("permission:codes", "permission:codes:empty",
                "menu:permissions", "menu:tree");
        for (String name : names) {
            Cache cache = mock(Cache.class);
            caches.put(name, cache);
            when(cacheManager.getCache(name)).thenReturn(cache);
        }
        SysAccountBizService service = new SysAccountBizService(null, null, null, null, cacheManager);

        service.clearAllUsersPermissionCache();

        for (String name : names) {
            verify(caches.get(name)).clear();
        }
    }

    /**
     * 复审第 1 条（重要-2 闭环）：clearAllUsersPermissionCache 必须让 API Key 的 LoginAccount 快照缓存
     * 整体失效——递增全局代际版本号 apikey:account:gen（O(1)，无需索引）；无事务时立即执行。
     */
    @Test
    void clearAllUsersPermissionCache_invalidatesApiKeyAccountCacheByGeneration() {
        Map<String, Cache> caches = new HashMap<>();
        List<String> names = List.of("permission:codes", "permission:codes:empty",
                "menu:permissions", "menu:tree");
        for (String name : names) {
            Cache cache = mock(Cache.class);
            caches.put(name, cache);
            when(cacheManager.getCache(name)).thenReturn(cache);
        }
        com.ruanzh.util.RedisUtil redis = mock(com.ruanzh.util.RedisUtil.class);
        when(redis.incrementOrThrow(anyString(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(1L);
        SysAccountBizService service = new SysAccountBizService(null, null, null, redis, cacheManager);

        service.clearAllUsersPermissionCache();

        verify(redis).incrementOrThrow(org.mockito.ArgumentMatchers.eq(
                com.ruanzh.sys.service.impl.ApiKeyAuthenticatorImpl.ACCOUNT_CACHE_GEN_KEY),
                org.mockito.ArgumentMatchers.eq(1L));
    }

    /**
     * 复审第 1 条：事务内调用 clearAllUsersPermissionCache 时，代际递增必须等到 afterCommit
     * （提交前不清，避免「清缓存后、提交前」并发请求把旧快照回填进缓存）；事务内不得提前 INCR。
     */
    @Test
    void clearAllUsersPermissionCache_inTransaction_invalidatesOnlyAfterCommit() {
        Map<String, Cache> caches = new HashMap<>();
        List<String> names = List.of("permission:codes", "permission:codes:empty",
                "menu:permissions", "menu:tree");
        for (String name : names) {
            Cache cache = mock(Cache.class);
            caches.put(name, cache);
            when(cacheManager.getCache(name)).thenReturn(cache);
        }
        com.ruanzh.util.RedisUtil redis = mock(com.ruanzh.util.RedisUtil.class);
        when(redis.incrementOrThrow(anyString(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(1L);
        SysAccountBizService service = new SysAccountBizService(null, null, null, redis, cacheManager);

        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            service.clearAllUsersPermissionCache();
            // 事务内：不得提前递增代际（提交前清 → 并发读旧数据回填的竞态）
            verify(redis, org.mockito.Mockito.never()).incrementOrThrow(anyString(),
                    org.mockito.ArgumentMatchers.anyLong());
            List<org.springframework.transaction.support.TransactionSynchronization> syncs =
                    new java.util.ArrayList<>(org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations());
            assertFalse(syncs.isEmpty(), "必须注册 afterCommit 同步器");
            for (var sync : syncs) {
                sync.afterCommit();
            }
            verify(redis).incrementOrThrow(org.mockito.ArgumentMatchers.eq(
                    com.ruanzh.sys.service.impl.ApiKeyAuthenticatorImpl.ACCOUNT_CACHE_GEN_KEY),
                    org.mockito.ArgumentMatchers.eq(1L));
        } finally {
            if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
                org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    /**
     * 复审第 1 条：clearUserPermissionCache（指定账号）递增该账号的代际版本号（账号级失效）。
     */
    @Test
    void clearUserPermissionCache_invalidatesAccountGeneration() {
        UUID userId = UUID.randomUUID();
        Map<String, Cache> caches = new HashMap<>();
        List<String> names = List.of("permission:codes", "permission:codes:empty",
                "menu:permissions", "menu:tree");
        for (String name : names) {
            Cache cache = mock(Cache.class);
            caches.put(name, cache);
            when(cacheManager.getCache(name)).thenReturn(cache);
        }
        com.ruanzh.util.RedisUtil redis = mock(com.ruanzh.util.RedisUtil.class);
        when(redis.incrementOrThrow(anyString(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(1L);
        SysAccountBizService service = new SysAccountBizService(null, null, null, redis, cacheManager);

        service.clearUserPermissionCache(userId);

        verify(redis).incrementOrThrow(org.mockito.ArgumentMatchers.eq(
                        com.ruanzh.sys.service.impl.ApiKeyAuthenticatorImpl.ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + userId),
                org.mockito.ArgumentMatchers.eq(1L));
    }

    @Test
    void clearUserPermissionCache_evictsEmptySentinelCacheToo() {
        UUID userId = UUID.randomUUID();
        Map<String, Cache> caches = new HashMap<>();
        List<String> names = List.of("permission:codes", "permission:codes:empty",
                "menu:permissions", "menu:tree");
        for (String name : names) {
            Cache cache = mock(Cache.class);
            caches.put(name, cache);
            when(cacheManager.getCache(name)).thenReturn(cache);
        }
        SysAccountBizService service = new SysAccountBizService(null, null, null, null, cacheManager);

        service.clearUserPermissionCache(userId);

        for (String name : names) {
            verify(caches.get(name)).evict(userId.toString());
        }
    }
}
