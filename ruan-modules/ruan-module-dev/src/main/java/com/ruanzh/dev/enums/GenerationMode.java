package com.ruanzh.dev.enums;

/**
 * 代码生成模式枚举
 *
 * @author ruanzh
 * @since 1.0
 */
public enum GenerationMode {
    
    /**
     * 普通CRUD模式
     */
    CRUD(1, "普通CRUD"),
    
    /**
     * 树形结构模式
     */
    TREE(2, "树形结构"),
    
    /**
     * 母子表模式（如字典表和字典数据表的关系）
     */
    PARENT_CHILD(3, "母子表模式");
    
    private final Integer code;
    private final String description;
    
    GenerationMode(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public Integer getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    /**
     * 根据代码获取枚举
     */
    public static GenerationMode fromCode(Integer code) {
        if (code == null) {
            return CRUD;
        }
        for (GenerationMode mode : values()) {
            if (mode.code.equals(code)) {
                return mode;
            }
        }
        return CRUD;
    }
    
    /**
     * 是否为树形结构模式
     */
    public boolean isTreeMode() {
        return this == TREE;
    }
    
    /**
     * 是否为母子表模式
     */
    public boolean isParentChildMode() {
        return this == PARENT_CHILD;
    }
    
    /**
     * 是否为普通CRUD模式
     */
    public boolean isCrudMode() {
        return this == CRUD;
    }
}