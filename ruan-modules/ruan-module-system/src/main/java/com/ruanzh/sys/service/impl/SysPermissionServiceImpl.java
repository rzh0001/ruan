package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 权限表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysPermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission> implements SysPermissionService {

    private static final String PERMISSION_CACHE_PREFIX = "permission:codes:";

    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final RedisUtil redisUtil;

    @Override
    public List<SysPermission> getPermissionsByUserId(Long userId) {
        return sysPermissionMapper.selectPermissionsByAccountId(userId);
    }

    @Override
    public List<SysPermission> getPermissionsByRoleId(Long roleId) {
        return sysPermissionMapper.selectPermissionsByRoleId(roleId);
    }

    @Override
    public boolean hasPermission(Long userId, String permissionCode) {
        List<String> userPermissions = getUserPermissionCodes(userId);
        return userPermissions.contains(permissionCode);
    }

    @Override
    public boolean hasAnyPermission(Long userId, List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return false;
        }

        List<String> userPermissions = getUserPermissionCodes(userId);
        Set<String> userPermissionSet = userPermissions.stream().collect(Collectors.toSet());
        
        return permissionCodes.stream().anyMatch(userPermissionSet::contains);
    }

    @Override
    public List<String> getUserPermissionCodes(Long userId) {
        String cacheKey = PERMISSION_CACHE_PREFIX + userId;

        // 1. 尝试从缓存获取
        Object cached = redisUtil.get(cacheKey);
        if (cached instanceof List) {
            log.debug("权限缓存命中: userId={}", userId);
            // Redis 返回的 List 元素类型在运行时是 String，但泛型擦除导致无法通过编译检查
            @SuppressWarnings("unchecked")
            List<String> result = (List<String>) cached;
            return result;
        }

        // 2. 缓存未命中，查数据库
        List<String> permissions = sysPermissionMapper.selectPermissionCodesByAccountId(userId);
        if (permissions == null) {
            permissions = Collections.emptyList();
        }

        // 3. 写入缓存（10分钟过期）
        redisUtil.set(cacheKey, permissions, 600);
        log.debug("权限缓存写入: userId={}, count={}", userId, permissions.size());
        return permissions;
    }

    @Override
    public List<SysPermission> getPermissionsByType(Integer permissionType) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SysPermission::getPermissionType).eq(permissionType)
                .and(SysPermission::getStatus).eq(1)
                .orderBy(SysPermission::getSortOrder).asc();
        
        return list(queryWrapper);
    }

    @Override
    public boolean canDelete(Long permissionId) {
        // 检查是否有角色使用该权限
        int roleCount = sysRolePermissionMapper.countRolesByPermissionId(permissionId);
        return roleCount == 0;
    }

    @Override
    @Transactional
    public void deletePermissionSafely(Long permissionId) {
        if (!canDelete(permissionId)) {
            throw new BusinessException("权限正在被角色使用，无法删除");
        }

        removeById(permissionId);
    }

    @Override
    public void refreshUserPermissionCache(Long userId) {
        clearUserPermissionCache(userId);
    }

    /**
     * 清除用户权限缓存
     *
     * @param userId 用户ID
     */
    private void clearUserPermissionCache(Long userId) {
        String cacheKey = PERMISSION_CACHE_PREFIX + userId;
        redisUtil.delete(cacheKey);
        log.debug("权限缓存已清除: userId={}", userId);
    }
}
