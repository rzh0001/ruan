package com.ruanzh.sys.entity.dto;

import com.ruanzh.common.LoginAccount;
import lombok.Data;

/**
 * 登录响应DTO
 * 包含访问令牌和用户信息
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
public class LoginRes {
    
    /** 访问令牌 */
    private String accessToken;
    
    /** 刷新令牌 */
    private String refreshToken;
    
    /** 用户信息 */
    private LoginAccount account;

    /** 是否必须修改密码（true 时前端应引导至改密页，后端同时拦截其他接口） */
    private boolean mustChangePassword;
    
    public LoginRes() {}
    
    public LoginRes(String accessToken, LoginAccount account) {
        this.accessToken = accessToken;
        this.account = account;
    }
    
    public LoginRes(String accessToken, String refreshToken, LoginAccount account) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.account = account;
    }
}
