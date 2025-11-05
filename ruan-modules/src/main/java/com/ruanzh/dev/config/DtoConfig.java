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
    private String createDtoClassSuffix = "CR";

    /**
     * updateDto 类的后缀。
     */
    private String updateDtoClassSuffix = "UR";

    /**
     * 自定义 Dto 的父类。
     */
    private Class<?> superClass;

    /**
     * 是否覆盖之前生成的文件。
     */
    private boolean overwriteEnable;
}
