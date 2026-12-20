package com.ruanzh.sys.event.listener;

import com.ruanzh.AppProperties;
import com.ruanzh.message.email.EmailService;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.event.RegisterEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * {@link RegisterEventListener}：注册事件发送激活邮件，链接指向<b>前端激活页</b>
 * {@code /activate/{token}}，而非后端 API {@code /api/auth/activate/{token}}。
 */
@ExtendWith(MockitoExtension.class)
class RegisterEventListenerTest {

    @Mock
    private EmailService emailService;

    private RegisterEventListener listener() {
        AppProperties props = new AppProperties();
        props.setHost("https://app.example.com");
        props.setFrontendUrl("https://app.example.com");
        RegisterEventListener listener = new RegisterEventListener();
        ReflectionTestUtils.setField(listener, "emailService", emailService);
        ReflectionTestUtils.setField(listener, "appProperties", props);
        return listener;
    }

    /** 显式指定 app.frontend-url（前端 origin）与 app.host（后端地址）不同，验证链接取前端 origin。 */
    private RegisterEventListener listener(String frontendUrl, String backendHost) {
        AppProperties props = new AppProperties();
        props.setHost(backendHost);
        props.setFrontendUrl(frontendUrl);
        RegisterEventListener listener = new RegisterEventListener();
        ReflectionTestUtils.setField(listener, "emailService", emailService);
        ReflectionTestUtils.setField(listener, "appProperties", props);
        return listener;
    }

    private static SysAccount account(String activationToken) {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setNickname("Alice");
        account.setLoginName("alice");
        account.setEmail("alice@example.com");
        account.setActivationToken(activationToken);
        account.setActivationExpired(LocalDateTime.now().plusHours(24));
        return account;
    }

    @Test
    void activationUrl_pointsToFrontendActivatePage() {
        SysAccount account = account("tok-123");

        listener().onApplicationEvent(new RegisterEvent(this, account));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("激活账户"), eq("templates/email/activation.html"), dataCaptor.capture());
        String url = String.valueOf(dataCaptor.getValue().get("activationUrl"));
        assertEquals("https://app.example.com/activate/tok-123", url);
        assertFalse(url.contains("/api/auth/activate"), "邮件链接不得指向后端 API（否则用户看到原始 JSON）");
        assertEquals("Alice", dataCaptor.getValue().get("nickname"));
        assertEquals("alice", dataCaptor.getValue().get("accountName"));
    }

    @Test
    void activationUrl_usesFrontendOriginNotBackendHost() {
        // dev 场景：app.host 是后端地址（8000），app.frontend-url 是前端 origin（3000）
        SysAccount account = account("tok-123");

        listener("http://localhost:3000", "http://127.0.0.1:8000").onApplicationEvent(new RegisterEvent(this, account));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("激活账户"), eq("templates/email/activation.html"), dataCaptor.capture());
        assertEquals("http://localhost:3000/activate/tok-123", dataCaptor.getValue().get("activationUrl"));
    }

    @Test
    void activationUrl_stripsTrailingSlashFromFrontendUrl() {
        SysAccount account = account("tok-9");

        listener("http://localhost:3000/", "http://127.0.0.1:8000")
                .onApplicationEvent(new RegisterEvent(this, account));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("激活账户"), eq("templates/email/activation.html"), dataCaptor.capture());
        assertEquals("http://localhost:3000/activate/tok-9", dataCaptor.getValue().get("activationUrl"));
    }

    @Test
    void missingActivationToken_skipsEmail() {
        listener().onApplicationEvent(new RegisterEvent(this, account(null)));

        verify(emailService, never()).sendTemplateEmail(anyString(), anyString(), anyString(), anyMap());
    }

    @Test
    void missingFrontendUrl_fallsBackToHostAndStillSkipsWhenBlank() {
        SysAccount account = account("tok-1");

        // frontend-url 未配置：回退 app.host（保持旧部署兼容）
        RegisterEventListener fallback = new RegisterEventListener();
        AppProperties props = new AppProperties();
        props.setHost("https://legacy.example.com");
        ReflectionTestUtils.setField(fallback, "emailService", emailService);
        ReflectionTestUtils.setField(fallback, "appProperties", props);
        fallback.onApplicationEvent(new RegisterEvent(this, account));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> dataCaptor = ArgumentCaptor.forClass(Map.class);
        verify(emailService).sendTemplateEmail(
                eq("alice@example.com"), eq("激活账户"), eq("templates/email/activation.html"), dataCaptor.capture());
        assertEquals("https://legacy.example.com/activate/tok-1", dataCaptor.getValue().get("activationUrl"));
    }
}
