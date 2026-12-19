package com.ruanzh.web.satoken;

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
