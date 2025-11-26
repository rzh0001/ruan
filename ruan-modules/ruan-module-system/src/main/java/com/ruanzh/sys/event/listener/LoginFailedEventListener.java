package com.ruanzh.sys.event.listener;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.Account;
import com.ruanzh.sys.entity.LoginLog;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.service.AccountService;
import com.ruanzh.sys.service.LoginLogService;
import com.ruanzh.util.DateTimeFormatterUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.ruanzh.sys.AccountConstant.ACCOUNT_BLOCKED_MINUTES;
import static com.ruanzh.sys.AccountConstant.ACCOUNT_PASSWORD_ERROR;

/**
 * 登录失败事件监听器
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class LoginFailedEventListener implements ApplicationListener<LoginFailedEvent> {
    @Resource
    private LoginLogService loginLogService;

    @Resource
    private AccountService accountService;

    @Resource
    private EmailService emailService;

    @Resource
    private AppProperties appProperties;

    @Override
    public void onApplicationEvent(@NonNull LoginFailedEvent event) {
        log.debug("login failed event:{}", event);
        Account account = event.getAccount();
        // 记录登录日志
        LoginLog loginLog = new LoginLog();
        loginLog.setLoginIp(event.getIp())
                .setAccountId(account.getId())
                .setLoginName(account.getLoginName())
                .setLoginTime(LocalDateTime.now())
                .setStatus(0)
        ;
        loginLogService.save(loginLog);

        // 检查密码错误次数
        List<LoginLog> loginLogs = loginLogService.listByAccountId(account.getId(), ACCOUNT_PASSWORD_ERROR);
        int count = 0;
        for (LoginLog loginLog1 : loginLogs) {
            if (loginLog1.getStatus() == 0) {
                count += 1;
            }
        }
        log.debug("account: {} login failed count:{}", account.getId(), count);
        if (count == ACCOUNT_PASSWORD_ERROR) {
            // 次数超限, 封禁
//            accountService.blockAccount(account.getId());
            log.info("account blocked:{}", account.getId());

            // 先踢下线
            StpUtil.kickout(10001);
            // 再封禁账号
            StpUtil.disable(10001, ACCOUNT_BLOCKED_MINUTES * 60);

            // 发送封禁邮件
            Map<String, Object> data = new HashMap<>();
            data.put("nickname", account.getNickname());
            data.put("loginName", account.getLoginName().isEmpty() ? account.getLoginName() : account.getEmail());
            data.put("ban_reason", "密码错误次数超限: ".concat(String.valueOf(ACCOUNT_PASSWORD_ERROR)));
            data.put("ban_time", ACCOUNT_BLOCKED_MINUTES);
            data.put("unban_time", DateTimeFormatterUtil.formatDefault(LocalDateTime.now().plusMinutes(30)));
            data.put("unban_link", appProperties.getHost());
            data.put("support", appProperties.getSupport());
            data.put("company_name", appProperties.getCompany());
            data.put("currentYear", LocalDateTime.now().getYear());

            emailService.sendTemplateEmail(account.getEmail(), "激活成功", "templates/email/block.html", data);
            log.info("email sent:{}", account.getEmail());
        }

    }

}
