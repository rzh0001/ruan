package com.ruanzh.auth.apikey;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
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
import java.util.TreeSet;

/**
 * API Key 端点白名单注册表（以 {@code @RequirePermission} 为锚，替代旧 {@code @ApiScope} 技术白名单）。
 *
 * <p>启动时扫描 {@link RequestMappingHandlerMapping} 的全部 handler method，收集带
 * {@code @RequirePermission}（方法级或类级）的端点及该注解声明的权限码，并做启动校验：</p>
 * <ul>
 *     <li>带 {@code @RequirePermission} 的 handler <b>必须</b>带 {@code @OperationLog}——否则调用不留审计；</li>
 *     <li>带 {@code @RequirePermission} 的 handler <b>禁止</b>带 {@code @SaCheckPermission}（含类级/方法级）——
 *         两者语义不同，混用会出现「过白名单但权限判定走 Sa-Token 会话」的绕过路径；</li>
 *     <li>注解权限码不得为空白；校验失败直接抛 {@link IllegalStateException} 让启动失败（fail-fast）。</li>
 * </ul>
 *
 * <p>{@link #isAllowed(Method)} 判定端点是否在白名单（不再按 key 的粗码取交集）；
 * 具体权限码上限由 {@code RequirePermissionInterceptor}(95) 与 Service 层按
 * {@code key.allowedPermissionCodes} 判定。未注册（无 {@code @RequirePermission}）的端点一律 403
 * （默认拒绝，防尾斜杠/编码/../matrix param 绕过）。</p>
 *
 * <p>{@link #usedPermissionCodes()} 返回本注册表运行期实际被 {@code @RequirePermission} 使用的权限码，
 * 供「账户实际可达接口权限码」聚合派生系统域集合——不写死任何字面量名单。</p>
 *
 * <p>{@code RequestMappingHandlerMapping} 按 Bean 名 {@code requestMappingHandlerMapping} 获取
 * （{@code WebMvcConfigurationSupport} 给默认 handler mapping 的固定 Bean 名）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class ApiKeyEndpointRegistry implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyEndpointRegistry.class);

    /** Spring MVC 默认 handler mapping 的固定 Bean 名。 */
    public static final String REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME = "requestMappingHandlerMapping";

    private final ApplicationContext applicationContext;

    /** handler method → 注解声明的权限码（不可变快照，启动扫描后只读）。 */
    private volatile Map<Method, String> permissionByMethod = Collections.emptyMap();

    public ApiKeyEndpointRegistry(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public void afterSingletonsInstantiated() {
        RequestMappingHandlerMapping mapping = applicationContext.getBean(
                REQUEST_MAPPING_HANDLER_MAPPING_BEAN_NAME, RequestMappingHandlerMapping.class);
        scan(mapping);
    }

    /** 扫描并校验全部 handler method（启动时调用；单测可直接调用）。 */
    public void scan(RequestMappingHandlerMapping mapping) {
        Map<Method, String> collected = new LinkedHashMap<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : mapping.getHandlerMethods().entrySet()) {
            HandlerMethod handlerMethod = entry.getValue();
            RequirePermission permission = requirePermissionOf(handlerMethod);
            if (permission == null) {
                continue;
            }
            validate(entry.getKey(), handlerMethod, permission.value());
            collected.put(handlerMethod.getMethod(), permission.value().trim());
        }
        this.permissionByMethod = Collections.unmodifiableMap(collected);
        log.info("[API Key] 端点白名单已加载: 已注册端点 {} 个，使用权限码 {} 个",
                collected.size(), usedPermissionCodes().size());
    }

    /** 取出 handler method 上的 {@code @RequirePermission}（方法级优先，其次类级）。 */
    public static RequirePermission requirePermissionOf(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return null;
        }
        RequirePermission permission = AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getMethod(), RequirePermission.class);
        if (permission == null && handlerMethod.getBeanType() != null) {
            permission = AnnotatedElementUtils.findMergedAnnotation(
                    handlerMethod.getBeanType(), RequirePermission.class);
        }
        return permission;
    }

    /** 启动校验：带 {@code @RequirePermission} 的 handler 必须有 {@code @OperationLog}、禁 {@code @SaCheckPermission}。 */
    private static void validate(RequestMappingInfo info, HandlerMethod handlerMethod, String code) {
        String endpoint = describe(info, handlerMethod);
        if (hasSaCheckPermission(handlerMethod)) {
            throw new IllegalStateException("[API Key] 带 @RequirePermission 的端点不得使用 @SaCheckPermission，"
                    + "必须只使用 @RequirePermission（API Key 可达端点只接受 @RequirePermission 权限判定）: "
                    + endpoint + ", code=" + code);
        }
        if (!hasOperationLog(handlerMethod)) {
            throw new IllegalStateException("[API Key] 带 @RequirePermission 的端点必须标注 @OperationLog"
                    + "（API Key 可达端点必须留审计）: " + endpoint + ", code=" + code);
        }
        if (code == null || code.isBlank()) {
            throw new IllegalStateException("[API Key] @RequirePermission 权限码不能为空: " + endpoint);
        }
    }

    /** handler 是否带 {@code @RequirePermission}（方法级或类级）。 */
    public static boolean hasRequirePermission(HandlerMethod handlerMethod) {
        return requirePermissionOf(handlerMethod) != null;
    }

    /** handler 是否带 {@code @SaCheckPermission}（方法级或类级）。 */
    public static boolean hasSaCheckPermission(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return false;
        }
        return hasAnnotationByName(handlerMethod.getMethod(), "cn.dev33.satoken.annotation.SaCheckPermission")
                || (handlerMethod.getBeanType() != null
                && hasAnnotationByName(handlerMethod.getBeanType(), "cn.dev33.satoken.annotation.SaCheckPermission"));
    }

    /** handler 是否带 {@code @OperationLog}（方法级或类级）。 */
    public static boolean hasOperationLog(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return false;
        }
        return AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), OperationLog.class)
                || (handlerMethod.getBeanType() != null
                && AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), OperationLog.class));
    }

    /** 按注解全限定名判断（避免 commons 依赖 sa-token 注解类直引）。 */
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

    /** 端点是否在白名单（带 {@code @RequirePermission} 且通过启动校验）。 */
    public boolean isAllowed(Method method) {
        return method != null && permissionByMethod.containsKey(method);
    }

    /** 查询指定 handler method 声明的权限码；未注册返回 null。 */
    public String permissionCodeOf(Method method) {
        return method == null ? null : permissionByMethod.get(method);
    }

    /** 已注册端点数量。 */
    public int endpointCount() {
        return permissionByMethod.size();
    }

    /**
     * 返回注册表运行期实际被 {@code @RequirePermission} 使用的权限码集合（不可变、字典序升序）。
     *
     * <p>系统域可达码由此派生，不写死字面量名单。</p>
     */
    public Set<String> usedPermissionCodes() {
        Set<String> codes = new TreeSet<>();
        for (String code : permissionByMethod.values()) {
            if (code != null && !code.isBlank()) {
                codes.add(code.trim());
            }
        }
        return Collections.unmodifiableSet(codes);
    }

    /** 仅供测试：直接注入注册表内容（跳过 Spring 扫描与注解校验）。 */
    public void registerForTest(Method method, String permissionCode) {
        Map<Method, String> copy = new LinkedHashMap<>(permissionByMethod);
        copy.put(method, permissionCode);
        this.permissionByMethod = Collections.unmodifiableMap(copy);
    }

    /** 仅供测试：构造空注册表（不触发 Spring 扫描）。 */
    public static Set<String> collectDeclaredCodes(Class<?> controller) {
        Set<String> codes = new LinkedHashSet<>();
        for (Method method : controller.getDeclaredMethods()) {
            RequirePermission annotation = method.getAnnotation(RequirePermission.class);
            if (annotation != null && annotation.value() != null && !annotation.value().isBlank()) {
                codes.add(annotation.value().trim());
            }
        }
        return codes;
    }
}
