package com.ruanzh.dev.config;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 后端代码生成配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
@Setter
public class BackendConfig implements Serializable {
    
    /**
     * 后端生成类型
     */
    private BackendGenerationType generationType = BackendGenerationType.CRUD;
    
    /**
     * 是否覆盖已存在的文件
     */
    private boolean overwriteEnable = false;
    
    /**
     * 后端生成类型枚举
     */
    public enum BackendGenerationType {
        /**
         * 普通CRUD
         * 生成：标准的CRUD接口和实现
         */
        CRUD,
        
        /**
         * 树形结构
         * 生成：CRUD接口 + 树形查询接口 + TreeVO + 树形构建逻辑
         */
        TREE
    }
}