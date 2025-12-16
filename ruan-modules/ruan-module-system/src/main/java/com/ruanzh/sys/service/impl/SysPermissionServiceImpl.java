package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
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
@Service
@RequiredArgsConstructor
public class SysPermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission> implements SysPermissionService {

    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;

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
        return sysPermissionMapper.selectPermissionCodesByAccountId(userId);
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
        // TODO: 实现用户权限缓存刷新逻辑
        // 可以通过Redis或其他缓存机制实现
        clearUserPermissionCache(userId);
    }

    /**
     * 清除用户权限缓存
     *
     * @param userId 用户ID
     */
    private void clearUserPermissionCache(Long userId) {
        // TODO: 实现用户权限缓存清除逻辑
        // 例如：redisTemplate.delete("user:permissions:" + userId);
    }
}
