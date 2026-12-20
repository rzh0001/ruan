package com.ruanzh.sys.event.listener;

import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.service.SysLoginLogService;
import com.ruanzh.util.DateTimeFormatterUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 登录失败事件监听器（旁路：登录日志审计 + 账号锁定通知邮件）。
 *
 * <p><b>注意：</b>失败计数与账号/IP 锁定已改为在 {@code AuthServiceImpl.doLogin} 中通过
 * {@code LoginAttemptLimiter} 同步原子执行（Redis INCR + SET NX），本监听器<b>不再</b>统计登录日志、
 * 也不再执行 kickout/disable——避免异步延迟导致「本次响应不受限、并发窗口内仍可爆破」。
 * 这里只做两件不阻塞主流程的旁路事情：</p>
 * <ol>
 *     <li>落一条失败登录日志（审计）；</li>
 *     <li>当事件标记本次失败触发了账号锁定时，异步发送封禁通知邮件。</li>
 * </ol>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginFailedEventListener implements ApplicationListener<LoginFailedEvent> {

    private final SysLoginLogService sysLoginLogService;
    private final EmailService emailService;
    private final AppProperties appProperties;

    @Async
    @Override
    public void onApplicationEvent(@NonNull LoginFailedEvent event) {
        try {
            log.debug("login failed event:{}", event);
            SysAccount sysAccount = event.getSysAccount();
            // 记录登录日志（审计）
            SysLoginLog sysLoginLog = new SysLoginLog();
            sysLoginLog.setLoginIp(event.getIp())
                       .setAccountId(sysAccount.getId())
                       .setLoginName(sysAccount.getLoginName())
                       .setLoginTime(LocalDateTime.now())
                       .setStatus(0);
            sysLoginLogService.save(sysLoginLog);

            if (event.isAccountLocked()) {
                sendAccountLockedEmail(sysAccount, event.getLockSeconds());
            }
        } catch (Exception e) {
            log.error("登录失败事件处理异常: accountId={}", event.getSysAccount().getId(), e);
        }
    }

    /** 账号达到失败阈值被锁定时发送封禁通知邮件（异步旁路，失败只记录不抛出）。 */
    private void sendAccountLockedEmail(SysAccount sysAccount, long lockSeconds) {
        try {
            long lockMinutes = Math.max(1, lockSeconds / 60);
            Map<String, Object> data = new HashMap<>();
            data.put("nickname", sysAccount.getNickname());
            String loginName = (sysAccount.getLoginName() != null && !sysAccount.getLoginName().isEmpty())
                    ? sysAccount.getLoginName() : sysAccount.getEmail();
            data.put("loginName", loginName);
            data.put("ban_reason", "登录失败次数超限");
            data.put("ban_time", lockMinutes);
            data.put("unban_time", DateTimeFormatterUtil.formatDefault(LocalDateTime.now().plusMinutes(lockMinutes)));
            // 解封后入口指向前端 origin（app.frontend-url），不是后端 API 地址 app.host
            String frontendUrl = appProperties.getFrontendUrlNoTrailingSlash();
            if (frontendUrl == null || frontendUrl.isBlank()) {
                log.warn("app.frontend-url 未配置，跳过发送账号锁定通知邮件. accountId={}", sysAccount.getId());
                return;
            }
            data.put("unban_link", frontendUrl);
            data.put("support", appProperties.getSupport());
            data.put("company_name", appProperties.getCompany());
            data.put("currentYear", LocalDateTime.now().getYear());

            emailService.sendTemplateEmail(sysAccount.getEmail(), "账户已被封禁", "templates/email/block.html", data);
            log.info("account locked email sent:{}", sysAccount.getEmail());
        } catch (Exception e) {
            log.error("账号锁定通知邮件发送失败: accountId={}", sysAccount.getId(), e);
        }
    }
}
