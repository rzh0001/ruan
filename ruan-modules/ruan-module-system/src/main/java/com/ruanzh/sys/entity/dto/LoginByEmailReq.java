package com.ruanzh.sys.entity.dto;

import com.ruanzh.sys.entity.Account;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 账户登录请求
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = Account.class, reverseConvertGenerate = false)
public record LoginByEmailReq(
        @Email
        String email,

        @NotBlank
        String password
) {
}
