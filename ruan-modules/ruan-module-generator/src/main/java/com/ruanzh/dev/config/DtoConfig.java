package com.ruanzh.dev.config;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
public class DtoConfig implements Serializable {
    /**
     * 代码生成目录，当未配置时，使用 PackageConfig 的配置
     */
    private String sourceDir;

    /**
     * Controller 类的前缀。
     */
    private String classPrefix = "";

    /**
     * createDto 类的后缀。
     */
    private String createDtoClassSuffix = "CreateDto";

    /**
     * controller 创建接口变量名
     */
    private String crVarName = "createDto";
    /**
     * updateDto 类的后缀。
     */
    private String updateDtoClassSuffix = "UpdateDto";
    /**
     * controller 更新接口变量名
     */
    private String urVarName = "updateDto";

    /**
     * queryDto 类的后缀。
     */
    private String queryDtoClassSuffix = "QueryDto";

    /**
     * controller 查询接口变量名
     */
    private String queryVarName = "queryDto";

    /**
     * vo 类的后缀。
     */
    private String voClassSuffix = "VO";

    /**
     * 自定义 Dto 的父类。
     */
    private Class<?> superClass;

    /**
     * 是否覆盖之前生成的文件。
     */
    private boolean overwriteEnable;
}
