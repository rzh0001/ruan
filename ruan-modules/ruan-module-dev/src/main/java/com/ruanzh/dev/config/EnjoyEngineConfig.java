package com.ruanzh.dev.config;

import com.jfinal.template.Engine;
import com.ruanzh.dev.template.TemplateUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

/**
 * Enjoy模板引擎配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Configuration
public class EnjoyEngineConfig {

    /**
     * 配置代码生成专用的Enjoy模板引擎
     */
    @Bean("codeGenEngine")
    public Engine codeGenEngine() {
        Engine engine = Engine.create("codeGen");
        
        // 设置模板根目录
        try {
            ClassPathResource resource = new ClassPathResource("templates");
            if (resource.exists()) {
                engine.setBaseTemplatePath(resource.getFile().getAbsolutePath());
                log.info("设置模板路径: {}", resource.getFile().getAbsolutePath());
            } else {
                // 如果资源不存在，使用类路径
                engine.setToClassPathSourceFactory();
                log.info("使用类路径作为模板源");
            }
        } catch (IOException e) {
            log.warn("无法设置模板路径，使用默认配置: {}", e.getMessage());
            engine.setToClassPathSourceFactory();
        }
        
        // 添加共享方法
        engine.addSharedMethod(new TemplateUtils());
        
        // 设置开发模式（生产环境应该关闭）
        engine.setDevMode(true);
        
        // 设置编码
        engine.setEncoding("UTF-8");
        
        log.info("代码生成Enjoy模板引擎配置完成");
        return engine;
    }
}