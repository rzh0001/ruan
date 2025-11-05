package com.ruanzh.dev.config;

import com.mybatisflex.codegen.config.TemplateConfig;
import com.mybatisflex.codegen.generator.GeneratorFactory;
import com.ruanzh.dev.DevContants;

/**
 * 自定义模板配置
 *
 * @author ruanzh
 * @since 1.0
 */
public class MyTemplateConfig extends TemplateConfig {

    public String getCreateDtoTemplate() {
        return GeneratorFactory.getGenerator(DevContants.CREATE_DTO).getTemplatePath();
    }

    public TemplateConfig setCreateDto(String path) {
        GeneratorFactory.getGenerator(DevContants.CREATE_DTO).setTemplatePath(path);
        return this;
    }

    public String getUpdateDtoTemplate() {
        return GeneratorFactory.getGenerator(DevContants.UPDATE_DTO).getTemplatePath();
    }

    public TemplateConfig setUpdateDto(String path) {
        GeneratorFactory.getGenerator(DevContants.UPDATE_DTO).setTemplatePath(path);
        return this;
    }

}
