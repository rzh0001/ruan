package com.ruanzh.sys.service.biz;
import java.util.UUID;

import com.ruanzh.sys.dao.SysPermissionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 用户权限缓存组件。
 *
 * <p>将「用户权限码缓存」从 {@link com.ruanzh.sys.service.impl.SysPermissionServiceImpl} 中抽离为独立组件，
 * 以解决注解缓存 {@code @Cacheable} 在 Service 内部被 {@code this.xxx()} 自调用时绕过代理（self-invocation）
 * 导致缓存失效的问题。
 *
 * <p>调用方（{@code SysPermissionServiceImpl}）通过注入本组件调用，走 Spring 代理，使
 * {@code @Cacheable(cacheManager = "redisCacheManager")} 真正生效，缓存存于 Redis。
 *
 * <p>另注意：缓存读到空列表时用 {@code emptyList()} 而非 null，以配合 Redis 缓存
 * {@code disableCachingNullValues} 配置。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionCacheComponent {

    private final SysPermissionMapper sysPermissionMapper;

    /**
     * 获取用户权限码列表（带 Redis 缓存，10 分钟过期）。
     *
     * @param userId 用户ID
     * @return 权限码列表，恒非 null
     */
    @Nullable
    @Cacheable(cacheNames = "permission:codes", key = "#userId", unless = "#result == null || #result.isEmpty()")
    public List<String> getUserPermissionCodes(UUID userId) {
        log.debug("权限缓存未命中，查询数据库: userId={}", userId);
        List<String> permissions = sysPermissionMapper.selectPermissionCodesByAccountId(userId);
        return permissions == null ? Collections.emptyList() : permissions;
    }
}