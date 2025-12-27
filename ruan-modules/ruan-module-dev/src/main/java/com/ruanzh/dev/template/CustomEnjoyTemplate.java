package com.ruanzh.dev.template;

import com.jfinal.template.Engine;
import com.jfinal.template.source.ClassPathSourceFactory;
import com.mybatisflex.codegen.template.ITemplate;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Map;

/**
 * 自定义Enjoy模板引擎
 * 扩展MyBatis-Flex的EnjoyTemplate，添加自定义共享方法
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class CustomEnjoyTemplate implements ITemplate {
    
    private static final String ENGINE_NAME = "mybatis-flex-custom";
    private final Engine engine;

    public CustomEnjoyTemplate() {
        Engine engine = Engine.use(ENGINE_NAME);
        if (engine == null) {
            synchronized (CustomEnjoyTemplate.class) {
                engine = Engine.use(ENGINE_NAME);
                if (engine == null) {
                    engine = Engine.create(ENGINE_NAME, (e) -> {
                        // 添加我们自定义的共享方法
                        e.addSharedStaticMethod(TemplateUtils.class);
                        
                        // 设置模板源工厂为ClassPath，这样可以读取resources下的模板
                        e.setSourceFactory(new ClassPathSourceFactory());
                        
                        log.info("成功创建自定义模板引擎并注册共享方法：TemplateUtils");
                    });
                }
            }
        }

        this.engine = engine;
    }

    @Override
    public void generate(Map<String, Object> params, String templateFilePath, File generateFile) {
        try {
            // 确保父目录存在
            File parentDir = generateFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                boolean created = parentDir.mkdirs();
                if (created) {
                    log.debug("创建目录: {}", parentDir.getAbsolutePath());
                } else {
                    log.warn("目录创建失败或已存在: {}", parentDir.getAbsolutePath());
                }
            }
            
            engine.getTemplate(templateFilePath).render(params, generateFile);
        } catch (Exception e) {
            log.error("模板生成失败: templateFilePath={}, generateFile={}", 
                    templateFilePath, generateFile.getAbsolutePath(), e);
            throw new RuntimeException("模板生成失败", e);
        }
    }
}
