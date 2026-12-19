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
