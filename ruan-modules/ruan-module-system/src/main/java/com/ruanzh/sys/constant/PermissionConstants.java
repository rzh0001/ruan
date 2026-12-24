package com.ruanzh.sys.constant;

/**
 * 权限系统常量
 *
 * @author ruanzh
 * @since 1.0
 */
public class PermissionConstants {

    /**
     * 角色作用域常量（{@code sys_role.scope}）。
     *
     * <p>系统域与项目域两个正交权限域复用同一套 {@code sys_role} + {@code sys_role_permission} +
     * {@code sys_permission} 表，靠 scope 区分：{@code system}=系统角色（全局权限），
     * {@code project}=项目角色（项目内权限，PM 模块成员 role_id 指向它）。</p>
     */
    public static class RoleScope {

        /** 系统角色（全局权限，角色管理默认过滤维度）。 */
        public static final String SYSTEM = "system";

        /** 项目角色（项目内权限，PM 模块使用）。 */
        public static final String PROJECT = "project";
    }

    /**
     * 数据权限范围常量（委托 commons 层 {@link com.ruanzh.constant.DataScopeConstants}，单一来源）
     */
    public static class DataScope {
        /** 全部数据权限 - 超级管理员 */
        public static final Integer ALL = com.ruanzh.constant.DataScopeConstants.ALL;

        /** 本部门及下级部门 - 部门主管 */
        public static final Integer DEPT_AND_CHILD = com.ruanzh.constant.DataScopeConstants.DEPT_AND_CHILD;

        /** 本部门数据权限 - 部门员工 */
        public static final Integer DEPT_ONLY = com.ruanzh.constant.DataScopeConstants.DEPT_ONLY;

        /** 仅本人数据权限 - 普通员工 */
        public static final Integer SELF_ONLY = com.ruanzh.constant.DataScopeConstants.SELF_ONLY;

        /** 自定义数据权限 - 特殊分配 */
        public static final Integer CUSTOM = com.ruanzh.constant.DataScopeConstants.CUSTOM;
    }
}
