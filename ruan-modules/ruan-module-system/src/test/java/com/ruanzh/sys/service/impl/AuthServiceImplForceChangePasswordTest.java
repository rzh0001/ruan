package com.ruanzh.sys.service.impl;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录链路对「首登强制改密」标记的传递：会话标记 + 响应标记。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplForceChangePasswordTest {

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

    @Test
    void mustChangePasswordAccount_marksSessionAndResponse() {
        LoginRes response = login(true);

        assertTrue(response.isMustChangePassword());
        verify(session).set(Constants.MUST_CHANGE_PASSWORD_KEY, Boolean.TRUE);
    }

    @Test
    void normalAccount_doesNotMarkSessionOrResponse() {
        LoginRes response = login(false);

        assertFalse(response.isMustChangePassword());
        verify(session, never()).set(eq(Constants.MUST_CHANGE_PASSWORD_KEY), any());
    }

    @Test
    void anonymousLoginLookupIsExplicitlyMarkedInternal() {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setLoginName("admin");
        account.setStatus(SysAccountConstant.STATUS_ACTIVATE);
        account.setPassword(PasswordUtil.encryptPassword("Passw0rd"));
        AtomicBoolean internalDuringLookup = new AtomicBoolean();
        AtomicBoolean internalDuringScopeLoad = new AtomicBoolean();
        AtomicBoolean authDuringScopeLoad = new AtomicBoolean();
        when(sysAccountBizService.findByLoginName("admin")).thenAnswer(inv -> {
            internalDuringLookup.set(SystemContext.isInternalQuery());
            return Optional.of(account);
        });
        when(permissionLoadService.buildLoginAccount(account)).thenAnswer(inv -> {
            internalDuringScopeLoad.set(SystemContext.isInternalQuery());
            authDuringScopeLoad.set(SystemContext.isAuthentication());
            return new LoginAccount();
        });
        when(ipUtil.getIp()).thenReturn("127.0.0.1");
        when(tokenInfo.getTokenValue()).thenReturn("token-value");

        LoginByPasswordReq req = new LoginByPasswordReq();
        req.setLoginName("admin");
        req.setPassword("Passw0rd");
        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getSession).thenReturn(session);
            stp.when(StpUtil::getTokenInfo).thenReturn(tokenInfo);
            service.login(req);
        }

        assertTrue(internalDuringLookup.get());
        // finishLogin 的 DB 段（buildLoginAccount）迁移到认证上下文（方案 C，比内部查询更收窄：
        // 方言只放行 AUTH_METADATA_TABLES 白名单，业务表仍 1=0），不再借用内部查询标记。
        assertFalse(internalDuringScopeLoad.get(), "buildLoginAccount 不再使用内部查询标记（改用认证上下文）");
        assertTrue(authDuringScopeLoad.get(), "登录态建立前的权限加载必须在认证上下文（callAsAuthentication）内");
        assertFalse(SystemContext.isAuthentication(), "认证上下文必须在请求结束后恢复");
        assertFalse(SystemContext.isInternalQuery(), "内部标记必须在请求结束后恢复");
    }

    private LoginRes login(boolean mustChangePassword) {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setLoginName("admin");
        account.setStatus(SysAccountConstant.STATUS_ACTIVATE);
        account.setPassword(PasswordUtil.encryptPassword("Passw0rd"));
        account.setMustChangePassword(mustChangePassword);

        when(sysAccountBizService.findByLoginName("admin")).thenReturn(Optional.of(account));
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(new LoginAccount());
        when(ipUtil.getIp()).thenReturn("127.0.0.1");
        when(tokenInfo.getTokenValue()).thenReturn("token-value");

        LoginByPasswordReq req = new LoginByPasswordReq();
        req.setLoginName("admin");
        req.setPassword("Passw0rd");

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getSession).thenReturn(session);
            stp.when(StpUtil::getTokenInfo).thenReturn(tokenInfo);
            return service.login(req);
        }
    }
}
