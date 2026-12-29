package com.ruanzh.auth.apikey;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 契约 1：{@link ApiKeyEndpointRegistry} 启动契约（以 {@code @RequirePermission} 为锚）：
 * <ul>
 *     <li>带 {@code @RequirePermission} 的 handler 必须带 {@code @OperationLog}、禁 {@code @SaCheckPermission}
 *         （含类级/方法级），缺则启动 fail-fast；</li>
 *     <li>未标注 {@code @RequirePermission} 的端点不进白名单；</li>
 *     <li>{@code isAllowed(Method)} 仅判端点是否在白名单，不按 key 粗码取交集；</li>
 *     <li>{@code usedPermissionCodes()} 从实际注解派生，不写死字面量名单。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
class ApiKeyEndpointRegistryTest {

    @RequirePermission("pm:module:access")
    @OperationLog(module = "m", action = "a")
    public void valid() {
    }

    @RequirePermission("pm:project:create")
    @OperationLog(module = "m", action = "a")
    public void validSecond() {
    }

    /** 用 @SaCheckPermission 代替 @RequirePermission：应当 fail-fast。 */
    @RequirePermission("pm:module:access")
    @cn.dev33.satoken.annotation.SaCheckPermission("pm:module:access")
    @OperationLog(module = "m", action = "a")
    public void saCheckPermissionInstead() {
    }

    /** 同时标注两个权限注解：同样拒绝（不得混用）。 */
    @RequirePermission("pm:module:access")
    @cn.dev33.satoken.annotation.SaCheckPermission("pm:module:access")
    @OperationLog(module = "m", action = "a")
    public void bothPermissions() {
    }

    @RequirePermission("pm:module:access")
    public void missingOperationLog() {
    }

    @RequirePermission(" ")
    @OperationLog(module = "m", action = "a")
    public void blankCode() {
    }

    public void noAnnotation() {
    }

    @cn.dev33.satoken.annotation.SaCheckPermission("pm:module:access")
    @OperationLog(module = "m", action = "a")
    public void onlySaCheckPermission() {
    }

    private static HandlerMethod handler(String name) throws Exception {
        Method m = ApiKeyEndpointRegistryTest.class.getDeclaredMethod(name);
        return new HandlerMethod(new ApiKeyEndpointRegistryTest(), m);
    }

    private static RequestMappingHandlerMapping mappingOf(HandlerMethod... handlers) {
        RequestMappingHandlerMapping mapping = mock(RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> methods = new LinkedHashMap<>();
        for (int i = 0; i < handlers.length; i++) {
            RequestMappingInfo info = mock(RequestMappingInfo.class);
            when(info.getMethodsCondition()).thenReturn(null);
            when(info.getPatternValues()).thenReturn(Set.of("/api/x/" + i));
            methods.put(info, handlers[i]);
        }
        when(mapping.getHandlerMethods()).thenReturn(methods);
        return mapping;
    }

    @Test
    void isAllowed_onlyRegisteredEndpoints_neverChecksKeyScopes() throws Exception {
        ApiKeyEndpointRegistry registry = new ApiKeyEndpointRegistry(null);
        registry.registerForTest(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("valid"), "pm:module:access");

        assertTrue(registry.isAllowed(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("valid")));
        assertFalse(registry.isAllowed(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("noAnnotation")));
        assertFalse(registry.isAllowed(null));
        assertEquals("pm:module:access", registry.permissionCodeOf(
                ApiKeyEndpointRegistryTest.class.getDeclaredMethod("valid")));
        assertEquals(1, registry.endpointCount());
        assertEquals(Set.of("pm:module:access"), registry.usedPermissionCodes());
    }

    @Test
    void scan_registersAnnotatedEndpoints_rejectsUnannotatedAndDerivesUsedCodes() throws Exception {
        ApiKeyEndpointRegistry registry = new ApiKeyEndpointRegistry(null);
        registry.scan(mappingOf(handler("valid"), handler("validSecond"), handler("noAnnotation"),
                handler("onlySaCheckPermission")));
        assertEquals(2, registry.endpointCount(), "只有带 @RequirePermission 的端点进白名单");
        assertTrue(registry.isAllowed(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("valid")));
        assertTrue(registry.isAllowed(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("validSecond")));
        assertFalse(registry.isAllowed(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("noAnnotation")));
        assertFalse(registry.isAllowed(ApiKeyEndpointRegistryTest.class.getDeclaredMethod("onlySaCheckPermission")));
        assertEquals(Set.of("pm:module:access", "pm:project:create"), registry.usedPermissionCodes(),
                "系统域可达码必须由运行期实际使用的 @RequirePermission 派生");
        assertThrows(UnsupportedOperationException.class, () -> registry.usedPermissionCodes().add("hack:x"));
    }

    @Test
    void startupScan_saCheckPermissionFailsFast() throws Exception {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new ApiKeyEndpointRegistry(null).scan(mappingOf(handler("saCheckPermissionInstead"))));
        assertTrue(ex.getMessage().contains("@SaCheckPermission"), ex.getMessage());
        assertTrue(ex.getMessage().contains("@RequirePermission"), ex.getMessage());
        assertTrue(ex.getMessage().contains("不得使用"), ex.getMessage());

        IllegalStateException both = assertThrows(IllegalStateException.class,
                () -> new ApiKeyEndpointRegistry(null).scan(mappingOf(handler("bothPermissions"))));
        assertTrue(both.getMessage().contains("@SaCheckPermission"), both.getMessage());
    }

