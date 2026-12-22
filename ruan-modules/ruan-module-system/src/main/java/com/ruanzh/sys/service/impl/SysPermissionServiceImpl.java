package com.ruanzh.sys.service.impl;
import com.ruanzh.context.SystemContext;
import java.util.UUID;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.sys.service.biz.PermissionCacheComponent;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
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
    private final SysAccountBizService sysAccountBizService;

    @Override
    public List<SysPermission> getPermissionsByUserId(UUID userId) {
        return getMapper().selectPermissionsByAccountId(userId);
    }

    @Override
    public List<SysPermission> getPermissionsByRoleId(UUID roleId) {
        return getMapper().selectPermissionsByRoleId(roleId);
    }

    @Override
    public boolean hasPermission(UUID userId, String permissionCode) {
        List<String> userPermissions = getUserPermissionCodes(userId);
        return userPermissions.contains(permissionCode);
    }

    @Override
    public boolean hasAnyPermission(UUID userId, List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return false;
        }

        List<String> userPermissions = getUserPermissionCodes(userId);
        Set<String> userPermissionSet = userPermissions.stream().collect(Collectors.toSet());
        
        return permissionCodes.stream().anyMatch(userPermissionSet::contains);
    }

    @Override
    public List<String> getUserPermissionCodes(UUID userId) {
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
    public boolean canDelete(UUID permissionId) {
        // 检查是否有角色使用该权限
        int roleCount = sysRolePermissionMapper.countRolesByPermissionId(permissionId);
        return roleCount == 0;
    }

    @Override
    @Transactional
    public void deletePermissionSafely(UUID permissionId) {
        if (!canDelete(permissionId)) {
            throw new BusinessException("权限正在被角色使用，无法删除");
        }

        removeById(permissionId);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = "permission:codes", key = "#userId"),
            @CacheEvict(cacheNames = "permission:codes:empty", key = "#userId")
    })
    public void refreshUserPermissionCache(UUID userId) {
        log.debug("权限缓存已清除: userId={}", userId);
    }

    /**
     * 删除权限成功后软删其关联行：sys_role_permission（按 permission_id）。
     *
     * <p>逻辑删除是 UPDATE，外键 ON DELETE CASCADE 不触发，必须显式清理；
     * {@code deleteByQuery} 生成 {@code UPDATE ... SET deleted=1, delete_time=<毫秒> WHERE permission_id=? AND deleted=0}，
     * 与主表删除在同一事务（事务边界在 {@code BaseServiceImpl.deleteEntity}）。</p>
     */
    @Override
    public void deleteSuccess(SysPermission entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        softDeletePermissionRelations(List.of(entity.getId()));
    }

    /** 批量删除权限：按权限 id 列表一次性 IN 软删其角色权限关联行（同一事务）。 */
    @Override
    public void batchDeleteSuccess(List<SysPermission> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }
        List<UUID> permissionIds = entities.stream()
                .filter(java.util.Objects::nonNull)
                .map(SysPermission::getId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        softDeletePermissionRelations(permissionIds);
    }

    /**
     * 软删指定权限的 sys_role_permission 关联行。
     */
    private void softDeletePermissionRelations(List<UUID> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return;
        }
        // 关联清理是删除主表的内部副作用：统一绕过数据权限过滤（内部查询身份）。
        SystemContext.runAsInternal(() -> {
            // 按 id 列表一次性 IN 清理（1 条 UPDATE），避免逐 id 循环的 N 条 SQL。
            sysRolePermissionMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRolePermission::getPermissionId).in(permissionIds));
        });
    }

    /**
     * 权限定义变更后，失效所有用户的权限缓存。
     */
    @Override
    public void clearCache() {
        sysAccountBizService.clearAllUsersPermissionCache();
    }
}
