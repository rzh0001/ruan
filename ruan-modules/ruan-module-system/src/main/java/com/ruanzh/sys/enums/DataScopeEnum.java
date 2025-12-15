package com.ruanzh.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据权限范围枚举
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
@AllArgsConstructor
public enum DataScopeEnum {

    /**
     * 全部数据权限 - 超级管理员
     */
    ALL(1, "全部数据权限"),

    /**
     * 本部门及下级部门 - 部门主管
     */
    DEPT_AND_CHILD(2, "本部门及下级部门"),

    /**
     * 本部门数据权限 - 部门员工
     */
    DEPT_ONLY(3, "本部门数据权限"),

    /**
     * 仅本人数据权限 - 普通员工
     */
    SELF_ONLY(4, "仅本人数据权限"),

    /**
     * 自定义数据权限 - 特殊分配
     */
    CUSTOM(5, "自定义数据权限");

    /**
     * 权限值
     */
    private final Integer value;

    /**
     * 权限描述
     */
    private final String description;

    /**
     * 根据值获取枚举
     *
     * @param value 权限值
     * @return 数据权限范围枚举
     */
    public static DataScopeEnum valueOf(Integer value) {
        if (value == null) {
            return null;
        }
        for (DataScopeEnum scope : values()) {
            if (scope.getValue().equals(value)) {
                return scope;
            }
        }
        return null;
    }
}