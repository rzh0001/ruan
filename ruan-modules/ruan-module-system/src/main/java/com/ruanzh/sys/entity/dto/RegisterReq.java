package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import com.ruanzh.sys.entity.SysAccount;



/**
 * 用户注册请求DTO
 * 
 * @author ruanzh
 * @since 1.0
 */
@Data
public class RegisterReq {

    /** 登录名 */
    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 20, message = "登录名长度必须在3-20个字符之间")
    private String loginName;

    /** 密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    private String password;

    /** 邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 昵称 */
    @Size(max = 50, message = "昵称长度不能超过50个字符")
    private String nickname;

    public SysAccount toEntity() {
        SysAccount entity = new SysAccount();
        entity.setLoginName(this.loginName);
        entity.setEmail(this.email);
        entity.setNickname(this.nickname);
        return entity;
    }
}