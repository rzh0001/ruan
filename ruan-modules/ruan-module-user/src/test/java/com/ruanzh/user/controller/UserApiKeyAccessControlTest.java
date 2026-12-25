package com.ruanzh.user.controller;

import com.ruanzh.AppProperties;
import com.ruanzh.web.satoken.SaTokenConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自管端点访问控制契约：
 * <ul>
 *     <li>/api/user/apikey 不在 Sa-Token 登录排除清单 → 未登录请求被 {@code SaInterceptor.checkLogin()} 拦（401）；</li>
 *     <li>普通登录用户无需 {@code sys:apikey:manage} 权限码即可访问（自管，不再有 {@code @RequirePermission}）；</li>
 *     <li>API Key 认证的请求因无 {@code @RequirePermission} 被 scope 白名单默认拒绝（403）。</li>
 * </ul>
 */
class UserApiKeyAccessControlTest {

    @Test
    void userApikeyPath_isNotInLoginExcludeList_soUnauthenticatedGets401() throws Exception {
        InterceptorRegistry registry = new InterceptorRegistry();
        new SaTokenConfiguration(new AppProperties()).addInterceptors(registry);

        List<String> excludes = new ArrayList<>();
        for (InterceptorRegistration registration : registrations(registry)) {
            excludes.addAll(excludePatterns(registration));
        }
        // 不得有任何 /api/user 放行项（未登录必须 401）
        assertFalse(excludes.stream().anyMatch(p -> p.startsWith("/api/user")),
                "自管 API Key 路径不得放行未登录请求: " + excludes);
        assertFalse(excludes.contains("/api/user/apikey"), "未登录访问 /api/user/apikey 必须 401");
    }

    @Test
    void controller_hasNoPermissionAnnotation_soAnyLoggedInUserCanManageOwnKeys() {
        for (java.lang.reflect.Method m : UserApiKeyController.class.getDeclaredMethods()) {
            for (java.lang.annotation.Annotation a : m.getAnnotations()) {
                assertFalse(a.annotationType().getName().endsWith("SaCheckPermission")
                                || a.annotationType().getName().endsWith("RequirePermission"),
                        "自管端点不得有权限码注解（任意登录用户管理自己的 Key）: " + m.getName());
            }
        }
        // 类级也不得有权限注解
        assertTrue(java.util.Arrays.stream(UserApiKeyController.class.getAnnotations())
                .noneMatch(a -> a.annotationType().getName().endsWith("SaCheckPermission")),
                "Controller 类级不得有 @SaCheckPermission");
    }

    private static List<InterceptorRegistration> registrations(InterceptorRegistry registry) throws Exception {
        Field f = InterceptorRegistry.class.getDeclaredField("registrations");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<InterceptorRegistration> list = (List<InterceptorRegistration>) f.get(registry);
        return list;
    }

    private static List<String> excludePatterns(InterceptorRegistration registration) throws Exception {
        Field f = InterceptorRegistration.class.getDeclaredField("excludePatterns");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<String> list = (List<String>) f.get(registration);
        return list == null ? List.of() : list;
    }
}
