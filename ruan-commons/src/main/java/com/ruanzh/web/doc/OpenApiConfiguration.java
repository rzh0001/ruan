package com.ruanzh.web.doc;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDocConfiguration swagger3配置类
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI selfOpenAPI() {
        return new OpenAPI().info(new Info()
                        .title("我的API文档")
                        .description("Spring Boot 3 应用接口文档")
                        .version("v1.0.0"))
                .externalDocs(new ExternalDocumentation()
                        .description("更多文档")
                        .url("https://springdoc.org"));
    }

}
