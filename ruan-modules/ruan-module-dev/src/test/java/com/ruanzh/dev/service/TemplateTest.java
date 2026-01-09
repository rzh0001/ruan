package com.ruanzh.dev.service;

import com.jfinal.template.Engine;
import com.jfinal.template.Template;
import com.ruanzh.dev.template.TemplateUtils;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 模板渲染测试类
 * 用于本地测试模板文件是否能正常渲染
 */
public class TemplateTest {

    @Test
    public void testEntityTemplate() throws Exception {
        System.out.println("开始测试Entity模板...");
        
        // 1. 初始化Enjoy引擎
        Engine engine = Engine.create("test");
        engine.addSharedMethod(new TemplateUtils());
        
        // 2. 读取模板文件
        ClassPathResource resource = new ClassPathResource("templates/frontend-generator/code/entity.tpl");
        String templateContent;
        try (InputStream inputStream = resource.getInputStream()) {
            templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        
        // 3. 构建测试数据
        Map<String, Object> data = buildTestData();
        
        // 4. 渲染模板
        Template template = engine.getTemplateByString(templateContent);
        String result = template.renderToString(data);
        
        System.out.println("Entity模板渲染结果:");
        System.out.println("=".repeat(80));
        System.out.println(result);
        System.out.println("=".repeat(80));
        
        // 验证结果不为空
        assert result != null && !result.trim().isEmpty() : "模板渲染结果不能为空";
        System.out.println("Entity模板测试通过!");
    }

    @Test
    public void testControllerTemplate() throws Exception {
        System.out.println("开始测试Controller模板...");
        
        // 1. 初始化Enjoy引擎
        Engine engine = Engine.create("test2");
        engine.addSharedMethod(new TemplateUtils());
        
        // 2. 读取模板文件
        ClassPathResource resource = new ClassPathResource("templates/frontend-generator/code/controller.tpl");
        String templateContent;
        try (InputStream inputStream = resource.getInputStream()) {
            templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        
        // 3. 构建测试数据
        Map<String, Object> data = buildTestData();
        
        // 4. 渲染模板
        Template template = engine.getTemplateByString(templateContent);
        String result = template.renderToString(data);
        
        System.out.println("Controller模板渲染结果:");
        System.out.println("=".repeat(80));
        System.out.println(result);
        System.out.println("=".repeat(80));
        
        // 验证结果不为空
        assert result != null && !result.trim().isEmpty() : "模板渲染结果不能为空";
        System.out.println("Controller模板测试通过!");
    }

    @Test
    public void testFrontendApiTemplate() throws Exception {
        System.out.println("开始测试前端API模板...");
        
        // 1. 初始化Enjoy引擎
        Engine engine = Engine.create("test3");
        engine.addSharedMethod(new TemplateUtils());
        
        // 2. 读取模板文件
        ClassPathResource resource = new ClassPathResource("templates/frontend-generator/frontend/api.tpl");
        String templateContent;
        try (InputStream inputStream = resource.getInputStream()) {
            templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        
        // 3. 构建测试数据
        Map<String, Object> data = buildTestData();
        
        // 4. 渲染模板
        Template template = engine.getTemplateByString(templateContent);
        String result = template.renderToString(data);
        
        System.out.println("前端API模板渲染结果:");
        System.out.println("=".repeat(80));
        System.out.println(result);
        System.out.println("=".repeat(80));
        
        // 验证结果不为空
        assert result != null && !result.trim().isEmpty() : "模板渲染结果不能为空";
        System.out.println("前端API模板测试通过!");
    }

    @Test
    public void testAllTemplates() throws Exception {
        System.out.println("开始测试所有模板文件...");
        
        String[] backendTemplates = {
            "entity.tpl",
            "controller.tpl", 
            "service.tpl",
            "serviceImpl.tpl",
            "mapper.tpl"
        };
        
        String[] frontendTemplates = {
            "api.tpl",
            "types.tpl",
            "hooks.tpl",
            "form.tpl",
            "listPanel.tpl",
            "page.tpl",
            "index.tpl"
        };
        
        Map<String, Object> data = buildTestData();
        
        // 测试后端模板
        for (String templateName : backendTemplates) {
            testTemplate("templates/frontend-generator/code/" + templateName, templateName, data);
        }
        
        // 测试前端模板
        for (String templateName : frontendTemplates) {
            testTemplate("templates/frontend-generator/frontend/" + templateName, templateName, data);
        }
        
        System.out.println("所有模板测试完成!");
    }

    private void testTemplate(String templatePath, String templateName, Map<String, Object> data) {
        try {
            System.out.println("测试模板: " + templateName);
            
            // 初始化引擎
            Engine engine = Engine.create("test_" + templateName.replace(".", "_"));
            engine.addSharedMethod(new TemplateUtils());
            
            // 读取模板
            ClassPathResource resource = new ClassPathResource(templatePath);
            if (!resource.exists()) {
                System.out.println("⚠️  模板文件不存在: " + templatePath);
                return;
            }
            
            String templateContent;
            try (InputStream inputStream = resource.getInputStream()) {
                templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
            
            // 渲染模板
            Template template = engine.getTemplateByString(templateContent);
            String result = template.renderToString(data);
            
            if (result != null && !result.trim().isEmpty()) {
                System.out.println("✅ " + templateName + " 渲染成功 (" + result.length() + " 字符)");
            } else {
                System.out.println("❌ " + templateName + " 渲染结果为空");
            }
            
        } catch (Exception e) {
            System.out.println("❌ " + templateName + " 渲染失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 构建测试数据
     */
    private Map<String, Object> buildTestData() {
        Map<String, Object> data = new HashMap<>();
        
        // 基础配置
        data.put("tableName", "test_user");
        data.put("tableComment", "测试用户表");
        data.put("className", "TestUser");
        data.put("moduleName", "system");
        data.put("functionName", "测试用户");
        
        // 包名信息
        String packageName = "com.ruanzh";
        data.put("basePackage", packageName);
        data.put("entityPackage", packageName + ".system.entity");
        data.put("controllerPackage", packageName + ".system.controller");
        data.put("servicePackage", packageName + ".system.service");
        data.put("mapperPackage", packageName + ".system.dao");
        data.put("dtoPackage", packageName + ".system.entity.dto");
        
        // 类名信息
        data.put("entityName", "testUser");
        data.put("controllerName", "TestUserController");
        data.put("serviceName", "TestUserService");
        data.put("serviceImplName", "TestUserServiceImpl");
        data.put("mapperName", "TestUserMapper");
        
        // 模拟字段配置
        List<Map<String, Object>> fields = new ArrayList<>();
        
        // ID字段
        Map<String, Object> idField = new HashMap<>();
        idField.put("columnName", "id");
        idField.put("javaType", "Long");
        idField.put("javaField", "id");
        idField.put("columnComment", "主键ID");
        idField.put("isPrimaryKey", 1);
        idField.put("isRequired", 1);
        idField.put("isListShow", 1);
        idField.put("isQueryField", 0);
        fields.add(idField);
        
        // 用户名字段
        Map<String, Object> nameField = new HashMap<>();
        nameField.put("columnName", "username");
        nameField.put("javaType", "String");
        nameField.put("javaField", "username");
        nameField.put("columnComment", "用户名");
        nameField.put("isPrimaryKey", 0);
        nameField.put("isRequired", 1);
        nameField.put("isListShow", 1);
        nameField.put("isQueryField", 1);
        fields.add(nameField);
        
        // 邮箱字段
        Map<String, Object> emailField = new HashMap<>();
        emailField.put("columnName", "email");
        emailField.put("javaType", "String");
        emailField.put("javaField", "email");
        emailField.put("columnComment", "邮箱");
        emailField.put("isPrimaryKey", 0);
        emailField.put("isRequired", 0);
        emailField.put("isListShow", 1);
        emailField.put("isQueryField", 1);
        fields.add(emailField);
        
        // 状态字段
        Map<String, Object> statusField = new HashMap<>();
        statusField.put("columnName", "status");
        statusField.put("javaType", "Integer");
        statusField.put("javaField", "status");
        statusField.put("columnComment", "状态");
        statusField.put("isPrimaryKey", 0);
        statusField.put("isRequired", 1);
        statusField.put("isListShow", 1);
        statusField.put("isQueryField", 1);
        statusField.put("dictCode", "sys_status");
        fields.add(statusField);
        
        data.put("fields", fields);
        
        // 分类字段
        data.put("queryFields", Arrays.asList(nameField, emailField, statusField));
        data.put("listFields", fields);
        data.put("formFields", Arrays.asList(nameField, emailField, statusField));
        data.put("requiredFields", Arrays.asList(idField, nameField, statusField));
        data.put("dictFields", Arrays.asList(statusField));
        
        // 树形结构配置
        data.put("isTreeStructure", false);
        
        // 全局配置
        Map<String, Object> globalConfig = new HashMap<>();
        globalConfig.put("packageName", packageName);
        globalConfig.put("author", "ruanzh");
        globalConfig.put("backendRootDir", "/path/to/backend");
        globalConfig.put("frontendRootDir", "/path/to/frontend");
        data.put("globalConfig", globalConfig);
        
        // 时间信息
        data.put("author", "ruanzh");
        data.put("date", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        data.put("datetime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        
        // 工具方法
        data.put("StringUtils", new TemplateUtils());
        data.put("hasText", (java.util.function.Function<String, Boolean>) str -> str != null && !str.trim().isEmpty());
        data.put("isEmpty", (java.util.function.Function<String, Boolean>) str -> str == null || str.trim().isEmpty());
        data.put("lowerFirst", (java.util.function.Function<String, String>) str -> {
            if (str == null || str.isEmpty()) return str;
            return Character.toLowerCase(str.charAt(0)) + str.substring(1);
        });
        data.put("upperFirst", (java.util.function.Function<String, String>) str -> {
            if (str == null || str.isEmpty()) return str;
            return Character.toUpperCase(str.charAt(0)) + str.substring(1);
        });
        
        // 前端模板专用工具方法
        data.put("mapJavaTypeToTS", (java.util.function.Function<String, String>) TemplateUtils::mapJavaTypeToTS);
        data.put("generateZodValidation", (java.util.function.Function<Object, String>) TemplateUtils::generateZodValidation);
        data.put("getDefaultValue", (java.util.function.Function<Object, String>) TemplateUtils::getDefaultValue);
        data.put("getDisplayField", (java.util.function.Supplier<String>) TemplateUtils::getDisplayField);
        
        return data;
    }
}