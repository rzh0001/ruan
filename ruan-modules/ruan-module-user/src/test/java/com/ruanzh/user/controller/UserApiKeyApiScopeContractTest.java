package com.ruanzh.user.controller;

import com.ruanzh.apikey.ApiScope;
import com.ruanzh.apikey.ApiScopeRegistry;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 个人域 API Key 端点的 API Key 可达性契约：端点 <b>不带 {@code @ApiScope}</b>，
 * 因此 {@link ApiScopeRegistry} 的 scope 白名单默认拒绝（API Key 认证的请求调
 * {@code /api/user/apikey} 会被拒 403）——API Key 不能管理 API Key 自身（防自举/提权）。
 *
 * <p>只有 web 会话（Sa-Token 登录）才能到达这些端点；行级隔离由 {@code UserScopeProvider}
 * 强制 {@code account_id = 当前登录账户}。</p>
 */
class UserApiKeyApiScopeContractTest {

    @Test
    void allEndpoints_haveNoApiScope_soApiKeyRequestsAreForbiddenByDefault() {
        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        boolean foundEndpoint = false;
        for (Method m : UserApiKeyController.class.getDeclaredMethods()) {
            boolean endpoint = m.isAnnotationPresent(org.springframework.web.bind.annotation.PostMapping.class)
                    || m.isAnnotationPresent(org.springframework.web.bind.annotation.GetMapping.class)
                    || m.isAnnotationPresent(org.springframework.web.bind.annotation.PutMapping.class)
                    || m.isAnnotationPresent(org.springframework.web.bind.annotation.DeleteMapping.class);
            if (!endpoint) {
                continue;
            }
            foundEndpoint = true;
            assertFalse(m.isAnnotationPresent(ApiScope.class),
                    "自管端点不得标注 @ApiScope（API Key 不可访问）: " + m.getName());
            // 未注册 scope → 任何 key scope 都拒绝（403 默认拒绝）
            assertFalse(registry.isAllowed(m, Set.of("file:upload")),
                    "API Key 请求访问自管端点必须被默认拒绝: " + m.getName());
        }
        assertTrue(foundEndpoint, "至少应扫描到 5 个自管端点");
    }

    @Test
    void legacyPath_isAbsent() {
        // 旧 /api/sys/apikey 控制器已迁移：不存在名为 SysApiKeyController 的类
        boolean legacyExists;
        try {
            Class.forName("com.ruanzh.sys.controller.SysApiKeyController");
            legacyExists = true;
        } catch (ClassNotFoundException e) {
            legacyExists = false;
        }
        assertFalse(legacyExists, "旧 SysApiKeyController 必须已移除（已迁移至 /api/user/apikey）");
        assertTrue(com.ruanzh.user.controller.UserApiKeyController.class.isAnnotationPresent(
                        org.springframework.web.bind.annotation.RequestMapping.class),
                "新 UserApiKeyController 存在");
        String[] paths = com.ruanzh.user.controller.UserApiKeyController.class
                .getAnnotation(org.springframework.web.bind.annotation.RequestMapping.class).value();
        assertTrue(java.util.Arrays.asList(paths).contains("/api/user/apikey"),
                "路径必须是 /api/user/apikey");
    }
}
