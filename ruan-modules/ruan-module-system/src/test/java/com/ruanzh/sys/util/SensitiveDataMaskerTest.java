package com.ruanzh.sys.util;

import com.ruanzh.util.SensitiveDataMasker;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 审计日志请求参数脱敏工具测试。
 */
class SensitiveDataMaskerTest {

    record LoginCmd(String username, String password, String verifyCode) {
    }

    static class Credentials {
        private String accessKey = "AK-ID";
        private String password = "p@ssw0rd";
    }

    static class UserDto {
        private String username = "alice";
        private Credentials authInfo = new Credentials();
    }

    @Test
    void shouldMaskSensitiveMapKeys() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("username", "alice");
        params.put("password", "s3cret");
        params.put("verifyCode", "8848");
        params.put("accessToken", "bearer-xyz");

        String masked = SensitiveDataMasker.mask(params);

        assertTrue(masked.contains("username=alice"));
        assertTrue(masked.contains("password=" + SensitiveDataMasker.MASK));
        assertTrue(masked.contains("verifyCode=" + SensitiveDataMasker.MASK));
        assertTrue(masked.contains("accessToken=" + SensitiveDataMasker.MASK));
        assertFalse(masked.contains("s3cret"));
        assertFalse(masked.contains("8848"));
        assertFalse(masked.contains("bearer-xyz"));
    }

    @Test
    void shouldMaskSensitiveRecordComponents() {
        String masked = SensitiveDataMasker.mask(new LoginCmd("alice", "p@ss", "778899"));

        assertTrue(masked.contains("username=alice"));
        assertTrue(masked.contains("password=" + SensitiveDataMasker.MASK));
        assertTrue(masked.contains("verifyCode=" + SensitiveDataMasker.MASK));
        assertFalse(masked.contains("p@ss"));
        assertFalse(masked.contains("778899"));
    }

    @Test
    void shouldMaskNestedBeanFields() {
        String masked = SensitiveDataMasker.mask(new UserDto());

        assertTrue(masked.contains("username=alice"));
        assertTrue(masked.contains("password=" + SensitiveDataMasker.MASK));
        assertTrue(masked.contains("accessKey=" + SensitiveDataMasker.MASK));
        assertFalse(masked.contains("p@ssw0rd"));
        assertFalse(masked.contains("AK-ID"));
    }

    @Test
    void shouldMaskTopLevelArgsByNameAndCollectionElements() {
        String masked = SensitiveDataMasker.maskArgs(
                new Object[]{"alice", "top-secret", List.of(Map.of("token", "abc123"))},
                new String[]{"username", "password", "headers"});

        assertTrue(masked.startsWith("[alice, " + SensitiveDataMasker.MASK));
        assertTrue(masked.contains("token=" + SensitiveDataMasker.MASK));
        assertFalse(masked.contains("top-secret"));
        assertFalse(masked.contains("abc123"));
    }

    @Test
    void shouldHandleNullOrEmptyInputs() {
        assertEquals("", SensitiveDataMasker.maskArgs(null));
        assertEquals("", SensitiveDataMasker.maskArgs(new Object[0]));
        assertEquals("null", SensitiveDataMasker.mask(null));
    }

    @Test
    void shouldRecognizeSensitiveKeysIgnoringCaseAndSeparators() {
        assertTrue(SensitiveDataMasker.isSensitiveKey("password"));
        assertTrue(SensitiveDataMasker.isSensitiveKey("NEW_PASSWORD"));
        assertTrue(SensitiveDataMasker.isSensitiveKey("access-token"));
        assertTrue(SensitiveDataMasker.isSensitiveKey("captchaCode"));
        assertTrue(SensitiveDataMasker.isSensitiveKey("X-Authorization"));
        assertFalse(SensitiveDataMasker.isSensitiveKey("username"));
        assertFalse(SensitiveDataMasker.isSensitiveKey(null));
    }

    @Test
    void shouldTruncateOversizedArguments() {
        String masked = SensitiveDataMasker.maskArgs(new Object[]{"x".repeat(5000)});
        assertTrue(masked.length() <= 4000);
        assertTrue(masked.endsWith("..."));
    }
}
