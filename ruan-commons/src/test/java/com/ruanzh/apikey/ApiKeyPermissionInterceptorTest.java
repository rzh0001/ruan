package com.ruanzh.apikey;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code @ApiKeyPermission} 拦截器（§2 业务层权限码，读 LoginAccountContext 快照，缺快照 fail-closed）。
 *
 * @author ruanzh
 * @since 1.0
 */
class ApiKeyPermissionInterceptorTest {

    private final ApiKeyPermissionInterceptor interceptor = new ApiKeyPermissionInterceptor();

    @ApiKeyPermission("sys:apikey:manage")
    public void manage() {
    }

    @ApiKeyPermission(" ")
    public void blankCode() {
    }

    public void noAnnotation() {
    }

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    private static HandlerMethod handler(String name) throws Exception {
        Method m = ApiKeyPermissionInterceptorTest.class.getDeclaredMethod(name);
        return new HandlerMethod(new ApiKeyPermissionInterceptorTest(), m);
    }

    private static LoginAccount accountWith(String... codes) {
        LoginAccount account = new LoginAccount();
        account.setId(java.util.UUID.randomUUID());
        account.setPermissions(new HashSet<>(Set.of(codes)));
        return account;
    }

    @Test
    void noAnnotationOrNonHandlerMethod_passes() throws Exception {
        assertTrue(interceptor.preHandle(null, null, handler("noAnnotation")));
        assertTrue(interceptor.preHandle(null, null, new Object()));
    }

    @Test
    void missingSnapshot_failClosed() throws Exception {
        ApiKeyAuthException ex = assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage")));
        assertEquals(403, ex.getStatus());
        assertTrue(ex.getMessage().contains("未登录") || ex.getMessage().contains("fail-closed")
                || ex.getMessage().contains("快照"), ex.getMessage());
    }

    @Test
    void anonymousOrEmptySnapshot_failClosed() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());

        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, null));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus());
    }

    @Test
    void snapshotWithoutPermission_orNullPermissions_denied() throws Exception {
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
    void snapshotWithPermission_passes_forWebAndApiKeySnapshots() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("sys:apikey:manage")));
        assertTrue(interceptor.preHandle(null, null, handler("manage")));

        // API Key 快照（apiKey=true）同样生效
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("sys:apikey:manage"), true));
        assertTrue(interceptor.preHandle(null, null, handler("manage")));
    }

    @Test
    void blankPermissionCode_denied() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("sys:apikey:manage")));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("blankCode"))).getStatus());
    }

    /**
     * 重要-7：superAdmin（roles 含 admin）视为通配权限——即使权限集合里没有 sys:apikey:manage 字面量
     * （Sa-Token 口径返回 ["*"] 时）也放行。
     */
    @Test
    void superAdmin_passes_withoutLiteralPermission() throws Exception {
        LoginAccount superAdmin = accountWith("*");
        superAdmin.setSuperAdmin(true);
        superAdmin.setRoles(java.util.List.of("admin"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, superAdmin));
        assertTrue(interceptor.preHandle(null, null, handler("manage")),
                "超管（superAdmin=true）必须放行 @ApiKeyPermission（通配语义）");

        // 超管且权限集合为空：仍放行（isSuperAdmin 独立判定）
        LoginAccount adminNoPerms = new LoginAccount();
        adminNoPerms.setId(java.util.UUID.randomUUID());
        adminNoPerms.setSuperAdmin(true);
        adminNoPerms.setPermissions(null);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, adminNoPerms));
        assertTrue(interceptor.preHandle(null, null, handler("manage")));
    }

    /**
     * 重要-7 方案①：非超管的「系统管理员」（非 admin 角色）只要被授予 sys:apikey:manage 即可访问；
     * 未被授予则 403。数据层可见性由 sys_api_key 豁免 + Service 受控内部身份保证。
     */
    @Test
    void nonAdminSystemRole_passesOnlyWhenGrantedManageCode() throws Exception {
        LoginAccount sysAdmin = accountWith("sys:apikey:manage", "system:account:view");
        sysAdmin.setSuperAdmin(false);
        sysAdmin.setRoles(java.util.List.of("sysadmin"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, sysAdmin));
        assertTrue(interceptor.preHandle(null, null, handler("manage")),
                "非 admin 系统角色持有 sys:apikey:manage 即可访问（不要求 admin 角色）");

        LoginAccount other = accountWith("system:account:view");
        other.setSuperAdmin(false);
        other.setRoles(java.util.List.of("sysadmin"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, other));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus(),
                "未授予 sys:apikey:manage 的非 admin 系统角色必须 403");
    }

    /** 通配符只认全串 "*"：包含 * 的其它字符串不得被当作通配放行。 */
    @Test
    void wildcardOnlyMatchesExactStar_notSubstringOrPrefix() throws Exception {
        LoginAccount almost = accountWith("system:*");
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, almost));
        assertEquals(403, assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(null, null, handler("manage"))).getStatus(),
                "system:* 不是全串 *，不得通配放行");

        // 权限集合含 "*"（Sa-Token 通配语义，但 superAdmin 未标/角色已变）→ 仍视为通配放行
        LoginAccount star = accountWith("*");
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, star));
        assertTrue(interceptor.preHandle(null, null, handler("manage")),
                "权限集合含全串 * 按 Sa-Token 通配语义放行");
    }
}
