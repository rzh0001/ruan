package com.ruanzh.sys.cache;

import com.ruanzh.sys.service.biz.SysMenuBizService;
import com.ruanzh.sys.service.impl.SysConfigServiceImpl;
import com.ruanzh.sys.service.impl.SysDeptServiceImpl;
import com.ruanzh.sys.service.impl.SysPermissionServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 缓存注解契约：防击穿 sync=true、防雪崩/穿透缓存配置、清理路径覆盖空结果哨兵缓存。
 */
class CacheAnnotationTest {

    private static Cacheable cacheable(Class<?> type, String method, Class<?>... params) throws Exception {
        Method m = type.getMethod(method, params);
        Cacheable c = m.getAnnotation(Cacheable.class);
        assertNotNull(c, type.getSimpleName() + "." + method + " 必须带 @Cacheable");
        return c;
    }

    @Test
    void businessCaches_useSyncTrueToPreventBreakdown() throws Exception {
        assertTrue(cacheable(SysMenuBizService.class, "getUserPermissions", java.util.UUID.class).sync());
        assertTrue(cacheable(SysMenuBizService.class, "getUserMenuTree", java.util.UUID.class).sync());
        assertTrue(cacheable(SysConfigServiceImpl.class, "getConfigValue", String.class, String.class).sync());
        assertTrue(cacheable(SysDeptServiceImpl.class, "getTree").sync());
    }

    @Test
    void sysConfigAndDeptTree_moveToRedisForMultiInstanceConsistency() throws Exception {
        Cacheable config = cacheable(SysConfigServiceImpl.class, "getConfigValue", String.class, String.class);
        assertEquals("redisCacheManager", config.cacheManager(), "系统配置（密码策略/锁定阈值）必须放共享 Redis");
        Cacheable deptTree = cacheable(SysDeptServiceImpl.class, "getTree");
        assertEquals("redisCacheManager", deptTree.cacheManager(), "部门树影响数据权限，必须放共享 Redis");
    }

    @Test
    void refreshUserPermissionCache_evictsBothNormalAndEmptySentinelCaches() throws Exception {
        Method m = SysPermissionServiceImpl.class.getMethod("refreshUserPermissionCache", java.util.UUID.class);
        Caching caching = m.getAnnotation(Caching.class);
        assertNotNull(caching, "刷新权限缓存必须同时失效正常缓存与空结果哨兵缓存");
        String[] evicted = Arrays.stream(caching.evict())
                .flatMap(e -> Arrays.stream(e.cacheNames()))
                .toArray(String[]::new);
        assertTrue(Arrays.asList(evicted).contains("permission:codes"));
        assertTrue(Arrays.asList(evicted).contains("permission:codes:empty"));
        // 每个 evict 都必须带 key（按用户精确失效）
        for (CacheEvict evict : caching.evict()) {
            assertEquals("#userId", evict.key());
        }
    }
}
