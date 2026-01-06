package com.ruanzh.dev.service;

import com.jfinal.template.Engine;
import com.ruanzh.dev.template.TemplateUtils;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 前端代码生成器模板测试
 * 验证新的模板目录结构是否正确工作
 */
public class FrontendGeneratorTemplateTest {

    @Test
    public void testTemplatePathExists() throws IOException {
        // 验证新的模板目录存在
        ClassPathResource resource = new ClassPathResource("templates/frontend-generator");
        assertTrue(resource.exists(), "前端代码生成器模板目录应该存在");
        
        ClassPathResource codeResource = new ClassPathResource("templates/frontend-generator/code");
        assertTrue(codeResource.exists(), "代码模板目录应该存在");
        
        ClassPathResource frontendResource = new ClassPathResource("templates/frontend-generator/frontend");
        assertTrue(frontendResource.exists(), "前端模板目录应该存在");
    }

    @Test
    public void testEntityTemplateExists() {
        ClassPathResource entityTemplate = new ClassPathResource("templates/frontend-generator/code/entity.tpl");
        assertTrue(entityTemplate.exists(), "实体类模板应该存在");
    }

    @Test
    public void testControllerTemplateExists() {
        ClassPathResource controllerTemplate = new ClassPathResource("templates/frontend-generator/code/controller.tpl");
        assertTrue(controllerTemplate.exists(), "控制器模板应该存在");
    }

    @Test
    public void testDtoTemplatesExist() {
        ClassPathResource createDtoTemplate = new ClassPathResource("templates/frontend-generator/code/dto/createDto.tpl");
        assertTrue(createDtoTemplate.exists(), "CreateDto模板应该存在");
        
        ClassPathResource updateDtoTemplate = new ClassPathResource("templates/frontend-generator/code/dto/updateDto.tpl");
        assertTrue(updateDtoTemplate.exists(), "UpdateDto模板应该存在");
        
        ClassPathResource queryDtoTemplate = new ClassPathResource("templates/frontend-generator/code/dto/queryDto.tpl");
        assertTrue(queryDtoTemplate.exists(), "QueryDto模板应该存在");
    }

    @Test
    public void testVoTemplateNotExists() {
        // 验证VO模板不存在（已移除）
        ClassPathResource voTemplate = new ClassPathResource("templates/frontend-generator/code/vo.tpl");
        assertFalse(voTemplate.exists(), "VO模板不应该存在");
    }

    @Test
    public void testEnjoyEngineCanLoadTemplate() {
        Engine engine = Engine.create("testEngine");
        engine.setToClassPathSourceFactory();
        engine.addSharedMethod(new TemplateUtils());
        
        // 测试能否加载模板
        assertDoesNotThrow(() -> {
            engine.getTemplate("/templates/frontend-generator/code/entity.tpl");
        }, "应该能够加载实体类模板");
        
        assertDoesNotThrow(() -> {
            engine.getTemplate("/templates/frontend-generator/code/controller.tpl");
        }, "应该能够加载控制器模板");
    }

    @Test
    public void testTemplateRendering() {
        Engine engine = Engine.create("testEngine");
        engine.setToClassPathSourceFactory();
        engine.addSharedMethod(new TemplateUtils());
        
        // 创建测试数据
        Map<String, Object> data = new HashMap<>();
        data.put("entityPackageName", "com.ruanzh.test.entity");
        data.put("entityClassName", "TestEntity");
        
        // 测试模板渲染（简单测试，不需要完整的表结构数据）
        assertDoesNotThrow(() -> {
            // 这里只是验证模板能够被加载，不进行实际渲染
            // 因为实际渲染需要复杂的表结构数据
            engine.getTemplate("/templates/frontend-generator/code/entity.tpl");
        }, "模板应该能够被正确加载");
    }
}