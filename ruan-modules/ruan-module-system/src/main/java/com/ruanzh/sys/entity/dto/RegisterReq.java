package com.ruanzh.sys.entity.dto;

import com.ruanzh.sys.entity.SysAccount;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AccountRegisterReq 账户注册请求
 *
 * @author ruanzh
 * @since 1.0
 */
@AutoMapper(target = SysAccount.class, reverseConvertGenerate = false)
public record RegisterReq(
        @NotBlank
        @Size(min = 4, max = 40)
        String loginName,
        @NotBlank
        String nickname,
        @NotBlank
        @Email
        String email
) {
}
