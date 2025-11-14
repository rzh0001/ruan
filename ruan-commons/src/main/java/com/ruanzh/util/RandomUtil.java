package com.ruanzh.util;

import com.ruanzh.RandomConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * RandomUtil 随机工具类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class RandomUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * 生成随机字符串
     */
    public String randomString(int length) {
        return randomString(length, RandomConstants.ALPHANUMERIC);
    }

    /**
     * 生成指定字符集的随机字符串
     */
    public String randomString(int length, String charSet) {
        if (length <= 0) {
            throw new IllegalArgumentException("长度必须大于0");
        }
        if (charSet == null || charSet.isEmpty()) {
            charSet = RandomConstants.ALPHANUMERIC;
        }

        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = SECURE_RANDOM.nextInt(charSet.length());
            sb.append(charSet.charAt(index));
        }
        return sb.toString();
    }

    /**
     * 生成随机数字字符串
     */
    public String randomNumeric(int length) {
        return randomString(length, RandomConstants.NUMERIC);
    }

    /**
     * 生成随机字母字符串
     */
    public String randomAlpha(int length) {
        return randomString(length, RandomConstants.ALPHABET);
    }

    /**
     * 生成随机字母数字字符串
     */
    public String randomAlphaNumeric(int length) {
        return randomString(length, RandomConstants.ALPHANUMERIC);
    }

    /**
     * 生成包含特殊字符的随机字符串
     */
    public String randomWithSpecialChars(int length) {
        return randomString(length, RandomConstants.ALPHANUMERIC_SPECIAL);
    }

    /**
     * 生成易识别的随机字符串（排除容易混淆的字符）
     */
    public String randomReadable(int length) {
        return randomString(length, RandomConstants.EASY_READABLE);
    }

    /**
     * 生成随机验证码
     */
    public String randomVerificationCode() {
        return randomNumeric(RandomConstants.DEFAULT_VERIFICATION_CODE_LENGTH);
    }

    /**
     * 生成安全密码（包含大小写字母、数字、特殊字符）
     */
    public String randomPassword(int length) {
        if (length < 8) {
            throw new IllegalArgumentException("密码长度至少8位");
        }

        // 确保包含每种类型字符
        String password =
                randomString(1, RandomConstants.UPPERCASE) +                    // 至少1个大写字母
                        randomString(1, RandomConstants.LOWERCASE) +                    // 至少1个小写字母
                        randomString(1, RandomConstants.NUMERIC) +                     // 至少1个数字
                        randomString(1, RandomConstants.SPECIAL_CHARS) +                // 至少1个特殊字符
                        randomString(length - 4, RandomConstants.ALPHANUMERIC_SPECIAL); // 剩余字符

        // 打乱顺序
        return shuffleString(password);
    }

    /**
     * 生成UUID（去掉横线）
     */
    public String randomUUID() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 生成指定范围的随机整数
     */
    public int randomInt(int min, int max) {
        if (min >= max) {
            throw new IllegalArgumentException("最大值必须大于最小值");
        }
        return SECURE_RANDOM.nextInt(max - min + 1) + min;
    }

    /**
     * 打乱字符串顺序
     */
    private String shuffleString(String input) {
        char[] characters = input.toCharArray();
        for (int i = characters.length - 1; i > 0; i--) {
            int j = SECURE_RANDOM.nextInt(i + 1);
            char temp = characters[i];
            characters[i] = characters[j];
            characters[j] = temp;
        }
        return new String(characters);
    }
}