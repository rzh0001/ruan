package com.ruanzh.sys.constant;

/**
 * 权限系统常量
 *
 * @author ruanzh
 * @since 1.0
 */
public class PermissionConstants {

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
