package com.ruanzh.auth.web;

import com.ruanzh.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sa-Token 拦截器排除清单：已移除无对应控制器的死配置 {@code /attachment/**}，避免无条件免登录路径残留。
 */
class SaTokenConfigurationTest {

    @Test
    void excludesDeadAttachmentPathAndKeepsRequiredPublicPaths() throws Exception {
        InterceptorRegistry registry = new InterceptorRegistry();
        new SaTokenConfiguration(new AppProperties()).addInterceptors(registry);

        List<String> excludes = new ArrayList<>();
        for (InterceptorRegistration registration : registrations(registry)) {
            excludes.addAll(excludePatterns(registration));
        }

        assertFalse(excludes.contains("/attachment/**"),
                "全项目无 /attachment/** 控制器，不应保留无条件免登录的死配置");
        assertTrue(excludes.contains("/api/public/**"), "公开文件接口仍需放行");
        assertTrue(excludes.contains("/api/auth/login"), "登录入口仍需放行");
        assertTrue(excludes.contains("/api/auth/activate/*"), "激活链接匿名入口仍需放行");
    }

    @Test
    void apiKeyChain_isRegisteredAtFixedOrders() throws Exception {
        InterceptorRegistry registry = new InterceptorRegistry();
        new SaTokenConfiguration(new AppProperties()).addInterceptors(registry);

        List<InterceptorRegistration> regs = registrations(registry);
        int apiKeyOrder = orderOf(regs, "com.ruanzh.auth.apikey.ApiKeyInterceptor");
        int loginAccountOrder = orderOf(regs, "com.ruanzh.auth.web.LoginAccountContextInterceptor");
        int apiKeyPermissionOrder = orderOf(regs, "com.ruanzh.auth.web.RequirePermissionInterceptor");
        int saInterceptorOrder = orderOf(regs, "cn.dev33.satoken.interceptor.SaInterceptor");
        int mustChangeOrder = orderOf(regs, "com.ruanzh.auth.web.MustChangePasswordInterceptor");

        org.junit.jupiter.api.Assertions.assertEquals(85, apiKeyOrder, "ApiKeyInterceptor order 85");
        org.junit.jupiter.api.Assertions.assertEquals(90, loginAccountOrder, "LoginAccountContextInterceptor order 90");
        org.junit.jupiter.api.Assertions.assertEquals(95, apiKeyPermissionOrder, "RequirePermissionInterceptor order 95");
        org.junit.jupiter.api.Assertions.assertEquals(100, saInterceptorOrder, "SaInterceptor order 100");
        org.junit.jupiter.api.Assertions.assertEquals(110, mustChangeOrder, "MustChangePasswordInterceptor order 110");
        // 常量值与注册顺序分别以字面量锁定，防止注册处和测试共用同一常量导致常量被误改而不失败
        org.junit.jupiter.api.Assertions.assertEquals(85, InterceptorOrder.API_KEY, "InterceptorOrder.API_KEY 必须为 85");
        org.junit.jupiter.api.Assertions.assertEquals(90, InterceptorOrder.LOGIN_ACCOUNT_CONTEXT, "InterceptorOrder.LOGIN_ACCOUNT_CONTEXT 必须为 90");
        org.junit.jupiter.api.Assertions.assertEquals(95, InterceptorOrder.REQUIRE_PERMISSION, "InterceptorOrder.REQUIRE_PERMISSION 必须为 95");
        org.junit.jupiter.api.Assertions.assertEquals(100, InterceptorOrder.LOGIN, "InterceptorOrder.LOGIN 必须为 100");
        org.junit.jupiter.api.Assertions.assertEquals(110, InterceptorOrder.MUST_CHANGE_PASSWORD, "InterceptorOrder.MUST_CHANGE_PASSWORD 必须为 110");
        assertTrue(apiKeyOrder < loginAccountOrder && loginAccountOrder < apiKeyPermissionOrder
                && apiKeyPermissionOrder < saInterceptorOrder && saInterceptorOrder < mustChangeOrder,
                "鉴权链顺序必须是 85 < 90 < 95 < 100 < 110");
    }

    @Test
    void saInterceptorLambda_passesApiKeyAttributes_andChecksLoginForWeb() throws Exception {
        // 通过反射拿到 SaInterceptor 的 auth 回调（SaInterceptor.auth），验证：
        // 请求属性 API_KEY_IDENTITY 存在时直接放行；否则调用 StpUtil.checkLogin()
        InterceptorRegistry registry = new InterceptorRegistry();
        new SaTokenConfiguration(new AppProperties()).addInterceptors(registry);
        Object saInterceptor = registrations(registry).stream()
                .map(SaTokenConfigurationTest::interceptor)
                .filter(i -> i instanceof cn.dev33.satoken.interceptor.SaInterceptor)
                .findFirst().orElseThrow();
        java.lang.reflect.Field authField = saInterceptor.getClass().getDeclaredField("auth");
        authField.setAccessible(true);
        Object auth = authField.get(saInterceptor);

        // API Key 请求属性存在 → 放行（不抛 NotLoginException）
        org.springframework.mock.web.MockHttpServletRequest apiKeyRequest =
                new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/sys/apikey");
        apiKeyRequest.setAttribute(com.ruanzh.auth.apikey.ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                new com.ruanzh.auth.apikey.ApiKeyIdentity(java.util.UUID.randomUUID(), "pk_12345678",
                        java.util.UUID.randomUUID(), new com.ruanzh.common.LoginAccount(), java.util.Set.of()));
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(
                new org.springframework.web.context.request.ServletRequestAttributes(apiKeyRequest));
        try {
            auth.getClass().getMethod("run", Object.class).invoke(auth, new Object());
        } finally {
            org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
        }

        // web 请求（无属性）→ 调用 StpUtil.checkLogin()，未登录抛异常（被 MockedStatic 捕获验证）
        org.springframework.mock.web.MockHttpServletRequest webRequest =
                new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/system/account");
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(
                new org.springframework.web.context.request.ServletRequestAttributes(webRequest));
        try (org.mockito.MockedStatic<cn.dev33.satoken.stp.StpUtil> stp =
                     org.mockito.Mockito.mockStatic(cn.dev33.satoken.stp.StpUtil.class)) {
            stp.when(cn.dev33.satoken.stp.StpUtil::checkLogin).thenThrow(
                    new cn.dev33.satoken.exception.NotLoginException(cn.dev33.satoken.exception.NotLoginException.NOT_TOKEN, "satoken", "no token"));
            try {
                auth.getClass().getMethod("run", Object.class).invoke(auth, new Object());
                org.junit.jupiter.api.Assertions.fail("web 请求必须走 checkLogin");
            } catch (java.lang.reflect.InvocationTargetException e) {
                assertTrue(e.getCause() instanceof cn.dev33.satoken.exception.NotLoginException);
            }
            stp.verify(cn.dev33.satoken.stp.StpUtil::checkLogin, org.mockito.Mockito.times(1));
        } finally {
            org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
        }
    }

    private static int orderOf(List<InterceptorRegistration> registrations, String interceptorClassName) throws Exception {
        for (InterceptorRegistration registration : registrations) {
            Object interceptor = interceptor(registration);
            if (interceptor != null && interceptor.getClass().getName().equals(interceptorClassName)) {
                Field orderField = InterceptorRegistration.class.getDeclaredField("order");
                orderField.setAccessible(true);
                Object order = orderField.get(registration);
                return order instanceof Integer value ? value : 0;
            }
        }
        return -1;
    }

    @Test
    void mustChangePasswordInterceptorIsRegistered() throws Exception {
        InterceptorRegistry registry = new InterceptorRegistry();
        new SaTokenConfiguration(new AppProperties()).addInterceptors(registry);

        boolean hasMustChangeInterceptor = registrations(registry).stream()
                .map(registration -> interceptor(registration))
                .anyMatch(interceptor -> interceptor instanceof MustChangePasswordInterceptor);
        assertTrue(hasMustChangeInterceptor, "强制改密拦截器必须注册");
    }

    @SuppressWarnings("unchecked")
    private static List<InterceptorRegistration> registrations(InterceptorRegistry registry) throws Exception {
        Field field = InterceptorRegistry.class.getDeclaredField("registrations");
        field.setAccessible(true);
        return (List<InterceptorRegistration>) field.get(registry);
    }

    @SuppressWarnings("unchecked")
    private static List<String> excludePatterns(InterceptorRegistration registration) throws Exception {
        Field field = InterceptorRegistration.class.getDeclaredField("excludePatterns");
        field.setAccessible(true);
        List<String> patterns = (List<String>) field.get(registration);
        return patterns == null ? List.of() : patterns;
    }

    private static Object interceptor(InterceptorRegistration registration) {
        try {
            Field field = InterceptorRegistration.class.getDeclaredField("interceptor");
            field.setAccessible(true);
            return field.get(registration);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
