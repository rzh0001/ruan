package com.ruanzh.user.controller;

import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 契约 2（用户侧）：自管 API Key 端点 <b>不带 {@code @RequirePermission}</b>，
 * 因此 {@link ApiKeyEndpointRegistry} 默认拒绝（API Key 认证的请求调
 * {@code /api/user/apikey/**} 会被 403）——API Key 不能管理 API Key 自身（防自举/提权）。
 *
 * <p>只有 web 会话（Sa-Token 登录）才能到达这些端点；行级隔离由 {@code UserScopeProvider}
 * 强制 {@code account_id = 当前登录账户}。</p>
 */
class UserApiKeyEndpointAccessContractTest {

    @Test
    void allSixEndpoints_haveNoRequirePermission_soApiKeyRequestsAreForbiddenByDefault() {
        ApiKeyEndpointRegistry registry = new ApiKeyEndpointRegistry(null);
        int count = 0;
        for (Method method : UserApiKeyController.class.getDeclaredMethods()) {
            boolean endpoint = method.isAnnotationPresent(org.springframework.web.bind.annotation.PostMapping.class)
                    || method.isAnnotationPresent(org.springframework.web.bind.annotation.GetMapping.class)
                    || method.isAnnotationPresent(org.springframework.web.bind.annotation.PutMapping.class)
                    || method.isAnnotationPresent(org.springframework.web.bind.annotation.DeleteMapping.class);
            if (!endpoint) {
                continue;
            }
            count++;
            assertFalse(method.isAnnotationPresent(RequirePermission.class),
                    "自管端点不得标注 @RequirePermission（API Key 不可访问）: " + method.getName());
            assertFalse(registry.isAllowed(method),
                    "API Key 请求访问自管端点必须被默认拒绝: " + method.getName());
        }
        assertTrue(count >= 6, "至少应扫描到 6 个自管端点，实际: " + count);
    }

    @Test
    void legacyPath_isAbsent() {
        boolean legacyExists;
        try {
            Class.forName("com.ruanzh.sys.controller.SysApiKeyController");
            legacyExists = true;
        } catch (ClassNotFoundException e) {
            legacyExists = false;
        }
        assertFalse(legacyExists, "旧 SysApiKeyController 必须已移除（已迁移至 /api/user/apikey）");
        assertTrue(UserApiKeyController.class.isAnnotationPresent(
                        org.springframework.web.bind.annotation.RequestMapping.class),
                "新 UserApiKeyController 存在");
        String[] paths = UserApiKeyController.class
                .getAnnotation(org.springframework.web.bind.annotation.RequestMapping.class).value();
        assertTrue(java.util.Arrays.asList(paths).contains("/api/user/apikey"),
                "路径必须是 /api/user/apikey");
    }
}
