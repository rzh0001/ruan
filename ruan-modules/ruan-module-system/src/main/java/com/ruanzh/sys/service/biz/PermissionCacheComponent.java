package com.ruanzh.sys.service.biz;
import java.util.UUID;

import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.web.config.CacheConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 用户权限缓存组件。
 *
 * <p>两级缓存策略（均为 Redis，多实例一致）：</p>
 * <ul>
 *     <li><b>正常缓存</b>（{@code permission:codes}，10 分钟 + 抖动）：只存非空权限码列表；</li>
 *     <li><b>空结果哨兵缓存</b>（{@code permission:codes:empty}，30 秒 + 抖动）：只存空列表哨兵，
 *         既避免「无权限用户每次都回源」的缓存穿透，又不会让空值长期占据正常缓存。</li>
 * </ul>
 *
 * <p><b>防击穿：</b>未命中时通过 {@link Cache#get(Object, Callable)} 加载；配合
 * {@code RedisCacheWriter#lockingRedisCacheWriter} 的锁定 writer，同一 key 的并发未命中
 * 只会有一个线程/实例回源，其余携带 ValueRetrieval 语义等待缓存命中。</p>
 *
 * <p>缓存清理入口：{@code SysAccountBizService.clearUserPermissionCache/clearAllUsersPermissionCache}
 * 与 {@code SysPermissionServiceImpl.refreshUserPermissionCache} 同时清理两级缓存。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionCacheComponent {

    /** 空结果哨兵：写入短 TTL 缓存，命中后直接返回空列表，不再回源。 */
    static final List<String> EMPTY_SENTINEL = Collections.emptyList();

    private final SysPermissionMapper sysPermissionMapper;
    private final CacheManager cacheManager;

    /**
     * 获取用户权限码列表（带 Redis 二级缓存）。
     *
     * @param userId 用户ID
     * @return 权限码列表，恒非 null
     */
    public List<String> getUserPermissionCodes(UUID userId) {
        Cache codesCache = cacheManager.getCache(CacheConfig.CACHE_PERMISSION_CODES);
        if (codesCache == null) {
            // 缓存管理器不可用时退化为直接查库，保持原有可用性
            return loadFromDatabase(userId);
        }
        List<String> cached = getList(codesCache, userId);
        if (cached != null) {
            return cached;
        }
        Cache emptyCache = cacheManager.getCache(CacheConfig.CACHE_PERMISSION_CODES_EMPTY);
        if (emptyCache == null) {
            List<String> loaded = loadFromDatabase(userId);
            if (!loaded.isEmpty()) {
                codesCache.put(userId, loaded);
            }
            return loaded;
        }
        // 两级都未命中：经短 TTL 哨兵缓存做单飞加载，并发请求只会回源一次；
        // 非空结果同时写入正常缓存（长 TTL），空结果留在短 TTL 缓存作为哨兵。
        List<String> loaded;
        try {
            loaded = emptyCache.get(userId, () -> loadAndPopulate(codesCache, userId));
        } catch (Cache.ValueRetrievalException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("加载用户权限码失败: userId=" + userId, cause);
        }
        return loaded == null ? EMPTY_SENTINEL : loaded;
    }

    /** 加载权限码：非空写入正常缓存（长 TTL），空结果原样返回（由调用方缓存进短 TTL 哨兵缓存）。 */
    private List<String> loadAndPopulate(Cache codesCache, UUID userId) {
        List<String> permissions = loadFromDatabase(userId);
        if (!permissions.isEmpty()) {
            codesCache.put(userId, permissions);
        }
        return permissions.isEmpty() ? EMPTY_SENTINEL : permissions;
    }

    private List<String> loadFromDatabase(UUID userId) {
        List<String> permissions = sysPermissionMapper.selectPermissionCodesByAccountId(userId);
        return permissions == null || permissions.isEmpty()
                ? EMPTY_SENTINEL : permissions;
    }

    /** 读取正常缓存中的非空列表；不存在或类型不符返回 null。 */
    @SuppressWarnings("unchecked")
    private static List<String> getList(Cache codesCache, UUID userId) {
        Cache.ValueWrapper wrapper = codesCache.get(userId);
        Object value = wrapper == null ? null : wrapper.get();
        if (value instanceof List<?> list) {
            return list.isEmpty() ? EMPTY_SENTINEL : (List<String>) list;
        }
        return null;
    }
}
