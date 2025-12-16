package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;



/**
 * 用户名密码登录请求DTO
 * 
 * @author ruanzh
 * @since 1.0
 */
@Data
public class LoginByPasswordReq {

    /** 登录名 */
    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 20, message = "登录名长度必须在3-20个字符之间")
    private String loginName;

    /** 密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    private String password;
}