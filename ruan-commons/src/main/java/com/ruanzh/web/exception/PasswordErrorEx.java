package com.ruanzh.web.exception;

import com.ruanzh.ErrorCode;

/**
 * 密码错误异常
 *
 * @author ruanzh
 * @since 1.0
 */
public class PasswordErrorEx extends BusinessException {
    public PasswordErrorEx(String message) {
        super(message);
    }

    public PasswordErrorEx() {
        super(ErrorCode.INVALID_PASSWORD);
    }
}
