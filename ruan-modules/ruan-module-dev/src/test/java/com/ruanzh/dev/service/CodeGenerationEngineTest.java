package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.dto.GenerationOptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

/**
 * 代码生成引擎测试
 */
@SpringBootTest
@ActiveProfiles("dev")
public class CodeGenerationEngineTest {

    @Autowired
    private CodeGenerationEngine codeGenerationEngine;

    @Test
    public void testPreviewCodeWithRealData() {
        try {
            System.out.println("开始测试代码预览功能...");
            
            // 使用ID=1的表配置进行测试
            Long configId = 1L;
            
            // 构建生成选项
            GenerationOptions options = new GenerationOptions();
            options.setGenEntity(true);
            options.setGenController(true);
            options.setGenService(true);
            options.setGenMapper(true);
            options.setGenDto(true);
            options.setGenFrontend(true);
            options.setOverwrite(false);
            
            System.out.println("配置ID: " + configId);
            System.out.println("生成选项: " + options);
            
            // 调用预览方法
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("预览成功！生成文件数量: " + previewResult.size());
            
            // 输出每个文件的信息
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                String fileName = entry.getKey();
                String content = entry.getValue();
                System.out.println("文件: " + fileName + " (长度: " + content.length() + " 字符)");
                
                // 输出前100个字符作为预览
                String preview = content.length() > 100 ? content.substring(0, 100) + "..." : content;
                System.out.println("内容预览: " + preview);
                System.out.println("---");
            }
            
            // 验证结果
            assert !previewResult.isEmpty() : "预览结果不能为空";
            System.out.println("✅ 代码预览测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ 代码预览测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Test
    public void testEntityTemplateOnly() {
        try {
            System.out.println("开始测试Entity模板...");
            
            Long configId = 1L;
            GenerationOptions options = new GenerationOptions();
            options.setGenEntity(true);
            options.setGenController(false);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            options.setGenFrontend(false);
            options.setOverwrite(false);
            
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("Entity模板测试成功！生成文件数量: " + previewResult.size());
            
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                System.out.println("文件: " + entry.getKey());
                System.out.println("内容长度: " + entry.getValue().length());
                System.out.println("前200字符: " + entry.getValue().substring(0, Math.min(200, entry.getValue().length())));
                System.out.println("=".repeat(80));
            }
            
            assert !previewResult.isEmpty() : "Entity模板结果不能为空";
            System.out.println("✅ Entity模板测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ Entity模板测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Test
    public void testControllerTemplateOnly() {
        try {
            System.out.println("开始测试Controller模板...");
            
            Long configId = 1L;
            GenerationOptions options = new GenerationOptions();
            options.setGenEntity(false);
            options.setGenController(true);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            options.setGenFrontend(false);
            options.setOverwrite(false);
            
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("Controller模板测试成功！生成文件数量: " + previewResult.size());
            
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                System.out.println("文件: " + entry.getKey());
                System.out.println("内容长度: " + entry.getValue().length());
                System.out.println("前200字符: " + entry.getValue().substring(0, Math.min(200, entry.getValue().length())));
                System.out.println("=".repeat(80));
            }
            
            assert !previewResult.isEmpty() : "Controller模板结果不能为空";
            System.out.println("✅ Controller模板测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ Controller模板测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Test
    public void testFrontendTemplateOnly() {
        try {
            System.out.println("开始测试前端模板...");
            
            Long configId = 1L;
            GenerationOptions options = new GenerationOptions();
            options.setGenEntity(false);
            options.setGenController(false);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            options.setGenFrontend(true);
            options.setOverwrite(false);
            
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("前端模板测试成功！生成文件数量: " + previewResult.size());
            
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                System.out.println("文件: " + entry.getKey());
                System.out.println("内容长度: " + entry.getValue().length());
                System.out.println("前200字符: " + entry.getValue().substring(0, Math.min(200, entry.getValue().length())));
                System.out.println("=".repeat(80));
            }
            
            assert !previewResult.isEmpty() : "前端模板结果不能为空";
            System.out.println("✅ 前端模板测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ 前端模板测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}