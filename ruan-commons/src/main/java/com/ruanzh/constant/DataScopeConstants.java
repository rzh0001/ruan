package com.ruanzh.constant;

/**
 * 数据权限范围常量（commons 层共享）。
 *
 * <p>置于 commons 层以便 ruan-commons 中的数据权限方言等组件使用，
 * 避免跨模块依赖 system 模块的 {@code PermissionConstants}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class DataScopeConstants {

    private DataScopeConstants() {
    }

    /** 全部数据权限 - 超级管理员 */
    public static final int ALL = 1;

    /** 本部门及下级部门 - 部门主管 */
    public static final int DEPT_AND_CHILD = 2;

    /** 本部门数据权限 - 部门员工 */
    public static final int DEPT_ONLY = 3;

    /** 仅本人数据权限 - 普通员工 */
    public static final int SELF_ONLY = 4;

    /** 自定义数据权限 - 特殊分配 */
    public static final int CUSTOM = 5;
}