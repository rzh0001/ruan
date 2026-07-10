package com.ruanzh.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * LoginAccount 单元测试
 * <p>
 * 验证 superAdmin 独立字段行为：
 * - superAdmin = true 时 isSuperAdmin() 返回 true
 * - superAdmin = false / null 时 isSuperAdmin() 返回 false
 *
 * @author ruanzh
 * @since 1.0
 */
@DisplayName("LoginAccount - superAdmin 字段 + isSuperAdmin()")
class LoginAccountTest {

    @Test
    @DisplayName("superAdmin = true 应返回 true")
    void testIsSuperAdmin_withTrue_shouldReturnTrue() {
        LoginAccount account = new LoginAccount();
        account.setSuperAdmin(true);

        assertTrue(account.isSuperAdmin());
    }

    @Test
    @DisplayName("superAdmin = false 应返回 false")
    void testIsSuperAdmin_withFalse_shouldReturnFalse() {
        LoginAccount account = new LoginAccount();
        account.setSuperAdmin(false);

        assertFalse(account.isSuperAdmin());
    }

    @Test
    @DisplayName("superAdmin = null 应返回 false（默认非超管）")
    void testIsSuperAdmin_withNull_shouldReturnFalse() {
        LoginAccount account = new LoginAccount();

        assertFalse(account.isSuperAdmin());
    }

    @Test
    @DisplayName("使用 setter 设置 superAdmin = true")
    void testSetterWithSuperAdmin() {
        LoginAccount account = new LoginAccount();
        account.setId(1L);
        account.setLoginName("admin");
        account.setSuperAdmin(true);

        assertTrue(account.isSuperAdmin());
        assertEquals(1L, account.getId());
        assertEquals("admin", account.getLoginName());
    }

    @Test
    @DisplayName("非超管账户 isSuperAdmin() 应返回 false")
    void testNonSuperAdmin_shouldReturnFalse() {
        LoginAccount account = new LoginAccount();
        account.setId(2L);
        account.setLoginName("user");
        account.setSuperAdmin(false);

        assertFalse(account.isSuperAdmin());
    }

    @Test
    @DisplayName("由 PermissionUtils 委托的 isSuperAdmin 应一致")
    void testIsSuperAdminConsistency() {
        LoginAccount superAdmin = new LoginAccount();
        superAdmin.setSuperAdmin(true);

        LoginAccount normalAdmin = new LoginAccount();
        normalAdmin.setSuperAdmin(false);

        assertTrue(com.ruanzh.util.PermissionUtils.isSuperAdmin(superAdmin));
        assertFalse(com.ruanzh.util.PermissionUtils.isSuperAdmin(normalAdmin));
    }
}
