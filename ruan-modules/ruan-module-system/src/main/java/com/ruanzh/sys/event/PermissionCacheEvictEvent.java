package com.ruanzh.sys.event;

import org.springframework.context.ApplicationEvent;

import java.util.UUID;

/**
 * 权限/角色/账号变更事件：通知依赖权限数据的模块（如 PM 项目域动态权限缓存）在**事务提交后**
 * 失效自己的缓存。
 *
 * <p>系统角色 + 项目角色串联方案中，项目域权限（{@code (accountId, projectId) → Set<权限码>}）
 * 依赖 {@code sys_role} / {@code sys_role_permission} / {@code sys_permission}；系统侧发生
 * 角色权限码变更、角色启停/删除、账号停用、账号角色变更时，发布本事件，监听方按自身缓存结构
 * 失效（{@code ProjectPermissionService} 的 evict 方法按 {@code role_id}/accountId 反查成员批量清）。
 * 监听方在事务同步激活时注册 {@code afterCommit} 执行，避免「清缓存后、提交前」并发回填旧值。</p>
 *
 * <p><b>范围</b>：</p>
 * <ul>
 *     <li>{@link Scope#ACCOUNT}：指定账户变更（账号停用/角色变更）；</li>
 *     <li>{@link Scope#ROLE}：指定角色变更（角色权限码变更、角色启停/删除）；</li>
 *     <li>{@link Scope#ALL}：全局权限数据变更（范围兜底）。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
public class PermissionCacheEvictEvent extends ApplicationEvent {

    /** 失效范围。 */
    public enum Scope {
        /** 指定账户。 */
        ACCOUNT,
        /** 指定角色。 */
        ROLE,
        /** 全局。 */
        ALL
    }

    private final Scope scope;
    private final UUID accountId;
    private final UUID roleId;

    private PermissionCacheEvictEvent(Object source, Scope scope, UUID accountId, UUID roleId) {
        super(source);
        this.scope = scope;
        this.accountId = accountId;
        this.roleId = roleId;
    }

    /** 指定账户变更（账号停用/角色变更）→ 失效该账号所有项目权限缓存。 */
    public static PermissionCacheEvictEvent forAccount(Object source, UUID accountId) {
        return new PermissionCacheEvictEvent(source, Scope.ACCOUNT, accountId, null);
    }

    /** 指定角色变更（角色权限码变更/角色启停/删除）→ 按 role_id 反查成员失效。 */
    public static PermissionCacheEvictEvent forRole(Object source, UUID roleId) {
        return new PermissionCacheEvictEvent(source, Scope.ROLE, null, roleId);
    }

    /** 全局权限数据变更 → 失效全部项目权限缓存。 */
    public static PermissionCacheEvictEvent global(Object source) {
        return new PermissionCacheEvictEvent(source, Scope.ALL, null, null);
    }

    public Scope getScope() {
        return scope;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public UUID getRoleId() {
        return roleId;
    }
}
