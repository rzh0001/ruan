package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysPasswordHistory;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.ruanzh.sys.service.impl.PasswordPolicyServiceImpl.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link PasswordPolicyServiceImpl} 配置解析、密码强度、历史密码与过期策略。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PasswordPolicyServiceImplTest {

    @Mock
    private SysConfigService sysConfigService;

    @Mock
    private SysPasswordHistoryService sysPasswordHistoryService;

    private final Map<String, String> configs = new HashMap<>();
    private PasswordPolicyServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PasswordPolicyServiceImpl(sysConfigService, sysPasswordHistoryService);
        when(sysConfigService.getConfigValue(anyString(), anyString()))
                .thenAnswer(inv -> configs.getOrDefault(inv.getArgument(0), inv.getArgument(1)));
    }

    private void put(String key, Object value) {
        configs.put(key, String.valueOf(value));
    }

    @Test
    void getInt_parsesTrimsAndFallsBackOnInvalid() {
        put("test.int", "  42  ");
        assertEquals(42, service.getInt("test.int", 7));
        assertEquals(7, service.getInt("missing.int", 7));
        put("test.int", "abc");
        assertEquals(7, service.getInt("test.int", 7));
        put("test.int", "");
        assertEquals(7, service.getInt("test.int", 7));
    }

    @Test
    void getBool_parsesAllTruthyAndFalsyForms() {
        for (String truthy : List.of("true", "TRUE", " 1 ", "yes", "YES", "on", "On")) {
            put("test.bool", truthy);
            assertTrue(service.getBool("test.bool", false), truthy);
        }
        for (String falsy : List.of("false", "FALSE", "0", "no", "NO", "off", "OFF")) {
            put("test.bool", falsy);
            assertFalse(service.getBool("test.bool", true), falsy);
        }
        put("test.bool", "unknown");
        assertTrue(service.getBool("test.bool", true));
        assertFalse(service.getBool("test.bool", false));
        put("test.bool", "");
        assertFalse(service.getBool("test.bool", false));
        assertEquals("true", defaultConfigValueForBool(true));
        assertEquals("false", defaultConfigValueForBool(false));
    }

    private String defaultConfigValueForBool(boolean defaultValue) {
        return defaultValue ? "true" : "false";
    }

    @Test
    void validatePassword_rejectsNullOrEmpty() {
        BusinessException nullEx = assertThrows(BusinessException.class,
                () -> service.validatePassword(null));
        assertEquals("密码不能为空", nullEx.getMessage());
        BusinessException emptyEx = assertThrows(BusinessException.class,
                () -> service.validatePassword(""));
        assertEquals("密码不能为空", emptyEx.getMessage());
    }

    @Test
    void validatePassword_enforcesMinAndMaxLength() {
        put(KEY_MIN_LENGTH, 6);
        put(KEY_MAX_LENGTH, 10);
        BusinessException tooShort = assertThrows(BusinessException.class,
                () -> service.validatePassword("Abc1"));
        assertEquals("密码长度不能少于 6 个字符", tooShort.getMessage());
        BusinessException tooLong = assertThrows(BusinessException.class,
                () -> service.validatePassword("Abcdef123456"));
        assertEquals("密码长度不能超过 10 个字符", tooLong.getMessage());
        assertDoesNotThrow(() -> service.validatePassword("Abcdef1"));
    }

    @Test
    void validatePassword_minLengthIsClampedToOne() {
        put(KEY_MIN_LENGTH, 0);
        put(KEY_MAX_LENGTH, 3);
        assertDoesNotThrow(() -> service.validatePassword("Ab1"));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.validatePassword("Ab1c"));
        assertEquals("密码长度不能超过 3 个字符", ex.getMessage());
    }

    @Test
    void validatePassword_requiresUpperLowerDigitAndSpecialWhenEnabled() {
        put(KEY_MIN_LENGTH, 1);
        put(KEY_MAX_LENGTH, 64);
        put(KEY_REQUIRE_UPPER, "true");
        put(KEY_REQUIRE_LOWER, "true");
        put(KEY_REQUIRE_DIGIT, "true");
        put(KEY_REQUIRE_SPECIAL, "true");

        assertEquals("密码必须包含至少一个大写字母",
                assertThrows(BusinessException.class, () -> service.validatePassword("abc1!")).getMessage());
        assertEquals("密码必须包含至少一个小写字母",
                assertThrows(BusinessException.class, () -> service.validatePassword("ABC1!")).getMessage());
        assertEquals("密码必须包含至少一个数字",
                assertThrows(BusinessException.class, () -> service.validatePassword("Abcdef!")).getMessage());
        assertEquals("密码必须包含至少一个特殊字符",
                assertThrows(BusinessException.class, () -> service.validatePassword("Abcdef1")).getMessage());
        assertDoesNotThrow(() -> service.validatePassword("Abcdef1!"));
    }

    @Test
    void validatePassword_relaxedRulesAllowWeakPasswords() {
        put(KEY_MIN_LENGTH, 1);
        put(KEY_REQUIRE_UPPER, "false");
        put(KEY_REQUIRE_LOWER, "false");
        put(KEY_REQUIRE_DIGIT, "false");
        put(KEY_REQUIRE_SPECIAL, "false");
        assertDoesNotThrow(() -> service.validatePassword("a"));
        assertDoesNotThrow(() -> service.validatePassword("12345678"));
    }

    @Test
    void validateNewPassword_skipsHistoryWhenAccountNullOrHistoryDisabled() {
        put(KEY_MIN_LENGTH, 1);
        put(KEY_HISTORY_COUNT, 0);
        assertDoesNotThrow(() -> service.validateNewPassword(null, "Ab1"));
        verify(sysPasswordHistoryService, never()).listRecentByAccountId(any(), any());

        put(KEY_HISTORY_COUNT, 3);
        assertDoesNotThrow(() -> service.validateNewPassword(null, "Ab1"));
        verify(sysPasswordHistoryService, never()).listRecentByAccountId(any(), any());
    }

    @Test
    void validateNewPassword_acceptsFreshAndRejectsReusedPassword() {
        put(KEY_MIN_LENGTH, 1);
        put(KEY_HISTORY_COUNT, 2);
        UUID accountId = UUID.randomUUID();
        String hashed = PasswordUtil.encryptPassword("OldPass1!");
        when(sysPasswordHistoryService.listRecentByAccountId(accountId, 2))
                .thenReturn(List.of(SysPasswordHistory.builder().password(hashed).build()));

        assertDoesNotThrow(() -> service.validateNewPassword(accountId, "NewPass1!"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.validateNewPassword(accountId, "OldPass1!"));
        assertEquals("新密码不能与最近 2 次使用的密码相同", ex.getMessage());
    }

    @Test
    void isPasswordExpired_handlesNullAndDisabledExpiration() {
        put(KEY_EXPIRE_DAYS, 0);
        assertFalse(service.isPasswordExpired((SysAccount) null));
        assertFalse(service.isPasswordExpired(LocalDateTime.now().minusDays(365)));
        put(KEY_EXPIRE_DAYS, 90);
        assertFalse(service.isPasswordExpired(LocalDateTime.now().minusDays(89)));
        assertFalse(service.isPasswordExpired((LocalDateTime) null));
    }

    @Test
    void isPasswordExpired_boundaryAtExpireDays() {
        put(KEY_EXPIRE_DAYS, 30);
        assertTrue(service.isPasswordExpired(LocalDateTime.now().minusDays(30).minusHours(1)));
        SysAccount account = new SysAccount();
        account.setPwdUpdateTime(LocalDateTime.now().minusDays(100));
        assertTrue(service.isPasswordExpired(account));
    }

    @Test
    void configAccessorsUseDocumentedDefaultsAndConfiguredValues() {
        assertTrue(service.isRegisterEnabled());
        assertEquals(90, service.getPasswordExpireDays());
        assertEquals(5, service.getPasswordHistoryCount());

        put(KEY_REGISTER_ENABLED, "false");
        put(KEY_EXPIRE_DAYS, 7);
        put(KEY_HISTORY_COUNT, 10);
        assertFalse(service.isRegisterEnabled());
        assertEquals(7, service.getPasswordExpireDays());
        assertEquals(10, service.getPasswordHistoryCount());
    }
}
