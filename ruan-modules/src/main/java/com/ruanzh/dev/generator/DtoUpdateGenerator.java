package com.ruanzh.dev.generator;

import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.config.PackageConfig;
import com.mybatisflex.codegen.entity.Table;
import com.mybatisflex.codegen.generator.IGenerator;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.ruanzh.dev.DevContants.baseTypes;

public class DtoUpdateGenerator implements IGenerator {

    private String templatePath;

    public DtoUpdateGenerator(String templatePath) {
        this.templatePath = templatePath;
    }

    @Override
    public String getTemplatePath() {
        return templatePath;
    }

    @Override
    public void setTemplatePath(String templatePath) {
        this.templatePath = templatePath;
    }

    @Override
    public void generate(Table table, GlobalConfig globalConfig) {

        String className = table.buildEntityClassName().concat("UR");
        PackageConfig packageConfig = globalConfig.getPackageConfig();
        String packageName = packageConfig.getEntityPackage().concat(".dto");

        Path filePath = Paths.get(packageConfig.getSourceDir(), packageName.replace(".", "/"), className.concat(".java"));

        Map<String, Object> params = new HashMap<>(7);
        params.put("table", table);
        params.put("package", packageName);
        params.put("className", className);
        params.put("classComment", className.concat(" ").concat(table.getComment().replace("表", "")).concat("更新请求体"));
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("entityConfig", globalConfig.getEntityConfig());
        params.put("packageConfig", globalConfig.getPackageConfig());
        params.put("customConfig", globalConfig.getCustomConfig());
        params.put("imports", buildImport(table));
        params.putAll(globalConfig.getCustomConfig());

        globalConfig.getTemplateConfig().getTemplate().generate(params, templatePath, filePath.toFile());
    }

    private Set<String> buildImport(Table table) {
        Set<String> hashSet = new HashSet<>();
        table.getColumns().forEach(column -> {
            if (!baseTypes.contains(column.getPropertyType())) {
                hashSet.add(column.getPropertyType());
            }
        });
        return hashSet;
    }
}
