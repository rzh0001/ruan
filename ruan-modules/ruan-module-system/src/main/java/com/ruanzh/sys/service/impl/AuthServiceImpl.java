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
import com.ruanzh.sys.entity.dto.UserInfoRes;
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
    public boolean register(RegisterReq registerReq) {

        sysAccountService.findByLoginName(registerReq.getLoginName()).ifPresent(account -> {
            throw new BusinessException("账户名已被使用: {}", registerReq.getLoginName());
        });
        sysAccountService.findByEmail(registerReq.getEmail()).ifPresent(account -> {
            throw new BusinessException("邮箱已被使用: {}", registerReq.getEmail());
        });

        // 将DTO转换为Entity
        SysAccount sysAccount = new SysAccount();
        BeanUtils.copyProperties(registerReq, sysAccount);
        sysAccount.setNickname(registerReq.getNickname());
        
        // 加密密码
        String encryptedPassword = PasswordUtil.encryptPassword(registerReq.getPassword());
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
        SysAccount byLoginName = sysAccountService.findByLoginName(loginReq.getLoginName())
                                                  .orElseThrow(() -> new BusinessException("账户名或密码错误"));
        String pass_hash = PasswordUtil.encryptPassword(loginReq.getPassword());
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
    public LoginRes loginByEmail(LoginByEmailReq loginReq) {
        SysAccount byEmail = sysAccountService.findByEmail(loginReq.getEmail())
                                              .orElseThrow(() -> new BusinessException("邮箱或验证码错误"));
        // 这里应该验证验证码，暂时使用验证码作为密码处理
        String pass_hash = PasswordUtil.encryptPassword(loginReq.getCode());
        return doLogin(byEmail, pass_hash);
    }

    private LoginRes doLogin(SysAccount sysAccount,
                             String pass_hash) {
        StpUtil.checkDisable(sysAccount.getId()); // 检查封禁

        String ip = ipUtil.getIp();

        // 先做账户校验
        System.out.println("=== 密码验证调试信息 ===");
        System.out.println("数据库密码: " + sysAccount.getPassword());
        System.out.println("输入密码加密后: " + pass_hash);
        System.out.println("密码比较结果: " + sysAccount.getPassword().compareTo(pass_hash));
        System.out.println("密码是否相等: " + sysAccount.getPassword().equals(pass_hash));
        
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

        // 构建用户信息响应
        UserInfoRes userInfoRes = buildUserInfoRes(loginAccount);
        
        // 返回包含token和用户信息的登录响应
        return new LoginRes(tokenInfo.getTokenValue(), userInfoRes);
    }

    @Override
    public UserInfoRes buildUserInfoRes(LoginAccount loginAccount) {
        UserInfoRes userInfoRes = new UserInfoRes();
        userInfoRes.setId(loginAccount.getId());
        userInfoRes.setLoginName(loginAccount.getLoginName());
        userInfoRes.setNickname(loginAccount.getNickname());
        userInfoRes.setEmail(loginAccount.getEmail());
        userInfoRes.setAvatar(loginAccount.getAvatar());
        userInfoRes.setLastLoginTime(loginAccount.getLastLoginTime());
        userInfoRes.setLastLoginIp(loginAccount.getLastLoginIp());
        userInfoRes.setDeptId(loginAccount.getDeptId());
        userInfoRes.setDeptName(loginAccount.getDeptName());
        userInfoRes.setPositionId(loginAccount.getPositionId());
        userInfoRes.setPositionName(loginAccount.getPositionName());
        
        // 设置角色和权限列表
        userInfoRes.setRoles(loginAccount.getRoles());
        userInfoRes.setPermissions(loginAccount.getPermissions() != null ? 
            new java.util.ArrayList<>(loginAccount.getPermissions()) : new java.util.ArrayList<>());
        
        return userInfoRes;
    }
    
    @Override
    public boolean activateByLoginName(String loginName) {
        SysAccount account = sysAccountService.findByLoginName(loginName)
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
        return sysAccountService.findByLoginName(loginName);
    }

}
