package com.ruanzh.sys.service.impl;

import com.ruanzh.AppProperties;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.RegisterReq;
import com.ruanzh.sys.event.RegisterEvent;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.sys.service.biz.DataScopeMergeService;
import com.ruanzh.sys.service.biz.EmailVerificationCodeService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AuthServiceImpl#register(RegisterReq)} 的注册激活策略测试：
 * app.register.auto-activate=true 直接激活；false 未激活并带激活令牌与过期时间。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplRegisterTest {

    private static final String ACTIVATION_TOKEN = "test-activation-token-0123456789";

    @Mock
    private SysAccountService sysAccountService;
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

    @InjectMocks
    private AuthServiceImpl service;

    @Test
    void autoActivateTrue_registersActivatedAccountWithoutToken() {
        stubRegisterPreconditions();
        when(appProperties.getRegister()).thenReturn(registerProperties(true));

        service.register(registerReq());

        SysAccount saved = capturedInsertedAccount();
        assertEquals(SysAccountConstant.STATUS_ACTIVATE, saved.getStatus());
        assertEquals(SysAccountConstant.ACCOUNT_TYPE_USER, saved.getAccountType());
        assertNull(saved.getActivationToken());
        assertNull(saved.getActivationExpired());
        verify(randomUtil, never()).randomString(anyInt());

        RegisterEvent event = capturedRegisterEvent();
        assertSame(saved, event.getSysAccount());
        assertNull(event.getSysAccount().getActivationToken());
    }

    @Test
    void autoActivateFalse_registersInactiveAccountWithActivationToken() {
        stubRegisterPreconditions();
        when(appProperties.getRegister()).thenReturn(registerProperties(false));
        when(randomUtil.randomString(64)).thenReturn(ACTIVATION_TOKEN);

        service.register(registerReq());

        SysAccount saved = capturedInsertedAccount();
        assertEquals(SysAccountConstant.STATUS_INACTIVATE, saved.getStatus());
        assertEquals(SysAccountConstant.ACCOUNT_TYPE_USER, saved.getAccountType());
        assertEquals(ACTIVATION_TOKEN, saved.getActivationToken());
        assertNotNull(saved.getActivationExpired());
        // 过期时间应为约 1 天后（EXPIRED_DAYS），而不是空值或随意时间
        assertTrue(saved.getActivationExpired().isAfter(LocalDateTime.now().plusHours(23)));
        assertTrue(saved.getActivationExpired().isBefore(LocalDateTime.now().plusDays(2)));
        verify(randomUtil).randomString(64);

        RegisterEvent event = capturedRegisterEvent();
        assertSame(saved, event.getSysAccount());
        // 监听器正是靠事件里的 token 决定发激活邮件，这里必须非空
        assertEquals(ACTIVATION_TOKEN, event.getSysAccount().getActivationToken());
    }

    @Test
    void passwordHistoryWriteFailure_propagatesSoRegistrationRollsBack() {
        stubRegisterPreconditions();
        when(appProperties.getRegister()).thenReturn(registerProperties(true));
        when(sysPasswordHistoryService.save(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new RuntimeException("history table down"));

        RuntimeException ex = org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class, () -> service.register(registerReq()));

        assertEquals("history table down", ex.getMessage());
        // 历史写失败必须把异常抛给事务，不能吞掉导致「初始密码未记历史」的半状态
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(RegisterEvent.class));
    }

    private void stubRegisterPreconditions() {
        when(passwordPolicyService.isRegisterEnabled()).thenReturn(true);
        when(sysAccountBizService.findByLoginName("newuser")).thenReturn(Optional.empty());
        when(sysAccountBizService.findByEmail("newuser@example.com")).thenReturn(Optional.empty());
    }

    private static AppProperties.Register registerProperties(boolean autoActivate) {
        AppProperties.Register properties = new AppProperties.Register();
        properties.setAutoActivate(autoActivate);
        return properties;
    }

    private static RegisterReq registerReq() {
        RegisterReq req = new RegisterReq();
        req.setLoginName("newuser");
        req.setPassword("Passw0rd");
        req.setEmail("newuser@example.com");
        req.setNickname("新用户");
        return req;
    }

    private SysAccount capturedInsertedAccount() {
        ArgumentCaptor<SysAccount> captor = ArgumentCaptor.forClass(SysAccount.class);
        verify(accountMapper).insert(captor.capture());
        return captor.getValue();
    }

    private RegisterEvent capturedRegisterEvent() {
        ArgumentCaptor<RegisterEvent> captor = ArgumentCaptor.forClass(RegisterEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        return captor.getValue();
    }
}
