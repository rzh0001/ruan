package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.web.RequirePermissionInterceptor;
import com.ruanzh.sys.entity.SysApp;
import com.ruanzh.sys.service.SysAppService;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.sys.service.biz.SysVoConverter;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 应用管理接口权限契约：
 * 应用列表返回全部启用应用（登录后即可调用，不额外要求管理员权限码），
 * 其余管理端点必须声明 system:app:* 权限码；API Key 默认不可访问应用列表与导航接口。
 */
class SysAppControllerSecurityTest {

    @Test
    void listEnabledAppsRequiresOnlyLoginWithoutAdminPermission() throws Exception {
        Method method = SysAppController.class.getMethod("listEnabledApps");
        assertNull(method.getAnnotation(SaCheckPermission.class));
    }

    @Test
    void managementEndpointsRequireSystemAppPermissions() throws Exception {
        assertPermission("create", "system:app:create");
        assertPermission("update", "system:app:update");
        assertPermission("remove", "system:app:delete");
        assertPermission("removeBatch", "system:app:delete");
        assertPermission("page", "system:app:view");
        assertPermission("getInfo", "system:app:view");
        assertPermission("list", "system:app:view");
        assertPermission("export", "system:app:export");
        assertPermission("count", "system:app:count");
    }

    @Test
    void apiKeyRequestsAreDeniedForAppListAndNavigationEndpoints() throws Exception {
        RequirePermissionInterceptor interceptor = new RequirePermissionInterceptor();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);

        HandlerMethod appsHandler = new HandlerMethod(mock(SysAppController.class),
                SysAppController.class.getMethod("listEnabledApps"));
        ApiKeyAuthException appsEx = assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), appsHandler));
        assertEquals(403, appsEx.getStatus());

        HandlerMethod navigationHandler = new HandlerMethod(mock(SysMenuController.class),
                SysMenuController.class.getMethod("getNavigationTree", String.class));
        ApiKeyAuthException navEx = assertThrows(ApiKeyAuthException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), navigationHandler));
        assertEquals(403, navEx.getStatus());
    }

    @Test
    void navigationReturns404ForUnknownOrDisabledAppCode() {
        SysMenuService menuService = mock(SysMenuService.class);
        SysAppService appService = mock(SysAppService.class);
        SysMenuController controller = new SysMenuController(menuService, appService, mock(SysVoConverter.class));
        when(appService.getEnabledByCode("missing-app")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> controller.getNavigationTree("missing-app"));
        assertEquals(404, ex.getCode());
    }

    @Test
    void navigationDefaultsToRuanAdminWhenAppCodeBlank() {
        SysMenuService menuService = mock(SysMenuService.class);
        SysAppService appService = mock(SysAppService.class);
        SysMenuController controller = new SysMenuController(menuService, appService, mock(SysVoConverter.class));
        SysApp app = new SysApp();
        app.setId(java.util.UUID.randomUUID());
        when(appService.getEnabledByCode("ruan-admin")).thenReturn(app);
        when(menuService.getNavigationTreeByAppId(app.getId())).thenReturn(java.util.List.of());

        assertEquals(java.util.List.of(), controller.getNavigationTree("  "));
    }

    private void assertPermission(String methodName, String expected) throws Exception {
        Method method = null;
        for (Method candidate : SysAppController.class.getDeclaredMethods()) {
            if (candidate.getName().equals(methodName)) {
                method = candidate;
                break;
            }
        }
        assertNotNull(method, "未找到控制器方法: " + methodName);
        SaCheckPermission permission = method.getAnnotation(SaCheckPermission.class);
        assertNotNull(permission, methodName + " 缺少 @SaCheckPermission");
        assertArrayEquals(new String[]{expected}, permission.value());
    }
}
