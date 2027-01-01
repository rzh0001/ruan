package com.ruanzh.user.controller;

import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.user.entity.vo.UserApiKeyPermissionVO;
import com.ruanzh.user.service.UserApiKeyService;
import com.ruanzh.user.service.biz.UserApiKeyPermissionBizService;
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
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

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
 *     <li>API Key 认证的请求 → 403（order95 {@link RequirePermissionInterceptor} 对无
 *         {@code @RequirePermission} 端点默认拒绝，且 {@link ApiKeyEndpointRegistry} 白名单不含自管端点）；</li>
 *     <li>已登录普通用户 → 200（无需 {@code sys:apikey:manage}）；</li>
 *     <li>{@code GET /api/user/apikey/scopes} 返回账户实际可达码及中文元数据。</li>
 * </ul>
 */
class UserApiKeyAccessMockMvcTest {

    private MockMvc mockMvc;
    private final UserApiKeyService service = mock(UserApiKeyService.class);
    private final UserApiKeyPermissionBizService permissionBizService = mock(UserApiKeyPermissionBizService.class);
    private final ApiKeyEndpointRegistry endpointRegistry = new ApiKeyEndpointRegistry(null);

    private UserApiKeyController controller() {
        return new UserApiKeyController(service, permissionBizService);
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

    /** 模拟 SaInterceptor 的 web 登录检查：未登录抛 NotLoginException。 */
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

    /** 模拟 API Key 认证请求：order85 白名单 + order95 RequirePermissionInterceptor。 */
    private HandlerInterceptor apiKeyInterceptor() {
        return new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                LoginAccount account = new LoginAccount();
                account.setId(UUID.randomUUID());
                account.setSuperAdmin(true);
                account.setPermissions(java.util.Set.of("*"));
                LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
                MockHttpServletRequest servletRequest = (MockHttpServletRequest) request;
                servletRequest.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
                servletRequest.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                        new ApiKeyIdentity(UUID.randomUUID(), "pk_8f3a1b2c9d0e1f2a", account.getId(), account,
                                java.util.Set.of("pm:module:access", "pm:project:create")));
                if (handler instanceof org.springframework.web.method.HandlerMethod hm) {
                    if (!endpointRegistry.isAllowed(hm.getMethod())) {
                        throw ApiKeyAuthException.forbidden("API Key 不可访问该端点");
                    }
                }
                return new RequirePermissionInterceptor().preHandle(request, response, handler);
            }
        };
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    @Test
    void unauthenticatedWebRequest_returns401() throws Exception {
        mockMvc = buildWith(loginRequiredInterceptor(false));
        mockMvc.perform(get("/api/user/apikey"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void apiKeyAuthenticatedRequest_noRequirePermission_returns403() throws Exception {
        mockMvc = buildWith(apiKeyInterceptor());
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
        mockMvc = buildWith(apiKeyInterceptor());
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void scopesEndpoint_loggedIn_returnsReachablePermissionsWithChineseMetadata() throws Exception {
        when(permissionBizService.reachablePermissions(any())).thenReturn(List.of(
                new UserApiKeyPermissionVO("pm:module:access", "项目模块-准入", "进入项目管理模块", "system", "pm"),
                new UserApiKeyPermissionVO("pm:task:read", "任务-查看", "查看任务", "project", "pm")));
        mockMvc = buildWith(loginRequiredInterceptor(true));
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].code").value("pm:module:access"))
                .andExpect(jsonPath("$.data[0].name").value("项目模块-准入"))
                .andExpect(jsonPath("$.data[0].domain").value("system"))
                .andExpect(jsonPath("$.data[0].module").value("pm"))
                .andExpect(jsonPath("$.data[1].domain").value("project"));
    }

    @Test
    void scopesEndpoint_emptyReachablePermissions_returnsEmptyList() throws Exception {
        when(permissionBizService.reachablePermissions(any())).thenReturn(List.of());
        mockMvc = buildWith(loginRequiredInterceptor(true));
        mockMvc.perform(get("/api/user/apikey/scopes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }
}
