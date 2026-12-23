package com.ruanzh.apikey;

import com.ruanzh.annotation.OperationLog;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * scope 注册表与注解判定测试（§6 用例 8/14）：未注册 403、并集与交集、@ApiScope 可重复、启动校验。
 *
 * @author ruanzh
 * @since 1.0
 */
class ApiScopeRegistryTest {

    @ApiScope("file:upload")
    @ApiScope("orders:read")
    public void multiScope() {
    }

    @ApiScope("file:upload")
    @ApiKeyPermission("sys:apikey:manage")
    @OperationLog(module = "m", action = "a")
    public void valid() {
    }

    /** 用 @SaCheckPermission 代替 @ApiKeyPermission：应当 fail-fast 提示改用 @ApiKeyPermission。 */
    @ApiScope("file:upload")
    @cn.dev33.satoken.annotation.SaCheckPermission("sys:apikey:manage")
    @OperationLog(module = "m", action = "a")
    public void saCheckPermissionInstead() {
    }

    /** 同时标注两个权限注解：同样拒绝（不得用 @SaCheckPermission）。 */
    @ApiScope("file:upload")
    @ApiKeyPermission("sys:apikey:manage")
    @cn.dev33.satoken.annotation.SaCheckPermission("sys:apikey:manage")
    @OperationLog(module = "m", action = "a")
    public void bothPermissions() {
    }

    @ApiScope("file:upload")
    public void missingPermission() {
    }

    @ApiScope("file:upload")
    @ApiKeyPermission("sys:apikey:manage")
    public void missingOperationLog() {
    }

    @ApiKeyPermission("sys:apikey:manage")
    public void noScope() {
    }

    @ApiScale
    public int 没有注解() { return 0; }

    private @interface ApiScale {
    }

    private static HandlerMethod handler(String name) throws Exception {
        Method m = ApiScopeRegistryTest.class.getDeclaredMethod(name);
        return new HandlerMethod(new ApiScopeRegistryTest(), m);
    }

    @Test
    void scopesOf_unionOfRepeatableAnnotations() throws Exception {
        Set<String> scopes = ApiScopeRegistry.scopesOf(handler("multiScope"));
        assertEquals(Set.of("file:upload", "orders:read"), scopes);
        assertTrue(ApiScopeRegistry.scopesOf(handler("noScope")).isEmpty());
    }

