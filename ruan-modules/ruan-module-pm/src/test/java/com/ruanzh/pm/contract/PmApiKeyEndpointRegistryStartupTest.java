package com.ruanzh.pm.contract;

import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.controller.PmAttachmentController;
import com.ruanzh.pm.controller.PmBadCaseController;
import com.ruanzh.pm.controller.PmMemberController;
import com.ruanzh.pm.controller.PmPlanController;
import com.ruanzh.pm.controller.PmProjectController;
import com.ruanzh.pm.controller.PmTaskController;
import com.ruanzh.pm.controller.PmTaskStateController;
import com.ruanzh.pm.service.biz.PmBadCaseBizService;
import com.ruanzh.pm.service.biz.PmPlanBizService;
import com.ruanzh.pm.service.biz.PmProjectBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberBizService;
import com.ruanzh.pm.service.biz.PmProjectMemberManageBizService;
import com.ruanzh.pm.service.biz.PmTaskActivityBizService;
import com.ruanzh.pm.service.biz.PmTaskAttachmentBizService;
import com.ruanzh.pm.service.biz.PmTaskBizService;
import com.ruanzh.pm.service.biz.PmTaskStateBizService;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 契约 1（PM 侧）：40 个 PM 端点全部带 {@code @RequirePermission} + {@code @OperationLog}、
 * 无 {@code @SaCheckPermission}，通过 {@link ApiKeyEndpointRegistry} 启动扫描（fail-fast 同口径）；
 * 注册表派生系统域实际使用码仅 2 个（{@code pm:module:access} / {@code pm:project:create}），
 * 非硬编码固定字面量名单。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmApiKeyEndpointRegistryStartupTest {

    private static Map<RequestMappingInfo, HandlerMethod> allHandlers() {
        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        Object[][] beans = {
                {new PmProjectController(mock(PmProjectBizService.class),
                        mock(com.ruanzh.pm.service.biz.PmProjectOverviewBizService.class)), PmProjectController.class},
                {new PmPlanController(mock(PmPlanBizService.class)), PmPlanController.class},
                {new PmTaskStateController(mock(PmTaskStateBizService.class)), PmTaskStateController.class},
                {new PmMemberController(mock(PmProjectMemberBizService.class),
                        mock(PmProjectMemberManageBizService.class)), PmMemberController.class},
                {new PmBadCaseController(mock(PmBadCaseBizService.class)), PmBadCaseController.class},
                {new PmTaskController(mock(PmTaskBizService.class), mock(PmTaskActivityBizService.class)),
                        PmTaskController.class},
                {new PmAttachmentController(mock(PmTaskAttachmentBizService.class)), PmAttachmentController.class},
        };
        for (Object[] bean : beans) {
            for (Method method : ((Class<?>) bean[1]).getDeclaredMethods()) {
                if (method.getAnnotations().length == 0) {
                    continue;
                }
                boolean endpoint = method.isAnnotationPresent(org.springframework.web.bind.annotation.GetMapping.class)
                        || method.isAnnotationPresent(org.springframework.web.bind.annotation.PostMapping.class)
                        || method.isAnnotationPresent(org.springframework.web.bind.annotation.PutMapping.class)
                        || method.isAnnotationPresent(org.springframework.web.bind.annotation.DeleteMapping.class);
                if (!endpoint) {
                    continue;
                }
                handlers.put(RequestMappingInfo.paths("/api/pm/" + ((Class<?>) bean[1]).getSimpleName()
                                + "/" + method.getName()).methods().build(), new HandlerMethod(bean[0], method));
            }
        }
        return handlers;
    }

    @Test
    void registryScan_acceptsAllPmEndpoints_noFailFast() {
        RequestMappingHandlerMapping mapping = mock(RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> handlers = allHandlers();
        assertEquals(40, handlers.size(),
                "40 个端点均纳入扫描（2a 13 + 2b 12 + 2c 12 + my-projects 1 + overview 1 + invite-candidates 1）");
        when(mapping.getHandlerMethods()).thenReturn(handlers);

        ApiKeyEndpointRegistry registry = new ApiKeyEndpointRegistry(null);
        assertDoesNotThrow(() -> registry.scan(mapping),
                "带 @RequirePermission 的端点必须同时有 @OperationLog，且无 @SaCheckPermission");
        assertEquals(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.PROJECT_CREATE),
                registry.usedPermissionCodes(),
                "系统域集合由 @RequirePermission 实际使用的码派生（当前仅 2 个）");
        assertEquals(40, registry.endpointCount());

        for (HandlerMethod handler : handlers.values()) {
            assertTrue(registry.isAllowed(handler.getMethod()),
                    "端点必须在白名单: " + handler.getMethod().getName());
            RequirePermission annotation = handler.getMethod().getAnnotation(RequirePermission.class);
            assertEquals(annotation.value(), registry.permissionCodeOf(handler.getMethod()));
            assertFalse(ApiKeyEndpointRegistry.hasSaCheckPermission(handler),
                    "不得混用 @SaCheckPermission: " + handler.getMethod().getName());
            assertTrue(ApiKeyEndpointRegistry.hasOperationLog(handler),
                    "API Key 可达端点必须留审计: " + handler.getMethod().getName());
        }
    }
}
