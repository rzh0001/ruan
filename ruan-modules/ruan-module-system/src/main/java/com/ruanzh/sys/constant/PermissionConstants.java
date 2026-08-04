package com.ruanzh.sys.constant;

/**
 * 权限系统常量
 *
 * @author ruanzh
 * @since 1.0
 */
public class PermissionConstants {

    /**
     * 数据权限范围常量
     */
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

    /**
     * 角色常量
     */
    public static class Role {
        /** 超级管理员角色 */
        public static final String SUPER_ADMIN = "ROLE_SUPER_ADMIN";
        
        /** 系统管理员角色 */
        public static final String ADMIN = "ROLE_ADMIN";
        
        /** 部门主管角色 */
        public static final String DEPT_LEADER = "ROLE_DEPT_LEADER";
        
        /** 普通用户角色 */
        public static final String USER = "ROLE_USER";
    }

    /**
     * 权限常量
     */
    public static class Permission {
        /** 系统管理权限 */
        public static final String SYSTEM_MANAGE = "system:manage";
        
        /** 用户管理权限 */
        public static final String USER_MANAGE = "user:manage";
        public static final String USER_CREATE = "user:create";
        public static final String USER_UPDATE = "user:update";
        public static final String USER_DELETE = "user:delete";
        public static final String USER_VIEW = "user:view";
        
        /** 部门管理权限 */
        public static final String DEPT_MANAGE = "dept:manage";
        public static final String DEPT_CREATE = "dept:create";
        public static final String DEPT_UPDATE = "dept:update";
        public static final String DEPT_DELETE = "dept:delete";
        public static final String DEPT_VIEW = "dept:view";
        
        /** 角色管理权限 */
        public static final String ROLE_MANAGE = "role:manage";
        public static final String ROLE_CREATE = "role:create";
        public static final String ROLE_UPDATE = "role:update";
        public static final String ROLE_DELETE = "role:delete";
        public static final String ROLE_VIEW = "role:view";
        
        /** 菜单管理权限 */
        public static final String MENU_MANAGE = "menu:manage";
        public static final String MENU_CREATE = "menu:create";
        public static final String MENU_UPDATE = "menu:update";
        public static final String MENU_DELETE = "menu:delete";
        public static final String MENU_VIEW = "menu:view";
        
        /** 权限管理权限 */
        public static final String PERMISSION_MANAGE = "permission:manage";
        public static final String PERMISSION_ASSIGN = "permission:assign";
        public static final String PERMISSION_REVOKE = "permission:revoke";
        
        /** 数据权限管理权限 */
        public static final String DATA_PERMISSION_MANAGE = "data_permission:manage";
        public static final String DATA_PERMISSION_ASSIGN = "data_permission:assign";
        public static final String DATA_PERMISSION_REVOKE = "data_permission:revoke";
    }

    /**
     * 菜单类型常量
     */
    public static class MenuType {
        /** 目录 */
        public static final Integer DIRECTORY = 1;
        
        /** 菜单 */
        public static final Integer MENU = 2;
        
        /** 按钮 */
        public static final Integer BUTTON = 3;
    }

    /**
     * 权限类型常量
     */
    public static class PermissionType {
        /** 菜单权限 */
        public static final Integer MENU = 1;
        
        /** 接口权限 */
        public static final Integer API = 2;
        
        /** 数据权限 */
        public static final Integer DATA = 3;
    }

    /**
     * 状态常量
     */
    public static class Status {
        /** 启用 */
        public static final Integer ENABLED = 1;
        
        /** 禁用 */
        public static final Integer DISABLED = 0;
    }

    /**
     * 缓存键前缀
     */
    public static class CacheKey {
        /** 用户权限缓存前缀 */
        public static final String USER_PERMISSIONS = "user:permissions:";
        
        /** 用户角色缓存前缀 */
        public static final String USER_ROLES = "user:roles:";
        
        /** 用户菜单缓存前缀 */
        public static final String USER_MENUS = "user:menus:";
        
        /** 用户管辖部门缓存前缀 */
        public static final String USER_MANAGED_DEPTS = "user:managed_depts:";
        
        /** 角色权限缓存前缀 */
        public static final String ROLE_PERMISSIONS = "role:permissions:";
        
        /** 角色菜单缓存前缀 */
        public static final String ROLE_MENUS = "role:menus:";
    }
}