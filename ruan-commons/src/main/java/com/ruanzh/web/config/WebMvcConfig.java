package com.ruanzh.web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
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

        /*
         * 移除默认的StringHttpMessageConverter
         * 原因: controller直接返回String,Spring会选择StringHttpMessageConverter来处理响应
         * 而全局返回会将String包装成Result<String>,导致ClassCastException: Result cannot be cast to
         * String
         */
        converters.removeIf(converter -> converter instanceof StringHttpMessageConverter);

    }
}
