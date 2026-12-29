package com.ruanzh.web.config;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@code @RequirePermission} 拒绝走 DispatcherServlet 异常链路时由 {@link GlobalExceptionHandler} 转为 403 JSON
 * （不是 500）：无快照 → 403、无权限 → 403、有权限 → 200。
 *
 * <p>用 {@code MockMvcBuilders.standaloneSetup} + {@link RequirePermissionInterceptor} 真实拦截器 +
 * {@link GlobalExceptionHandler}，断言 HTTP 状态码与 {@code Result} 响应体。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class RequirePermissionExceptionHandlerTest {

    @RestController
    static class DemoController {

        @GetMapping("/api/demo/apikey-permission")
        @RequirePermission("sys:apikey:manage")
        public String manage() {
            return "ok";
        }
    }

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DemoController())
                .addInterceptors(new RequirePermissionInterceptor())
                .setControllerAdvice(new GlobalExceptionHandler(), new GlobalResponseWrapper(new ObjectMapper()))
                .build();
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    private static LoginAccount accountWith(String... codes) {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setPermissions(new HashSet<>(Set.of(codes)));
        return account;
    }

    @Test
    void missingSnapshot_returns403Json_not500() throws Exception {
        mockMvc.perform(get("/api/demo/apikey-permission"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("未登录")));
    }

    @Test
    void snapshotWithoutPermission_returns403Json_not500() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("other:perm")));
        mockMvc.perform(get("/api/demo/apikey-permission"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("sys:apikey:manage")));
    }

    @Test
    void snapshotWithPermission_passesThrough200() throws Exception {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, accountWith("sys:apikey:manage")));
        mockMvc.perform(get("/api/demo/apikey-permission"))
                .andExpect(status().isOk());
    }

    @Test
    void apiKeyAuthException_otherStatusesUseOwnStatus() {
        // 直接校验处理器：状态码来自异常（503 不被写成 500）
        org.springframework.http.ResponseEntity<com.ruanzh.web.domain.Result<Object>> resp =
                new GlobalExceptionHandler().handleApiKeyAuthException(
                        ApiKeyAuthException.serviceUnavailable("down"), null);
        org.junit.jupiter.api.Assertions.assertEquals(503, resp.getStatusCode().value());
        org.junit.jupiter.api.Assertions.assertEquals(503, resp.getBody().getCode());
    }
}
