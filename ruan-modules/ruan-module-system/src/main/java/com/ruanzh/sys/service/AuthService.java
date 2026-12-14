package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.entity.dto.UpdateProfileReq;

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
     * 修改当前账户密码（需原密码）。
     */
    void changePassword(UUID accountId, ChangePasswordReq req);

    /**
     * 重置密码（管理员/找回密码场景）。
     */
    void resetPassword(UUID accountId, String newPassword);

    /**
     * 当前登录用户的密码是否已过期（需强制改密）。
     */
    boolean isPasswordExpired(UUID accountId);

    /**
     * 会话级切换当前部门（方案B）：仅切换查询上下文，不重新登录。
     *
     * @param accountId 当前账户ID
     * @param deptId    目标部门ID
     * @return 切换到目标部门后重算数据权限的登录账户
     */
    LoginAccount switchDept(UUID accountId, UUID deptId);

    /**
     * 当前登录用户自助更新个人资料（仅更新非 null 字段），返回同步后的登录账户。
     *
     * @param accountId 当前账户ID
     * @param req       个人资料更新参数
     * @return 更新后的登录账户（与 account-info 同结构）
     */
    LoginAccount updateProfile(UUID accountId, UpdateProfileReq req);
}
