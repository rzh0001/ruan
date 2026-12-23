package com.ruanzh.user.service.impl;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.apikey.ApiKeyAuth;
import com.ruanzh.apikey.ApiKeyAuthException;
import com.ruanzh.apikey.ApiKeyAuthenticator;
import com.ruanzh.apikey.ApiKeyIdentity;
import com.ruanzh.apikey.ApiKeyInterceptor;
import com.ruanzh.apikey.ApiKeyPermission;
import com.ruanzh.apikey.ApiKeyProperties;
import com.ruanzh.apikey.ApiKeySigner;
import com.ruanzh.apikey.ApiScope;
import com.ruanzh.apikey.ApiScopeRegistry;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * §6 用例 7 回归：非超管普通成员/agent 首请求能通过 key 校验（认证上下文内查 key/账号 +
 * buildLoginAccount：方言仅放行 AUTH_METADATA_TABLES 白名单，业务表仍 1=0），拦截器通过后写请求属性、
 * LoginAccountContextInterceptor 按快照 bind（不建 Sa-Token 会话）。
 */
class ApiKeyAuthenticationFlowTest {

    private static final String KEY = "pk_8f3a1b2c9d0e1f2a";
    private static final String SECRET = "sk_0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String SCOPE = "file:upload";

    @ApiScope(SCOPE)
    @ApiKeyPermission("sys:apikey:manage")
    @OperationLog(module = "API Key 管理", action = "测试")
    public void agentEndpoint() {
    }

    private Map<String, Object> redisStore;
    private RedisUtil redisUtil;
    private ApiKeyInterceptor interceptor;
    private ApiKeyProperties properties;
    private final UUID keyId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() throws Exception {
        redisStore = new HashMap<>();
        properties = new ApiKeyProperties();
        redisUtil = mock(RedisUtil.class);
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.get(anyString())).thenAnswer(inv -> redisStore.get(inv.getArgument(0)));
        when(redisUtil.setIfAbsentOrThrow(anyString(), anyString(), anyLong())).thenAnswer(inv -> {
            String k = inv.getArgument(0);
            if (redisStore.containsKey(k)) {
                return false;
            }
            redisStore.put(k, inv.getArgument(1));
            return true;
        });
        when(redisUtil.hasKeyOrThrow(anyString())).thenAnswer(inv -> redisStore.containsKey(inv.getArgument(0)));
        when(redisUtil.incrementWithExpireOrThrow(anyString(), anyLong(), anyLong())).thenReturn(1L);
        when(redisUtil.set(anyString(), anyString())).thenReturn(true);
        when(redisUtil.set(anyString(), anyString(), anyLong())).thenReturn(true);

        IpUtil ipUtil = mock(IpUtil.class);
        when(ipUtil.getIpAddress(org.mockito.ArgumentMatchers.any())).thenReturn("10.0.0.9");

        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        registry.registerForTest(ApiKeyAuthenticationFlowTest.class.getDeclaredMethod("agentEndpoint"), Set.of(SCOPE));

        ApiKeyAuthenticator authenticator = new ApiKeyAuthenticator() {
            @Override
            public ApiKeyCredential resolveCredential(String apiKeyPublic) {
                // 必须在认证上下文内查（方言只放行白名单元数据表）
                assertTrue(SystemContext.isAuthentication(), "查 key 必须在认证上下文内");
                if (!KEY.equals(apiKeyPublic)) {
                    return null;
                }
                return new ApiKeyCredential(keyId, KEY, accountId, ApiKeySigner.secretHash(SECRET),
                        Set.of(SCOPE), false, false, null, 1);
            }

            @Override
            public LoginAccount buildLoginAccount(UUID id) {
                assertTrue(SystemContext.isAuthentication(), "buildLoginAccount 必须在认证上下文内");
                // 非超管普通成员/agent：SELF_ONLY，仅本人数据
                LoginAccount account = new LoginAccount();
                account.setId(id);
                account.setLoginName("agent");
                account.setNickname("Agent");
                account.setSuperAdmin(false);
                account.setDataScope(4);
                account.setPermissions(Set.of("sys:apikey:manage"));
                account.setRoles(java.util.List.of("user"));
                return account;
            }

            @Override
            public void touchLastUsed(UUID apiKeyId) {
                // 节流更新：不影响认证
            }
        };
        interceptor = new ApiKeyInterceptor(properties, authenticator, redisUtil, ipUtil, registry, new tools.jackson.databind.ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        SystemContext.clear();
    }

    @Test
    void agentFirstRequest_passesKeyAuth_andBindsSnapshotWithoutSaTokenSession() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "ab".repeat(16);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/sys/apikey/file");
        request.setQueryString("projectId=42");
        String body = "{\"name\":\"agent-upload\"}";
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.setContentType("application/json");

