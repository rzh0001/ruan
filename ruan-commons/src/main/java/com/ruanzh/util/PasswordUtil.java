package com.ruanzh.util;

import cn.dev33.satoken.secure.SaSecureUtil;

/**
 * PasswordUtil TODO: 写注释
 *
 * @author ruanzh
 * @since 1.0
 */
public class PasswordUtil {

    public static String encryptPassword(String password) {
        return SaSecureUtil.sha256(password);
    }
}
