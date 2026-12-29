package com.ruanzh.message.controller;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.ErrorCode;
import com.ruanzh.message.entity.dto.NotificationQueryDto;
import com.ruanzh.message.entity.vo.NotificationVO;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.web.config.GlobalExceptionHandler;
import com.ruanzh.web.config.GlobalResponseWrapper;
import com.ruanzh.web.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通知 Web 契约测试：端点不进 API Key 白名单，API Key 全 403；
 * Web 未登录 401；CRUD 成功 200；参数校验 HTTP 400；越权 404 / 乐观锁 409 走全局 body.code。
 */
class NotificationContractTest {

    private final NotificationService service = mock(NotificationService.class);
    private final ApiKeyEndpointRegistry endpointRegistry = new ApiKeyEndpointRegistry(null);

    private MockMvc buildWeb(boolean loggedIn) {
        return MockMvcBuilders.standaloneSetup(new NotificationController(service))
                .addInterceptors(new HandlerInterceptor() {
                    @Override
                    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                        if (!loggedIn) {
                            throw new cn.dev33.satoken.exception.NotLoginException(
                                    cn.dev33.satoken.exception.NotLoginException.NOT_TOKEN, "satoken", "none");
                        }
                        return true;
                    }
                })
                .setControllerAdvice(new GlobalExceptionHandler(),
                        new GlobalResponseWrapper(tools.jackson.databind.json.JsonMapper.builder().findAndAddModules().build()))
                .build();
    }

    private MockMvc buildApiKey() {
        return MockMvcBuilders.standaloneSetup(new NotificationController(service))
                .addInterceptors(new HandlerInterceptor() {
                    @Override
                    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                            throws Exception {
                        LoginAccount account = new LoginAccount();
                        account.setId(UUID.randomUUID());
                        account.setSuperAdmin(true);
                        account.setPermissions(java.util.Set.of("*"));
                        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account, true));
                        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
                        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                                new ApiKeyIdentity(UUID.randomUUID(), "pk_abcdefgh1234", account.getId(), account,
                                        java.util.Set.of("pm:module:access")));
                        if (handler instanceof HandlerMethod hm
                                && !endpointRegistry.isAllowed(hm.getMethod())) {
                            throw ApiKeyAuthException.forbidden("API Key 不可访问该端点");
                        }
                        return new RequirePermissionInterceptor().preHandle(request, response, handler);
                    }
                })
                .setControllerAdvice(new GlobalExceptionHandler(),
                        new GlobalResponseWrapper(tools.jackson.databind.json.JsonMapper.builder().findAndAddModules().build()))
                .build();
    }

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    @Test
    void noEndpointUsesRequirePermissionAndApiKeyIsForbiddenOnAllFiveEndpoints() throws Exception {
        int endpoints = 0;
        for (Method method : NotificationController.class.getDeclaredMethods()) {
            if (method.isAnnotationPresent(org.springframework.web.bind.annotation.GetMapping.class)
                    || method.isAnnotationPresent(org.springframework.web.bind.annotation.PutMapping.class)
                    || method.isAnnotationPresent(org.springframework.web.bind.annotation.DeleteMapping.class)) {
                endpoints++;
                assertFalse(method.isAnnotationPresent(RequirePermission.class), method.getName());
                assertFalse(endpointRegistry.isAllowed(method), method.getName());
            }
        }
        assertEquals(5, endpoints);

        MockMvc apiKeyMvc = buildApiKey();
        UUID id = UUID.randomUUID();
        apiKeyMvc.perform(get("/api/notification")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        apiKeyMvc.perform(get("/api/notification/unread-count")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        apiKeyMvc.perform(put("/api/notification/{id}/read", id).param("version", "0"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        apiKeyMvc.perform(put("/api/notification/read-all")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        apiKeyMvc.perform(delete("/api/notification/{id}", id).param("version", "0"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void webUnauthenticatedReturns401() throws Exception {
        buildWeb(false).perform(get("/api/notification"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void webCrudHappyPathAndCategoryReadAll() throws Exception {
        UUID id = UUID.randomUUID();
        NotificationVO vo = new NotificationVO(id, "in_app", "pm", "pm.task.assigned", "标题", "摘要",
                "task", null, "/pm/task/1", null, null, 0, null, 0L, java.time.LocalDateTime.now());
        Page<NotificationVO> page = new Page<>(1, 20, 1L);
        page.setRecords(List.of(vo));
        when(service.pageMyNotifications(any(NotificationQueryDto.class))).thenReturn(page);
        when(service.unreadCount(null)).thenReturn(1L);
        when(service.markAllRead(null)).thenReturn(3L);

        MockMvc mvc = buildWeb(true);
        mvc.perform(get("/api/notification").param("pageNum", "1").param("pageSize", "20").param("category", "pm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data.records[0].title").value("标题"));
        mvc.perform(get("/api/notification/unread-count"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(1));
        mvc.perform(put("/api/notification/{id}/read", id).param("version", "0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        mvc.perform(put("/api/notification/{id}/read", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":5}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        org.mockito.Mockito.verify(service).markRead(eq(id), eq(5L));
        // query 与 body 同时存在时 query 优先
        mvc.perform(put("/api/notification/{id}/read", id).param("version", "7")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":5}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        org.mockito.Mockito.verify(service).markRead(eq(id), eq(7L));
        mvc.perform(put("/api/notification/read-all"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(3));
        mvc.perform(delete("/api/notification/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void webNotFoundConflictAndBadRequestContract() throws Exception {
        UUID id = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new BusinessException(ErrorCode.NOT_FOUND, "通知不存在或不可见"))
                .when(service).markRead(eq(id), eq(5L));
        org.mockito.Mockito.doThrow(new BusinessException(ErrorCode.CONFLICT, "通知已被并发修改，请刷新后重试"))
                .when(service).deleteMyNotification(eq(id), eq(9L));

        MockMvc mvc = buildWeb(true);
        mvc.perform(get("/api/notification").param("pageNum", "0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/api/notification").param("pageSize", "200"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/api/notification").param("readStatus", "3"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));

        mvc.perform(put("/api/notification/{id}/read", id))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(put("/api/notification/{id}/read", id).param("version", "5"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
        mvc.perform(delete("/api/notification/{id}", id).param("version", "9"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(409));
        mvc.perform(delete("/api/notification/{id}", id))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
    }
}
