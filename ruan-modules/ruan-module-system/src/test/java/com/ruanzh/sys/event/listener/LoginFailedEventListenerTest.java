package com.ruanzh.sys.event.listener;

import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.service.SysLoginLogService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * {@link LoginFailedEventListener}：只做失败登录审计日志 + 账号锁定后的封禁邮件；
 * 不再统计 DB 失败次数、也不再执行锁定（锁定由 AuthServiceImpl 同步原子完成）。
 */
@ExtendWith(MockitoExtension.class)
class LoginFailedEventListenerTest {

    @Mock
    private SysLoginLogService sysLoginLogService;
    @Mock
    private EmailService emailService;

    private static SysAccount account() {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setLoginName("alice");
        account.setNickname("Alice");
        account.setEmail("alice@example.com");
        return account;
    }

    private static AppProperties props() {
        AppProperties props = new AppProperties();
        props.setHost("https://api.example.com");
        props.setFrontendUrl("https://app.example.com");
        props.setSupport("support@example.com");
        props.setCompany("RUANZH");
        return props;
    }

    @Test
    void failureBelowThreshold_savesAuditLogOnlyAndNoEmail() {
        LoginFailedEventListener listener =
                new LoginFailedEventListener(sysLoginLogService, emailService, props());
        SysAccount account = account();

        listener.onApplicationEvent(new LoginFailedEvent(this, account, "203.0.113.5"));

        ArgumentCaptor<SysLoginLog> captor = ArgumentCaptor.forClass(SysLoginLog.class);
        verify(sysLoginLogService).save(captor.capture());
        assertEquals(account.getId(), captor.getValue().getAccountId());
        assertEquals("203.0.113.5", captor.getValue().getLoginIp());
        assertEquals(0, captor.getValue().getStatus());
        verify(emailService, never()).sendTemplateEmail(anyString(), anyString(), anyString(), anyMap());
    }

    @Test
    void accountLockedEvent_sendsBlockEmailOnce() {
        LoginFailedEventListener listener =
                new LoginFailedEventListener(sysLoginLogService, emailService, props());
        SysAccount account = account();

        listener.onApplicationEvent(new LoginFailedEvent(this, account, "203.0.113.5", true, 1800L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("账户已被封禁"), eq("templates/email/block.html"), dataCaptor.capture());
        assertEquals("alice", dataCaptor.getValue().get("loginName"));
        assertEquals(30L, dataCaptor.getValue().get("ban_time"));
        // unban_link 指向前端 origin（app.frontend-url），不是后端 API 地址 app.host
        assertEquals("https://app.example.com", dataCaptor.getValue().get("unban_link"));

    }

    @Test
    void accountLockedEvent_unbanLinkUsesFrontendOriginAndStripsTrailingSlash() {
        AppProperties props = props();
        props.setFrontendUrl("https://app.example.com/");
        LoginFailedEventListener listener =
                new LoginFailedEventListener(sysLoginLogService, emailService, props);
        SysAccount account = account();

        listener.onApplicationEvent(new LoginFailedEvent(this, account, "203.0.113.5", true, 1800L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("账户已被封禁"), eq("templates/email/block.html"), dataCaptor.capture());
        assertEquals("https://app.example.com", dataCaptor.getValue().get("unban_link"));
    }
}