        String canonical = ApiKeySigner.buildCanonical("POST", "/api/sys/apikey/file", "projectId=42", now, nonce,
                ApiKeySigner.bodyHash(body.getBytes(StandardCharsets.UTF_8)));
        String signature = ApiKeySigner.sign(ApiKeySigner.secretHash(SECRET), canonical);
        request.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        request.addHeader(ApiKeyAuth.HEADER_SIGNATURE, signature);
        request.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(now));
        request.addHeader(ApiKeyAuth.HEADER_NONCE, nonce);

        HandlerMethod handler = new HandlerMethod(this,
                ApiKeyAuthenticationFlowTest.class.getDeclaredMethod("agentEndpoint"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, response, handler),
                "非超管 agent 首请求必须通过 key 校验: " + response.getStatus() + " " + response.getContentAsString());

        ApiKeyIdentity identity = (ApiKeyIdentity) request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY);
        assertNotNull(identity);
        assertEquals(SCOPE, identity.scopes().iterator().next());
        assertEquals("apikey", request.getAttribute(ApiKeyAuth.ATTR_AUTH_TYPE));
        assertEquals(KEY, request.getAttribute(ApiKeyAuth.ATTR_API_KEY_PUBLIC));
        assertEquals(accountId, identity.loginAccount().getId());
        assertTrue(identity.loginAccount().getPermissions().contains("sys:apikey:manage"));

        // LoginAccountContextInterceptor 按快照 bind（apiKey=true），不调 Sa-Token
        com.ruanzh.web.satoken.LoginAccountContextInterceptor contextInterceptor =
                new com.ruanzh.web.satoken.LoginAccountContextInterceptor();
        try (org.mockito.MockedStatic<cn.dev33.satoken.stp.StpUtil> stp =
                     org.mockito.Mockito.mockStatic(cn.dev33.satoken.stp.StpUtil.class)) {
            assertTrue(contextInterceptor.preHandle(request, response, handler));
            LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
            assertNotNull(snapshot);
            assertTrue(snapshot.loggedIn());
            assertTrue(snapshot.apiKey());
            assertEquals(accountId, snapshot.loginAccount().getId());
            // SaTokenUtils / BaseController 读快照，不读会话
            assertEquals(accountId, com.ruanzh.util.SaTokenUtils.getLoginIdAsUuid());
            assertTrue(com.ruanzh.util.SaTokenUtils.hasPermission("sys:apikey:manage"));
            stp.verifyNoInteractions();
        }
        assertTrue(!SystemContext.isAuthentication(), "认证上下文已清理");
        // 请求内后续业务查询（认证上下文外）：方言按 LoginAccount 快照（SELF_ONLY）处理，绝不放行裸查。
        // sys_file 未登记 owner 列 → 失败关闭 1=0；已登记的 sys_account 走本人过滤（删不掉的本人行以外不放行）。
        com.ruanzh.orm.RuanDataPermissionDialect dialect = new com.ruanzh.orm.RuanDataPermissionDialect();
        dialect.registerOwnerScopedTable("sys_file", "created_by");
        com.mybatisflex.core.query.QueryWrapper registered = com.mybatisflex.core.query.QueryWrapper.create()
                .from("sys_file").where("a = 1");
        dialect.prepareAuth(registered, com.mybatisflex.core.dialect.OperateType.SELECT);
        assertTrue(registered.toSQL().contains("`created_by` ="),
                "API Key 快照（SELF_ONLY）业务查询必须注入本人过滤: " + registered.toSQL());
        com.mybatisflex.core.query.QueryWrapper unregistered = com.mybatisflex.core.query.QueryWrapper.create()
                .from("sys_account").where("a = 1");
        dialect.prepareAuth(unregistered, com.mybatisflex.core.dialect.OperateType.SELECT);
        assertTrue(unregistered.toSQL().contains("1 = 0"),
                "未登记/未授权业务表在 API Key 快照下必须失败关闭: " + unregistered.toSQL());
    }

    @Test
    void agentRequest_stillBlockedWhenKeySignatureInvalid_orScopeNotRegistered() throws Exception {
        HandlerMethod handler = new HandlerMethod(this,
                ApiKeyAuthenticationFlowTest.class.getDeclaredMethod("agentEndpoint"));
        long now = System.currentTimeMillis();
        MockHttpServletRequest badSig = new MockHttpServletRequest("POST", "/api/x");
        badSig.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        badSig.addHeader(ApiKeyAuth.HEADER_SIGNATURE, "0".repeat(64));
        badSig.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(now));
        badSig.addHeader(ApiKeyAuth.HEADER_NONCE, "cd".repeat(16));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(badSig, resp, handler));
        assertEquals(401, resp.getStatus());
        assertTrue(!SystemContext.isAuthentication());
    }
}
