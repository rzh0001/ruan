package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 账户登录请求
 *
 * @author ruanzh
 * @since 1.0
 */
public record LoginByPasswordReq(
        @Size(min = 4, max = 40)
        String loginName,

        @NotBlank
        String password
) {
}
