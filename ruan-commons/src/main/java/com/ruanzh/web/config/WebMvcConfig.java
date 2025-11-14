package com.ruanzh.web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * WebMvcConfig
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // 移除默认的StringHttpMessageConverter
        // 因为controller直接返回String, Spring 会选择 StringHttpMessageConverter来处理响应
        // 而导致ClassCastException: Result cannot be cast to String
        converters.removeIf(converter -> converter instanceof StringHttpMessageConverter);

        // 优先使用JSON转换器
        converters.addFirst(new MappingJackson2HttpMessageConverter());
    }
}
