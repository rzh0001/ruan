package com.ruanzh.sys.service.impl;

import cn.dev33.satoken.secure.SaSecureUtil;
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
import com.ruanzh.util.RandomUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * AuthServiceImpl 授权服务实现类
 *
 * @author ruanzh
 * @since 1.0
 */

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    public static final int STATUS_INACTIVATE = 0;
    public static final int ACCOUNT_TYPE = 1;
    private final AccountService accountService;
    private final AccountMapper accountMapper;
    private final RandomUtil randomUtil;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public boolean register(Account account) {

        Optional<Account> byLoginName = accountService.findByLoginName(account.getLoginName());
        if (byLoginName.isPresent()) {
            throw new BusinessException("Login Name Used");
        }

        Optional<Account> byEmail = accountService.findByEmail(account.getEmail());
        if (byEmail.isPresent()) {
            throw new BusinessException("Email Used");
        }
        account.setStatus(STATUS_INACTIVATE);
        account.setAccountType(ACCOUNT_TYPE);
        account.setActivationToken(randomUtil.randomString(64));
        account.setActivationExpired(LocalDateTime.now().plusDays(1));
        accountMapper.insert(account);

        // 发布事件
        RegisterEvent event = new RegisterEvent(this, account);
        eventPublisher.publishEvent(event);
        return true;
    }

    @Override
    public LoginRes login(Account account) {
        String pass_hash = SaSecureUtil.sha256(account.getPassword());


        Account byLoginName = accountService.findByLoginName(account.getLoginName())
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));

        StpUtil.login(account.getLoginName());
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();

        return new LoginRes(tokenInfo.getTokenName(), tokenInfo.getTokenValue());
    }

    @Override
    public boolean activate(String token) {
        Optional<Account> byActivationToken = accountService.findByActivationToken(token);
        if (byActivationToken.isEmpty()) {
            throw new BusinessException("Activation Token Not Found");
        }

        Account account = byActivationToken.get();
        if (account.getActivationExpired().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Activation Token Expired");
        }

        UpdateChain.of(Account.class)
//                .from(ACCOUNT)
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

}
