package com.ruanzh.dev.service;

import com.jfinal.template.Engine;
import com.jfinal.template.Template;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

/**
 * Entity模板测试
 * 直接测试entity.tpl模板文件
 */
public class EntityTemplateTest {

    public static void main(String[] args) {
        try {
            System.out.println("开始Entity模板测试...");
            
            // 1. 读取模板文件
            String templateContent = readTemplateFile();
            System.out.println("模板文件读取成功，长度: " + templateContent.length());
            
            // 2. 构建测试数据
            Map<String, Object> data = buildTestData();
            System.out.println("测试数据构建完成");
            
            // 3. 渲染模板
            Engine engine = Engine.create("entityTest");
            Template template = engine.getTemplateByString(templateContent);
            String result = template.renderToString(data);
            
            System.out.println("模板渲染成功！");
            System.out.println("渲染结果长度: " + result.length());
            System.out.println("\n=== 渲染结果 ===");
            System.out.println(result);
            
            // 4. 验证结果
            validateResult(result);
            
            System.out.println("\n✅ Entity模板测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ Entity模板测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String readTemplateFile() throws Exception {
        try (InputStream inputStream = EntityTemplateTest.class.getClassLoader()
                .getResourceAsStream("templates/frontend-generator/code/entity.tpl")) {
            
            if (inputStream == null) {
                throw new RuntimeException("找不到模板文件: templates/frontend-generator/code/entity.tpl");
            }
            
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, Object> buildTestData() {
        Map<String, Object> data = new HashMap<>();
        
        // 基础信息
        data.put("entityPackageName", "com.ruanzh.test.entity");
        data.put("isBase", false);
        
        // 表对象
        data.put("table", new MockTable());
        
        // 配置对象
        data.put("entityConfig", new MockEntityConfig());
        data.put("javadocConfig", new MockJavadocConfig());
        
        // 工具函数
        data.put("hasText", (java.util.function.Function<String, Boolean>) str -> 
            str != null && !str.trim().isEmpty());
        
        return data;
    }

    private static void validateResult(String result) {
        assert result.contains("package com.ruanzh.test.entity") : "应该包含正确的包名";
        assert result.contains("public class TestEntity") : "应该包含类声明";
        assert result.contains("@Data") : "应该包含Lombok注解";
        assert result.contains("private Long id") : "应该包含ID字段";
        assert result.contains("private String name") : "应该包含name字段";
        
        System.out.println("✅ 结果验证通过");
    }

    // 模拟表对象
    static class MockTable {
        public List<String> buildImports(boolean isBase) {
            List<String> imports = new ArrayList<>();
            imports.add("java.time.LocalDateTime");
            imports.add("lombok.Data");
            imports.add("lombok.Builder");
            imports.add("lombok.experimental.Accessors");
            // 不包含 java.io.Serializable
            return imports;
        }
        
        public String getComment() {
            return "测试实体表";
        }
        
        public String buildTableAnnotation() {
            return "@Table(\"test_entity\")";
        }
        
        public String buildExtends(boolean isBase) {
            return " extends BaseEntity";
        }
        
        public List<MockColumn> getColumns() {
            List<MockColumn> columns = new ArrayList<>();
            columns.add(new MockColumn("id", "Long", "主键ID"));
            columns.add(new MockColumn("name", "String", "名称"));
            columns.add(new MockColumn("status", "Integer", "状态"));
            columns.add(new MockColumn("created", "LocalDateTime", "创建时间"));
            return columns;
        }
    }

    // 模拟列对象
    static class MockColumn {
        private String property;
        private String propertySimpleType;
        private String comment;
        
        public MockColumn(String property, String propertySimpleType, String comment) {
            this.property = property;
            this.propertySimpleType = propertySimpleType;
            this.comment = comment;
        }
        
        public String getProperty() { return property; }
        public String getPropertySimpleType() { return propertySimpleType; }
        public String getComment() { return comment; }
        public String getPropertyDefaultValue() { return null; }
        public String buildAnnotations() { 
            if ("id".equals(property)) {
                return "@Id";
            }
            return ""; 
        }
        public String getGetterMethod() { 
            return "get" + property.substring(0, 1).toUpperCase() + property.substring(1); 
        }
        public String getSetterMethod() { 
            return "set" + property.substring(0, 1).toUpperCase() + property.substring(1); 
        }
    }

    // 模拟实体配置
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

    // 模拟Swagger版本
    static class MockSwaggerVersion {
        public String getName() { return "DOC"; }
    }

    // 模拟Javadoc配置
    static class MockJavadocConfig {
        public String getAuthor() { return "ruanzh"; }
        public String getSince() { return "1.0"; }
        public String formatColumnComment(String comment) { return comment; }
    }
}