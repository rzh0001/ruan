package com.ruanzh.user.controller;

import com.ruanzh.apikey.ApiKeyAuthException;
import com.ruanzh.apikey.ApiScopeRegistry;
import com.ruanzh.user.entity.dto.UserApiKeyQueryDto;
import com.ruanzh.user.service.UserApiKeyService;
import com.ruanzh.web.config.GlobalExceptionHandler;
import com.ruanzh.web.config.GlobalResponseWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Method;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 自管 API Key 端点的 MockMvc 访问控制（真实 DispatcherServlet 链路 + GlobalExceptionHandler）：
 * <ul>
 *     <li>未登录 web 请求 → 401（Sa-Token {@code checkLogin()} 抛 {@code NotLoginException}）；</li>
 *     <li>API Key 认证的请求 → 403（端点无 {@code @ApiScope}，{@link ApiScopeRegistry} 默认拒绝）；</li>
 *     <li>已登录普通用户 → 200（无需 {@code sys:apikey:manage}）。</li>
 * </ul>
 */
class UserApiKeyAccessMockMvcTest {

    private MockMvc mockMvc;
    private final UserApiKeyService service = mock(UserApiKeyService.class);
    private final com.ruanzh.apikey.ApiScopeRegistry scopeRegistry =
            mock(com.ruanzh.apikey.ApiScopeRegistry.class);

    private UserApiKeyController controller() {
        return new UserApiKeyController(service, scopeRegistry);
    }

    @BeforeEach
    void setUp() {
        when(service.pageQuery(any())).thenAnswer(inv -> new com.mybatisflex.core.paginate.Page<>());
    }

    private MockMvc buildWith(HandlerInterceptor authInterceptor) {
        return MockMvcBuilders.standaloneSetup(controller())
                .addInterceptors(authInterceptor)
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
    }

    /** 模拟 SaInterceptor 的 web 登录检查：未登录抛 NotLoginException（SaTokenConfiguration 行为）。 */
    private static HandlerInterceptor loginRequiredInterceptor(boolean loggedIn) {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!loggedIn) {
                    throw new cn.dev33.satoken.exception.NotLoginException(
                            cn.dev33.satoken.exception.NotLoginException.NOT_TOKEN, "satoken", "no token");
                }
                return true;
            }
        };
    }

    /** 模拟 API Key 认证请求的 scope 校验：无 @ApiScope 的端点默认拒绝 403。 */
    private static HandlerInterceptor apiKeyScopeInterceptor() {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (handler instanceof HandlerMethod hm) {
                    Method method = hm.getMethod();
                    ApiScopeRegistry registry = new ApiScopeRegistry(null);
                    if (!registry.isAllowed(method, java.util.Set.of("file:upload"))) {
                        throw ApiKeyAuthException.forbidden("API Key 无此接口的 scope 权限");
                    }
                }
                return true;
            }
        };
    }

    @AfterEach
    void tearDown() {
        com.ruanzh.context.LoginAccountContext.clear();
    }

    @Test
    void unauthenticatedWebRequest_returns401() throws Exception {
        mockMvc = buildWith(loginRequiredInterceptor(false));
        mockMvc.perform(get("/api/user/apikey"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void apiKeyAuthenticatedRequest_hasNoApiScope_returns403() throws Exception {
        mockMvc = buildWith(apiKeyScopeInterceptor());
        mockMvc.perform(get("/api/user/apikey"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void loggedInNormalUser_canManageOwnKeys_returns200() throws Exception {
        mockMvc = buildWith(loginRequiredInterceptor(true));
        mockMvc.perform(get("/api/user/apikey"))
                .andExpect(status().isOk());
    }

    @Test
    void scopesEndpoint_unauthenticated_returns401() throws Exception {
        mockMvc = buildWith(loginRequiredInterceptor(false));
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void scopesEndpoint_apiKeyRequest_returns403() throws Exception {
        mockMvc = buildWith(apiKeyScopeInterceptor());
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void scopesEndpoint_loggedIn_returnsRegisteredScopesInOrder() throws Exception {
        when(scopeRegistry.allScopes()).thenReturn(new java.util.TreeSet<>(
                java.util.List.of("file:upload", "orders:read")));
        mockMvc = buildWith(loginRequiredInterceptor(true));
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0]").value("file:upload"))
                .andExpect(jsonPath("$.data[1]").value("orders:read"));
    }

    @Test
    void scopesEndpoint_emptyScopes_returnsEmptyList() throws Exception {
        when(scopeRegistry.allScopes()).thenReturn(java.util.Set.of());
        mockMvc = buildWith(loginRequiredInterceptor(true));
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }
}
