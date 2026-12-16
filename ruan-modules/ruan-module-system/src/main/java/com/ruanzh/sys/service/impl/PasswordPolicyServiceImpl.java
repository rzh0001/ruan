package com.ruanzh.sys.service.impl;
import java.util.UUID;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.vo.PasswordPolicyVO;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 密码策略服务实现。
 *
 * 配置键约定（见 V9__add_security_config.sql 种子数据备注）：
 * <pre>
 * security.password.min.length      默认 8
 * security.password.max.length      默认 32
 * security.password.require.upper   默认 true
 * security.password.require.lower   默认 true
 * security.password.require.digit   默认 true
 * security.password.require.special 默认 false
 * security.password.expire.days     默认 90 (0=永不过期)
 * security.password.history.count   默认 5  (0=不校验历史)
 * security.register.enabled         默认 true
 * </pre>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordPolicyServiceImpl implements PasswordPolicyService {

    /** 配置键常量 */
    public static final String KEY_MIN_LENGTH = "security.password.min.length";
    public static final String KEY_MAX_LENGTH = "security.password.max.length";
    public static final String KEY_REQUIRE_UPPER = "security.password.require.upper";
    public static final String KEY_REQUIRE_LOWER = "security.password.require.lower";
    public static final String KEY_REQUIRE_DIGIT = "security.password.require.digit";
    public static final String KEY_REQUIRE_SPECIAL = "security.password.require.special";
    public static final String KEY_EXPIRE_DAYS = "security.password.expire.days";
    public static final String KEY_HISTORY_COUNT = "security.password.history.count";
    public static final String KEY_REGISTER_ENABLED = "security.register.enabled";

    private final SysConfigService sysConfigService;
    private final SysPasswordHistoryService sysPasswordHistoryService;

    @Override
    public int getInt(String configKey, int defaultValue) {
        String value = sysConfigService.getConfigValue(configKey, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("配置 {} 取值 {} 不是合法整数，回退默认 {}", configKey, value, defaultValue);
            return defaultValue;
        }
    }

    @Override
    public boolean getBool(String configKey, boolean defaultValue) {
        String value = sysConfigService.getConfigValue(configKey, defaultValue ? "true" : "false");
        value = value == null ? "" : value.trim();
        switch (value.toLowerCase()) {
            case "true":
            case "1":
            case "yes":
            case "on":
                return true;
            case "false":
            case "0":
            case "no":
            case "off":
                return false;
            default:
                log.warn("配置 {} 的值 {} 无法解析为布尔，回退默认 {}", configKey, value, defaultValue);
                return defaultValue;
        }
    }

    /**
     * 密码强度校验。
     */
    @Override
    public void validatePassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new BusinessException("密码不能为空");
        }

        int minLen = Math.max(getInt(KEY_MIN_LENGTH, 8), 1);
        int maxLen = getInt(KEY_MAX_LENGTH, 32);
        if (plainPassword.length() < minLen) {
            throw new BusinessException("密码长度不能少于 " + minLen + " 个字符");
        }
        if (plainPassword.length() > maxLen) {
            throw new BusinessException("密码长度不能超过 " + maxLen + " 个字符");
        }

        boolean upper = getBool(KEY_REQUIRE_UPPER, true);
        boolean lower = getBool(KEY_REQUIRE_LOWER, true);
        boolean digit = getBool(KEY_REQUIRE_DIGIT, true);
        boolean special = getBool(KEY_REQUIRE_SPECIAL, false);

        if (upper && !plainPassword.chars().anyMatch(Character::isUpperCase)) {
            throw new BusinessException("密码必须包含至少一个大写字母");
        }
        if (lower && !plainPassword.chars().anyMatch(Character::isLowerCase)) {
            throw new BusinessException("密码必须包含至少一个小写字母");
        }
        if (digit && !plainPassword.chars().anyMatch(Character::isDigit)) {
            throw new BusinessException("密码必须包含至少一个数字");
        }
        if (special && plainPassword.chars().allMatch(this::isAlphanumeric)) {
            throw new BusinessException("密码必须包含至少一个特殊字符");
        }
    }

    private boolean isAlphanumeric(int ch) {
        return Character.isLetterOrDigit(ch);
    }

    /**
     * 校验新密码（强度 + 禁用历史）。
     */
    @Override
    public void validateNewPassword(UUID accountId, String plainPassword) {
        validatePassword(plainPassword);

        int historyCount = getPasswordHistoryCount();
        if (accountId == null || historyCount <= 0) {
            return;
        }
        List<com.ruanzh.sys.entity.SysPasswordHistory> recent =
                sysPasswordHistoryService.listRecentByAccountId(accountId, historyCount);
        for (com.ruanzh.sys.entity.SysPasswordHistory history : recent) {
            if (PasswordUtil.verifyPassword(plainPassword, history.getPassword())) {
                throw new BusinessException("新密码不能与最近 " + historyCount + " 次使用的密码相同");
            }
        }
    }

    /**
     * 密码是否已过期。
     */
    @Override
    public boolean isPasswordExpired(SysAccount account) {
        if (account == null) {
            return false;
        }
        return isPasswordExpired(account.getPwdUpdateTime());
    }

    @Override
    public boolean isPasswordExpired(LocalDateTime pwdUpdateTime) {
        int expireDays = getPasswordExpireDays();
        if (expireDays <= 0 || pwdUpdateTime == null) {
            return false;
        }
        return Duration.between(pwdUpdateTime, LocalDateTime.now()).toDays() >= expireDays;
    }

    @Override
    public boolean isRegisterEnabled() {
        return getBool(KEY_REGISTER_ENABLED, true);
    }

    @Override
    public int getPasswordExpireDays() {
        return getInt(KEY_EXPIRE_DAYS, 90);
    }

    @Override
    public int getPasswordHistoryCount() {
        return getInt(KEY_HISTORY_COUNT, 5);
    }

    @Override
    public PasswordPolicyVO getPolicy() {
        return new PasswordPolicyVO(
                getInt(KEY_MIN_LENGTH, 8),
                getInt(KEY_MAX_LENGTH, 32),
                getBool(KEY_REQUIRE_UPPER, true),
                getBool(KEY_REQUIRE_LOWER, true),
                getBool(KEY_REQUIRE_DIGIT, true),
                getBool(KEY_REQUIRE_SPECIAL, false),
                getInt(KEY_EXPIRE_DAYS, 90),
                getInt(KEY_HISTORY_COUNT, 5),
                getBool(KEY_REGISTER_ENABLED, true)
        );
    }

}