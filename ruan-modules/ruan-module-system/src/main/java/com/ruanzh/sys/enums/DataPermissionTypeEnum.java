package com.ruanzh.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据权限类型枚举
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
@AllArgsConstructor
public enum DataPermissionTypeEnum {

    /**
     * 查看权限
     */
    VIEW(1, "查看权限"),

    /**
     * 编辑权限
     */
    EDIT(2, "编辑权限"),

    /**
     * 删除权限
     */
    DELETE(3, "删除权限");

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
     * @return 数据权限类型枚举
     */
    public static DataPermissionTypeEnum valueOf(Integer value) {
        if (value == null) {
            return null;
        }
        for (DataPermissionTypeEnum type : values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }
        return null;
    }
}