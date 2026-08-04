package com.ruanzh.sys.service.impl;
import java.util.UUID;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysPasswordHistory;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.entity.dto.LoginByEmailReq;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.entity.dto.RegisterReq;

import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.sys.event.LoginEvent;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.AuthService;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.web.exception.PasswordErrorEx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * AuthServiceImpl 授权服务实现类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;
    private final AccountMapper accountMapper;
    private final RandomUtils randomUtil;
    private final ApplicationEventPublisher eventPublisher;
    private final IpUtil ipUtil;
    private final PermissionLoadService permissionLoadService;
    private final PasswordPolicyService passwordPolicyService;
    private final SysPasswordHistoryService sysPasswordHistoryService;

    @Override
    public boolean register(RegisterReq registerReq) {

        // 注册开关：security.register.enabled=false 时关闭自助注册
        if (!passwordPolicyService.isRegisterEnabled()) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "注册通道已关闭，请联系管理员创建账户");
        }

        // 密码强度校验（注册无历史，仅强度规则）
        passwordPolicyService.validatePassword(registerReq.getPassword());

        sysAccountBizService.findByLoginName(registerReq.getLoginName()).ifPresent(account -> {
            throw new BusinessException("账户名已被使用: {}", registerReq.getLoginName());
        });
        sysAccountBizService.findByEmail(registerReq.getEmail()).ifPresent(account -> {
            throw new BusinessException("邮箱已被使用: {}", registerReq.getEmail());
        });

        // 将DTO转换为Entity
        SysAccount sysAccount = registerReq.toEntity();
        
        // 加密密码
        String encryptedPassword = PasswordUtil.encryptPassword(registerReq.getPassword());
        sysAccount.setPassword(encryptedPassword);
        sysAccount.setPwdUpdateTime(LocalDateTime.now());
        
        // 直接设置为激活状态，用于测试
        sysAccount.setStatus(SysAccountConstant.STATUS_ACTIVATE)
                  .setAccountType(SysAccountConstant.ACCOUNT_TYPE_USER)
                  .setActivationToken(null)
                  .setActivationExpired(null);
        accountMapper.insert(sysAccount);

        // 写入初始密码历史
        recordPasswordHistory(sysAccount.getId(), encryptedPassword);

        // 发布事件
        RegisterEvent event = new RegisterEvent(this, sysAccount);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes login(LoginByPasswordReq loginReq) {
        SysAccount byLoginName = sysAccountBizService.findByLoginName(loginReq.getLoginName())
                                                  .orElseThrow(() -> new BusinessException("账户名或密码错误"));
        return doLogin(byLoginName, loginReq.getPassword());
    }

    @Override
    public boolean activate(String token) {
        SysAccount sysAccount = sysAccountBizService.findByActivationToken(token)
                                                 .orElseThrow(() -> new BusinessException("激活链接错误"));
        if (sysAccount.getActivationExpired().isBefore(LocalDateTime.now())) {
            throw new BusinessException("激活链接失效");
        }

        UpdateChain.of(SysAccount.class)
                   // .from(ACCOUNT)
                   .set(SysAccount::getStatus, 1)
                   .set(SysAccount::getActivationToken, null)
                   .set(SysAccount::getActivationExpired, null)
                   .set(SysAccount::getActivationDate, LocalDateTime.now())
                   .where(SysAccount::getId).eq(sysAccount.getId())
                   .update();

        ActivateEvent event = new ActivateEvent(this, sysAccount);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes loginByEmail(LoginByEmailReq loginReq) {
        SysAccount byEmail = sysAccountBizService.findByEmail(loginReq.getEmail())
                                              .orElseThrow(() -> new BusinessException("邮箱或验证码错误"));
        // FIXME(ruanzh): 邮箱验证码登录尚未实现真实验证码校验逻辑
        //  当前将验证码当成密码做 bcrypt 比较，这是占位实现。
        //  需集成邮件验证码发送+校验流程后替换此逻辑。
        return doLogin(byEmail, loginReq.getCode());
    }

    private LoginRes doLogin(SysAccount sysAccount,
                             String rawPassword) {
        StpUtil.checkDisable(sysAccount.getId()); // 检查封禁

        String ip = ipUtil.getIp();
        
        if (!PasswordUtil.verifyPassword(rawPassword, sysAccount.getPassword())) {
            LoginFailedEvent event = new LoginFailedEvent(this, sysAccount, ip);
            eventPublisher.publishEvent(event);
            throw new PasswordErrorEx();
        }

        if (sysAccount.getStatus() == SysAccountConstant.STATUS_BLOCKED) {
            throw new BusinessException(ErrorCode.USER_BLOCKED);
        }
        
        if (sysAccount.getStatus() == SysAccountConstant.STATUS_INACTIVATE) {
            throw new BusinessException("账户未激活，请先激活账户");
        }

        // 登录成功：补录密码最后修改时间（存量账户回填），并写入本次密码历史
        if (sysAccount.getPwdUpdateTime() == null) {
            sysAccount.setPwdUpdateTime(LocalDateTime.now());
        }
        recordPasswordHistory(sysAccount.getId(), sysAccount.getPassword());

        StpUtil.login(sysAccount.getId());

        // 构建完整的登录账户信息（包含权限）
        LoginAccount loginAccount = permissionLoadService.buildLoginAccount(sysAccount);
        
        // 设置登录时间和IP
        loginAccount.setLastLoginTime(LocalDateTime.now());
        loginAccount.setLastLoginIp(ip);
        
        StpUtil.getSession().set(Constants.LOGIN_USER_KEY, loginAccount);
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();

        // 发送登录成功通知
        LoginEvent event = new LoginEvent(this, sysAccount, ip);
        eventPublisher.publishEvent(event);

        // 返回包含token和用户信息的登录响应
        return new LoginRes(tokenInfo.getTokenValue(), loginAccount);
    }


    /**
     * 修改当前账户密码：校验旧密码 → 强度+历史校验 → 更新并记录历史。
     *
     * @param accountId 账户ID
     * @param req       改密参数（旧密码、新密码）
     */
    @Override
    @org.springframework.transaction.annotation.Transactional
    public void changePassword(UUID accountId, ChangePasswordReq req) {
        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            throw new BusinessException(ErrorCode.USER_NOT_EXIST, "用户不存在");
        }

        // 校验旧密码
        if (!PasswordUtil.verifyPassword(req.getOldPassword(), account.getPassword())) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "原密码不正确");
        }

        // 新密码强度 + 历史校验
        passwordPolicyService.validateNewPassword(accountId, req.getNewPassword());

        // 加密并更新
        String encrypted = PasswordUtil.encryptPassword(req.getNewPassword());
        SysAccount update = new SysAccount();
        update.setId(accountId);
        update.setPassword(encrypted);
        update.setPwdUpdateTime(LocalDateTime.now());
        UpdateChain.of(SysAccount.class)
                // .from(ACCOUNT)
                .set(SysAccount::getPassword, encrypted)
                .set(SysAccount::getPwdUpdateTime, LocalDateTime.now())
                .where(SysAccount::getId).eq(accountId)
                .update();

        // 写入历史并清理超出保留数量的旧记录
        recordPasswordHistory(accountId, encrypted);

        log.info("账户改密成功: accountId={}", accountId);
    }

    /**
     * 重置密码（管理员/找回密码场景）：仅强度校验，不校验旧密码。
     *
     * @param accountId 账户ID
     * @param newPassword 新密码
     */
    @Override
    @org.springframework.transaction.annotation.Transactional
    public void resetPassword(UUID accountId, String newPassword) {
        if (accountId == null) {
            throw new BusinessException("账户ID不能为空");
        }
        // 强度 + 历史校验
        passwordPolicyService.validateNewPassword(accountId, newPassword);

        String encrypted = PasswordUtil.encryptPassword(newPassword);
        UpdateChain.of(SysAccount.class)
                .set(SysAccount::getPassword, encrypted)
                .set(SysAccount::getPwdUpdateTime, LocalDateTime.now())
                .where(SysAccount::getId).eq(accountId)
                .update();

        recordPasswordHistory(accountId, encrypted);
        // 重置密码后强制该账户重新登录
        StpUtil.kickout(accountId);

        log.info("账户密码已重置: accountId={}", accountId);
    }

    /**
     * 当前登录用户的密码是否已过期（需强制改密）。
     */
    @Override
    public boolean isPasswordExpired(UUID accountId) {
        SysAccount account = accountId == null ? null
                : sysAccountService.getById(accountId);
        return passwordPolicyService.isPasswordExpired(account);
    }

    /**
     * 写入一条密码历史，并清理该账户超出保留数量的最旧记录。
     */
    private void recordPasswordHistory(UUID accountId, String encryptedPassword) {
        try {
            SysPasswordHistory history = SysPasswordHistory.builder()
                    .accountId(accountId)
                    .password(encryptedPassword)
                    .build();
            sysPasswordHistoryService.save(history);
            sysPasswordHistoryService.pruneHistory(accountId, passwordPolicyService.getPasswordHistoryCount());
        } catch (Exception e) {
            // 历史记录失败不阻断登录/改密主流程，仅记日志
            log.warn("记录密码历史失败: accountId={}", accountId, e);
        }
    }


    @Override
    public boolean activateByLoginName(String loginName) {
        SysAccount account = sysAccountBizService.findByLoginName(loginName)
                                             .orElseThrow(() -> new BusinessException("用户不存在"));
        
        UpdateChain.of(SysAccount.class)
                   .set(SysAccount::getStatus, SysAccountConstant.STATUS_ACTIVATE)
                   .set(SysAccount::getActivationToken, null)
                   .set(SysAccount::getActivationExpired, null)
                   .where(SysAccount::getId).eq(account.getId())
                   .update();
        
        return true;
    }
    
    @Override
    public java.util.Optional<SysAccount> findByLoginName(String loginName) {
        return sysAccountBizService.findByLoginName(loginName);
    }

}