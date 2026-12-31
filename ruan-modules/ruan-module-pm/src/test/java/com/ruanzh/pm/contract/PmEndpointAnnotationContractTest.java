package com.ruanzh.pm.contract;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.idempotent.Idempotent;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.controller.PmAttachmentController;
import com.ruanzh.pm.controller.PmBadCaseController;
import com.ruanzh.pm.controller.PmMemberController;
import com.ruanzh.pm.controller.PmPlanController;
import com.ruanzh.pm.controller.PmProjectController;
import com.ruanzh.pm.controller.PmTaskController;
import com.ruanzh.pm.controller.PmTaskStateController;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PM 端点注解契约（对照 PM技术设计.md §6.6 逐端点断言；2a 13 + 2b 12 + 2c 12 + API Key 冷启动 my-projects 1
 * + 项目概览统计 overview 1 + 邀请候选人搜索 1 = 40 个）：
 * 每个端点必须同时满足：
 * <ul>
 *     <li>路径 + HTTP 方法与 §6.6 一致；</li>
 *     <li>{@code @RequirePermission} 值 = §6.6「@RequirePermission」列（{@code pm:project:create} 或 {@code pm:module:access}），
 *         同时构成 API Key 端点白名单；</li>
 *     <li>{@code @OperationLog} 必标（API Key 可达端点必须留审计）；</li>
 *     <li>写接口（POST/PUT/DELETE）必标 {@code @Idempotent}；读接口（GET）不标；</li>
 *     <li>不得使用 {@code @SaCheckPermission}。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
class PmEndpointAnnotationContractTest {

    /** 期望端点：{@code "METHOD 路径"} → {@code {requirePermission, write}}。 */
    private static final Map<String, String[]> EXPECTED = new LinkedHashMap<>();

