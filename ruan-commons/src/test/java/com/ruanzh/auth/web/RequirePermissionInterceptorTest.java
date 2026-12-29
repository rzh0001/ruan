package com.ruanzh.auth.web;

import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 契约 2/4：{@link RequirePermissionInterceptor}（order 95）默认拒绝与 key 侧权限码先判：
 * <ul>
 *     <li>API Key 请求且无 {@code @RequirePermission} → 403（守住 {@code /api/user/apikey/**} 6 端点）；</li>
 *     <li>API Key 请求先判 {@code code ∈ key.allowedPermissionCodes}，超管 {@code "*"} 不穿透、空集 fail-closed；</li>
 *     <li>再判账号权限（允许 superAdmin / 全串 {@code "*"}），缺快照或 ApiKeyIdentity 一律 403；</li>
 *     <li>web 请求维持原逻辑，缺快照 fail-closed。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
class RequirePermissionInterceptorTest {

    private final RequirePermissionInterceptor interceptor = new RequirePermissionInterceptor();

    @RequirePermission("pm:module:access")
    public void manage() {
    }

    @RequirePermission(" ")
    public void blankCode() {
    }

    public void noAnnotation() {
    }

    /** 模拟用户自管 API Key 的 6 个端点（create/page/revoke/rotate/updateAllowedPermissionCodes/scopes）。 */
    @org.springframework.web.bind.annotation.RestController
    @org.springframework.web.bind.annotation.RequestMapping("/api/user/apikey")
    static class SelfManagementController {
        @org.springframework.web.bind.annotation.PostMapping public void create() {}
        @org.springframework.web.bind.annotation.GetMapping public void page() {}
        @org.springframework.web.bind.annotation.DeleteMapping public void revoke() {}
        @org.springframework.web.bind.annotation.PostMapping("/{id}/rotate") public void rotate() {}
        @org.springframework.web.bind.annotation.PutMapping("/{id}/scopes") public void updateAllowedPermissionCodes() {}
        @org.springframework.web.bind.annotation.GetMapping("/scopes") public void scopes() {}
    }

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    private static HandlerMethod handler(String name) throws Exception {
        Method m = RequirePermissionInterceptorTest.class.getDeclaredMethod(name);
        return new HandlerMethod(new RequirePermissionInterceptorTest(), m);
    }

    private static LoginAccount accountWith(String... codes) {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setPermissions(new HashSet<>(Set.of(codes)));
        return account;
    }

    private static MockHttpServletRequest apiKeyRequest(ApiKeyIdentity identity) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
        if (identity != null) {
            request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY, identity);
        }
        return request;
    }

    private static ApiKeyIdentity identityOf(LoginAccount account, String... codes) {
        return new ApiKeyIdentity(UUID.randomUUID(), "pk_8f3a1b2c9d0e1f2a", account.getId(), account,
                Set.of(codes));
    }

    // ---------- web 请求维持原逻辑 ----------

    @Test
    void web_noAnnotationOrNonHandlerMethod_passes() throws Exception {
        assertTrue(interceptor.preHandle(null, null, handler("noAnnotation")));
        assertTrue(interceptor.preHandle(null, null, new Object()));
    }

    @Test
    void web_missingSnapshot_failClosed() throws Exception {
        ApiKeyAuthException ex = assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage")));
        assertEquals(403, ex.getStatus());
        assertTrue(ex.getMessage().contains("未登录") || ex.getMessage().contains("快照"), ex.getMessage());
    }

    @Test
    void web_anonymousOrEmptySnapshot_failClosed() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());

        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, null));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());
    }

    @Test
    void web_snapshotWithoutPermission_orNullPermissions_denied() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("other:perm")));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());

        LoginAccount account = new LoginAccount();
        account.setPermissions(null);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());
    }

    @Test
    void web_snapshotWithPermission_passes() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("pm:module:access")));
        assertTrue(interceptor.preHandle(null, null, handler("manage")));
    }

    @Test
    void blankPermissionCode_denied() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("pm:module:access")));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("blankCode"))).getStatus());
    }

    @Test
    void web_superAdmin_passes_withoutLiteralPermission() throws Exception {
        LoginAccount superAdmin = accountWith("*");
        superAdmin.setSuperAdmin(true);
        superAdmin.setRoles(java.util.List.of("admin"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, superAdmin));
        assertTrue(interceptor.preHandle(null, null, handler("manage")));
    }

    @Test
    void web_wildcardOnlyMatchesExactStar() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("pm:*")));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("*")));
        assertTrue(interceptor.preHandle(null, null, handler("manage")));
    }

    // ---------- API Key 请求：默认拒绝 + key 侧先判 + 超管通配不穿透 ----------

    @Test
    void apiKey_noRequirePermissionEndpoint_403_includingAllSixSelfManagementEndpoints() throws Exception {
        LoginAccount superAdmin = accountWith("*");
        superAdmin.setSuperAdmin(true);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, superAdmin, true));
        MockHttpServletRequest request = apiKeyRequest(identityOf(superAdmin, "pm:module:access", "pm:project:create"));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), handler("noAnnotation"))).getStatus());

        // 模拟 /api/user/apikey/** 六类自管端点（均无 @RequirePermission），API Key 请求一律 403
        for (Method method : SelfManagementController.class.getDeclaredMethods()) {
            if (!method.getDeclaringClass().equals(SelfManagementController.class)) {
                continue;
            }
            assertEquals(403, assertThrows(ApiKeyAuthException.class,
                    () -> interceptor.preHandle(request, new MockHttpServletResponse(),
                            new HandlerMethod(new SelfManagementController(), method))).getStatus(),
                    "API Key 不可访问自管端点: " + method.getName());
        }
    }

    @Test
    void apiKey_missingIdentityOrSnapshot_failClosed403() throws Exception {
        LoginAccount account = accountWith("pm:module:access");
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));

        // 缺 ApiKeyIdentity
        MockHttpServletRequest noIdentity = apiKeyRequest(null);
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(noIdentity, new MockHttpServletResponse(), handler("manage"))).getStatus());

        // 缺 LoginAccountContext.Snapshot
        LoginAccountContext.clear();
        MockHttpServletRequest withIdentity = apiKeyRequest(identityOf(account, "pm:module:access"));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(withIdentity, new MockHttpServletResponse(), handler("manage"))).getStatus());
    }

    @Test
    void apiKey_keyAllowedCodesCheckedFirst_emptyOrMismatch403() throws Exception {
        LoginAccount superAdmin = accountWith("*");
        superAdmin.setSuperAdmin(true);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, superAdmin, true));

        // key 空集 fail-closed（即便账号是超管）
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(apiKeyRequest(identityOf(superAdmin)),
                        new MockHttpServletResponse(), handler("manage"))).getStatus());
        // key 仅含其它码，不含端点 @RequirePermission 码
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(apiKeyRequest(identityOf(superAdmin, "pm:project:create")),
                        new MockHttpServletResponse(), handler("manage"))).getStatus());
        // key 含 "*" 不得穿透（严格字面量）
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(apiKeyRequest(identityOf(superAdmin, "*")),
                        new MockHttpServletResponse(), handler("manage"))).getStatus());
        // key 含精确码 + 账号超管 → 放行
        assertTrue(interceptor.preHandle(apiKeyRequest(identityOf(superAdmin, "pm:module:access")),
                new MockHttpServletResponse(), handler("manage")));
    }

    @Test
    void apiKey_keyAllowsButAccountLacksPermission_403() throws Exception {
        LoginAccount account = accountWith("other:perm");
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(apiKeyRequest(identityOf(account, "pm:module:access")),
                        new MockHttpServletResponse(), handler("manage"))).getStatus());
    }
}
