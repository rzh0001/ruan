package com.ruanzh.common;

import lombok.Data;

@Data
public class LoginAccount {
    private Long id;

    /**
     * 登录账号
     */
    private String loginName;

    /**
     * 密码
     */
    private String password;

    /**
     * 账户类型
     */
    private Integer accountType;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 手机电话
     */
    private String mobile;

    /**
     * 邮件
     */
    private String email;

    /**
     * 账户头像
     */
    private String avatar;

    /**
     * 数据权限类型
     */
    private Integer dataScope;

    /**
     * 数据状态
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;
}
