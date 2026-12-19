package com.ruanzh.sys.service.biz;

import com.ruanzh.message.email.EmailService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.SecureRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 邮箱验证码服务单元测试。
 *
 * <p>覆盖验证码生成、发送频率限制、Redis 不可用快速失败、
 * 邮件失败回滚、一次性校验与错误码不泄露等场景。</p>
 */
@ExtendWith(MockitoExtension.class)
class EmailVerificationCodeServiceTest {

    private static final String EMAIL = "user@example.com";
    private static final String CODE_KEY = "email:code:" + EMAIL;
    private static final String LIMIT_KEY = "email:code:limit:" + EMAIL;

    @Mock
    private RedisUtil redisUtil;
    @Mock
    private EmailService emailService;
    @Mock
    private IpUtil ipUtil;
    @Mock
    private SecureRandom secureRandom;

    private EmailVerificationCodeService service;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationCodeService(redisUtil, emailService, secureRandom);
        // 新增的暴力破解计数器默认返回 0，避免干扰只关注验证码键的既有用例。
        lenient().when(redisUtil.get(contains("email:verify:attempts:"))).thenReturn(null);
    }

    @Test
    void generateCode_alwaysSixDigits() {
        when(secureRandom.nextInt(1_000_000)).thenReturn(42, 999_999, 0);
        assertEquals("000042", service.generateCode());
        assertEquals("999999", service.generateCode());
        assertEquals("000000", service.generateCode());
    }

    @Test
    void sendCode_storesCodeWithTtlAndSendsEmail() {
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.setIfAbsent(LIMIT_KEY, "1", EmailVerificationCodeService.RATE_LIMIT_SECONDS))
                .thenReturn(true);
        when(redisUtil.set(eq(CODE_KEY), eq("123456"), eq(EmailVerificationCodeService.CODE_TTL_SECONDS)))
                .thenReturn(true);
        when(secureRandom.nextInt(1_000_000)).thenReturn(123_456);

        service.sendCode("  " + EMAIL + "  ");

        verify(redisUtil).setIfAbsent(LIMIT_KEY, "1", 60L);
        verify(redisUtil).set(CODE_KEY, "123456", 300L);
        verify(emailService).sendTextEmail(eq(EMAIL), contains("验证码"), contains("123456"));
    }

    @Test
    void sendCode_rateLimited_throwsAndSkipsEmail() {
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.setIfAbsent(LIMIT_KEY, "1", 60L)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.sendCode(EMAIL));
        assertTrue(ex.getMessage().contains("频繁"));
        verify(redisUtil, never()).set(eq(CODE_KEY), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyLong());
        verifyNoInteractions(emailService);
    }

    @Test
    void sendCode_ipRateLimited_throwsAndSkipsEmail() {
        when(redisUtil.isAvailable()).thenReturn(true);
        when(ipUtil.getIp()).thenReturn("203.0.113.10");
        String ipKey = "email:code:ip:203.0.113.10";
        when(redisUtil.increment(ipKey, 1L))
                .thenReturn((long) EmailVerificationCodeService.MAX_SENDS_PER_IP + 1);

        EmailVerificationCodeService ipService =
                new EmailVerificationCodeService(redisUtil, emailService, secureRandom, ipUtil);
        BusinessException ex = assertThrows(BusinessException.class, () -> ipService.sendCode(EMAIL));
        assertTrue(ex.getMessage().contains("频繁"));
        verify(redisUtil, never()).setIfAbsent(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyLong());
        verifyNoInteractions(emailService);
    }

    @Test
    void sendCode_forgedXffFromUntrustedPeer_doesNotBypassIpRateLimit() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.10");
        request.addHeader("X-Forwarded-For", "1.2.3.4"); // 攻击者伪造
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            IpUtil realIpUtil = new IpUtil(); // 无可信代理：必须以 remoteAddr 为准
            EmailVerificationCodeService ipService = new EmailVerificationCodeService(
                    redisUtil, emailService, secureRandom, realIpUtil);
            when(redisUtil.isAvailable()).thenReturn(true);
            String realIpKey = "email:code:ip:203.0.113.10";
            when(redisUtil.increment(realIpKey, 1L))
                    .thenReturn((long) EmailVerificationCodeService.MAX_SENDS_PER_IP + 1);

            BusinessException ex = assertThrows(BusinessException.class, () -> ipService.sendCode(EMAIL));
            assertTrue(ex.getMessage().contains("频繁"));
            verify(redisUtil).increment(realIpKey, 1L);
            verify(redisUtil, never()).increment("email:code:ip:1.2.3.4", 1L);
            verify(redisUtil, never()).setIfAbsent(org.mockito.ArgumentMatchers.anyString(),
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyLong());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void sendCode_trustedProxyWithSpoofedLeftmostXff_bucketsByRealClientAtRight() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1"); // 可信反向代理
        request.addHeader("X-Forwarded-For", "1.2.3.4, 203.0.113.10"); // 左为伪造，右为代理追加的真实客户端
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            IpUtil proxyAware = new IpUtil(java.util.List.of("10.0.0.1"));
            EmailVerificationCodeService ipService = new EmailVerificationCodeService(
                    redisUtil, emailService, secureRandom, proxyAware);
            when(redisUtil.isAvailable()).thenReturn(true);
            String realIpKey = "email:code:ip:203.0.113.10";
            when(redisUtil.increment(realIpKey, 1L))
                    .thenReturn((long) EmailVerificationCodeService.MAX_SENDS_PER_IP + 1);

            BusinessException ex = assertThrows(BusinessException.class, () -> ipService.sendCode(EMAIL));
            assertTrue(ex.getMessage().contains("频繁"));
            verify(redisUtil).increment(realIpKey, 1L);
            verify(redisUtil, never()).increment("email:code:ip:1.2.3.4", 1L);
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void sendCode_redisUnavailable_throwsFast() {
        when(redisUtil.isAvailable()).thenReturn(false);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.sendCode(EMAIL));
        assertTrue(ex.getMessage().contains("不可用"));
        verify(redisUtil, never()).setIfAbsent(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyLong());
        verifyNoInteractions(emailService);
    }

    @Test
    void sendCode_storeFailure_rollsBackSentinel() {
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.setIfAbsent(LIMIT_KEY, "1", 60L)).thenReturn(true);
        when(redisUtil.set(eq(CODE_KEY), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(false);

        assertThrows(BusinessException.class, () -> service.sendCode(EMAIL));
        verify(redisUtil).delete(CODE_KEY);
        verify(redisUtil).delete(LIMIT_KEY);
        verifyNoInteractions(emailService);
    }

    @Test
    void sendCode_emailFailure_rollsBackKeys() {
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.setIfAbsent(LIMIT_KEY, "1", 60L)).thenReturn(true);
        when(redisUtil.set(eq(CODE_KEY), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(true);
        org.mockito.Mockito.doThrow(new RuntimeException("SMTP down"))
                .when(emailService).sendTextEmail(eq(EMAIL), org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());

        assertThrows(RuntimeException.class, () -> service.sendCode(EMAIL));
        verify(redisUtil).delete(CODE_KEY);
        verify(redisUtil).delete(LIMIT_KEY);
    }

    @Test
    void verifyCode_success_deletesCodeImmediately() {
        when(redisUtil.get(CODE_KEY)).thenReturn("123456");

        service.verifyCode(EMAIL, "  123456  ");

        verify(redisUtil).delete(CODE_KEY);
    }

    @Test
    void verifyCode_wrongCode_throwsAndKeepsCode() {
        when(redisUtil.get(CODE_KEY)).thenReturn("123456");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.verifyCode(EMAIL, "654321"));
        assertTrue(ex.getMessage().contains("邮箱或验证码错误"));
        verify(redisUtil, never()).delete(CODE_KEY);
    }

    @Test
    void verifyCode_missingOrExpiredCode_throws() {
        when(redisUtil.get(CODE_KEY)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.verifyCode(EMAIL, "123456"));
        assertTrue(ex.getMessage().contains("邮箱或验证码错误"));
        verify(redisUtil, never()).delete(CODE_KEY);
    }

    @Test
    void verifyCode_blankInput_throwsBeforeRedisLookup() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.verifyCode(EMAIL, "   "));
        assertTrue(ex.getMessage().contains("邮箱或验证码错误"));
        verify(redisUtil, never()).get(org.mockito.ArgumentMatchers.anyString());
    }
}
