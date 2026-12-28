package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 应用管理接口权限契约：
 * 可见应用列表由统一权限模型过滤（登录后即可调用，不额外要求管理员权限码），
 * 其余管理端点必须声明 system:app:* 权限码。
 */
class SysAppControllerSecurityTest {

    @Test
    void visibleAppsUsesUnifiedPermissionModelWithoutAdminPermission() throws Exception {
        Method method = SysAppController.class.getMethod("visibleApps");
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
