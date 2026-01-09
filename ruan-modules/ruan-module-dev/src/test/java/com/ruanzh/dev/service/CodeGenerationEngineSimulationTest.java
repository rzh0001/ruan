package com.ruanzh.dev.service;

import com.jfinal.template.Engine;
import com.jfinal.template.Template;
import com.ruanzh.dev.template.TemplateUtils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

/**
 * 模拟CodeGenerationEngine的测试
 * 使用与实际代码相同的逻辑进行测试
 */
public class CodeGenerationEngineSimulationTest {

    public static void main(String[] args) {
        try {
            System.out.println("开始CodeGenerationEngine模拟测试...");
            
            // 1. 模拟实际的数据结构
            testWithActualDataStructure();
            
            System.out.println("\n✅ CodeGenerationEngine模拟测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ CodeGenerationEngine模拟测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void testWithActualDataStructure() {
        System.out.println("\n=== 使用实际数据结构测试 ===");
        
        try {
            // 1. 初始化Enjoy引擎 - 模拟CodeGenerationEngine.initEnjoyEngine()
            Engine engine = initEnjoyEngine();
            
            // 2. 构建模板数据 - 模拟CodeGenerationEngine.buildTemplateData()
            Map<String, Object> templateData = buildTemplateData();
            
            // 3. 渲染模板 - 模拟CodeGenerationEngine.renderTemplate()
            String result = renderTemplate("entity.tpl", templateData, engine);
            
            System.out.println("渲染成功！");
            System.out.println("结果长度: " + result.length());
            System.out.println("\n=== 渲染结果前500字符 ===");
            System.out.println(result.substring(0, Math.min(500, result.length())));
            
            // 验证结果
            assert result.contains("package com.ruanzh.system.entity");
            assert result.contains("public class SysTest");
            
            System.out.println("\n✅ 实际数据结构测试通过");
            
        } catch (Exception e) {
            System.err.println("❌ 实际数据结构测试失败: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }

    /**
     * 模拟CodeGenerationEngine.initEnjoyEngine()
     */
    private static Engine initEnjoyEngine() {
        // 直接创建新的引擎实例
        Engine engine = Engine.create("codeGenTest");
        engine.setToClassPathSourceFactory();
        engine.addSharedMethod(new TemplateUtils());
        engine.setDevMode(true);
        
        System.out.println("创建新的Enjoy引擎实例");
        return engine;
    }

    /**
     * 模拟CodeGenerationEngine.buildTemplateData()
     */
    private static Map<String, Object> buildTemplateData() {
        Map<String, Object> data = new HashMap<>();
        
        // 模拟DevTableConfig
        MockDevTableConfig tableConfig = new MockDevTableConfig();
        
        // 模拟DevColumnConfig列表
        List<MockDevColumnConfig> columnConfigs = createMockColumnConfigs();
        
        // 模拟CodeGeneratorConfig
        MockCodeGeneratorConfig globalConfig = new MockCodeGeneratorConfig();
        
        // 基础配置
        data.put("config", tableConfig);
        data.put("globalConfig", globalConfig);
        data.put("fields", columnConfigs);
        
        // 表信息
        data.put("tableName", tableConfig.getTableName());
        data.put("tableComment", tableConfig.getTableComment());
        data.put("className", tableConfig.getClassName());
        data.put("moduleName", tableConfig.getModuleName());
        data.put("functionName", tableConfig.getFunctionName());
        
        // 包名信息
        String packageName = globalConfig.packageName();
        data.put("basePackage", packageName);
        data.put("entityPackage", packageName + "." + tableConfig.getModuleName() + ".entity");
        data.put("entityPackageName", packageName + "." + tableConfig.getModuleName() + ".entity");
        
        // 模板需要的配置对象
        data.put("entityConfig", new MockEntityConfig());
        data.put("javadocConfig", new MockJavadocConfig());
        data.put("table", new MockTable(columnConfigs));
        data.put("isBase", false);
        
        // 工具方法
        data.put("StringUtils", new TemplateUtils());
        data.put("hasText", (java.util.function.Function<String, Boolean>) str -> str != null && !str.trim().isEmpty());
        data.put("lowerFirst", (java.util.function.Function<String, String>) str -> {
            if (str == null || str.isEmpty()) return str;
            return Character.toLowerCase(str.charAt(0)) + str.substring(1);
        });
        data.put("upperFirst", (java.util.function.Function<String, String>) str -> {
            if (str == null || str.isEmpty()) return str;
            return Character.toUpperCase(str.charAt(0)) + str.substring(1);
        });
        
        return data;
    }

    /**
     * 模拟CodeGenerationEngine.renderTemplate()
     */
    private static String renderTemplate(String templatePath, Map<String, Object> data, Engine engine) throws Exception {
        String fullPath = "templates/frontend-generator/code/" + templatePath;
        System.out.println("尝试渲染模板: " + fullPath);
        
        // 读取模板内容
        String templateContent;
        try (InputStream inputStream = CodeGenerationEngineSimulationTest.class.getClassLoader()
                .getResourceAsStream(fullPath)) {
            
            if (inputStream == null) {
                throw new RuntimeException("模板文件不存在: " + fullPath);
            }
            
            templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        
        System.out.println("模板内容读取成功，长度: " + templateContent.length());
        
        // 使用Enjoy引擎渲染模板内容
        Template template = engine.getTemplateByString(templateContent);
        return template.renderToString(data);
    }

    private static List<MockDevColumnConfig> createMockColumnConfigs() {
        List<MockDevColumnConfig> columns = new ArrayList<>();
        
        MockDevColumnConfig id = new MockDevColumnConfig();
        id.setColumnName("id");
        id.setColumnComment("主键ID");
        id.setJavaType("Long");
        id.setJavaField("id");
        id.setIsPrimaryKey(1);
        id.setIsRequired(1);
        columns.add(id);
        
        MockDevColumnConfig name = new MockDevColumnConfig();
        name.setColumnName("name");
        name.setColumnComment("名称");
        name.setJavaType("String");
        name.setJavaField("name");
        name.setIsPrimaryKey(0);
        name.setIsRequired(1);
        columns.add(name);
        
        MockDevColumnConfig status = new MockDevColumnConfig();
        status.setColumnName("status");
        status.setColumnComment("状态");
        status.setJavaType("Integer");
        status.setJavaField("status");
        status.setIsPrimaryKey(0);
        status.setIsRequired(0);
        columns.add(status);
        
        return columns;
    }

    // 模拟类
    static class MockDevTableConfig {
        public String getTableName() { return "sys_test"; }
        public String getTableComment() { return "测试表"; }
        public String getClassName() { return "SysTest"; }
        public String getModuleName() { return "system"; }
        public String getFunctionName() { return "测试管理"; }
        public Integer getIsTree() { return 0; }
    }

    static class MockDevColumnConfig {
        private String columnName;
        private String columnComment;
        private String javaType;
        private String javaField;
        private Integer isPrimaryKey;
        private Integer isRequired;
        private Integer isQueryField = 0;
        private Integer isListShow = 1;
        private String dictCode;

        // Getters and Setters
        public String getColumnName() { return columnName; }
        public void setColumnName(String columnName) { this.columnName = columnName; }
        public String getColumnComment() { return columnComment; }
        public void setColumnComment(String columnComment) { this.columnComment = columnComment; }
        public String getJavaType() { return javaType; }
        public void setJavaType(String javaType) { this.javaType = javaType; }
        public String getJavaField() { return javaField; }
        public void setJavaField(String javaField) { this.javaField = javaField; }
        public Integer getIsPrimaryKey() { return isPrimaryKey; }
        public void setIsPrimaryKey(Integer isPrimaryKey) { this.isPrimaryKey = isPrimaryKey; }
        public Integer getIsRequired() { return isRequired; }
        public void setIsRequired(Integer isRequired) { this.isRequired = isRequired; }
        public Integer getIsQueryField() { return isQueryField; }
        public void setIsQueryField(Integer isQueryField) { this.isQueryField = isQueryField; }
        public Integer getIsListShow() { return isListShow; }
        public void setIsListShow(Integer isListShow) { this.isListShow = isListShow; }
        public String getDictCode() { return dictCode; }
        public void setDictCode(String dictCode) { this.dictCode = dictCode; }
    }

    static class MockCodeGeneratorConfig {
        public String packageName() { return "com.ruanzh"; }
        public String author() { return "ruanzh"; }
        public String backendRootDir() { return "/path/to/backend"; }
        public String frontendRootDir() { return "/path/to/frontend"; }
    }

    // 模拟EntityConfig
    static class MockEntityConfig {
        public boolean isWithLombok() { return true; }
        public boolean isWithSwagger() { return false; }
        public MockSwaggerVersion getSwaggerVersion() { return new MockSwaggerVersion(); }
        public boolean isWithActiveRecord() { return false; }
        public int getJdkVersion() { return 25; }
        public boolean isLombokAllArgsConstructorEnable() { return true; }
        public boolean isLombokNoArgsConstructorEnable() { return true; }
        public String getSuperClass(Object table) { return "BaseEntity"; }
    }

    // 模拟SwaggerVersion
    static class MockSwaggerVersion {
        public String getName() { return "DOC"; }
    }

    // 模拟JavadocConfig
    static class MockJavadocConfig {
        public String getAuthor() { return "ruanzh"; }
        public String getSince() { return "1.0"; }
        public String formatColumnComment(String comment) { return comment; }
    }

    // 模拟Table
    static class MockTable {
        private List<MockDevColumnConfig> columns;
        
        public MockTable(List<MockDevColumnConfig> columns) {
            this.columns = columns;
        }
        
        public List<String> buildImports(boolean isBase) {
            List<String> imports = new ArrayList<>();
            imports.add("lombok.Data");
            imports.add("lombok.Builder");
            imports.add("lombok.experimental.Accessors");
            return imports;
        }
        
        public String getComment() { return "测试表"; }
        public String buildTableAnnotation() { return "@Table(\"sys_test\")"; }
        public String buildExtends(boolean isBase) { return " extends BaseEntity"; }
        public List<MockColumn> getColumns() {
            List<MockColumn> mockColumns = new ArrayList<>();
            for (MockDevColumnConfig col : columns) {
                mockColumns.add(new MockColumn(col));
            }
            return mockColumns;
        }
    }

    // 模拟Column
    static class MockColumn {
        private MockDevColumnConfig config;
        
        public MockColumn(MockDevColumnConfig config) {
            this.config = config;
        }
        
        public String getProperty() { return config.getJavaField(); }
        public String getPropertySimpleType() { return config.getJavaType(); }
        public String getComment() { return config.getColumnComment(); }
        public String getPropertyDefaultValue() { return null; }
        public String buildAnnotations() { 
            if (config.getIsPrimaryKey() == 1) {
                return "@Id";
            }
            return ""; 
        }
        public String getGetterMethod() { 
            String field = config.getJavaField();
            return "get" + field.substring(0, 1).toUpperCase() + field.substring(1); 
        }
        public String getSetterMethod() { 
            String field = config.getJavaField();
            return "set" + field.substring(0, 1).toUpperCase() + field.substring(1); 
        }
    }
}