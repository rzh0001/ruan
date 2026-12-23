package com.ruanzh.apikey;

import com.ruanzh.annotation.OperationLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * {@code @ApiScope} 注册表（模块注册制）。
 *
 * <p>启动时扫描 {@link RequestMappingHandlerMapping} 的全部 handler method，收集带 {@code @ApiScope}
 * （方法级 + 类级，支持 {@code @Repeatable}）的端点 → scope 并集；并做启动校验：</p>
 * <ul>
 *     <li>带 {@code @ApiScope} 的 handler <b>必须</b>带 {@code @ApiKeyPermission}（API Key 可达端点的
 *         唯一权限注解；{@code @SaCheckPermission} 被禁止——两者语义不同，混用会出现「过 scope 但权限判定
 *         走的是 Sa-Token 会话」的绕过路径；遇到直接 fail-fast 并提示改用 {@code @ApiKeyPermission}）；</li>
 *     <li>带 {@code @ApiScope} 的 handler <b>必须</b>带 {@code @OperationLog}——否则调用不留审计；</li>
 *     <li>校验失败直接抛 {@link IllegalStateException} 让启动失败（fail-fast），不静默放行。</li>
 * </ul>
 *
 * <p>{@code RequestMappingHandlerMapping} 按 Bean 名 {@code requestMappingHandlerMapping} 获取
 * （{@code WebMvcConfigurationSupport} 给默认 handler mapping 的固定 Bean 名），避免容器中存在其他
 * {@code RequestMappingHandlerMapping} 子类/多实例时按类型取到歧义或非主 mapping。</p>
 *
 * <p>判定用 Spring 已匹配的 {@link HandlerMethod} 查表（不按原始 requestURI 字符串匹配），
 * 未在表内的端点一律拒绝（默认拒绝，防尾斜杠/编码/../matrix param 绕过）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class ApiScopeRegistry implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(ApiScopeRegistry.class);

    private final ApplicationContext applicationContext;

    /** handler method → scope 并集（不可变快照，启动扫描后只读）。 */
    private volatile Map<Method, Set<String>> scopesByMethod = Collections.emptyMap();

    public ApiScopeRegistry(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    /** Spring MVC 默认 handler mapping 的固定 Bean 名（{@code WebMvcConfigurationSupport} 定义）。 */
    public static final String REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME = "requestMappingHandlerMapping";

    @Override
    public void afterSingletonsInstantiated() {
        // 延迟到所有单例就绪后再扫描（requestMappingHandlerMapping 已初始化）；
        // 按 Bean 名取默认 RequestMappingHandlerMapping，避免容器里其它同类型 bean（如自定义 mapping）造成歧义
        RequestMappingHandlerMapping mapping = applicationContext.getBean(
                REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME, RequestMappingHandlerMapping.class);
        scan(mapping);
    }

    /**
     * 扫描并校验全部 handler method（启动时调用；单测可直接调用）。
     */
    public void scan(RequestMappingHandlerMapping mapping) {
        Map<Method, Set<String>> collected = new LinkedHashMap<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : mapping.getHandlerMethods().entrySet()) {
            HandlerMethod handlerMethod = entry.getValue();
            Set<String> scopes = scopesOf(handlerMethod);
            if (scopes.isEmpty()) {
                continue;
            }
            validate(entry.getKey(), handlerMethod, scopes);
            collected.put(handlerMethod.getMethod(), scopes);
        }
        this.scopesByMethod = Collections.unmodifiableMap(collected);
        log.info("[API Key] scope 注册表已加载: 已注册端点 {} 个", collected.size());
    }

    /**
     * 取出 handler method 上的 scope 并集（方法级 + 类级，可重复标注）。
     */
    public static Set<String> scopesOf(HandlerMethod handlerMethod) {
        Set<String> scopes = new LinkedHashSet<>();
        collectScopes(handlerMethod.getMethod(), scopes);
        if (handlerMethod.getBeanType() != null) {
            collectScopes(handlerMethod.getBeanType(), scopes);
        }
        return scopes;
    }

    private static void collectScopes(AnnotatedElement element, Set<String> out) {
        ApiScope single = AnnotatedElementUtils.getMergedAnnotation(element, ApiScope.class);
        if (single != null && single.value() != null && !single.value().isBlank()) {
            out.add(single.value().trim());
        }
        ApiScopes multi = AnnotatedElementUtils.getMergedAnnotation(element, ApiScopes.class);
        if (multi != null) {
            for (ApiScope scope : multi.value()) {
                if (scope.value() != null && !scope.value().isBlank()) {
                    out.add(scope.value().trim());
                }
            }
        }
    }

    /**
     * 启动校验：带 @ApiScope 的 handler 必须带 @ApiKeyPermission + @OperationLog，否则拒绝注册（fail-fast）。
     *
     * <p>只接受 {@code @ApiKeyPermission}：{@code @SaCheckPermission} 是 Sa-Token 会话体系的权限判定，
     * 与 API Key 的无会话认证语义不同，混用会绕过权限判定；遇到时 fail-fast 并明确提示改用
     * {@code @ApiKeyPermission}。</p>
     */
    private static void validate(RequestMappingInfo info, HandlerMethod handlerMethod, Set<String> scopes) {
        if (hasSaCheckPermission(handlerMethod)) {
            throw new IllegalStateException("[API Key] 带 @ApiScope 的端点不得使用 @SaCheckPermission，"
                    + "必须改用 @ApiKeyPermission（API Key 可达端点只接受 @ApiKeyPermission 权限判定）: "
                    + describe(info, handlerMethod) + ", scopes=" + scopes);
        }
        if (!hasApiKeyPermission(handlerMethod)) {
            throw new IllegalStateException("[API Key] 带 @ApiScope 的端点必须同时标注 @ApiKeyPermission "
                    + "（只过 scope 不校验权限码不允许注册）: " + describe(info, handlerMethod)
                    + ", scopes=" + scopes);
        }
        if (!hasOperationLog(handlerMethod)) {
            throw new IllegalStateException("[API Key] 带 @ApiScope 的端点必须标注 @OperationLog（API Key 可达端点"
                    + "必须留审计）: " + describe(info, handlerMethod) + ", scopes=" + scopes);
        }
    }

    /** handler 是否带 @ApiKeyPermission（方法级或类级）。 */
    static boolean hasApiKeyPermission(HandlerMethod handlerMethod) {
        return AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), ApiKeyPermission.class)
                || (handlerMethod.getBeanType() != null
                && AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), ApiKeyPermission.class));
    }

    /** handler 是否带 @SaCheckPermission（方法级或类级）。 */
    static boolean hasSaCheckPermission(HandlerMethod handlerMethod) {
        return hasAnnotationByName(handlerMethod.getMethod(), "cn.dev33.satoken.annotation.SaCheckPermission")
                || (handlerMethod.getBeanType() != null
                && hasAnnotationByName(handlerMethod.getBeanType(), "cn.dev33.satoken.annotation.SaCheckPermission"));
    }

    /** handler 是否带 @OperationLog（方法级或类级）。 */
    static boolean hasOperationLog(HandlerMethod handlerMethod) {
        return AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), OperationLog.class)
                || (handlerMethod.getBeanType() != null
                && AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), OperationLog.class));
    }

    /**
     * 按注解全限定名判断（避免 commons 依赖 sa-token 注解类直引，注解可能不存在）。
     */
    private static boolean hasAnnotationByName(AnnotatedElement element, String annotationClassName) {
        try {
            for (java.lang.annotation.Annotation annotation : element.getAnnotations()) {
                if (annotation.annotationType().getName().equals(annotationClassName)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static String describe(RequestMappingInfo info, HandlerMethod handlerMethod) {
        return info.getMethodsCondition() + " " + info.getPatternValues() + " -> " + handlerMethod.getShortLogMessage();
    }

    /**
     * 查询指定 handler method 的 scope 并集；未注册返回空集（调用方按 403 默认拒绝）。
     */
    public Set<String> scopesOfMethod(Method method) {
        if (method == null) {
            return Set.of();
        }
        return scopesByMethod.getOrDefault(method, Set.of());
    }

    /**
     * 返回当前已注册的全部 scope 码（{@code scopesByMethod} 所有 value 的并集），供前端「选择 scope」下拉使用。
     *
     * <p>排序稳定（{@link java.util.TreeSet} 字典序升序，保证前端展示/测试断言可预期）；无已注册
     * scope 时返回空集（不可变）。返回快照，调用方修改不会影响注册表。</p>
     *
     * @return 已注册 scope 码的不可变有序集合（按字符串升序）
     */
    public Set<String> allScopes() {
        Set<String> all = new java.util.TreeSet<>();
        for (Set<String> scopes : scopesByMethod.values()) {
            if (scopes != null) {
                all.addAll(scopes);
            }
        }
        return Collections.unmodifiableSet(all);
    }

    /**
     * 判定：handler 的全部 {@code @ApiScope} 并集 与 key.scopes 交集非空即通过。
     *
     * @param method   handler method（Spring 已匹配的 HandlerMethod.getMethod()）
     * @param keyScopes key 的 scope 白名单
     * @return true=命中（通过），false=未注册或交集为空
     */
    public boolean isAllowed(Method method, Set<String> keyScopes) {
        Set<String> handlerScopes = scopesOfMethod(method);
        if (handlerScopes.isEmpty()) {
            return false; // 未注册端点一律拒绝
        }
        if (keyScopes == null || keyScopes.isEmpty()) {
            return false;
        }
        for (String scope : handlerScopes) {
            if (keyScopes.contains(scope)) {
                return true;
            }
        }
        return false;
    }

    /** 仅供测试：直接注入注册表内容（跳过 Spring 扫描）。 */
    public void registerForTest(Method method, Set<String> scopes) {
        Map<Method, Set<String>> copy = new LinkedHashMap<>(scopesByMethod);
        copy.put(method, Set.copyOf(scopes));
        this.scopesByMethod = Collections.unmodifiableMap(copy);
    }
}
