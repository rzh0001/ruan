package com.ruanzh.sys.entity.dto;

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
    private UserInfoRes userInfo;
    
    public LoginRes() {}
    
    public LoginRes(String accessToken, UserInfoRes userInfo) {
        this.accessToken = accessToken;
        this.userInfo = userInfo;
    }
    
    public LoginRes(String accessToken, String refreshToken, UserInfoRes userInfo) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.userInfo = userInfo;
    }
}
