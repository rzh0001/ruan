package com.ruanzh.web.config;

import com.ruanzh.AppProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * CORS 加固：禁止「通配来源 + 携带凭证」；按环境显式白名单；响应头使用显式请求头白名单。
 */
class WebMvcConfigTest {

    private static AppProperties properties(List<String> origins, List<String> patterns) {
        AppProperties props = new AppProperties();
        props.getCors().setAllowedOrigins(origins);
        props.getCors().setAllowedOriginPatterns(patterns);
        return props;
    }

    @Test
    void wildcardOriginsAreDroppedEvenIfConfigured() {
        CorsConfiguration config = WebMvcConfig.buildCorsConfiguration(
                properties(List.of("*", "https://admin.example.com"), List.of("*")));

        assertTrue(config.getAllowCredentials(), "credentials 可保留在显式白名单场景");
        assertEquals(List.of("https://admin.example.com"), config.getAllowedOrigins(),
                "通配 * 必须被剔除，只保留显式来源");
        assertTrue(config.getAllowedOriginPatterns() == null || config.getAllowedOriginPatterns().isEmpty(),
                "通配 * 不得进入 allowedOriginPatterns");
    }

    @Test
    void defaultConfiguration_allowsNoCrossOrigin() {
        CorsConfiguration config = WebMvcConfig.buildCorsConfiguration(new AppProperties());

        assertTrue(config.getAllowedOrigins() == null || config.getAllowedOrigins().isEmpty());
        assertTrue(config.getAllowedOriginPatterns() == null || config.getAllowedOriginPatterns().isEmpty(),
                "未配置时默认不放行任何跨域来源");
    }

    @Test
    void devLocalhostWhitelistIsPreservedAndIsNotWildcard() {
        CorsConfiguration config = WebMvcConfig.buildCorsConfiguration(properties(
                List.of(), List.of("http://localhost:*", "http://127.0.0.1:*")));

        assertEquals(List.of("http://localhost:*", "http://127.0.0.1:*"), config.getAllowedOriginPatterns());
        assertFalse(config.getAllowedOriginPatterns().contains("*"));
    }

    @Test
    void allowedHeadersAreExplicitNotWildcard() {
        CorsConfiguration config = WebMvcConfig.buildCorsConfiguration(new AppProperties());

        assertNotNull(config.getAllowedHeaders());
        assertFalse(config.getAllowedHeaders().contains("*"), "不得对所有请求头通配");
        assertTrue(config.getAllowedHeaders().containsAll(List.of(
                "Authorization", "token", "Content-Type", "Cache-Control", "Pragma", "Expires")),
                "必须覆盖前端实际发送的 Authorization/token/Content-Type 与缓存控制头");
        assertTrue(config.getAllowedHeaders().containsAll(List.of(
                "X-Api-Key", "X-Api-Signature", "X-Api-Timestamp", "X-Api-Nonce")),
                "API Key 认证头必须允许跨域携带（机器客户端）");
    }

    @Test
    void corsFilter_rejectsDisallowedOriginOnPreflight() throws Exception {
        CorsFilter filter = new WebMvcConfig().corsFilter(properties(List.of("https://admin.example.com"), List.of()));
        MockHttpServletRequest request = preflight("https://evil.example");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(403, response.getStatus(), "未在白名单的来源必须被拒");
        assertNull(response.getHeader("Access-Control-Allow-Origin"));
        assertNull(response.getHeader("Access-Control-Allow-Credentials"));
        verifyNoInteractions(chain);
    }

    @Test
    void corsFilter_allowsWhitelistedOriginWithCredentials() throws Exception {
        CorsFilter filter = new WebMvcConfig().corsFilter(properties(List.of("https://admin.example.com"), List.of()));
        MockHttpServletRequest request = preflight("https://admin.example.com");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertEquals("https://admin.example.com", response.getHeader("Access-Control-Allow-Origin"));
        assertEquals("true", response.getHeader("Access-Control-Allow-Credentials"));
    }

    private static MockHttpServletRequest preflight(String origin) {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/system/sys-account/page");
        request.addHeader("Origin", origin);
        request.addHeader("Access-Control-Request-Method", "GET");
        request.addHeader("Access-Control-Request-Headers", "Authorization,token");
        return request;
    }
}