    static {
        // §6.1 项目（6，含 API Key 冷启动 my-projects）
        EXPECTED.put("POST /api/pm/project", new String[]{PmPermissionCodes.PROJECT_CREATE, "write"});
        EXPECTED.put("GET /api/pm/project", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("GET /api/pm/project/my-projects", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("GET /api/pm/project/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("GET /api/pm/project/{projectId}/overview", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("PUT /api/pm/project/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("DELETE /api/pm/project/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        // §6.2 计划（4）
        EXPECTED.put("GET /api/pm/project/{projectId}/plans", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("POST /api/pm/project/{projectId}/plans", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("PUT /api/pm/plan/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("DELETE /api/pm/plan/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        // §6.4 状态字典（4）
        EXPECTED.put("GET /api/pm/project/{projectId}/statuses", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("POST /api/pm/project/{projectId}/statuses", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("PUT /api/pm/task-state/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("DELETE /api/pm/task-state/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        // §6.3 成员与申请/邀请（9）
        EXPECTED.put("GET /api/pm/project/{projectId}/members", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("PUT /api/pm/project/{projectId}/members/{memberId}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("DELETE /api/pm/project/{projectId}/members/{memberId}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("PUT /api/pm/project/{projectId}/owner", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("POST /api/pm/project/{projectId}/join-requests", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("POST /api/pm/project/{projectId}/invites", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("GET /api/pm/project/{projectId}/invite-candidates", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("GET /api/pm/project/{projectId}/join-requests", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("PUT /api/pm/join-request/{id}/decision", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        // §6.5 Bad Case（4）
        EXPECTED.put("GET /api/pm/bad-case", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("POST /api/pm/bad-case", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("PUT /api/pm/bad-case/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("DELETE /api/pm/bad-case/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        // §4.6 / §6.6 任务本体、查询、活动写接口（10）
        EXPECTED.put("GET /api/pm/task/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("GET /api/pm/task", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("POST /api/pm/task", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("PUT /api/pm/task/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("DELETE /api/pm/task/{id}", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("GET /api/pm/task/{id}/context", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("GET /api/pm/task/{id}/activities", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
        EXPECTED.put("POST /api/pm/task/{id}/comments", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("PUT /api/pm/task/{id}/status", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("POST /api/pm/task/{id}/comments-with-status", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        // §6.6 上传与受控下载（2）
        EXPECTED.put("POST /api/pm/upload", new String[]{PmPermissionCodes.MODULE_ACCESS, "write"});
        EXPECTED.put("GET /api/pm/attachment/{attachmentId}/download", new String[]{PmPermissionCodes.MODULE_ACCESS, "read"});
    }

    private static final Class<?>[] CONTROLLERS = {
            PmProjectController.class, PmPlanController.class, PmTaskStateController.class,
            PmMemberController.class, PmBadCaseController.class, PmTaskController.class,
            PmAttachmentController.class};

    /** 从 Controller 反射收集端点：{@code "METHOD 路径"} → Method。 */
    private static Map<String, Method> collectEndpoints() {
        Map<String, Method> endpoints = new LinkedHashMap<>();
        for (Class<?> controller : CONTROLLERS) {
            RequestMapping classMapping = controller.getAnnotation(RequestMapping.class);
            String base = classMapping != null && classMapping.value().length > 0 ? classMapping.value()[0] : "";
            for (Method method : controller.getDeclaredMethods()) {
                String httpMethod = null;
                String subPath = null;
                GetMapping get = method.getAnnotation(GetMapping.class);
                PostMapping post = method.getAnnotation(PostMapping.class);
                PutMapping put = method.getAnnotation(PutMapping.class);
                DeleteMapping delete = method.getAnnotation(DeleteMapping.class);
                if (get != null) {
                    httpMethod = "GET";
                    subPath = firstOrEmpty(get.value());
                } else if (post != null) {
                    httpMethod = "POST";
                    subPath = firstOrEmpty(post.value());
                } else if (put != null) {
                    httpMethod = "PUT";
                    subPath = firstOrEmpty(put.value());
                } else if (delete != null) {
                    httpMethod = "DELETE";
                    subPath = firstOrEmpty(delete.value());
                }
                if (httpMethod != null) {
                    String key = httpMethod + " " + base + subPath;
                    assertNull(endpoints.put(key, method), "重复端点: " + key);
                }
            }
        }
        return endpoints;
    }

    private static String firstOrEmpty(String[] values) {
        return values != null && values.length > 0 ? values[0] : "";
    }

    @Test
    void allEndpoints_existExactlyAsDesignSection66() {
        Map<String, Method> actual = collectEndpoints();
        assertEquals(40, actual.size(),
                "PM 已实现端点必须恰为 40 个（2a 13 + 2b 12 + 2c 12 + my-projects 1 + overview 1 + invite-candidates 1），实际: "
                        + actual.keySet());
        assertEquals(EXPECTED.keySet(), actual.keySet(), "端点路径/方法必须与 §6.6 映射表一致");
        assertEquals(40, EXPECTED.size(), "期望端点 40 个");
    }

    @Test
    void everyEndpoint_hasRequirePermissionAndOperationLog_perSection66() {
        Map<String, Method> actual = collectEndpoints();
        for (Map.Entry<String, String[]> entry : EXPECTED.entrySet()) {
            String key = entry.getKey();
            Method method = actual.get(key);
            assertNotNull(method, "缺少端点: " + key);
            String[] spec = entry.getValue();

            RequirePermission permission = method.getAnnotation(RequirePermission.class);
            assertNotNull(permission, key + " 必须标注 @RequirePermission（系统域准入码 + API Key 端点白名单）");
            assertEquals(spec[0], permission.value(), key + " @RequirePermission 必须与 §6.6 一致");

            assertNotNull(method.getAnnotation(OperationLog.class),
                    key + " 必须标注 @OperationLog（API Key 可达端点必须留审计）");

            boolean write = "write".equals(spec[1]);
            Idempotent idempotent = method.getAnnotation(Idempotent.class);
            if (write) {
                assertNotNull(idempotent, key + " 写接口必须标注 @Idempotent（防重复提交）");
            } else {
                assertNull(idempotent, key + " 读接口不标 @Idempotent");
            }
        }
    }

    @Test
    void pmControllers_neverUseSaCheckPermission() {
        for (Class<?> controller : CONTROLLERS) {
            assertFalse(hasAnnotationByName(controller, "cn.dev33.satoken.annotation.SaCheckPermission"),
                    controller.getSimpleName() + " 不得使用 @SaCheckPermission");
            for (Method method : controller.getDeclaredMethods()) {
                assertFalse(hasAnnotationByName(method, "cn.dev33.satoken.annotation.SaCheckPermission"),
                        controller.getSimpleName() + "#" + method.getName() + " 不得使用 @SaCheckPermission");
                if (method.getAnnotation(GetMapping.class) != null || method.getAnnotation(PostMapping.class) != null
                        || method.getAnnotation(PutMapping.class) != null || method.getAnnotation(DeleteMapping.class) != null) {
                    assertTrue(method.getAnnotation(RequirePermission.class) != null,
                            controller.getSimpleName() + "#" + method.getName() + " 必须标 @RequirePermission");
                }
            }
        }
    }

    @Test
    void writeEndpoints_matchProjectDomainPermissionContract() {
        // @RequirePermission 仅做系统域准入；写接口的请求体 DTO 必须含 version（除「新增」类 POST）
        Map<String, Method> actual = collectEndpoints();
        for (String key : new String[]{"PUT /api/pm/project/{id}", "PUT /api/pm/plan/{id}",
                "DELETE /api/pm/project/{id}", "DELETE /api/pm/plan/{id}",
                "PUT /api/pm/task-state/{id}", "DELETE /api/pm/task-state/{id}",
                "PUT /api/pm/task/{id}", "DELETE /api/pm/task/{id}", "PUT /api/pm/task/{id}/status",
                "PUT /api/pm/project/{projectId}/members/{memberId}",
                "DELETE /api/pm/project/{projectId}/members/{memberId}",
                "PUT /api/pm/project/{projectId}/owner",
                "PUT /api/pm/join-request/{id}/decision",
                "PUT /api/pm/bad-case/{id}", "DELETE /api/pm/bad-case/{id}"}) {
            Method method = actual.get(key);
            assertNotNull(method, "缺少端点: " + key);
            boolean hasVersionDto = false;
            for (Class<?> paramType : method.getParameterTypes()) {
                if (paramType.isRecord()) {
                    for (var component : paramType.getRecordComponents()) {
                        if ("version".equals(component.getName())) {
                            hasVersionDto = true;
                        }
                    }
                }
            }
            assertTrue(hasVersionDto, key + " 请求体必须是含 version 字段的 record DTO（§5.2 并发防覆盖）");
        }
    }

    private static boolean hasAnnotationByName(java.lang.reflect.AnnotatedElement element, String className) {
        for (java.lang.annotation.Annotation annotation : element.getAnnotations()) {
            if (annotation.annotationType().getName().equals(className)) {
                return true;
            }
        }
        return false;
    }
}
