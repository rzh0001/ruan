package com.ruanzh.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * WebMVC 配置
 * <p>
 * 配置跨域访问（CORS）支持，允许前端跨域调用后端接口。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * CORS 跨域过滤器
     * <p>
     * 生产环境建议将 allowedOrigins 收紧为具体的前端域名。
     * </p>
     */
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        /*
         * 移除默认的StringHttpMessageConverter
         * 原因: controller直接返回String,Spring会选择StringHttpMessageConverter来处理响应
         * 而全局返回会将String包装成Result<String>,导致ClassCastException: Result cannot be cast to
         * String
         */
        converters.removeIf(converter -> converter instanceof StringHttpMessageConverter);
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // 允许携带认证信息（cookie/Authorization 头）
        config.setAllowCredentials(true);
        // 开发阶段允许所有来源；生产环境请替换为具体域名
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setExposedHeaders(List.of("Authorization", "Content-Disposition"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
