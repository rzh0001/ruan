package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.vo.PasswordPolicyVO;

/**
 * 密码策略服务
 *
 * 负责按 sys_config 中 security.* 配置项执行：
 *  - 密码强度校验（最小/最大长度、大小写、数字、特殊字符）
 *  - 密码历史校验（禁止使用最近 N 次用过的密码）
 *  - 密码有效期判断（是否过期需强制改密）
 *  - 注册开关判断
 *
 * 所有阈值均为运行时配置，可在后台「参数配置」中修改生效。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface PasswordPolicyService {

    /**
     * 读取配置 int 值，解析失败回退默认值。
     */
    int getInt(String configKey, int defaultValue);

    /**
     * 读取配置 bool 值（接受 true/1/false/0），解析失败回退默认值。
     */
    boolean getBool(String configKey, boolean defaultValue);

    /**
     * 校验密码强度（长度 + 字符组成规则）。
     *
     * @param plainPassword 明文密码
     * @throws com.ruanzh.web.exception.BusinessException 不满足规则时抛出
     */
    void validatePassword(String plainPassword);

    /**
     * 校验新密码（含禁用历史密码校验）。
     *
     * @param accountId     账户ID，可为 null（如注册时无历史，跳过历史校验）
     * @param plainPassword 明文新密码
     */
    void validateNewPassword(UUID accountId, String plainPassword);

    /**
     * 密码是否已过期（需强制改密）。expire.days=0 表示永不过期。
     */
    boolean isPasswordExpired(SysAccount account);

    /**
     * 密码是否已过期，基于最近一次修改时间（null 视为未过期）。
     */
    boolean isPasswordExpired(java.time.LocalDateTime pwdUpdateTime);

    /**
     * 是否开放自助注册（security.register.enabled）。
     */
    boolean isRegisterEnabled();

    /**
     * 读取密码有效期天数。
     */
    int getPasswordExpireDays();

    /**
     * 读取禁用历史密码条数。
     */
    int getPasswordHistoryCount();

    /**
     * 读取当前密码强度策略，供前端实时校验使用。
     */
    PasswordPolicyVO getPolicy();

}