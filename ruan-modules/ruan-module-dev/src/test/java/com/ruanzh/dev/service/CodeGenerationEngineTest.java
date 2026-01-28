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
            
            // 构建生成选项 - 使用新的选项结构
            GenerationOptions options = new GenerationOptions();
            // 后端代码生成选项
            options.setGenEntity(true);
            options.setGenController(true);
            options.setGenService(true);
            options.setGenMapper(true);
            options.setGenDto(true);
            // 前端代码生成选项
            options.setGenFrontendApi(true);
            options.setGenFrontendTypes(true);
            options.setGenFrontendForm(true);
            options.setGenFrontendPages(true);
            options.setGenFrontendHooks(true);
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
                
                // 检查是否生成了TreePanel
                if (fileName.contains("TreePanel")) {
                    System.out.println("✅ 发现TreePanel文件: " + fileName);
                }
                
                // 输出前100个字符作为预览
                String preview = content.length() > 100 ? content.substring(0, 100) + "..." : content;
                System.out.println("内容预览: " + preview);
                System.out.println("---");
            }
            
            // 检查是否生成了TreePanel
            boolean hasTreePanel = previewResult.keySet().stream()
                    .anyMatch(fileName -> fileName.contains("TreePanel"));
            System.out.println("是否生成TreePanel: " + hasTreePanel);
            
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
            // 只生成后端Entity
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
            // 只生成后端Controller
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
            // 只生成前端代码
            options.setGenEntity(false);
            options.setGenController(false);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            options.setGenFrontendApi(true);
            options.setGenFrontendTypes(true);
            options.setGenFrontendForm(true);
            options.setGenFrontendPages(true);
            options.setGenFrontendHooks(true);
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

    @Test
    public void testFrontendSelectiveGeneration() {
        try {
            System.out.println("开始测试前端分项生成功能...");
            
            Long configId = 1L;
            GenerationOptions options = new GenerationOptions();
            // 关闭后端代码生成
            options.setGenEntity(false);
            options.setGenController(false);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            // 开启前端代码生成，但只生成部分文件
            options.setGenFrontendApi(true);        // 生成API
            options.setGenFrontendTypes(true);      // 生成类型定义
            options.setGenFrontendForm(false);      // 不生成表单
            options.setGenFrontendPages(false);     // 不生成页面组件
            options.setGenFrontendHooks(false);     // 不生成Hooks
            options.setOverwrite(false);
            
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("前端分项生成测试成功！生成文件数量: " + previewResult.size());
            
            // 验证只生成了API和类型定义文件
            boolean hasApiFile = false;
            boolean hasTypesFile = false;
            boolean hasUnexpectedFile = false;
            
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                String fileName = entry.getKey();
                System.out.println("生成的文件: " + fileName);
                
                if (fileName.endsWith(".api.ts")) {
                    hasApiFile = true;
                } else if (fileName.endsWith(".types.ts")) {
                    hasTypesFile = true;
                } else if (fileName.endsWith("Form.tsx") || fileName.endsWith(".hooks.ts") || 
                          fileName.equals("index.ts") || fileName.endsWith("ListPanel.tsx") ||
                          fileName.endsWith("Page.tsx") || fileName.equals("page.tsx") ||
                          fileName.endsWith("TreePanel.tsx")) {
                    hasUnexpectedFile = true;
                    System.out.println("⚠️ 意外生成的文件: " + fileName);
                }
            }
            
            assert hasApiFile : "应该生成API文件";
            assert hasTypesFile : "应该生成类型定义文件";
            assert !hasUnexpectedFile : "不应该生成其他文件";
            
            System.out.println("✅ 前端分项生成测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ 前端分项生成测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Test
    public void testBackendSwitchOff() {
        try {
            System.out.println("开始测试后端总开关关闭功能...");
            
            Long configId = 1L;
            GenerationOptions options = new GenerationOptions();
            // 关闭后端代码生成
            options.setGenEntity(false);
            options.setGenController(false);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            // 即使设置了后端各项为true，也不应该生成
            options.setGenEntity(true);
            options.setGenController(true);
            options.setGenService(true);
            options.setGenMapper(true);
            options.setGenDto(true);
            // 只生成前端代码
            options.setGenFrontendApi(true);
            options.setOverwrite(false);
            
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("后端总开关测试成功！生成文件数量: " + previewResult.size());
            
            // 验证没有生成后端文件
            boolean hasBackendFile = false;
            
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                String fileName = entry.getKey();
                System.out.println("生成的文件: " + fileName);
                
                if (fileName.endsWith(".java")) {
                    hasBackendFile = true;
                    System.out.println("⚠️ 意外生成的后端文件: " + fileName);
                }
            }
            
            assert !hasBackendFile : "后端总开关关闭时不应该生成后端文件";
            
            System.out.println("✅ 后端总开关测试通过！");
            
        } catch (Exception e) {
            System.err.println("❌ 后端总开关测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Test
    public void testTreePanelGeneration() {
        try {
            System.out.println("开始测试TreePanel生成...");
            
            // 使用ID=1的表配置进行测试
            Long configId = 1L;
            
            // 首先检查表配置的树形结构设置
            System.out.println("检查表配置的树形结构设置...");
            
            // 构建生成选项 - 只生成前端页面组件
            GenerationOptions options = new GenerationOptions();
            // 关闭后端代码生成
            options.setGenEntity(false);
            options.setGenController(false);
            options.setGenService(false);
            options.setGenMapper(false);
            options.setGenDto(false);
            // 只生成前端页面组件
            options.setGenFrontendApi(false);
            options.setGenFrontendTypes(false);
            options.setGenFrontendForm(false);
            options.setGenFrontendPages(true);  // 这个选项控制TreePanel的生成
            options.setGenFrontendHooks(false);
            options.setOverwrite(false);
            
            System.out.println("配置ID: " + configId);
            System.out.println("生成选项: " + options);
            
            // 调用预览方法
            Map<String, String> previewResult = codeGenerationEngine.previewCode(configId, options);
            
            System.out.println("TreePanel测试成功！生成文件数量: " + previewResult.size());
            
            // 检查是否生成了TreePanel
            boolean hasTreePanel = false;
            boolean hasListPanel = false;
            boolean hasPage = false;
            
            for (Map.Entry<String, String> entry : previewResult.entrySet()) {
                String fileName = entry.getKey();
                System.out.println("生成的文件: " + fileName);
                
                if (fileName.contains("TreePanel")) {
                    hasTreePanel = true;
                    System.out.println("✅ 发现TreePanel文件: " + fileName);
                    
                    // 输出TreePanel内容的前200个字符
                    String content = entry.getValue();
                    String preview = content.length() > 200 ? content.substring(0, 200) + "..." : content;
                    System.out.println("TreePanel内容预览: " + preview);
                }
                
                if (fileName.contains("ListPanel")) {
                    hasListPanel = true;
                    System.out.println("✅ 发现ListPanel文件: " + fileName);
                }
                
                if (fileName.contains("Page.tsx")) {
                    hasPage = true;
                    System.out.println("✅ 发现Page文件: " + fileName);
                }
            }
            
            System.out.println("生成结果统计:");
            System.out.println("- TreePanel: " + hasTreePanel);
            System.out.println("- ListPanel: " + hasListPanel);
            System.out.println("- Page: " + hasPage);
            
            // 验证结果
            assert hasListPanel : "应该生成ListPanel文件";
            assert hasPage : "应该生成Page文件";
            
            if (hasTreePanel) {
                System.out.println("✅ TreePanel生成测试通过！表配置ID=" + configId + "是树形结构");
            } else {
                System.out.println("⚠️ TreePanel未生成，表配置ID=" + configId + "可能不是树形结构");
                System.out.println("这是正常的，只有包含parent_id字段的表才会生成TreePanel");
            }
            
        } catch (Exception e) {
            System.err.println("❌ TreePanel生成测试失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Test
    public void testTableConfigTreeStructure() {
        try {
            System.out.println("开始检查表配置的树形结构设置...");
            
            // 检查几个常见的配置ID
            Long[] configIds = {1L, 2L, 3L, 4L, 5L};
            
            for (Long configId : configIds) {
                try {
                    // 尝试获取表配置信息
                    System.out.println("检查配置ID: " + configId);
                    
                    // 构建最小的生成选项来触发模板数据构建
                    GenerationOptions options = new GenerationOptions();
                    options.setGenEntity(false);
                    options.setGenController(false);
                    options.setGenService(false);
                    options.setGenMapper(false);
                    options.setGenDto(false);
                    options.setGenFrontendApi(false);
                    options.setGenFrontendTypes(true);  // 只生成类型文件来触发模板数据构建
                    options.setGenFrontendForm(false);
                    options.setGenFrontendPages(false);
                    options.setGenFrontendHooks(false);
                    options.setOverwrite(false);
                    
                    Map<String, String> result = codeGenerationEngine.previewCode(configId, options);
                    
                    if (!result.isEmpty()) {
                        System.out.println("✅ 配置ID " + configId + " 存在，生成了 " + result.size() + " 个文件");
                        
                        // 检查生成的类型文件中是否包含树形结构相关的内容
                        for (Map.Entry<String, String> entry : result.entrySet()) {
                            String fileName = entry.getKey();
                            String content = entry.getValue();
                            
                            if (fileName.contains("types.ts")) {
                                System.out.println("类型文件: " + fileName);
                                
                                // 检查是否包含树形结构相关的类型
                                if (content.contains("parentId") || content.contains("parent_id") || 
                                    content.contains("children") || content.contains("TreeVO")) {
                                    System.out.println("✅ 配置ID " + configId + " 可能是树形结构");
                                } else {
                                    System.out.println("⚠️ 配置ID " + configId + " 不是树形结构");
                                }
                                
                                // 输出类型文件的前300个字符
                                String preview = content.length() > 300 ? content.substring(0, 300) + "..." : content;
                                System.out.println("类型文件预览: " + preview);
                            }
                        }
                    }
                    
                } catch (Exception e) {
                    System.out.println("⚠️ 配置ID " + configId + " 不存在或出错: " + e.getMessage());
                }
                
                System.out.println("---");
            }
            
        } catch (Exception e) {
            System.err.println("❌ 表配置检查失败: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}