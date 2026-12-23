package com.ruanzh.common;
import java.io.Serializable;
import java.util.UUID;

import lombok.Data;

import java.util.List;
import java.util.Set;


/**
 * 登录账户快照（权限/角色/部门/菜单）。
 *
 * <p><b>可序列化</b>：API Key 认证的 {@code buildLoginAccount} 结果按 60s 短 TTL 缓存进 Redis
 * （{@code apikey:account:{accountId}}，{@code RedisUtil} 默认 JDK 序列化），必须实现
 * {@link Serializable}。字段全部为 JDK 可序列化类型（UUID/String/Integer/Boolean/List/Set/
 * LocalDateTime/DeptScopeOption），{@code menus} 为 {@code List<Object>}（元素是
 * LinkedHashMap 等可序列化 Map）。</p>
 */
@Data
public class LoginAccount implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID id;

    /**
     * 登录账号
     */
    private String loginName;

    /**
     * 账户类型
     */
    private Integer accountType;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 手机电话
     */
    private String mobile;

    /**
     * 邮件
     */
    private String email;

    /**
     * 账户头像
     */
    private String avatar;

    /**
     * 数据权限类型
     */
    private Integer dataScope;

    /**
     * 是否为超级管理员（独立字段，不依赖 dataScope）
     */
    private Boolean superAdmin;

    /**
     * 数据状态
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 所属部门ID
     */
    private UUID deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 部门路径
     */
    private String deptPath;

    /**
     * 职位ID
     */
    private UUID positionId;

    /**
     * 职位名称
     */
    private String positionName;

    /**
     * 职位级别
     */
    private Integer positionLevel;

    /**
     * 是否部门主管
     */
    private Boolean isDeptLeader;

    /**
     * 角色列表
     */
    private List<String> roles;

    /**
     * 权限列表
     */
    private Set<String> permissions;

    /**
     * 管辖的部门ID列表（包含本部门及下级部门）
     */
    private List<UUID> managedDeptIds;

    /**
     * 当前会话选中的部门ID（方案B：会话级部门切换）
     */
    private UUID currentDeptId;

    /**
     * 当前会话可切换的部门列表（方案B）
     */
    private List<DeptScopeOption> availableDepts;

    /**
     * 当前会话最终生效的数据范围（角色能级 + 部门上下文合并结果）
     */
    private Integer effectiveDataScope;

    /**
     * 角色能级（sys_role.data_scope 的最小值，数字越小越宽）
     */
    private Integer roleDataScope;

    /**
     * 用户菜单列表（用于前端菜单渲染）
     */
    private List<Object> menus;

    /**
     * 最后登录时间
     */
    private java.time.LocalDateTime lastLoginTime;

    /**
     * 最后登录IP
     */
    private String lastLoginIp;

    /**
     * 权限加载时间
     */
    private java.time.LocalDateTime permissionLoadTime;

    /**
     * 检查是否有指定权限
     *
     * @param permission 权限标识
     * @return 是否有权限
     */
    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }

    /**
     * 检查是否有任一权限
     *
     * @param permissions 权限标识数组
     * @return 是否有权限
     */
    public boolean hasAnyPermission(String... permissions) {
        if (this.permissions == null || permissions == null) {
            return false;
        }
        for (String permission : permissions) {
            if (this.permissions.contains(permission)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查是否有指定角色
     *
     * @param role 角色标识
     * @return 是否有角色
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    /**
     * 检查是否有任一角色
     *
     * @param roles 角色标识数组
     * @return 是否有角色
     */
    public boolean hasAnyRole(String... roles) {
        if (this.roles == null || roles == null) {
            return false;
        }
        for (String role : roles) {
            if (this.roles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查是否可以访问指定部门
     *
     * @param deptId 部门ID
     * @return 是否可以访问
     */
    public boolean canAccessDept(UUID deptId) {
        return managedDeptIds != null && managedDeptIds.contains(deptId);
    }

    /**
     * 检查是否为超级管理员
     *
     * @return 是否为超级管理员
     */
    public boolean isSuperAdmin() {
        return Boolean.TRUE.equals(this.superAdmin);
    }

    /**
     * 添加权限
     *
     * @param permission 权限标识
     */
    public void addPermission(String permission) {
        if (this.permissions == null) {
            this.permissions = new java.util.HashSet<>();
        }
        this.permissions.add(permission);
    }

    /**
     * 添加角色
     *
     * @param role 角色标识
     */
    public void addRole(String role) {
        if (this.roles == null) {
            this.roles = new java.util.ArrayList<>();
        }
        if (!this.roles.contains(role)) {
            this.roles.add(role);
        }
    }

    /**
     * 添加管辖部门ID
     *
     * @param deptId 部门ID
     */
    public void addManagedDeptId(UUID deptId) {
        if (this.managedDeptIds == null) {
            this.managedDeptIds = new java.util.ArrayList<>();
        }
        if (!this.managedDeptIds.contains(deptId)) {
            this.managedDeptIds.add(deptId);
        }
    }
}
