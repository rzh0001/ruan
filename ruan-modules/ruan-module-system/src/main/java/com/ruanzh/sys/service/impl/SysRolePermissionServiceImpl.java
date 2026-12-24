package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.constant.PermissionDomain;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import com.ruanzh.sys.service.SysRolePermissionService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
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
 * 角色权限关联表 服务层实现。
 *
 * <p>角色与权限的关联变化会影响该角色下全部用户，因此写入成功后
 * 清空所有用户的权限缓存。</p>
 *
 * <p><b>域约束（PRD §5.8.2(7) 写死）</b>：{@code sys_role_permission} 写入时校验——
 * 系统角色（{@code scope=system}）只能绑系统域码、项目角色（{@code scope=project}）只能绑项目域码；
 * 越界抛 400 中文业务异常，禁止借授权把项目权限外借到系统会话或反之。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysRolePermissionServiceImpl extends BaseServiceImpl<SysRolePermissionMapper, SysRolePermission>
        implements SysRolePermissionService, ApplicationEventPublisherAware {

    private final SysAccountBizService sysAccountBizService;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;

    /** 事件发布器（通知 PM 项目域权限缓存按 role_id 失效；单测直接 new 时为 null，跳过发布）。 */
    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public boolean save(SysRolePermission entity) {
        assertDomainAllowed(entity);
        boolean success = super.save(entity);
        clearCacheOn(success);
        if (success && entity != null) {
            publishRoleChanged(entity.getRoleId());
        }
        return success;
    }

    @Override
    public boolean updateById(SysRolePermission entity) {
        assertDomainAllowed(entity);
        boolean success = super.updateById(entity);
        clearCacheOn(success);
        if (success && entity != null) {
            publishRoleChanged(entity.getRoleId());
        }
        return success;
    }

    @Override
    public boolean removeById(Serializable id) {
        SysRolePermission old = id == null ? null : getById(id);
        boolean success = super.removeById(id);
        clearCacheOn(success);
        if (success && old != null) {
            publishRoleChanged(old.getRoleId());
        }
        return success;
    }

    @Override
    public boolean removeByIds(Collection<? extends Serializable> ids) {
        List<SysRolePermission> oldList = ids == null ? List.of()
                : ids.stream().filter(Objects::nonNull).map(this::getById).filter(Objects::nonNull).toList();
        boolean success = super.removeByIds(ids);
        clearCacheOn(success);
        if (success) {
            oldList.forEach(item -> publishRoleChanged(item.getRoleId()));
        }
        return success;
    }

    private void publishRoleChanged(UUID roleId) {
        if (eventPublisher != null && roleId != null) {
            eventPublisher.publishEvent(PermissionCacheEvictEvent.forRole(this, roleId));
        }
    }

    /**
     * 域约束校验：角色作用域与权限码域必须一致（系统角色→系统域码，项目角色→项目域码）。
     *
     * @throws BusinessException 越界绑定
     */
    private void assertDomainAllowed(SysRolePermission entity) {
        if (entity == null || entity.getRoleId() == null || entity.getPermissionId() == null) {
            return;
        }
        SysRole role = findRole(entity.getRoleId());
        if (role == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "角色不存在");
        }
        SysPermission permission = findPermission(entity.getPermissionId());
        if (permission == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "权限不存在");
        }
        String code = permission.getPermissionCode();
        if (code == null || code.isBlank()) {
            return;
        }
        String roleScope = role.getScope() == null || role.getScope().isBlank()
                ? PermissionConstants.RoleScope.SYSTEM : role.getScope();
        if (!PermissionDomain.allows(roleScope, code)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    PermissionConstants.RoleScope.PROJECT.equals(roleScope)
                            ? "项目角色只能绑定项目域权限码"
                            : "系统角色只能绑定系统域权限码");
        }
    }

    private SysRole findRole(UUID roleId) {
        return sysRoleMapper == null ? null : sysRoleMapper.selectOneById(roleId);
    }

    private SysPermission findPermission(UUID permissionId) {
        return sysPermissionMapper == null ? null : sysPermissionMapper.selectOneById(permissionId);
    }

    private void clearCacheOn(boolean success) {
        if (success && sysAccountBizService != null) {
            sysAccountBizService.clearAllUsersPermissionCache();
        }
    }
}
