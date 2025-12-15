package com.ruanzh.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 权限类型枚举
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
@AllArgsConstructor
public enum PermissionTypeEnum {

    /**
     * 菜单权限
     */
    MENU(1, "菜单权限"),

    /**
     * 按钮权限
     */
    BUTTON(2, "按钮权限"),

    /**
     * 接口权限
     */
    API(3, "接口权限");

    /**
     * 类型值
     */
    private final Integer value;

    /**
     * 类型描述
     */
    private final String description;

    /**
     * 根据值获取枚举
     *
     * @param value 类型值
     * @return 权限类型枚举
     */
    public static PermissionTypeEnum valueOf(Integer value) {
        if (value == null) {
            return null;
        }
        for (PermissionTypeEnum type : values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }
        return null;
    }
}