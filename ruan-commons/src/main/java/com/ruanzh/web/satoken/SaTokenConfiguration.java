package com.ruanzh.web.satoken;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.ApplicationProperties;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * SaTokenConfiguration TODO: 写注释
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Configuration
public class SaTokenConfiguration implements WebMvcConfigurer {

    @Resource
    private ApplicationProperties applicationProperties;

    // 注册 Sa-Token 的拦截器
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        SaInterceptor saInterceptor = new SaInterceptor(handle -> {
            StpUtil.checkLogin();
        });
        registry.addInterceptor(saInterceptor)
                .order(100)
                .addPathPatterns("/**")
                .excludePathPatterns("/")
                .excludePathPatterns("/error")
                .excludePathPatterns("/attachment/**")
                .excludePathPatterns("/api/v1/public/*")
                .excludePathPatterns("/api/v1/account/login")
                .excludePathPatterns("/api/v1/account/register")
                .excludePathPatterns(applicationProperties.getExcludesOrEmpty());

    }

}