    @Test
    void isAllowed_intersectionNonEmptyPasses_emptyOrUnregisteredDenied() throws Exception {
        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        registry.registerForTest(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"),
                Set.of("file:upload", "orders:read"));

        assertTrue(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"),
                Set.of("orders:read")), "并集与 key.scopes 交集非空即通过");
        assertTrue(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"),
                Set.of("file:upload", "other:x")));
        assertFalse(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"),
                Set.of("other:x")), "无交集拒绝");
        assertFalse(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"), Set.of()),
                "key.scopes 为空拒绝");
        assertFalse(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"), null));
        assertFalse(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("valid"), Set.of("file:upload")),
                "未注册端点默认拒绝（即便注解存在）");
        assertFalse(registry.isAllowed(null, Set.of("x")));
        assertTrue(registry.scopesOfMethod(null).isEmpty());
    }

    @Test
    void hasPermissionAnnotation_andOperationLog() throws Exception {
        assertTrue(ApiScopeRegistry.hasApiKeyPermission(handler("valid")));
        assertFalse(ApiScopeRegistry.hasApiKeyPermission(handler("missingPermission")));
        assertFalse(ApiScopeRegistry.hasSaCheckPermission(handler("valid")));
        assertTrue(ApiScopeRegistry.hasSaCheckPermission(handler("saCheckPermissionInstead")));
        assertTrue(ApiScopeRegistry.hasOperationLog(handler("valid")));
        assertFalse(ApiScopeRegistry.hasOperationLog(handler("missingOperationLog")));
    }

    @Test
    void startupScan_saCheckPermissionFailsFast_hintingApiKeyPermission() throws Exception {
        org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping mapping =
                org.mockito.Mockito.mock(org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping.class);
        java.util.Map<org.springframework.web.servlet.mvc.method.RequestMappingInfo, HandlerMethod> methods =
                new java.util.LinkedHashMap<>();
        org.springframework.web.servlet.mvc.method.RequestMappingInfo info =
                org.mockito.Mockito.mock(org.springframework.web.servlet.mvc.method.RequestMappingInfo.class);
        org.mockito.Mockito.when(info.getMethodsCondition()).thenReturn(null);
        org.mockito.Mockito.when(info.getPatternValues()).thenReturn(Set.of("/api/x"));
        methods.put(info, handler("saCheckPermissionInstead"));
        org.mockito.Mockito.when(mapping.getHandlerMethods()).thenReturn(methods);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new ApiScopeRegistry(null).scan(mapping));
        assertTrue(ex.getMessage().contains("@SaCheckPermission"), ex.getMessage());
        assertTrue(ex.getMessage().contains("@ApiKeyPermission"), "必须提示改用 @ApiKeyPermission: " + ex.getMessage());
        assertTrue(ex.getMessage().contains("不得使用"), ex.getMessage());

        // 同时标注两个注解：同样按 @SaCheckPermission 拒绝（不得混用）
        methods.clear();
        methods.put(info, handler("bothPermissions"));
        org.mockito.Mockito.when(mapping.getHandlerMethods()).thenReturn(methods);
        IllegalStateException both = assertThrows(IllegalStateException.class,
                () -> new ApiScopeRegistry(null).scan(mapping));
        assertTrue(both.getMessage().contains("@SaCheckPermission"), both.getMessage());
        assertTrue(both.getMessage().contains("@ApiKeyPermission"), both.getMessage());
    }

    @Test
    void afterSingletonsInstantiated_resolvesRequestMappingHandlerMappingByBeanName() {
        org.springframework.context.ApplicationContext context =
                org.mockito.Mockito.mock(org.springframework.context.ApplicationContext.class);
        org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping mapping =
                org.mockito.Mockito.mock(org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping.class);
        org.mockito.Mockito.when(mapping.getHandlerMethods())
                .thenReturn(java.util.Collections.emptyMap());
        // 按固定 bean 名 requestMappingHandlerMapping 获取，而不是按类型（避免多实例歧义）
        org.mockito.Mockito.when(context.getBean(
                org.mockito.ArgumentMatchers.eq(ApiScopeRegistry.REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME),
                org.mockito.ArgumentMatchers.eq(org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping.class)))
                .thenReturn(mapping);

        ApiScopeRegistry registry = new ApiScopeRegistry(context);
        registry.afterSingletonsInstantiated();

        org.mockito.Mockito.verify(context).getBean(
                org.mockito.ArgumentMatchers.eq("requestMappingHandlerMapping"),
                org.mockito.ArgumentMatchers.eq(org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping.class));
        org.mockito.Mockito.verify(context, org.mockito.Mockito.never())
                .getBean(org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping.class);
    }

    @Test
    void validate_allowsHandlerWithPermissionAndOperationLog() throws Exception {
        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        // registerForTest 模拟启动扫描通过校验后的注册表内容；校验逻辑由 has* 测试覆盖
        registry.registerForTest(ApiScopeRegistryTest.class.getDeclaredMethod("valid"), Set.of("file:upload"));
        assertTrue(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("valid"), Set.of("file:upload")));
    }

    @Test
    void startupScan_missingPermissionOrOperationLogFailsFast() throws Exception {
        org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping mapping =
                org.mockito.Mockito.mock(org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping.class);
        java.util.Map<org.springframework.web.servlet.mvc.method.RequestMappingInfo, HandlerMethod> methods =
                new java.util.LinkedHashMap<>();
        org.springframework.web.servlet.mvc.method.RequestMappingInfo info =
                org.mockito.Mockito.mock(org.springframework.web.servlet.mvc.method.RequestMappingInfo.class);
        org.mockito.Mockito.when(info.getMethodsCondition()).thenReturn(null);
        org.mockito.Mockito.when(info.getPatternValues()).thenReturn(Set.of("/api/x"));

        // 无权限注解的 @ApiScope handler → 启动校验失败（fail-fast）
        methods.clear();
        methods.put(info, handler("missingPermission"));
        org.mockito.Mockito.when(mapping.getHandlerMethods()).thenReturn(methods);
        IllegalStateException noPerm = assertThrows(IllegalStateException.class,
                () -> new ApiScopeRegistry(null).scan(mapping));
        assertTrue(noPerm.getMessage().contains("@ApiKeyPermission"), noPerm.getMessage());

        // 无 @OperationLog 的 @ApiScope handler → 启动校验失败
        methods.clear();
        methods.put(info, handler("missingOperationLog"));
        org.mockito.Mockito.when(mapping.getHandlerMethods()).thenReturn(methods);
        IllegalStateException noLog = assertThrows(IllegalStateException.class,
                () -> new ApiScopeRegistry(null).scan(mapping));
        assertTrue(noLog.getMessage().contains("@OperationLog"), noLog.getMessage());

        // 合法 handler 注册成功
        methods.clear();
        methods.put(info, handler("valid"));
        org.mockito.Mockito.when(mapping.getHandlerMethods()).thenReturn(methods);
        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        registry.scan(mapping);
        assertTrue(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("valid"), Set.of("file:upload")));
        assertFalse(registry.isAllowed(ApiScopeRegistryTest.class.getDeclaredMethod("valid"), Set.of("nope")));
    }

    @Test
    void allScopes_emptyRegistry_returnsEmptySet() {
        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        assertTrue(registry.allScopes().isEmpty(), "空注册表 allScopes 返回空集");
    }

    @Test
    void allScopes_unionOfAllMethods_deduped_sorted_immutable() throws Exception {
        ApiScopeRegistry registry = new ApiScopeRegistry(null);
        registry.registerForTest(ApiScopeRegistryTest.class.getDeclaredMethod("multiScope"),
                Set.of("orders:read", "file:upload"));
        registry.registerForTest(ApiScopeRegistryTest.class.getDeclaredMethod("valid"),
                Set.of("file:upload")); // 重复 scope 只出现一次
        registry.registerForTest(ApiScopeRegistryTest.class.getDeclaredMethod("noScope"), Set.of());

        Set<String> all = registry.allScopes();
        assertEquals(java.util.List.of("file:upload", "orders:read"), new java.util.ArrayList<>(all),
                "allScopes 必须是所有方法 scope 的并集，去重且按字典序稳定排序");
        // 不可变快照：调用方修改抛异常，且不影响注册表
        assertThrows(UnsupportedOperationException.class, () -> all.add("hack:x"));
        assertEquals(all, registry.allScopes(), "allScopes 返回不受外部修改影响");
    }
}
