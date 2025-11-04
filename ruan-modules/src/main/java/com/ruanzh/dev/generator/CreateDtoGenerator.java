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

public class CreateDtoGenerator implements IGenerator {

    private final String dtoTemplatePath = "/templates/code/createDto.tpl";

    @Override
    public String getTemplatePath() {
        return dtoTemplatePath;
    }

    @Override
    public void setTemplatePath(String templatePath) {
        //
    }

    @Override
    public void generate(Table table, GlobalConfig globalConfig) {
        String className = table.buildEntityClassName().concat("CR");
        PackageConfig packageConfig = globalConfig.getPackageConfig();
        String packageName = packageConfig.getEntityPackage().concat(".dto");

        Path filePath = Paths.get(packageConfig.getSourceDir(), packageName.replace(".", "/"), className.concat(".java"));

        Map<String, Object> params = new HashMap<>(6);
        params.put("table", table);
        params.put("package", packageName);
        params.put("className", className);
        params.put("classComment", className.concat(" ").concat(table.getComment().replace("表", "")).concat("创建请求体"));
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("entityConfig", globalConfig.getEntityConfig());
        params.put("imports", buildImport(table));

        globalConfig.getTemplateConfig().getTemplate().generate(params, dtoTemplatePath, filePath.toFile());
    }

    private Set<String> buildImport(Table table) {
        Set<String> baseType = new HashSet<>();
        baseType.add("java.lang.Integer");
        baseType.add("java.lang.String");
        baseType.add("java.lang.Long");
        Set<String> hashSet = new HashSet<>();
        table.getColumns().forEach(column -> {
            if (!column.isPrimaryKey() && !baseType.contains(column.getPropertyType())) {
                hashSet.add(column.getPropertyType());
            }
        });
        return hashSet;
    }

}
