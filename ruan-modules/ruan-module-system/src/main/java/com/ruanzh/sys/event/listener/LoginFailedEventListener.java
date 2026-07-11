package com.ruanzh.sys.event.listener;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.SysLoginLogService;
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

import static com.ruanzh.sys.SysAccountConstant.ACCOUNT_BLOCKED_MINUTES;
import static com.ruanzh.sys.SysAccountConstant.ACCOUNT_PASSWORD_ERROR;
import org.springframework.scheduling.annotation.Async;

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
    private SysLoginLogService sysLoginLogService;

    @Resource
    private SysAccountService sysAccountService;
    
    @Resource
    private SysAccountBizService sysAccountBizService;

    @Resource
    private EmailService emailService;

    @Resource
    private AppProperties appProperties;

    @Async
    @Override
    public void onApplicationEvent(@NonNull LoginFailedEvent event) {
        try {
        log.debug("login failed event:{}", event);
        SysAccount sysAccount = event.getSysAccount();
        // 记录登录日志
        SysLoginLog sysLoginLog = new SysLoginLog();
        sysLoginLog.setLoginIp(event.getIp())
                   .setAccountId(sysAccount.getId())
                   .setLoginName(sysAccount.getLoginName())
                   .setLoginTime(LocalDateTime.now())
                   .setStatus(0)
        ;
        sysLoginLogService.save(sysLoginLog);

        // 检查密码错误次数
        List<SysLoginLog> sysLoginLogs = sysLoginLogService.listByAccountId(sysAccount.getId(), ACCOUNT_PASSWORD_ERROR);
        int count = 0;
        for (SysLoginLog sysLoginLog1 : sysLoginLogs) {
            if (sysLoginLog1.getStatus() == 0) {
                count += 1;
            }
        }
        log.debug("account: {} login failed count:{}", sysAccount.getId(), count);
        if (count == ACCOUNT_PASSWORD_ERROR) {
            // 次数超限, 封禁
//            accountService.blockAccount(account.getId());
            log.info("account blocked:{}", sysAccount.getId());

            // 先踢下线
            StpUtil.kickout(sysAccount.getId());
            // 再封禁账号
            StpUtil.disable(sysAccount.getId(), ACCOUNT_BLOCKED_MINUTES * 60);

            // 发送封禁邮件
            Map<String, Object> data = new HashMap<>();
            data.put("nickname", sysAccount.getNickname());
            String loginName = (sysAccount.getLoginName() != null && !sysAccount.getLoginName().isEmpty()) ? sysAccount.getLoginName() : sysAccount.getEmail();
            data.put("loginName", loginName);
            data.put("ban_reason", "密码错误次数超限: ".concat(String.valueOf(ACCOUNT_PASSWORD_ERROR)));
            data.put("ban_time", ACCOUNT_BLOCKED_MINUTES);
            data.put("unban_time", DateTimeFormatterUtil.formatDefault(LocalDateTime.now().plusMinutes(ACCOUNT_BLOCKED_MINUTES)));
            data.put("unban_link", appProperties.getHost());
            data.put("support", appProperties.getSupport());
            data.put("company_name", appProperties.getCompany());
            data.put("currentYear", LocalDateTime.now().getYear());

            emailService.sendTemplateEmail(sysAccount.getEmail(), "账户已被封禁", "templates/email/block.html", data);
            log.info("email sent:{}", sysAccount.getEmail());
        }

        } catch (Exception e) {
            log.error("登录失败事件处理异常: accountId={}", event.getSysAccount().getId(), e);
        }
    }

}
