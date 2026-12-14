package com.ruanzh.sys.entity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 当前登录用户自助更新个人资料请求参数。
 *
 * <p>所有字段均可选：仅非 null 字段参与更新；传入的字段仍需满足下方格式约束。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class UpdateProfileReq {

    /** 昵称（非 null 时不能为空白，且不超过 50 字符） */
    @Pattern(regexp = ".*\\S.*", message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过50个字符")
    private String nickname;

    /** 手机号（中国大陆手机号，非 null 时校验格式） */
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String mobile;

    /** 邮箱（非 null 时校验格式） */
    @Pattern(regexp = ".*\\S.*", message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 头像地址 */
    @Size(max = 500, message = "头像地址长度不能超过500个字符")
    private String avatar;

    /** 真实姓名 */
    @Size(max = 100, message = "真实姓名长度不能超过100个字符")
    private String realName;
}
