package com.ruanzh.dev.generator;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.entity.Column;
import com.mybatisflex.codegen.entity.Table;
import com.mybatisflex.codegen.generator.IGenerator;
import com.ruanzh.dev.config.FrontendConfig;
import com.ruanzh.dev.template.CustomEnjoyTemplate;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 前端代码生成器
 * 生成完整的前端模块代码，包括类型定义、API、组件、页面等
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class FrontendCodeGenerator implements IGenerator {
    
    private final FrontendConfig frontendConfig;
    
    public FrontendCodeGenerator(FrontendConfig frontendConfig) {
        this.frontendConfig = frontendConfig;
    }
    
    /**
     * 将后端实体名转换为前端友好的名称
     * 根据表名去掉表前缀后转换为小写
     * 例如：sys_account -> account, binance_order -> order
     */
    private String convertToFrontendName(Table table) {
        String tableName = table.getName();
        
        // 查找第一个下划线的位置
        int underscoreIndex = tableName.indexOf('_');
        if (underscoreIndex > 0) {
            // 去掉表前缀（包括下划线）
            String nameWithoutPrefix = tableName.substring(underscoreIndex + 1);
            // 转换为驼峰命名，然后首字母小写
            return StrUtil.toCamelCase(nameWithoutPrefix);
        }
        
        // 如果没有下划线，直接转换为驼峰命名
        return StrUtil.toCamelCase(tableName);
    }
    
    /**
     * 将后端实体名转换为前端组件名
     * 根据表名去掉表前缀后转换为首字母大写的驼峰命名
     * 例如：sys_account -> Account, binance_order -> Order
     */
    private String convertToFrontendComponentName(Table table) {
        String tableName = table.getName();
        
        // 查找第一个下划线的位置
        int underscoreIndex = tableName.indexOf('_');
        if (underscoreIndex > 0) {
            // 去掉表前缀（包括下划线）
            String nameWithoutPrefix = tableName.substring(underscoreIndex + 1);
            // 转换为驼峰命名，首字母大写
            return StrUtil.upperFirst(StrUtil.toCamelCase(nameWithoutPrefix));
        }
        
        // 如果没有下划线，直接转换为驼峰命名，首字母大写
        return StrUtil.upperFirst(StrUtil.toCamelCase(tableName));
    }
    
    @Override
    public void generate(Table table, GlobalConfig globalConfig) {
        String entityClassName = table.buildEntityClassName();
        String frontendEntityName = convertToFrontendName(table);
        
        // 设置实体名称为前端友好的名称
        frontendConfig.setEntityName(frontendEntityName);
        
        // 构建模板变量
        Map<String, Object> params = buildTemplateParams(table, globalConfig);
        
        // 根据生成类型决定生成哪些文件
        FrontendConfig.FrontendGenerationType generationType = frontendConfig.getGenerationType();
        
        // 基础文件（所有类型都需要）
        generateTypeDefinitions(params, globalConfig);
        generateApiFile(params, globalConfig);
        generateHooksFile(params, globalConfig);
        generateFormComponent(params, globalConfig);
        generateIndexFile(params, globalConfig);
        
        if (generationType == FrontendConfig.FrontendGenerationType.TREE) {
            // 树形管理页面：生成主页面、列表面板、树形面板
            generateMainPageComponent(params, globalConfig);
            generateListPanelComponent(params, globalConfig);
            generateTreePanelComponent(params, globalConfig);
            log.info("生成树形管理页面：{} ({}) -> {}", entityClassName, table.getName(), frontendEntityName);
        } else {
            // 普通CRUD页面：生成主页面、列表面板（不生成树形面板）
            generateMainPageComponent(params, globalConfig);
            generateListPanelComponent(params, globalConfig);
            log.info("生成CRUD页面：{} ({}) -> {}", entityClassName, table.getName(), frontendEntityName);
        }
        
        // 可选文件
        generateRoutePage(params, globalConfig);
        
        if (frontendConfig.isGenerateReadme()) {
            generateReadmeFile(params, globalConfig);
        }
        
        log.info("前端代码生成完成：{} -> 类型: {}", frontendEntityName, generationType);
    }
    
    /**
     * 构建模板参数
     */
    private Map<String, Object> buildTemplateParams(Table table, GlobalConfig globalConfig) {
        Map<String, Object> params = new HashMap<>();
        
        String entityClassName = table.buildEntityClassName();
        String entityName = StrUtil.lowerFirst(entityClassName);
        String entityNameKebab = StrUtil.toSymbolCase(entityClassName, '-');
        
        // 前端友好的命名转换 - 基于表名而不是实体类名
        String frontendEntityName = convertToFrontendName(table);
        String frontendComponentName = convertToFrontendComponentName(table);
        
        // 处理表注释，去掉"表"字
        String tableComment = table.getComment();
        if (tableComment != null && tableComment.endsWith("表")) {
            tableComment = tableComment.substring(0, tableComment.length() - 1);
        }
        
        // 基础信息
        params.put("table", table);
        params.put("entityClassName", entityClassName);
        params.put("entityName", entityName);
        params.put("entityNameKebab", entityNameKebab);
        params.put("frontendEntityName", frontendEntityName);
        params.put("frontendComponentName", frontendComponentName);
        params.put("tableComment", tableComment);
        params.put("moduleName", frontendConfig.getModuleName());
        params.put("apiBasePath", frontendConfig.getApiBasePath());
        
        // 生成类型信息
        params.put("generationType", frontendConfig.getGenerationType());
        params.put("isTreeMode", frontendConfig.getGenerationType() == FrontendConfig.FrontendGenerationType.TREE);
        params.put("isCrudMode", frontendConfig.getGenerationType() == FrontendConfig.FrontendGenerationType.CRUD);
        
        // 添加全局配置
        params.put("javadocConfig", globalConfig.getJavadocConfig());
        params.put("entityConfig", globalConfig.getEntityConfig());
        params.put("packageConfig", globalConfig.getPackageConfig());
        
        // 添加工具函数
        params.put("firstCharToLowerCase", (java.util.function.Function<String, String>) StrUtil::lowerFirst);
        params.put("hasText", (java.util.function.Function<String, Boolean>) StrUtil::isNotBlank);
        params.put("date", (java.util.function.Supplier<String>) () -> java.time.LocalDateTime.now().toString());
        
        return params;
    }

    
    /**
     * 生成类型定义文件
     */
    private void generateTypeDefinitions(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendEntityName") + ".types.ts";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/types.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成API文件
     */
    private void generateApiFile(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendEntityName") + ".api.ts";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/api.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成Hooks文件
     */
    private void generateHooksFile(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendEntityName") + ".hooks.ts";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/hooks.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成表单组件
     */
    private void generateFormComponent(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendComponentName") + "Form.tsx";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/form.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成主页面组件（包含页面标题、功能按钮、左右布局）
     */
    private void generateMainPageComponent(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendComponentName") + "Page.tsx";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/mainPage.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成列表面板组件（右侧列表管理面板）
     */
    private void generateListPanelComponent(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendComponentName") + "ListPanel.tsx";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/listPanel.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成树形面板组件（左侧树形结构面板）
     */
    private void generateTreePanelComponent(Map<String, Object> params, GlobalConfig globalConfig) {
        String fileName = params.get("frontendComponentName") + "TreePanel.tsx";
        Path filePath = buildModuleFilePath(fileName);
        generateFile(params, "/templates/frontend/treePanel.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成模块导出文件
     */
    private void generateIndexFile(Map<String, Object> params, GlobalConfig globalConfig) {
        Path filePath = buildModuleFilePath("index.ts");
        generateFile(params, "/templates/frontend/index.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成路由页面
     */
    private void generateRoutePage(Map<String, Object> params, GlobalConfig globalConfig) {
        if (!frontendConfig.isGenerateRoute()) {
            return;
        }
        
        Path filePath = buildRouteFilePath(params);
        generateFile(params, "/templates/frontend/routePage.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成README文件
     */
    private void generateReadmeFile(Map<String, Object> params, GlobalConfig globalConfig) {
        Path filePath = buildModuleFilePath("README.md");
        generateFile(params, "/templates/frontend/readme.tpl", filePath, globalConfig);
    }
    
    /**
     * 生成文件的通用方法
     */
    private void generateFile(Map<String, Object> params, String templatePath, Path filePath, GlobalConfig globalConfig) {
        File file = filePath.toFile();
        
        if (file.exists() && !frontendConfig.isOverwriteEnable()) {
            log.warn("文件已存在，跳过生成：{}", filePath);
            return;
        }
        
        try {
            // 确保目录存在
            FileUtil.mkdir(file.getParentFile());
            
            // 使用自定义模板引擎生成文件
            CustomEnjoyTemplate template = new CustomEnjoyTemplate();
            template.generate(params, templatePath, file);
            log.info("生成文件：{}", filePath);
        } catch (Exception e) {
            log.error("生成文件失败：{}", filePath, e);
        }
    }
    
    /**
     * 构建模块文件路径
     */
    private Path buildModuleFilePath(String fileName) {
        return Paths.get(
                frontendConfig.getFrontendDir(),
                frontendConfig.getModulesDir(),
                frontendConfig.getModuleName(),
                frontendConfig.getEntityName(), // 这里已经是前端友好的名称
                fileName
        );
    }
    
    /**
     * 构建路由文件路径
     */
    private Path buildRouteFilePath(Map<String, Object> params) {
        String frontendEntityName = (String) params.get("frontendEntityName");
        return Paths.get(
                frontendConfig.getFrontendDir(),
                frontendConfig.getPagesDir(),
                frontendConfig.getModuleName(),
                frontendEntityName, // 使用前端友好的名称
                "page.tsx"
        );
    }
    
    @Override
    public String getTemplatePath() {
        return "/templates/frontend/";
    }
    
    @Override
    public void setTemplatePath(String templatePath) {
        // 前端生成器使用多个模板，不需要设置单一模板路径
    }
}