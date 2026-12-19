package com.ruanzh.sys.service.impl;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.event.LoginFailedEvent;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.sys.service.biz.DataScopeMergeService;
import com.ruanzh.sys.service.biz.EmailVerificationCodeService;
import com.ruanzh.sys.service.biz.LoginAttemptLimiter;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import com.ruanzh.web.exception.PasswordErrorEx;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录爆破同步限流集成：doLogin 先检查锁定 → 密码错误 Redis 原子计数 → 达阈值当次同步
 * kickout/disable，异步监听器只做审计日志与邮件，不再负责锁定。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplLoginAttemptTest {

    private static final String IP = "203.0.113.5";

    @Mock
    private SysAccountBizService sysAccountBizService;
    @Mock
    private AccountMapper accountMapper;
    @Mock
    private RandomUtils randomUtil;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private IpUtil ipUtil;
    @Mock
    private PermissionLoadService permissionLoadService;
    @Mock
    private PasswordPolicyService passwordPolicyService;
    @Mock
    private SysPasswordHistoryService sysPasswordHistoryService;
    @Mock
    private DataScopeMergeService dataScopeMergeService;
    @Mock
    private EmailVerificationCodeService emailVerificationCodeService;
    @Mock
    private AppProperties appProperties;
    @Mock
    private LoginAttemptLimiter loginAttemptLimiter;
    @Mock
    private SaSession session;
    @Mock
    private SaTokenInfo tokenInfo;

    @InjectMocks
    private AuthServiceImpl service;

    private static SysAccount account() {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setLoginName("admin");
        account.setStatus(SysAccountConstant.STATUS_ACTIVATE);
        account.setPassword(PasswordUtil.encryptPassword("Passw0rd"));
        return account;
    }

    private static LoginByPasswordReq req(String password) {
        LoginByPasswordReq req = new LoginByPasswordReq();
        req.setLoginName("admin");
        req.setPassword(password);
        return req;
    }

    @Test
    void wrongPassword_lockThresholdReached_kickoutAndDisableSynchronouslyAndFlagEvent() {
        SysAccount account = account();
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(account));
        when(ipUtil.getIp()).thenReturn(IP);
        when(loginAttemptLimiter.recordFailure("admin", IP))
                .thenReturn(new LoginAttemptLimiter.FailureResult(true, true, false, 1800L));

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertThrows(PasswordErrorEx.class, () -> service.login(req("wrong-password")));

            // 锁定在本次请求内同步生效（原实现是 @Async 延迟，本次响应不受限）
            stp.verify(() -> StpUtil.kickout(account.getId()));
            stp.verify(() -> StpUtil.disable(account.getId(), 1800L));
            stp.verify(() -> StpUtil.login(account.getId()), never());
        }

        ArgumentCaptor<LoginFailedEvent> captor = ArgumentCaptor.forClass(LoginFailedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        LoginFailedEvent event = captor.getValue();
        assertTrue(event.isAccountLocked(), "事件需标记账号已锁定，供异步监听器发封禁邮件");
        assertEquals(1800L, event.getLockSeconds());
        assertEquals(IP, event.getIp());
        verify(loginAttemptLimiter).checkLocked("admin", IP);
    }

    @Test
    void wrongPassword_belowThreshold_noDisableAndEventNotLocked() {
        SysAccount account = account();
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(account));
        when(ipUtil.getIp()).thenReturn(IP);
        when(loginAttemptLimiter.recordFailure("admin", IP)).thenReturn(LoginAttemptLimiter.FailureResult.NONE);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertThrows(PasswordErrorEx.class, () -> service.login(req("wrong-password")));
            // 未达阈值：本次密码错误不应触发任何踢下线/封禁/建会话
            stp.verifyNoInteractions();
        }

        ArgumentCaptor<LoginFailedEvent> captor = ArgumentCaptor.forClass(LoginFailedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertFalse(captor.getValue().isAccountLocked());
    }

    @Test
    void lockedAccount_rejectedBeforeAccountLookupAndPasswordCheck() {
        SysAccount account = account();
        when(ipUtil.getIp()).thenReturn(IP);
        doThrow(new BusinessException("登录失败次数过多，请稍后再试"))
                .when(loginAttemptLimiter).checkLocked("admin", IP);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.login(req("Passw0rd")));
            assertTrue(ex.getMessage().contains("登录失败次数过多"));
            stp.verify(() -> StpUtil.login(account.getId()), never());
        }
        // 锁定检查在账号查询之前：对存在/不存在的账号返回同一文案，避免账号枚举 oracle
        verify(sysAccountBizService, never()).findByLoginName(anyString());
        verify(loginAttemptLimiter, never()).recordFailure(anyString(), anyString());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void correctPassword_clearsAccountFailuresAndLogsIn() {
        SysAccount account = account();
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(account));
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(new LoginAccount());
        when(ipUtil.getIp()).thenReturn(IP);
        when(tokenInfo.getTokenValue()).thenReturn("token-value");

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getSession).thenReturn(session);
            stp.when(StpUtil::getTokenInfo).thenReturn(tokenInfo);

            LoginRes result = service.login(req("Passw0rd"));

            assertEquals("token-value", result.getAccessToken());
            stp.verify(() -> StpUtil.login(account.getId()));
        }
        verify(loginAttemptLimiter).clearAccountFailures("admin");
        verify(loginAttemptLimiter, never()).recordFailure(anyString(), anyString());
        verify(eventPublisher, never()).publishEvent(any(LoginFailedEvent.class));
    }

    @Test
    void redisFailure_correctPasswordStillVerifiedAndLogsIn() {
        // 限流器在 Redis 故障时 fail-open：checkLocked 不抛，登录继续走正常密码校验并建立会话，
        // 不会因为 Redis 不可用而 500（这里用 mock 模拟已降级后的 limiter 行为，真实降级由
        // LoginAttemptLimiterTest 的 RedisConnectionFailureException 用例覆盖）。
        SysAccount account = account();
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(account));
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(new LoginAccount());
        when(ipUtil.getIp()).thenReturn(IP);
        when(tokenInfo.getTokenValue()).thenReturn("token-value");
        // checkLocked 无异常返回 = 未锁定

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getSession).thenReturn(session);
            stp.when(StpUtil::getTokenInfo).thenReturn(tokenInfo);

            LoginRes result = service.login(req("Passw0rd"));

            assertEquals("token-value", result.getAccessToken());
            stp.verify(() -> StpUtil.login(account.getId()));
        }
        verify(loginAttemptLimiter).checkLocked("admin", IP);
        verify(loginAttemptLimiter).clearAccountFailures("admin");
    }

    @Test
    void redisFailure_wrongPasswordStillReportsPasswordErrorNot500() {
        // 密码错误时 recordFailure 降级返回 NONE：仍应按正常「密码错误」处理，而不是抛 Redis 异常
        SysAccount account = account();
        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(account));
        when(ipUtil.getIp()).thenReturn(IP);
        when(loginAttemptLimiter.recordFailure("admin", IP)).thenReturn(LoginAttemptLimiter.FailureResult.NONE);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            assertThrows(PasswordErrorEx.class, () -> service.login(req("wrong-password")));
            stp.verify(() -> StpUtil.kickout(account.getId()), never());
            stp.verify(() -> StpUtil.disable(account.getId(), 1800L), never());
        }
    }
}
