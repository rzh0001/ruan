package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 账户登录请求
 *
 * @author ruanzh
 * @since 1.0
 */
public record LoginByEmailReq(
        @Email
        String email,

        @NotBlank
        String password
) {
}
