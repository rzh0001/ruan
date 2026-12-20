package com.ruanzh.sys.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 账号枚举防护：check-login-name / check-email 必须带 @SaCheckPermission，禁止任意登录用户批量枚举账号邮箱。
 */
class SysAccountControllerSecurityTest {

    @Test
    void checkLoginName_requiresViewPermission() throws Exception {
        Method method = SysAccountController.class.getMethod("checkLoginName", String.class);
        SaCheckPermission permission = method.getAnnotation(SaCheckPermission.class);
        assertNotNull(permission, "check-login-name 不得裸奔，必须声明权限码");
        assertArrayEquals(new String[]{"system:account:view"}, permission.value());
    }

    @Test
    void checkEmail_requiresViewPermission() throws Exception {
        Method method = SysAccountController.class.getMethod("checkEmail", String.class);
        SaCheckPermission permission = method.getAnnotation(SaCheckPermission.class);
        assertNotNull(permission, "check-email 不得裸奔，必须声明权限码");
        assertArrayEquals(new String[]{"system:account:view"}, permission.value());
    }

    @Test
    void noAccountEndpointMethodIsMissingPermissionCheck() throws Exception {
        // page / list / export / count / create / update / delete 等业务端点也必须继续有权限注解
        for (Method method : SysAccountController.class.getDeclaredMethods()) {
            if (method.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class) == null
                    && method.getAnnotation(org.springframework.web.bind.annotation.PostMapping.class) == null
                    && method.getAnnotation(org.springframework.web.bind.annotation.PutMapping.class) == null
                    && method.getAnnotation(org.springframework.web.bind.annotation.DeleteMapping.class) == null) {
                continue;
            }
            assertFalse(method.getAnnotation(SaCheckPermission.class) == null
                            && method.getAnnotation(cn.dev33.satoken.annotation.SaCheckRole.class) == null,
                    "控制器端点缺少鉴权注解: " + method.getName());
        }
    }
}
