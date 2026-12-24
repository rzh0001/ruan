package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountRoleService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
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
        implements SysAccountRoleService, ApplicationEventPublisherAware {

    private final PermissionLoadService permissionLoadService;
    private final SysRoleMapper sysRoleMapper;

    /** 事件发布器（通知 PM 项目域权限缓存按 accountId 失效；单测直接 new 时为 null，跳过发布）。 */
    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public boolean save(SysAccountRole entity) {
        assertSystemRoleAssignable(entity);
        boolean success = super.save(entity);
        if (success) {
            clearCache(entity != null ? entity.getAccountId() : null);
        }
        return success;
    }

    @Override
    public boolean updateById(SysAccountRole entity) {
        SysAccountRole old = entity != null && entity.getId() != null ? getById(entity.getId()) : null;
        assertSystemRoleAssignable(entity);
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
            if (eventPublisher != null) {
                eventPublisher.publishEvent(PermissionCacheEvictEvent.forAccount(this, accountId));
            }
        }
    }

    /**
     * 账号角色分配只允许 {@code scope=system} 角色；{@code scope=project} 角色只能通过
     * PM「项目成员」授权（{@code pm_project_member}），不得混入系统角色集合。
     */
    private void assertSystemRoleAssignable(SysAccountRole entity) {
        if (entity == null || entity.getRoleId() == null) {
            return;
        }
        SysRole role = sysRoleMapper.selectOneById(entity.getRoleId());
        if (role != null && PermissionConstants.RoleScope.PROJECT.equals(role.getScope())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不允许为账号分配项目角色");
        }
    }
}
