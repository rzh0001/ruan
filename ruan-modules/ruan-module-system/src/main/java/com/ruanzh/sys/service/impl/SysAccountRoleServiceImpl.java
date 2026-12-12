package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 用户角色关联表 服务层实现。
 *
 * <p>账户角色关联变化会直接改变用户的角色与权限码，因此在写入成功后
 * 主动清除受影响用户的权限缓存，避免前端在下次会话刷新前看到旧权限。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysAccountRoleServiceImpl extends BaseServiceImpl<SysAccountRoleMapper, SysAccountRole>
        implements SysAccountRoleService {

    private final PermissionLoadService permissionLoadService;

    @Override
    public boolean save(SysAccountRole entity) {
        boolean success = super.save(entity);
        if (success) {
            clearCache(entity != null ? entity.getAccountId() : null);
        }
        return success;
    }

    @Override
    public boolean updateById(SysAccountRole entity) {
        SysAccountRole old = entity != null && entity.getId() != null ? getById(entity.getId()) : null;
        boolean success = super.updateById(entity);
        if (success) {
            clearCache(old != null ? old.getAccountId() : null);
            clearCache(entity != null ? entity.getAccountId() : null);
        }
        return success;
    }

    @Override
    public boolean removeById(Serializable id) {
        SysAccountRole old = getById(id);
        boolean success = super.removeById(id);
        if (success) {
            clearCache(old != null ? old.getAccountId() : null);
        }
        return success;
    }

    @Override
    public boolean removeByIds(Collection<? extends Serializable> ids) {
        List<SysAccountRole> oldEntities = ids == null ? List.of()
                : ids.stream().map(this::getById).filter(Objects::nonNull).toList();
        boolean success = super.removeByIds(ids);
        if (success) {
            oldEntities.forEach(entity -> clearCache(entity.getAccountId()));
        }
        return success;
    }

    /**
     * 清除指定账户的权限缓存。
     *
     * @param accountId 账户ID，为空时跳过
     */
    private void clearCache(UUID accountId) {
        if (accountId != null) {
            permissionLoadService.clearUserPermissionCache(accountId);
        }
    }
}
