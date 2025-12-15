package com.ruanzh.sys.service.impl;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.sys.event.LoginEvent;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.AuthService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.web.exception.PasswordErrorEx;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * AuthServiceImpl 授权服务实现类
 *
 * @author ruanzh
 * @since 1.0
 */

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysAccountService sysAccountService;
    private final AccountMapper accountMapper;
    private final RandomUtils randomUtil;
    private final ApplicationEventPublisher eventPublisher;
    private final IpUtil ipUtil;
    private final PermissionLoadService permissionLoadService;

    @Override
    public boolean register(SysAccount sysAccount) {

        sysAccountService.findByLoginName(sysAccount.getLoginName()).ifPresent(user -> {
            throw new BusinessException("账户名已被使用: {}", sysAccount.getLoginName());
        });
        sysAccountService.findByEmail(sysAccount.getEmail()).ifPresent(user -> {
            throw new BusinessException("邮箱已被使用: {}", sysAccount.getEmail());
        });

        sysAccount.setStatus(SysAccountConstant.STATUS_INACTIVATE)
                  .setAccountType(SysAccountConstant.ACCOUNT_TYPE_USER)
                  .setActivationToken(randomUtil.randomString(64))
                  .setActivationExpired(LocalDateTime.now().plusDays(SysAccountConstant.EXPIRED_DAYS));
        accountMapper.insert(sysAccount);

        // 发布事件
        RegisterEvent event = new RegisterEvent(this, sysAccount);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes login(SysAccount sysAccount) {
        SysAccount byLoginName = sysAccountService.findByLoginName(sysAccount.getLoginName())
                                                  .orElseThrow(() -> new BusinessException("账户名或密码错误1"));
        String pass_hash = PasswordUtil.encryptPassword(sysAccount.getPassword());
        return doLogin(byLoginName, pass_hash);
    }

    @Override
    public boolean activate(String token) {
        SysAccount sysAccount = sysAccountService.findByActivationToken(token)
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
    public LoginRes loginByEmail(SysAccount sysAccount) {
        SysAccount byEmail = sysAccountService.findByEmail(sysAccount.getEmail())
                                              .orElseThrow(() -> new BusinessException("账户名或密码错误1"));
        String pass_hash = PasswordUtil.encryptPassword(sysAccount.getPassword());
        return doLogin(byEmail, pass_hash);
    }

    private LoginRes doLogin(SysAccount sysAccount,
                             String pass_hash) {
        StpUtil.checkDisable(sysAccount.getId()); // 检查封禁

        String ip = ipUtil.getIp();

        // 先做账户校验
        if (sysAccount.getPassword().compareTo(pass_hash) != 0) {
            LoginFailedEvent event = new LoginFailedEvent(this, sysAccount, ip);
            eventPublisher.publishEvent(event);
            throw new PasswordErrorEx();
        }

        if (sysAccount.getStatus() == SysAccountConstant.STATUS_BLOCKED) {
            throw new BusinessException(ErrorCode.USER_BLOCKED);
        }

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

        return new LoginRes(tokenInfo.getTokenName(), tokenInfo.getTokenValue());
    }

}
