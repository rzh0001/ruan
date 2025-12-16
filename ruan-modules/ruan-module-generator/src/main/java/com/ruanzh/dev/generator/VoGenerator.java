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
 * VO生成器
 * 用于生成视图对象VO类
 */
public class VoGenerator implements IGenerator {

    private String templatePath;

    public VoGenerator(String templatePath) {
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

        String className = table.buildEntityClassName().concat(dtoConfig.getVoClassSuffix());
        PackageConfig packageConfig = globalConfig.getPackageConfig();

        // VO放在entity.vo包中
        Path filePath = Paths.get(packageConfig.getSourceDir(), globalConfig.getEntityPackage().concat(".vo").replace(".", "/"), className.concat(".java"));


        if (filePath.toFile().exists() && !dtoConfig.isOverwriteEnable()) {
            return;
        }

        Map<String, Object> params = new HashMap<>(7);
        params.put("table", table);
        params.put("className", className);
        params.put("classComment", className.concat(" ").concat(table.getComment().replace("表", "")).concat("视图对象"));
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("entityConfig", globalConfig.getEntityConfig());
        params.put("packageConfig", globalConfig.getPackageConfig());
        params.put("voPackage", "entity.vo");
        params.put("imports", buildImport(table));
        params.putAll(customConfig);

        globalConfig.getTemplateConfig().getTemplate().generate(params, templatePath, filePath.toFile());
        System.out.println("vo ---> " + filePath);
    }

    private Set<String> buildImport(Table table) {
        Set<String> hashSet = new HashSet<>();
        table.getColumns().forEach(column -> {
            // VO包含所有字段用于数据展示
            if (!baseTypes.contains(column.getPropertyType())) {
                hashSet.add(column.getPropertyType());
            }
        });
        return hashSet;
    }
}