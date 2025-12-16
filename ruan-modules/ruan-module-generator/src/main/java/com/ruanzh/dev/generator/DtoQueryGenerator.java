package com.ruanzh.dev.generator;

import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.config.PackageConfig;
import com.mybatisflex.codegen.entity.Table;
import com.mybatisflex.codegen.generator.IGenerator;
import com.ruanzh.dev.config.DtoConfig;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.ruanzh.dev.DevConstants.baseTypes;

/**
 * QueryDto生成器
 * 用于生成查询参数DTO类
 */
public class DtoQueryGenerator implements IGenerator {

    private String templatePath;

    public DtoQueryGenerator(String templatePath) {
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
        Map<String, Object> customConfig = globalConfig.getCustomConfig();
        DtoConfig dtoConfig = (DtoConfig) customConfig.get("dtoConfig");

        String className = table.buildEntityClassName().concat(dtoConfig.getQueryDtoClassSuffix());
        PackageConfig packageConfig = globalConfig.getPackageConfig();

        // 修复包路径配置
        String dtoPackagePath = dtoConfig.getSourceDir().replace(".", "/");
        Path filePath = Paths.get(packageConfig.getSourceDir(), dtoPackagePath, className.concat(".java"));

        if (filePath.toFile().exists() && !dtoConfig.isOverwriteEnable()) {
            return;
        }

        Map<String, Object> params = new HashMap<>(7);
        params.put("table", table);
        params.put("className", className);
        params.put("classComment", className.concat(" ").concat(table.getComment().replace("表", "")).concat("查询参数"));
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("entityConfig", globalConfig.getEntityConfig());
        params.put("packageConfig", globalConfig.getPackageConfig());
        params.put("imports", buildImport(table));
        params.putAll(customConfig);

        globalConfig.getTemplateConfig().getTemplate().generate(params, templatePath, filePath.toFile());
        System.out.println("dto ---> " + filePath);
    }

    private Set<String> buildImport(Table table) {
        Set<String> hashSet = new HashSet<>();
        table.getColumns().forEach(column -> {
            // QueryDto通常包含所有字段用于查询条件
            if (!baseTypes.contains(column.getPropertyType())) {
                hashSet.add(column.getPropertyType());
            }
        });
        return hashSet;
    }
}