package com.ruanzh.dev;

import com.mybatisflex.codegen.config.EntityConfig;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.config.PackageConfig;
import com.mybatisflex.codegen.entity.Column;
import com.mybatisflex.codegen.entity.Table;
import com.mybatisflex.codegen.generator.IGenerator;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

public class DtoGenerator implements IGenerator {

    private final String dtoTemplatePath = "/templates/code/dto.tpl";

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
        if (!globalConfig.isEntityGenerateEnable()) {
            return;
        }
        PackageConfig packageConfig = globalConfig.getPackageConfig();
        EntityConfig entityConfig = globalConfig.getEntityConfig();

        String entityPackagePath = packageConfig.getEntityPackage().concat(".dto").replace(".", "/");
        String dtoFileName = table.buildEntityClassName().concat("Dto").concat(".java");
        File dtoFile = new File(packageConfig.getSourceDir(), entityPackagePath + "/" +
                dtoFileName);

        table.buildImports(false);
        Map<String, Object> params = new HashMap<>(7);
        params.put("table", table);
        params.put("entityPackageName", packageConfig.getEntityPackage());
        params.put("entityConfig", entityConfig);
        params.put("entityClassName", table.buildEntityClassName());
        params.put("packageConfig", packageConfig);
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("isBase", false);

        globalConfig.getTemplateConfig().getTemplate().generate(params, dtoTemplatePath, dtoFile);
    }

    public List<String> buildImports(Table table, GlobalConfig globalConfig) {
        Set<String> imports = new HashSet<>();

        EntityConfig entityConfig = globalConfig.getEntityConfig();


        for (Column column : table.getColumns()) {
            imports.addAll(column.getImportClasses());
        }


        return imports.stream().sorted(Comparator.naturalOrder()).collect(Collectors.toList());
    }
}
