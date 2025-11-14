package com.ruanzh;

/**
 * com.ruanzh.RandomConstants 随机字符串常数
 *
 * @author ruanzh
 * @since 1.0
 */
public class RandomConstants {

    // 基础字符集
    public static final String NUMERIC = "0123456789";
    public static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    public static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    public static final String ALPHABET = UPPERCASE + LOWERCASE;
    public static final String ALPHANUMERIC = UPPERCASE + LOWERCASE + NUMERIC;
    public static final String SPECIAL_CHARS = "!@#$%^&*()-_=+[]{}|;:,.<>?";
    public static final String ALPHANUMERIC_SPECIAL = ALPHANUMERIC + SPECIAL_CHARS;

    // 易识别字符集（排除容易混淆的字符）
    public static final String EASY_READABLE = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";

    // 验证码字符集（排除容易混淆的字符）
    public static final String CAPTCHA_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";

    // 优惠券字符集（只使用大写字母和数字）
    public static final String COUPON_CHARS = UPPERCASE + NUMERIC;

    // 默认长度
    public static final int DEFAULT_ACTIVATION_TOKEN_LENGTH = 32;
    public static final int DEFAULT_RESET_TOKEN_LENGTH = 32;
    public static final int DEFAULT_API_KEY_LENGTH = 32;
    public static final int DEFAULT_ACCESS_TOKEN_LENGTH = 64;
    public static final int DEFAULT_REFRESH_TOKEN_LENGTH = 128;
    public static final int DEFAULT_INVITE_CODE_LENGTH = 8;
    public static final int DEFAULT_VERIFICATION_CODE_LENGTH = 6;
    public static final int DEFAULT_SALT_LENGTH = 16;
    public static final int DEFAULT_PASSWORD_LENGTH = 12;

    // 前缀
    public static final String API_KEY_PREFIX = "sk_";
    public static final String ORDER_PREFIX = "ORD";
    public static final String TRANSACTION_PREFIX = "TXN";

    // 过期时间（小时）
    public static final int ACTIVATION_EXPIRE_HOURS = 24;
    public static final int RESET_EXPIRE_HOURS = 1;

    // 文件名相关
    public static final int FILENAME_RANDOM_LENGTH = 8;

    private RandomConstants() {
        // 防止实例化
    }
}