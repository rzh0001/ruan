package com.ruanzh.web.satoken;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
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
    private AppProperties appProperties;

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
                .excludePathPatterns("/api/public/*")
                .excludePathPatterns("/api/account/login")
                .excludePathPatterns("/api/account/register")
                .excludePathPatterns("/api/account/activate/**")
                .excludePathPatterns(appProperties.getExcludesOrEmpty())
        ;
    }
}