package com.ruanzh.web.config;

import com.ruanzh.AppProperties;
import com.ruanzh.auth.apikey.ApiKeyProperties;
import com.ruanzh.auth.apikey.ApiKeyRequestWrapperFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

/**
 * WebMVC 配置
 *
 * <p>跨域（CORS）按环境显式配置允许源，不再使用 {@code allowedOriginPatterns("*") + allowCredentials(true)}
 * 的危险组合（任意站点携带凭证即可读接口、可 CSRF）。允许源来自 {@code app.cors.allowed-origins}
 * （生产通过环境变量 {@code CORS_ALLOWED_ORIGINS} 注入）与 {@code app.cors.allowed-origin-patterns}
 * （仅开发环境用于 {@code http://localhost:*} 这类受限白名单）。未配置时默认不放行任何跨域请求
 * （同源前端经反向代理/Next.js rewrites 访问不受影响）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 允许的请求头白名单（前端实际使用：Authorization/token/Content-Type 以及全局缓存控制头；
     * API Key 认证头 X-Api-Key / X-Api-Signature / X-Api-Timestamp / X-Api-Nonce 供机器客户端跨域调用）。
     */
    private static final List<String> ALLOWED_HEADERS = List.of(
            "Authorization", "token", "Content-Type", "Accept", "Accept-Language",
            "Cache-Control", "Pragma", "Expires", "X-Requested-With", "X-Trace-Id",
            "X-Api-Key", "X-Api-Signature", "X-Api-Timestamp", "X-Api-Nonce");

    /** 允许跨域暴露给前端的响应头。 */
    private static final List<String> EXPOSED_HEADERS = List.of(
            "Authorization", "Content-Disposition", "X-Trace-Id");

    private static final List<String> ALLOWED_METHODS = List.of(
            "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH");

    /**
     * 移除末尾斜杠等噪声的显式来源白名单，拒绝 " * " 通配（与 allowCredentials 不兼容）。
     *
     * @return [origins, patterns] 规整后的白名单
     */
    static CorsConfiguration buildCorsConfiguration(AppProperties appProperties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);

        List<String> origins = nullSafe(appProperties == null || appProperties.getCors() == null
                ? null : appProperties.getCors().getAllowedOrigins());
        List<String> patterns = nullSafe(appProperties == null || appProperties.getCors() == null
                ? null : appProperties.getCors().getAllowedOriginPatterns());

        // 防御：绝不允许 "*" 与允许凭证同时出现（若配置误写为 *，直接丢弃并记录）
        origins = origins.stream().map(String::trim).filter(s -> !s.isEmpty() && !"*".equals(s)).toList();
        patterns = patterns.stream().map(String::trim).filter(s -> !s.isEmpty() && !"*".equals(s)).toList();
        if (!origins.isEmpty()) {
            config.setAllowedOrigins(origins);
        }
        if (!patterns.isEmpty()) {
            config.setAllowedOriginPatterns(patterns);
        }
        config.setAllowedMethods(ALLOWED_METHODS);
        config.setAllowedHeaders(ALLOWED_HEADERS);
        config.setExposedHeaders(EXPOSED_HEADERS);
        return config;
    }

    private static List<String> nullSafe(List<String> values) {
        return values == null ? new ArrayList<>() : new ArrayList<>(values);
    }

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

    /**
     * API Key 请求体可重复读包装 Filter：仅处理带 {@code X-Api-Key} 的请求（自研
     * {@link ApiKeyRequestWrapperFilter}，受 {@code app.apikey.max-body-bytes}（默认 1MB）上限约束，超限 413）。
     * 预认证 DoS 前置控制（重要-4）：enabled=false 跳过、空白/重复 X-Api-Key 不预读、IP 限流（三态
     * {@code RedisUtil}）与 Content-Length 阈值均在缓冲 body 之前执行；multipart 只做 Content-Length 前置
     * 阈值（{@code multipart-max-request-bytes}，默认 100MB），不包装不读流，由容器层解析。
     * 顺序在 {@code TraceIdFilter} 之后、{@code CorsFilter} 之前。
     */
    @Bean
    public FilterRegistrationBean<ApiKeyRequestWrapperFilter> apiKeyRequestWrapperFilter(
            ApiKeyProperties apiKeyProperties, com.ruanzh.util.RedisUtil redisUtil,
            com.ruanzh.util.IpUtil ipUtil) {
        FilterRegistrationBean<ApiKeyRequestWrapperFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ApiKeyRequestWrapperFilter(apiKeyProperties, redisUtil, ipUtil));
        registration.addUrlPatterns("/*");
        registration.setOrder(ApiKeyRequestWrapperFilter.ORDER);
        registration.setName("apiKeyRequestWrapperFilter");
        return registration;
    }

    @Bean
    public CorsFilter corsFilter(AppProperties appProperties) {
        CorsConfiguration config = buildCorsConfiguration(appProperties);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
