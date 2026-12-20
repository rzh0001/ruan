package com.ruanzh.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * 密码加密工具类
 * <p>
 * 使用 BCrypt 强哈希算法进行密码加密和验证。
 * BCrypt 自动加入盐值并支持可调工作因子，抵御彩虹表和暴力破解。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class PasswordUtil {

    /**
     * BCrypt 工作因子（越高越安全，但越慢）
     * 12 是当前推荐值，约 250ms 完成一次哈希
     */
    private static final int BCRYPT_ROUNDS = 12;

    /**
     * 加密密码（BCrypt）
     *
     * @param password 明文密码
     * @return BCrypt 哈希字符串（包含盐值）
     */
    public static String encryptPassword(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(BCRYPT_ROUNDS));
    }

    /**
     * 判断存储值是否为 BCrypt 哈希格式（{@code $2a$}/{@code $2b$}/{@code $2y$} 前缀）。
     * 用于识别历史遗留的明文凭据（如旧分享密码），以便做一次兼容校验后升级为哈希。
     *
     * @param value 存储的凭据值
     * @return true=看起来是 BCrypt 哈希；false=null 或非 BCrypt 格式（可能是历史明文）
     */
    public static boolean isBcryptHash(String value) {
        if (value == null) {
            return false;
        }
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    /**
     * 验证密码
     *
     * @param plainPassword  明文密码
     * @param hashedPassword 已存储的哈希值
     * @return 是否匹配
     */
    public static boolean verifyPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            // 哈希值损坏/非 BCrypt 格式（如误存明文）时校验失败，而不是把异常抛到认证流程
            return false;
        }
    }
}
