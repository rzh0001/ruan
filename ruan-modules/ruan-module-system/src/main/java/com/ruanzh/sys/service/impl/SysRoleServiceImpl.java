package com.ruanzh.sys.service.impl;
import com.ruanzh.context.SystemContext;
import java.util.UUID;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.ErrorCode;
import com.ruanzh.sys.event.PermissionCacheEvictEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.List;

/**
 * 角色表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl extends BaseServiceImpl<SysRoleMapper, SysRole>
        implements SysRoleService, ApplicationEventPublisherAware {

    private final SysAccountBizService sysAccountBizService;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysAccountRoleMapper sysAccountRoleMapper;

    /** 事件发布器（通知 PM 项目域权限缓存按 role_id 失效；单测直接 new 时为 null，跳过发布）。 */
    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /** 固定项目角色编码（不可删、不可改 role_code：owner 唯一/转让与权限矩阵依赖它们）。 */
    private static final java.util.Set<String> FIXED_PROJECT_ROLE_CODES =
            java.util.Set.of("project_owner", "project_admin", "project_member");

    /**
     * 创建前校验：scope 缺省回落 {@code system}（存量行为）；仅允许 {@code system}/{@code project}。
     */
    @Override
    public SysRole createCheck(SysRole entity) {
        SysRole checked = super.createCheck(entity);
        if (checked == null) {
            return null;
        }
        if (checked.getScope() == null || checked.getScope().isBlank()) {
            checked.setScope(PermissionConstants.RoleScope.SYSTEM);
        } else if (!PermissionConstants.RoleScope.SYSTEM.equals(checked.getScope())
                && !PermissionConstants.RoleScope.PROJECT.equals(checked.getScope())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "角色作用域只能是 system 或 project");
        }
        return checked;
    }

    /**
     * 更新前校验：不允许改 scope（项目角色与系统角色分属正交权限域，创建后不可切换）。
     */
    @Override
    public SysRole updateCheck(SysRole entity) {
        SysRole checked = super.updateCheck(entity);
        if (checked == null || checked.getId() == null) {
            return checked;
        }
        SysRole existing = getById(checked.getId());
        if (existing != null && existing.getScope() != null
                && checked.getScope() != null && !existing.getScope().equals(checked.getScope())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不允许修改角色作用域");
        }
        if (checked.getScope() == null || checked.getScope().isBlank()) {
            checked.setScope(existing != null && existing.getScope() != null
                    ? existing.getScope() : PermissionConstants.RoleScope.SYSTEM);
        }
        return checked;
    }

    /**
     * 删除前校验：固定项目角色（project_owner/project_admin/project_member）不可删；
     * 其 role_code 依赖 owner 唯一/转让与权限矩阵。
     */
    @Override
    public SysRole deleteCheck(java.io.Serializable id) {
        SysRole entity = super.deleteCheck(id);
        if (entity != null && PermissionConstants.RoleScope.PROJECT.equals(entity.getScope())
                && entity.getRoleCode() != null && FIXED_PROJECT_ROLE_CODES.contains(entity.getRoleCode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "固定项目角色不允许删除");
        }
        return entity;
    }

    /** 批量删除前校验：同单条删除约束。 */
    @Override
    public List<SysRole> batchDeleteCheck(List<? extends java.io.Serializable> ids) {
        List<SysRole> entities = super.batchDeleteCheck(ids);
        for (SysRole entity : entities) {
            if (entity != null && PermissionConstants.RoleScope.PROJECT.equals(entity.getScope())
                    && entity.getRoleCode() != null && FIXED_PROJECT_ROLE_CODES.contains(entity.getRoleCode())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "固定项目角色不允许删除");
            }
        }
        return entities;
    }

    @Override
    public List<SysRole> getRolesByUserId(UUID userId) {
        return getMapper().selectRolesByAccountId(userId);
    }
    
    @Override
    public Integer getUserDataScope(UUID userId) {
        Integer dataScope = getMapper().selectAccountMaxDataScope(userId);
        // 无角色/无有效配置时默认「仅本人」：数字 4 是最窄档位，
        // 不能返回 3(本部门)，否则未分配角色的账户能看见整个部门的数据。
        return dataScope != null ? dataScope : DataScopeConstants.SELF_ONLY;
    }

    /**
     * 角色定义（名称、状态、数据范围等）变更后，失效所有用户的权限缓存。
     */
    @Override
    public void clearCache() {
        sysAccountBizService.clearAllUsersPermissionCache();
    }

    /**
     * 删除角色成功后软删其关联行：sys_role_menu / sys_role_permission / sys_account_role。
     *
     * <p>逻辑删除是 UPDATE，外键 ON DELETE CASCADE 不触发，必须显式清理；
     * {@code deleteByQuery} 生成 {@code UPDATE ... SET deleted=1, delete_time=<毫秒> WHERE role_id=? AND deleted=0}，
     * 与主表删除在同一事务（事务边界在 {@code BaseServiceImpl.deleteEntity}）。</p>
     */
    @Override
    public void deleteSuccess(SysRole entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        softDeleteRoleRelations(List.of(entity.getId()));
        publishRoleChanged(entity.getId());
    }

    /** 批量删除角色：按角色 id 列表一次性 IN 软删其关联行（同一事务）。 */
    @Override
    public void batchDeleteSuccess(List<SysRole> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }
        List<UUID> roleIds = entities.stream()
                .filter(java.util.Objects::nonNull)
                .map(SysRole::getId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        softDeleteRoleRelations(roleIds);
        for (UUID roleId : roleIds) {
            publishRoleChanged(roleId);
        }
    }

    /**
     * 角色启停/角色定义变更成功后：发布角色变更事件（PM 项目域权限缓存按 role_id 反查成员失效；
     * 事务提交后生效）。
     */
    @Override
    public void updateSuccess(SysRole entity) {
        if (entity != null && entity.getId() != null) {
            publishRoleChanged(entity.getId());
        }
    }

    private void publishRoleChanged(UUID roleId) {
        if (eventPublisher != null && roleId != null) {
            eventPublisher.publishEvent(PermissionCacheEvictEvent.forRole(this, roleId));
        }
    }

    /**
     * 软删指定角色的关联行（role_menu / role_permission / account_role）。
     */
    private void softDeleteRoleRelations(List<UUID> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        // 关联清理是删除主表的内部副作用：统一绕过数据权限过滤（内部查询身份），
        // 避免非超管删除时关联行只清掉权限范围内的一部分。
        SystemContext.runAsInternal(() -> {
            // 按 id 列表一次性 IN 清理（每个关联表 1 条 UPDATE），避免逐 id 循环的 N×3 条 SQL。
            sysRoleMenuMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRoleMenu::getRoleId).in(roleIds));
            sysRolePermissionMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRolePermission::getRoleId).in(roleIds));
            sysAccountRoleMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysAccountRole::getRoleId).in(roleIds));
        });
    }

}
