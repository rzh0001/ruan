package com.ruanzh.dev.service;

import com.jfinal.template.Engine;
import com.jfinal.template.Template;
import com.ruanzh.dev.util.TemplateUtils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 模板引擎管理器
 * 负责Enjoy模板引擎的初始化和模板渲染
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class TemplateEngineManager {

    private final ResourceLoader resourceLoader;
    private Engine templateEngine;

    public TemplateEngineManager(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    /**
     * 在Spring容器初始化后立即初始化模板引擎
     */
    @PostConstruct
    public void initTemplateEngine() {
        log.info("@PostConstruct 方法被调用，开始初始化Enjoy模板引擎...");
        
        // 如果已经初始化过了，直接返回
        if (templateEngine != null) {
            log.info("模板引擎已经初始化，跳过重复初始化");
            return;
        }
        
        try {
            // 直接创建新的引擎实例，避免使用Engine.use()可能的问题
            log.info("正在创建新的引擎实例...");
            templateEngine = Engine.create("codeGen");
            
            if (templateEngine == null) {
                log.error("Engine.create()返回null，创建失败");
                return;
            }
            
            log.info("引擎实例创建成功: {}", templateEngine);

            // 使用类路径资源工厂，这样在JAR包中也能正常工作
            templateEngine.setToClassPathSourceFactory();
            log.info("设置类路径资源工厂完成");

            // 添加共享方法
            templateEngine.addSharedMethod(new TemplateUtils());
            log.info("添加共享方法完成");

            // 设置开发模式（生产环境应该关闭）
            templateEngine.setDevMode(true);
            log.info("设置开发模式完成");

            // 测试模板文件是否存在
            try {
                log.info("测试模板文件可访问性...");
                ClassPathResource resource = new ClassPathResource("templates/frontend-generator/backend/entity.tpl");
                log.info("Entity模板文件存在: {}", resource.exists());
                if (resource.exists()) {
                    log.info("Entity模板文件路径: {}", resource.getURI());
                }
            } catch (Exception ex) {
                log.warn("检查模板文件时出错: {}", ex.getMessage());
            }

            log.info("Enjoy模板引擎初始化成功，templateEngine = {}", templateEngine);

        } catch (Exception e) {
            log.error("初始化Enjoy模板引擎失败: {}", e.getMessage(), e);
            // 将templateEngine设置为null，确保状态一致
            templateEngine = null;
        }
    }

    /**
     * 获取模板引擎实例
     */
    private Engine getTemplateEngine() {
        if (templateEngine == null) {
            log.warn("模板引擎未初始化，尝试懒加载初始化...");
            initTemplateEngine();
            
            if (templateEngine == null) {
                log.error("懒加载初始化后模板引擎仍为null，初始化失败");
                throw new IllegalStateException("模板引擎初始化失败");
            } else {
                log.info("懒加载初始化成功，模板引擎已可用");
            }
        }
        return templateEngine;
    }

    /**
     * 渲染后端模板
     */
    public String renderBackendTemplate(String templatePath, Map<String, Object> data) {
        try {
            String fullPath = "classpath:templates/frontend-generator/backend/" + templatePath;
            log.debug("尝试渲染后端模板: {}", fullPath);

            // 使用Spring ResourceLoader直接读取模板内容
            org.springframework.core.io.Resource resource = resourceLoader.getResource(fullPath);
            if (!resource.exists()) {
                log.error("模板文件不存在: {}", fullPath);
                throw new RuntimeException("模板文件不存在: " + fullPath);
            }

            log.debug("模板文件存在，开始读取内容");
            String templateContent;
            try (InputStream inputStream = resource.getInputStream()) {
                templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }

            log.debug("模板内容读取成功，长度: {}", templateContent.length());

            // 使用Enjoy引擎渲染模板内容
            Engine engine = getTemplateEngine();
            log.debug("Enjoy引擎初始化完成");

            Template template = engine.getTemplateByString(templateContent);
            log.debug("模板对象创建成功");

            String result = template.renderToString(data);
            log.debug("模板渲染成功，结果长度: {}", result.length());

            return result;

        } catch (Exception e) {
            log.error("渲染后端模板失败: {}, 错误: {}", templatePath, e.getMessage(), e);
            throw new RuntimeException("渲染后端模板失败: " + templatePath, e);
        }
    }

    /**
     * 渲染前端模板
     */
    public String renderFrontendTemplate(String templatePath, Map<String, Object> data) {
        try {
            String fullPath = "classpath:templates/frontend-generator/frontend/" + templatePath;
            log.debug("尝试渲染前端模板: {}", fullPath);

            // 使用Spring ResourceLoader直接读取模板内容
            org.springframework.core.io.Resource resource = resourceLoader.getResource(fullPath);
            if (!resource.exists()) {
                throw new RuntimeException("前端模板文件不存在: " + fullPath);
            }

            String templateContent;
            try (InputStream inputStream = resource.getInputStream()) {
                templateContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }

            // 使用Enjoy引擎渲染模板内容
            Engine engine = getTemplateEngine();
            Template template = engine.getTemplateByString(templateContent);
            return template.renderToString(data);

        } catch (Exception e) {
            log.error("渲染前端模板失败: {}, 错误: {}", templatePath, e.getMessage(), e);
            throw new RuntimeException("渲染前端模板失败: " + templatePath, e);
        }
    }
}