    @Test
    void startupScan_missingOperationLogOrBlankCodeFailsFast() throws Exception {
        IllegalStateException noLog = assertThrows(IllegalStateException.class,
                () -> new ApiKeyEndpointRegistry(null).scan(mappingOf(handler("missingOperationLog"))));
        assertTrue(noLog.getMessage().contains("@OperationLog"), noLog.getMessage());

        IllegalStateException blank = assertThrows(IllegalStateException.class,
                () -> new ApiKeyEndpointRegistry(null).scan(mappingOf(handler("blankCode"))));
        assertTrue(blank.getMessage().contains("权限码不能为空"), blank.getMessage());
    }

    @Test
    void hasRequirePermission_hasSaCheckPermission_hasOperationLog() throws Exception {
        assertTrue(ApiKeyEndpointRegistry.hasRequirePermission(handler("valid")));
        assertFalse(ApiKeyEndpointRegistry.hasRequirePermission(handler("noAnnotation")));
        assertTrue(ApiKeyEndpointRegistry.hasSaCheckPermission(handler("saCheckPermissionInstead")));
        assertFalse(ApiKeyEndpointRegistry.hasSaCheckPermission(handler("valid")));
        assertTrue(ApiKeyEndpointRegistry.hasOperationLog(handler("valid")));
        assertFalse(ApiKeyEndpointRegistry.hasOperationLog(handler("missingOperationLog")));
        assertFalse(ApiKeyEndpointRegistry.hasOperationLog(null));
    }

    @Test
    void afterSingletonsInstantiated_resolvesRequestMappingHandlerMappingByBeanName() {
        org.springframework.context.ApplicationContext context = mock(org.springframework.context.ApplicationContext.class);
        RequestMappingHandlerMapping mapping = mock(RequestMappingHandlerMapping.class);
        when(mapping.getHandlerMethods()).thenReturn(Map.of());
        when(context.getBean(ApiKeyEndpointRegistry.REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME,
                RequestMappingHandlerMapping.class)).thenReturn(mapping);

        new ApiKeyEndpointRegistry(context).afterSingletonsInstantiated();

        verify(context).getBean(ApiKeyEndpointRegistry.REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME,
                RequestMappingHandlerMapping.class);
        verify(context, never()).getBean(RequestMappingHandlerMapping.class);
    }
}
