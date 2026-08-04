package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;


/**
 * AuthService 授权服务
 *
 * @author ruanzh
 * @since 1.0
 */
public interface AuthService {
    
    /**
     * 用户注册
     * @param registerReq 注册请求参数
     * @return 注册结果
     */
    boolean register(RegisterReq registerReq);

    /**
     * 用户名密码登录
     * @param loginReq 登录请求参数
     * @return 登录结果
     */
    LoginRes login(LoginByPasswordReq loginReq);

    /**
     * 激活账户
     * @param token 激活令牌
     * @return 激活结果
     */
    boolean activate(String token);

    /**
     * 邮箱验证码登录
     * @param loginReq 邮箱登录请求参数
     * @return 登录结果
     */
    LoginRes loginByEmail(LoginByEmailReq loginReq);


    
    /**
     * 通过登录名激活账户（测试用）
     * @param loginName 登录名
     * @return 激活结果
     */
    boolean activateByLoginName(String loginName);
    
/**
     * 通过登录名查找用户（测试用）
     * @param loginName 登录�?
     * @return 用户信息
     */
    java.util.Optional<com.ruanzh.sys.entity.SysAccount> findByLoginName(String loginName);

    /**
     * 修改当前账户密码（需原密码）。
     */
    void changePassword(UUID accountId, ChangePasswordReq req);

    /**
     * 重置密码（不校验旧密码）。
     */
    void resetPassword(UUID accountId, String newPassword);

    /**
     * 当前登录用户密码是否已过期。
     */
    boolean isPasswordExpired(UUID accountId);
}
