package com.ruanzh.pm.contract;

import com.ruanzh.apikey.ApiScopeRegistry;
import com.ruanzh.pm.constant.PmApiScopes;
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
 * PM 端点（2a 13 + 2b 12 + 2c 12 = 37）通过 {@link ApiScopeRegistry} 启动扫描校验（fail-fast 同口径）：
 * 带 {@code @ApiScope} 的 handler 必须同时带 {@code @ApiKeyPermission} + {@code @OperationLog}，
 * 且不得用 {@code @SaCheckPermission} 替代；注册表 scope 并集 = {@code pm:read/pm:write/pm:admin/pm:project/file:upload}
 * 全部 5 个（2c 上传端点补齐 {@code file:upload}）。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmApiScopeRegistryStartupTest {

    private static Map<RequestMappingInfo, HandlerMethod> allHandlers() {
        Map<RequestMappingInfo, HandlerMethod> handlers = new LinkedHashMap<>();
        Object[][] beans = {
                {new PmProjectController(mock(PmProjectBizService.class)), PmProjectController.class},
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
        assertEquals(37, handlers.size(), "37 个端点均纳入扫描（2a 13 + 2b 12 + 2c 12）");
        when(mapping.getHandlerMethods()).thenReturn(handlers);

        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        assertDoesNotThrow(() -> registry.scan(mapping),
                "带 @ApiScope 的端点必须同时有 @ApiKeyPermission + @OperationLog，且无 @SaCheckPermission");
        assertEquals(Set.of(PmApiScopes.READ, PmApiScopes.WRITE, PmApiScopes.ADMIN, PmApiScopes.PROJECT,
                        PmApiScopes.FILE_UPLOAD),
                registry.allScopes(),
                "注册 scope 并集：pm:read / pm:write / pm:admin / pm:project / file:upload（2c 上传端点补齐 file:upload）");

        // 每个端点在注册表中都有非空 scope，且按 scope 白名单判定：key 含该 scope 才可调用
        for (HandlerMethod handler : handlers.values()) {
            Set<String> scopes = registry.scopesOfMethod(handler.getMethod());
            assertFalse(scopes.isEmpty(), "端点必须注册 scope: " + handler.getMethod().getName());
            boolean allowed = scopes.stream().anyMatch(s -> PmApiScopes.ALL.contains(s));
            assertTrue(allowed, "端点 scope 必须属于 PM 白名单: " + scopes);
            assertTrue(registry.isAllowed(handler.getMethod(), scopes),
                    "key 的 scope 含端点 scope → 允许（交集非空）: " + scopes);
            assertFalse(registry.isAllowed(handler.getMethod(), Set.of("other:scope")),
                    "key 的 scope 与端点无交集 → 拒绝: " + scopes);
            assertFalse(registry.isAllowed(handler.getMethod(), Set.of()),
                    "空 scope 的 key 一律拒绝（默认拒绝）");
        }
    }
}
