package com.ruanzh.util;

import com.ruanzh.DateTimeConstants;
import com.ruanzh.RandomConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * RandomGeneratorService 随机字符串服务
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RandomGeneratorService {

    private final RandomUtil randomUtil;

    /**
     * 生成激活令牌
     */
    public String generateActivationToken() {
        return randomUtil.randomString(
                RandomConstants.DEFAULT_ACTIVATION_TOKEN_LENGTH,
                RandomConstants.ALPHANUMERIC
        );
    }

    /**
     * 生成密码重置令牌
     */
    public String generateResetToken() {
        return randomUtil.randomString(
                RandomConstants.DEFAULT_RESET_TOKEN_LENGTH,
                RandomConstants.ALPHANUMERIC
        );
    }

    /**
     * 生成API密钥
     */
    public String generateApiKey() {
        return RandomConstants.API_KEY_PREFIX +
                randomUtil.randomString(
                        RandomConstants.DEFAULT_API_KEY_LENGTH,
                        RandomConstants.ALPHANUMERIC
                );
    }

    /**
     * 生成访问令牌
     */
    public String generateAccessToken() {
        return randomUtil.randomString(
                RandomConstants.DEFAULT_ACCESS_TOKEN_LENGTH,
                RandomConstants.ALPHANUMERIC_SPECIAL
        );
    }

    /**
     * 生成刷新令牌
     */
    public String generateRefreshToken() {
        return randomUtil.randomString(
                RandomConstants.DEFAULT_REFRESH_TOKEN_LENGTH,
                RandomConstants.ALPHANUMERIC_SPECIAL
        );
    }

    /**
     * 生成邀请码（易识别）
     */
    public String generateInviteCode() {
        return randomUtil.randomString(
                RandomConstants.DEFAULT_INVITE_CODE_LENGTH,
                RandomConstants.EASY_READABLE
        ).toUpperCase();
    }

    /**
     * 生成优惠券码
     */
    public String generateCouponCode() {
        String part1 = randomUtil.randomString(4, RandomConstants.UPPERCASE);
        String part2 = randomUtil.randomNumeric(4);
        String part3 = randomUtil.randomString(4, RandomConstants.UPPERCASE);
        return part1 + "-" + part2 + "-" + part3;
    }

    /**
     * 生成订单号（时间戳+随机数）
     */
    public String generateOrderNo() {
        String timePart = LocalDateTime.now().format(DateTimeConstants.DATETIME_COMPACT_FORMATTER);
        String randomPart = randomUtil.randomNumeric(6);
        return RandomConstants.ORDER_PREFIX + timePart + randomPart;
    }

    /**
     * 生成交易流水号
     */
    public String generateTransactionNo() {
        String timePart = LocalDateTime.now().format(DateTimeConstants.DATETIME_COMPACT_FORMATTER);
        String randomPart = randomUtil.randomNumeric(8);
        return RandomConstants.TRANSACTION_PREFIX + timePart + randomPart;
    }

    /**
     * 生成文件名（时间戳+随机字符串）
     */
    public String generateFileName(String originalFileName) {
        String timestamp = LocalDateTime.now().format(DateTimeConstants.FILENAME_TIMESTAMP_FORMATTER);
        String randomStr = randomUtil.randomString(RandomConstants.FILENAME_RANDOM_LENGTH);
        String extension = "";

        if (originalFileName != null && originalFileName.contains(".")) {
            extension = originalFileName.substring(originalFileName.lastIndexOf("."));
        }

        return timestamp + "_" + randomStr + extension;
    }

    /**
     * 生成盐值（用于密码加密）
     */
    public String generateSalt() {
        return randomUtil.randomString(
                RandomConstants.DEFAULT_SALT_LENGTH,
                RandomConstants.ALPHANUMERIC_SPECIAL
        );
    }

    /**
     * 生成验证码（数字+字母混合）
     */
    public String generateCaptcha(int length) {
        return randomUtil.randomString(length, RandomConstants.CAPTCHA_CHARS);
    }

    /**
     * 生成验证码（默认长度）
     */
    public String generateCaptcha() {
        return generateCaptcha(RandomConstants.DEFAULT_VERIFICATION_CODE_LENGTH);
    }

    /**
     * 生成安全密码
     */
    public String generatePassword(int length) {
        return randomUtil.randomPassword(length);
    }

    /**
     * 生成安全密码（默认长度12）
     */
    public String generatePassword() {
        return generatePassword(RandomConstants.DEFAULT_PASSWORD_LENGTH);
    }

    /**
     * 获取激活令牌过期时间
     */
    public LocalDateTime getActivationExpireTime() {
        return LocalDateTime.now().plusHours(RandomConstants.ACTIVATION_EXPIRE_HOURS);
    }

    /**
     * 获取密码重置过期时间
     */
    public LocalDateTime getResetExpireTime() {
        return LocalDateTime.now().plusHours(RandomConstants.RESET_EXPIRE_HOURS);
    }

    /**
     * 获取当前格式化时间（用于日志等）
     */
    public String getCurrentFormattedTime() {
        return LocalDateTime.now().format(DateTimeConstants.DATETIME_FORMATTER);
    }

    /**
     * 获取当前格式化时间（紧凑格式）
     */
    public String getCurrentCompactTime() {
        return LocalDateTime.now().format(DateTimeConstants.DATETIME_COMPACT_FORMATTER);
    }

    /**
     * 获取当前格式化时间（详细格式，包含毫秒）
     */
    public String getCurrentDetailedTime() {
        return LocalDateTime.now().format(DateTimeConstants.DATETIME_DETAILED_FORMATTER);
    }
}