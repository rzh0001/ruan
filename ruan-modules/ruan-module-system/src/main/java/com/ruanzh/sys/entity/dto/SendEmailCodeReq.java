package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发送邮箱验证码请求 DTO。
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class SendEmailCodeReq {

    /** 接收验证码的邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
}
