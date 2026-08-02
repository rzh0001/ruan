package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.sys.service.biz.PermissionCacheComponent;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
public class SysPermissionServiceImpl extends BaseServiceImpl<SysPermissionMapper, SysPermission> implements SysPermissionService {

    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final PermissionCacheComponent permissionCacheComponent;

    @Override
    public List<SysPermission> getPermissionsByUserId(Long userId) {
        return getMapper().selectPermissionsByAccountId(userId);
    }

    @Override
    public List<SysPermission> getPermissionsByRoleId(Long roleId) {
        return getMapper().selectPermissionsByRoleId(roleId);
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
        return permissionCacheComponent.getUserPermissionCodes(userId);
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
    @CacheEvict(cacheNames = "permission:codes", key = "#userId")
    public void refreshUserPermissionCache(Long userId) {
        log.debug("权限缓存已清除: userId={}", userId);
    }
}
