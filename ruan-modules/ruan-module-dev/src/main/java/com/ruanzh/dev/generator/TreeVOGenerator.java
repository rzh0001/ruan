package com.ruanzh.dev.generator;

import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.entity.Table;
import com.mybatisflex.codegen.generator.IGenerator;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * TreeVO 生成器
 * 用于生成树形结构的视图对象
 *
 * @author ruanzh
 * @since 1.0
 */
public class TreeVOGenerator implements IGenerator {

    private String templatePath;

    public TreeVOGenerator(String templatePath) {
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
        if (!globalConfig.isEntityGenerateEnable()) {
            return;
        }

        // 检查表是否有树形结构（是否包含parent_id字段）
        boolean hasParentId = table.getColumns().stream()
                .anyMatch(column -> "parent_id".equalsIgnoreCase(column.getName()));
        
        if (!hasParentId) {
            System.out.println("表 " + table.getName() + " 不是树形结构，跳过TreeVO生成");
            return;
        }

        String entityClassName = table.buildEntityClassName();
        String treeVOClassName = entityClassName + "TreeVO";
        
        // 构建输出路径
        String packagePath = globalConfig.getEntityPackage().replace(".", "/");
        String outputPath = globalConfig.getSourceDir() + "/" + packagePath + "/vo/" + treeVOClassName + ".java";

        // 检查文件是否存在，如果存在且不允许覆盖则跳过
        File outputFile = new File(outputPath);
        if (outputFile.exists() && !globalConfig.getEntityConfig().isOverwriteEnable()) {
            System.out.println("TreeVO文件已存在，跳过生成: " + outputPath);
            return;
        }

        // 准备模板变量
        Map<String, Object> params = new HashMap<>();
        params.put("table", table);
        params.put("entityClassName", entityClassName);
        params.put("treeVOClassName", treeVOClassName);
        params.put("packageConfig", globalConfig.getPackageConfig());
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("withSwagger", globalConfig.getEntityConfig().isWithSwagger());
        params.put("swaggerVersion", globalConfig.getEntityConfig().getSwaggerVersion());

        // 生成代码
        globalConfig.getTemplateConfig().getTemplate().generate(params, templatePath, outputFile);
        
        System.out.println("TreeVO生成完成: " + outputPath);
    }
}