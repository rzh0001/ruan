package com.ruanzh.message;

import com.jfinal.template.Engine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * EnjoyConfig Enjoy模板引擎配置类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Configuration
public class EnjoyConfig {

    @Bean("emailEngine")
    public Engine emailEngine() {
        try {
            Engine engine = Engine.create("emailEngine");
            engine.setToClassPathSourceFactory();

            // 开发模式
            engine.setDevMode(true);

            // 检查共享模板是否存在，如果不存在则不添加
            if (isSharedTemplateExists()) {
                engine.addSharedFunction("enjoy/_layout.html");
                log.info("✅ 共享模板加载成功: enjoy/_layout.html");
            } else {
                log.warn("⚠️ 共享模板不存在: enjoy/_layout.html，跳过加载");
            }

            log.info("✅ 邮件模板引擎配置完成，模板路径: classpath:/templates/");
            return engine;

        } catch (Exception e) {
            log.error("❌ Enjoy 模板引擎配置失败: {}", e.getMessage());
            throw new RuntimeException("模板引擎配置失败", e);
        }
    }

    /**
     * 检查共享模板文件是否存在
     */
    private boolean isSharedTemplateExists() {
        try {
            // 检查 classpath 中的文件
            String templatePath = "templates/enjoy/_layout.html";
            ClassLoader classLoader = getClass().getClassLoader();
            java.net.URL resource = classLoader.getResource(templatePath);
            return resource != null;
        } catch (Exception e) {
            return false;
        }
    }
}
