package com.ruanzh.sys.event.listener;

import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.entity.LoginLog;
import com.ruanzh.sys.event.LoginEvent;
import com.ruanzh.sys.service.AccountService;
import com.ruanzh.sys.service.LoginLogService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 登录成功事件监听器
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class LoginEventListener implements ApplicationListener<LoginEvent> {

    @Resource
    private LoginLogService loginLogService;

    @Resource
    private AccountService accountService;

    @Override
    public void onApplicationEvent(@NonNull LoginEvent event) {
        log.debug("login event: {}", event);

        Account account = event.getAccount();
        // 记录登录日志
        LoginLog loginLog = new LoginLog();
        loginLog.setLoginIp(event.getIp())
                .setAccountId(account.getId())
                .setLoginName(account.getLoginName())
                .setLoginTime(LocalDateTime.now())
                .setStatus(1)
        ;
        loginLogService.save(loginLog);

        // 重置密码错误次数
        // 目前账户表没有设计字段, 先用最近几次的登录日志来判断
    }
}
