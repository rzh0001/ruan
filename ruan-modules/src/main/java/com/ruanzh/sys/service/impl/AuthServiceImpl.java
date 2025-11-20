package com.ruanzh.sys.service.impl;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.sys.service.AccountService;
import com.ruanzh.sys.service.AuthService;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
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

    public static final int STATUS_LOCKED = -1;
    public static final int STATUS_INACTIVATE = 0;
    public static final int STATUS_ACTIVATE = 1;

    public static final int ACCOUNT_TYPE_USER = 1;

    // 激活链接有效时间: /天
    public static final int EXPIRED_DAYS = 1;

    private final AccountService accountService;
    private final AccountMapper accountMapper;
    private final RandomUtil randomUtil;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public boolean register(Account account) {

        accountService.findByLoginName(account.getLoginName()).ifPresent(user -> {
            throw new BusinessException("账户名已被使用: {}", account.getLoginName());
        });
        accountService.findByEmail(account.getEmail()).ifPresent(user -> {
            throw new BusinessException("邮箱已被使用: {}", account.getEmail());
        });

        account.setStatus(STATUS_INACTIVATE)
               .setAccountType(ACCOUNT_TYPE_USER)
               .setActivationToken(randomUtil.randomString(64))
               .setActivationExpired(LocalDateTime.now().plusDays(EXPIRED_DAYS));
        accountMapper.insert(account);

        // 发布事件
        RegisterEvent event = new RegisterEvent(this, account);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes login(Account account) {
        Account byLoginName = accountService.findByLoginName(account.getLoginName())
                                            .orElseThrow(() -> new BusinessException("账户名或密码错误1"));
        String pass_hash = PasswordUtil.encryptPassword(account.getPassword());
        return doLogin(byLoginName, pass_hash);
    }

    @Override
    public boolean activate(String token) {
        Account account = accountService.findByActivationToken(token).orElseThrow(() -> new BusinessException("激活链接错误"));
        if (account.getActivationExpired().isBefore(LocalDateTime.now())) {
            throw new BusinessException("激活链接失效");
        }

        UpdateChain.of(Account.class)
                   //    .from(ACCOUNT)
                   .set(Account::getStatus, 1)
                   .set(Account::getActivationToken, null)
                   .set(Account::getActivationExpired, null)
                   .set(Account::getActivationDate, LocalDateTime.now())
                   .where(Account::getId).eq(account.getId())
                   .update();

        ActivateEvent event = new ActivateEvent(this, account);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes loginByEmail(Account account) {
        Account byEmail = accountService.findByEmail(account.getEmail()).orElseThrow(() -> new BusinessException("账户名或密码错误1"));
        String pass_hash = PasswordUtil.encryptPassword(account.getPassword());
        return doLogin(byEmail, pass_hash);
    }

    private static LoginRes doLogin(Account account,
                                    String pass_hash) {
        // 先做账户校验
        if (account.getPassword().compareTo(pass_hash) != 0) {
            throw new BusinessException("用户名或密码错误2: {}", account.getLoginName());
        }

        if (account.getStatus() == STATUS_LOCKED) {
            throw new BusinessException("用户已被禁用: {}", account.getLoginName());
        }

        StpUtil.login(account.getLoginName());
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();

        return new LoginRes(tokenInfo.getTokenName(), tokenInfo.getTokenValue());
    }

}
