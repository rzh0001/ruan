package com.ruanzh.dev.config;

import com.mybatisflex.codegen.config.PackageConfig;
import com.mybatisflex.core.util.StringUtil;

public class MyPackageConfig extends PackageConfig {

    /**
     * dto 所在包。
     */
    private String dtoPackage;
    /**
     * mapstruct 所在包。
     */
    private String mapstructPackage;

    public String getDtoPackage() {
        if (StringUtil.noText(dtoPackage)) {
            return getDtoPackage().concat(".dto");
        }
        return dtoPackage;
    }

    public void setDtoPackage(String dtoPackage) {
        this.dtoPackage = dtoPackage;
    }

    public String getMapstructPackage() {
        if (StringUtil.noText(mapstructPackage)) {
            return getMapstructPackage().concat(".struct");
        }
        return mapstructPackage;
    }

    public void setMapstructPackage(String mapstructPackage) {
        this.mapstructPackage = mapstructPackage;
    }
}
