package com.ruanzh.sys.event.listener;

import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * {@link ActivateEventListener}：激活成功欢迎邮件的登录入口指向前端 origin（app.frontend-url），
 * 模板占位符名为 {@code loginUrl}。
 */
@ExtendWith(MockitoExtension.class)
class ActivateEventListenerTest {

    @Mock
    private EmailService emailService;
    @Mock
    private RandomUtils randomUtil;

    private ActivateEventListener listener(String frontendUrl, String backendHost) {
        AppProperties props = new AppProperties();
        props.setHost(backendHost);
        props.setFrontendUrl(frontendUrl);
        ActivateEventListener listener = new ActivateEventListener();
        ReflectionTestUtils.setField(listener, "emailService", emailService);
        ReflectionTestUtils.setField(listener, "appProperties", props);
        ReflectionTestUtils.setField(listener, "randomUtil", randomUtil);
        return listener;
    }

    private static SysAccount account() {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setNickname("Alice");
        account.setLoginName("alice");
        account.setEmail("alice@example.com");
        return account;
    }

    @Test
    void welcomeEmail_loginUrlPointsToFrontendOriginNotBackendHost() {
        SysAccount account = account();

        listener("http://localhost:3000", "http://127.0.0.1:8000")
                .onApplicationEvent(new ActivateEvent(this, account));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("激活成功"), eq("templates/email/welcome.html"), dataCaptor.capture());
        assertEquals("http://localhost:3000", dataCaptor.getValue().get("loginUrl"));
        assertEquals("Alice", dataCaptor.getValue().get("nickname"));
        assertEquals("alice", dataCaptor.getValue().get("loginName"));
    }

    @Test
    void welcomeEmail_stripsTrailingSlashFromFrontendUrl() {
        SysAccount account = account();

        listener("http://localhost:3000/", "http://127.0.0.1:8000")
                .onApplicationEvent(new ActivateEvent(this, account));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("激活成功"), eq("templates/email/welcome.html"), dataCaptor.capture());
        assertEquals("http://localhost:3000", dataCaptor.getValue().get("loginUrl"));
    }
}
