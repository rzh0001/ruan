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
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.web.exception.PasswordErrorEx;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Override
    public boolean register(RegisterReq registerReq) {

        sysAccountBizService.findByLoginName(registerReq.getLoginName()).ifPresent(account -> {
            throw new BusinessException("账户名已被使用: {}", registerReq.getLoginName());
        });
        sysAccountBizService.findByEmail(registerReq.getEmail()).ifPresent(account -> {
            throw new BusinessException("邮箱已被使用: {}", registerReq.getEmail());
        });

        // 将DTO转换为Entity
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(registerReq, sysAccount);
        sysAccount.setNickname(registerReq.getNickname());
        
        // 加密密码
        String encryptedPassword = PasswordUtil.encryptPassword(registerReq.getPassword());
        log.debug(encryptedPassword);
        sysAccount.setPassword(encryptedPassword);
        
        // 直接设置为激活状态，用于测试
        sysAccount.setStatus(SysAccountConstant.STATUS_ACTIVATE)
                  .setAccountType(SysAccountConstant.ACCOUNT_TYPE_USER)
                  .setActivationToken(null)
                  .setActivationExpired(null);
        accountMapper.insert(sysAccount);

        // 发布事件
        RegisterEvent event = new RegisterEvent(this, sysAccount);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes login(LoginByPasswordReq loginReq) {
        SysAccount byLoginName = sysAccountBizService.findByLoginName(loginReq.getLoginName())
                                                  .orElseThrow(() -> new BusinessException("账户名或密码错误"));
        String pass_hash = PasswordUtil.encryptPassword(loginReq.getPassword());log.debug(pass_hash);
        return doLogin(byLoginName, pass_hash);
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
        // 这里应该验证验证码，暂时使用验证码作为密码处理
        String pass_hash = PasswordUtil.encryptPassword(loginReq.getCode());
        return doLogin(byEmail, pass_hash);
    }

    private LoginRes doLogin(SysAccount sysAccount,
                             String pass_hash) {
        StpUtil.checkDisable(sysAccount.getId()); // 检查封禁

        String ip = ipUtil.getIp();
        
        if (sysAccount.getPassword().compareTo(pass_hash) != 0) {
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