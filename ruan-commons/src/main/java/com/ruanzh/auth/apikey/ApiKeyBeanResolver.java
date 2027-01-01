package com.ruanzh.auth.apikey;

import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import org.springframework.context.ApplicationContext;
import org.springframework.web.context.WebApplicationContext;
import jakarta.servlet.ServletContext;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

/**
 * API Key 拦截器数据依赖的惰性解析器（无 Spring 注入构造的兜底）。
 *
 * <p>{@code SaTokenConfiguration} 在 {@code addInterceptors} 里以 {@code new ApiKeyInterceptor()} 注册
 * 拦截器（{@code WebMvcConfigurer} 构造期注入 Bean 易形成循环依赖）；本类在首次认证时从
 * 当前 Web 请求的 {@link WebApplicationContext} 按类型取 Bean：{@link ApiKeyProperties}、
 * {@link ApiKeyAuthenticator}（{@code ruan-module-system} 提供的 {@code apiKeyAuthenticator}）、
 * {@link RedisUtil}、{@link IpUtil}、{@link ApiKeyEndpointRegistry}、{@link ObjectMapper}。</p>
 *
 * <p>上下文获取顺序：{@link RequestContextHolder} 的 {@link ServletRequestAttributes} →
 * 请求 {@code ServletContext} 的根上下文属性
 * （{@code WebApplicationContext.ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE}，Spring Boot 的
 * {@code ServletWebServerApplicationContext} 启动时写入，Servlet 容器内可取）。
 * 无请求上下文/无容器（纯单测）返回 null，拦截器保持 fail-closed（缺 authenticator → 503）；
 * 单测请使用 {@link ApiKeyInterceptor} 的全参构造直接注入桩实现（或 {@link #setApplicationContextForTest}）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
final class ApiKeyBeanResolver {

    private ApiKeyBeanResolver() {
    }

    /** 解析结果（缺失的 Bean 为 null，由调用方按 fail-closed 处理）。 */
    record Resolution(ApiKeyProperties properties,
                      ApiKeyAuthenticator authenticator,
                      RedisUtil redisUtil,
                      IpUtil ipUtil,
                      ApiKeyEndpointRegistry endpointRegistry,
                      ObjectMapper objectMapper) {
    }

    /** 取不到 Web 容器时返回 null。 */
    static Resolution resolve(ApiKeyProperties properties,
                              ApiKeyAuthenticator authenticator,
                              RedisUtil redisUtil,
                              IpUtil ipUtil,
                              ApiKeyEndpointRegistry endpointRegistry,
                              ObjectMapper objectMapper) {
        WebApplicationContext context = currentWebContext();
        if (context == null) {
            return null;
        }
        return new Resolution(
                properties != null ? properties : lookup(context, ApiKeyProperties.class),
                authenticator != null ? authenticator : lookup(context, ApiKeyAuthenticator.class),
                redisUtil != null ? redisUtil : lookup(context, RedisUtil.class),
                ipUtil != null ? ipUtil : lookup(context, IpUtil.class),
                endpointRegistry != null ? endpointRegistry : lookup(context, ApiKeyEndpointRegistry.class),
                objectMapper != null ? objectMapper : lookup(context, ObjectMapper.class));
    }

    /**
     * 当前 Web 容器上下文：优先本次请求的 ServletRequest（{@code WebUtils.getWebApplicationContext}），
     * 其次测试注入的上下文；都取不到返回 null（调用方 fail-closed）。
     */
    private static WebApplicationContext currentWebContext() {
        try {
            RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof ServletRequestAttributes servletAttributes) {
                ServletContext servletContext = servletAttributes.getRequest().getServletContext();
                if (servletContext != null) {
                    Object root = servletContext.getAttribute(WebApplicationContext.ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE);
                    if (root instanceof WebApplicationContext webContext) {
                        return webContext;
                    }
                }
            }
        } catch (Exception ignored) {
            // 无请求上下文（如单测）：回退测试注入上下文
        }
        ApplicationContext injected = applicationContext;
        return injected instanceof WebApplicationContext webContext ? webContext : null;
    }

    /** 仅供测试：注入 Web 容器上下文（无 Servlet 容器时；传 null 还原）。 */
    private static volatile ApplicationContext applicationContext;

    /** 仅供测试：注入上下文（传 null 还原）。 */
    static void setApplicationContextForTest(ApplicationContext context) {
        applicationContext = context;
    }

    private static <T> T lookup(ApplicationContext context, Class<T> type) {
        try {
            return context.getBean(type);
        } catch (Exception e) {
            // 缺失/多候选按缺失处理（调用方 fail-closed）
            return null;
        }
    }
}
