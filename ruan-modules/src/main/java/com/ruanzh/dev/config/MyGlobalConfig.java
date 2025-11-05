package com.ruanzh.dev.config;

import com.mybatisflex.codegen.config.GlobalConfig;

public class MyGlobalConfig extends GlobalConfig {
    private boolean dtoGenerateEnable;

    public boolean isDtoGenerateEnable() {
        return dtoGenerateEnable;
    }

    public void setDtoGenerateEnable(boolean dtoGenerateEnable) {
        this.dtoGenerateEnable = dtoGenerateEnable;
    }

    public DtoConfig enableDto() {
        this.dtoGenerateEnable = true;
        return getDtoConfig();
    }

    public DtoConfig getDtoConfig() {
        return (DtoConfig) this.getCustomConfig().get("dtoConfig");
    }

    public void setDtoConfig(DtoConfig dtoConfig) {
        this.getCustomConfig().put("dtoConfig", dtoConfig);
    }

}
