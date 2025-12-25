package com.ruanzh.dev.config;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 前端代码生成配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Getter
@Setter
public class FrontendConfig implements Serializable {
    
    /**
     * 前端项目根目录（相对于项目根目录）
     * 例如：ruan-frontend
     */
    private String frontendDir = "ruan-frontend";
    
    /**
     * 前端模块目录（相对于frontendDir）
     * 例如：src/modules
     */
    private String modulesDir = "src/modules";
    
    /**
     * 前端页面目录（相对于frontendDir）
     * 例如：src/app/(dashboard)
     */
    private String pagesDir = "src/app/(dashboard)";
    
    /**
     * 模块名称（如：system）
     */
    private String moduleName;
    
    /**
     * 实体名称（小写，如：account、role）
     */
    private String entityName;
    
    /**
     * 是否覆盖已存在的文件
     */
    private boolean overwriteEnable = false;
    
    /**
     * 是否生成路由页面
     */
    private boolean generateRoute = true;
    
    /**
     * 是否生成README文档
     */
    private boolean generateReadme = true;
    
    /**
     * API基础路径（如：/api）
     */
    private String apiBasePath = "/api";
    
    /**
     * 前端生成类型
     */
    private FrontendGenerationType generationType = FrontendGenerationType.CRUD;
    
    /**
     * 前端生成类型枚举
     */
    public enum FrontendGenerationType {
        /**
         * 普通CRUD页面
         * 生成：类型定义、API、Hooks、表单、列表页面
         */
        CRUD,
        
        /**
         * 树形管理页面
         * 生成：类型定义、API、Hooks、表单、主页面、列表面板、树形面板
         */
        TREE
    }
}
