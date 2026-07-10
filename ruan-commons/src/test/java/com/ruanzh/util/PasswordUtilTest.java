package com.ruanzh.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PasswordUtil 单元测试
 * <p>
 * 测试 bcrypt 加密和验证功能（SHA-256 → bcrypt 迁移后）
 *
 * @author ruanzh
 * @since 1.0
 */
@DisplayName("PasswordUtil - bcrypt 密码加密/验证")
class PasswordUtilTest {

    @Test
    @DisplayName("加密密码不应为空且每次加密结果不同（随机盐）")
    void testEncryptPassword_shouldProduceDifferentHashesEachTime() {
        String rawPassword = "MySecurePass123!";

        String hash1 = PasswordUtil.encryptPassword(rawPassword);
        String hash2 = PasswordUtil.encryptPassword(rawPassword);

        assertNotNull(hash1, "加密结果不应为 null");
        assertNotNull(hash2, "加密结果不应为 null");
        assertNotEquals(hash1, hash2, "bcrypt 使用随机盐，两次加密结果应不同");
    }

    @Test
    @DisplayName("正确密码应通过验证")
    void testVerifyPassword_withCorrectPassword_shouldReturnTrue() {
        String rawPassword = "Test@123";
        String hash = PasswordUtil.encryptPassword(rawPassword);

        assertTrue(PasswordUtil.verifyPassword(rawPassword, hash),
                "正确密码应通过验证");
    }

    @Test
    @DisplayName("错误密码应验证失败")
    void testVerifyPassword_withWrongPassword_shouldReturnFalse() {
        String rawPassword = "Test@123";
        String hash = PasswordUtil.encryptPassword(rawPassword);

        assertFalse(PasswordUtil.verifyPassword("WrongPassword456!", hash),
                "错误密码应验证失败");
    }

    @Test
    @DisplayName("空密码应验证失败")
    void testVerifyPassword_withEmptyPassword_shouldReturnFalse() {
        String hash = PasswordUtil.encryptPassword("SomePassword");

        assertFalse(PasswordUtil.verifyPassword("", hash),
                "空密码应验证失败");
    }

    @Test
    @DisplayName("null 密码加密不会抛异常（BCrypt 会将 null 转为空字符串处理）")
    void testEncryptPassword_withNull_shouldNotThrow() {
        // jbcrypt 对 null 输入不会抛异常，而是将其当作空字符串处理
        assertDoesNotThrow(() -> {
            String hash = PasswordUtil.encryptPassword(null);
            assertNotNull(hash);
        });
    }

    @Test
    @DisplayName("无效哈希字符串应抛 IllegalArgumentException")
    void testVerifyPassword_withInvalidHash_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordUtil.verifyPassword("password", "invalid_hash"),
                "无效 hash 格式应抛 IllegalArgumentException");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "123456", "aVeryLongPasswordThatIsStillValid123!@#$%^&*()_+"})
    @DisplayName("各种长度的密码均应正确加解密")
    void testEncryptPassword_withVariousLengths(String rawPassword) {
        String hash = PasswordUtil.encryptPassword(rawPassword);

        assertNotNull(hash);
        assertTrue(PasswordUtil.verifyPassword(rawPassword, hash),
                "密码 '" + rawPassword + "' 应通过加解密验证");
    }

    @Test
    @DisplayName("AuthServiceImpl.login 使用的 encryptPassword + verifyPassword 链路验证")
    void testLoginPasswordFlow() {
        // 模拟注册时加密密码
        String rawPassword = "UserPass@2024";
        String storedHash = PasswordUtil.encryptPassword(rawPassword);
        assertNotNull(storedHash);
        assertTrue(storedHash.startsWith("$2a$"), "bcrypt hash 应以 $2a$ 开头");

        // 模拟登录时验证密码
        boolean verified = PasswordUtil.verifyPassword(rawPassword, storedHash);
        assertTrue(verified, "登录密码验证应通过");

        // 错误密码不应通过
        assertFalse(PasswordUtil.verifyPassword("WrongPass!", storedHash));
    }
}
