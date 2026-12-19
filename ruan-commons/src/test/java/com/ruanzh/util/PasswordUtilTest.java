package com.ruanzh.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PasswordUtil 单元测试：验证 BCrypt 加盐哈希与校验行为。
 * 纯单元测试，不依赖数据库或 Spring 上下文。
 */
class PasswordUtilTest {

    @Test
    void encryptPassword_usesSalt_sameInputProducesDifferentHashes() {
        String hash1 = PasswordUtil.encryptPassword("s3cret!");
        String hash2 = PasswordUtil.encryptPassword("s3cret!");

        assertNotNull(hash1);
        assertTrue(hash1.startsWith("$2"));
        assertNotEquals(hash1, hash2, "BCrypt 必须随机加盐，两次哈希不应相同");
    }

    @Test
    void verifyPassword_correctPassword_returnsTrue() {
        String hash = PasswordUtil.encryptPassword("correct-horse");

        assertTrue(PasswordUtil.verifyPassword("correct-horse", hash));
    }

    @Test
    void verifyPassword_wrongPassword_returnsFalse() {
        String hash = PasswordUtil.encryptPassword("correct-horse");

        assertFalse(PasswordUtil.verifyPassword("wrong-horse", hash));
    }

    @Test
    void verifyPassword_plainTextComparedWithHash_returnsFalse() {
        assertFalse(PasswordUtil.verifyPassword("correct-horse", "correct-horse"));
    }

    @Test
    void isBcryptHash_detectsHashPrefixesAndRejectsPlaintext() {
        assertTrue(PasswordUtil.isBcryptHash(PasswordUtil.encryptPassword("x")));
        assertTrue(PasswordUtil.isBcryptHash("$2a$12$abcdefghijklmnopqrstuv"));
        assertTrue(PasswordUtil.isBcryptHash("$2b$10$abcdefghijklmnopqrstuv"));
        assertTrue(PasswordUtil.isBcryptHash("$2y$10$abcdefghijklmnopqrstuv"));
        assertFalse(PasswordUtil.isBcryptHash("plain-password"));
        assertFalse(PasswordUtil.isBcryptHash(""));
        assertFalse(PasswordUtil.isBcryptHash(null));
    }
}
