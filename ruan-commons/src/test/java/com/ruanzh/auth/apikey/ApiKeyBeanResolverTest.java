package com.ruanzh.auth.apikey;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ApiKeyBeanResolver：无 Web 容器返回 null（fail-closed）；请求 ServletContext 根上下文中按类型取 Bean。 */
class ApiKeyBeanResolverTest {

    @AfterEach
    void cleanup() {
        ApiKeyBeanResolver.setApplicationContextForTest(null);
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void noContext_returnsNull() {
        assertNull(ApiKeyBeanResolver.resolve(null, null, null, null, null, null));
    }

    @Test
    void requestServletContext_resolvesBeansByType() {
        WebApplicationContext context = mock(WebApplicationContext.class);
        ApiKeyProperties props = new ApiKeyProperties();
        ApiKeyAuthenticator authenticator = mock(ApiKeyAuthenticator.class);
        com.ruanzh.util.RedisUtil redisUtil = mock(com.ruanzh.util.RedisUtil.class);
        com.ruanzh.util.IpUtil ipUtil = mock(com.ruanzh.util.IpUtil.class);
        ApiKeyEndpointRegistry registry = mock(ApiKeyEndpointRegistry.class);
        tools.jackson.databind.ObjectMapper mapper = new tools.jackson.databind.ObjectMapper();
        when(context.getBean(ApiKeyProperties.class)).thenReturn(props);
        when(context.getBean(ApiKeyAuthenticator.class)).thenReturn(authenticator);
        when(context.getBean(com.ruanzh.util.RedisUtil.class)).thenReturn(redisUtil);
        when(context.getBean(com.ruanzh.util.IpUtil.class)).thenReturn(ipUtil);
        when(context.getBean(ApiKeyEndpointRegistry.class)).thenReturn(registry);
        when(context.getBean(tools.jackson.databind.ObjectMapper.class)).thenReturn(mapper);

        MockServletContext servletContext = new MockServletContext();
        servletContext.setAttribute(WebApplicationContext.ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE, context);
        MockHttpServletRequest request = new MockHttpServletRequest(servletContext);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        ApiKeyBeanResolver.Resolution resolution = ApiKeyBeanResolver.resolve(null, null, null, null, null, null);
        assertNotNull(resolution);
        org.junit.jupiter.api.Assertions.assertSame(props, resolution.properties());
        org.junit.jupiter.api.Assertions.assertSame(authenticator, resolution.authenticator());
        org.junit.jupiter.api.Assertions.assertSame(redisUtil, resolution.redisUtil());
        org.junit.jupiter.api.Assertions.assertSame(ipUtil, resolution.ipUtil());
        org.junit.jupiter.api.Assertions.assertSame(registry, resolution.endpointRegistry());
        org.junit.jupiter.api.Assertions.assertSame(mapper, resolution.objectMapper());

        // 已显式注入的字段不覆盖（从上下文取其它）
        ApiKeyBeanResolver.Resolution partial = ApiKeyBeanResolver.resolve(props, authenticator, null, null, null, null);
        assertNotNull(partial);
        org.junit.jupiter.api.Assertions.assertSame(redisUtil, partial.redisUtil());
    }

    @Test
    void missingBeans_resolveToNull_noThrow() {
        WebApplicationContext context = mock(WebApplicationContext.class);
        when(context.getBean(org.mockito.ArgumentMatchers.any(Class.class)))
                .thenThrow(new org.springframework.beans.factory.NoSuchBeanDefinitionException("x"));
        ApiKeyBeanResolver.setApplicationContextForTest(context);
        ApiKeyBeanResolver.Resolution resolution = ApiKeyBeanResolver.resolve(null, null, null, null, null, null);
        assertNotNull(resolution);
        assertNull(resolution.authenticator(), "缺 Bean 按 fail-closed（null）处理");
    }
}
