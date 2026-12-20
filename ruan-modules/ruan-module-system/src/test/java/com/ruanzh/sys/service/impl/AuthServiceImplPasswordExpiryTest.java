package com.ruanzh.sys.service.impl;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.AppProperties;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.LoginByPasswordReq;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.entity.dto.LoginRes;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.SysAccountService;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录链路对「密码过期强制改密」的接入：过期账户签发受限会话（与首登强制改密同一 mustChangePassword 标记），
 * 未过期/新注册/刚改密/无 pwdUpdateTime 存量账户不误伤。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplPasswordExpiryTest {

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
    @Mock
    private LoginAttemptLimiter loginAttemptLimiter;
    @Mock
    private SaSession session;
    @Mock
    private SaTokenInfo tokenInfo;

    @InjectMocks
    private AuthServiceImpl service;

    private static SysAccount account(LocalDateTime pwdUpdateTime) {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setLoginName("admin");
        account.setStatus(SysAccountConstant.STATUS_ACTIVATE);
        account.setPassword(PasswordUtil.encryptPassword("Passw0rd"));
        account.setPwdUpdateTime(pwdUpdateTime);
        return account;
    }

    /** 模拟真实过期判定：pwdUpdateTime + 90 天 <= now（null 视为未过期）。 */
    private void stubExpiryByDays() {
        when(passwordPolicyService.isPasswordExpired(any(SysAccount.class))).thenAnswer(inv -> {
            SysAccount a = inv.getArgument(0);
            return a.getPwdUpdateTime() != null
                    && a.getPwdUpdateTime().isBefore(LocalDateTime.now().minusDays(90));
        });
    }

    private LoginRes login(SysAccount account) {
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
            LoginRes result = service.login(req);
            stp.verify(() -> StpUtil.login(account.getId()));
            return result;
        }
    }

    @Test
    void expiredPassword_marksSessionAndResponseSoInterceptorBlocksOtherApis() {
        stubExpiryByDays();
        SysAccount expired = account(LocalDateTime.now().minusDays(100));

        LoginRes response = login(expired);

        assertTrue(response.isMustChangePassword(), "密码过期必须要求改密（同一 mustChangePassword 标记）");
        verify(session).set(Constants.MUST_CHANGE_PASSWORD_KEY, Boolean.TRUE);
        verify(passwordPolicyService).isPasswordExpired(expired);
    }

    @Test
    void recentPassword_normalLoginDoesNotForceChange() {
        stubExpiryByDays();
        SysAccount fresh = account(LocalDateTime.now().minusDays(10));

        LoginRes response = login(fresh);

        assertFalse(response.isMustChangePassword());
        verify(session, never()).set(eq(Constants.MUST_CHANGE_PASSWORD_KEY), any());
        verify(passwordPolicyService).isPasswordExpired(fresh);
    }

    @Test
    void justChangedOrResetPassword_pwdUpdateTimeNow_isNotExpired() {
        stubExpiryByDays();
        SysAccount justChanged = account(LocalDateTime.now());

        LoginRes response = login(justChanged);

        assertFalse(response.isMustChangePassword(), "刚改密/刚重置 pwdUpdateTime=now 不得被误判过期");
        verify(session, never()).set(eq(Constants.MUST_CHANGE_PASSWORD_KEY), any());
    }

    @Test
    void legacyAccountWithoutPwdUpdateTime_isBackfilledAndNotExpired() {
        stubExpiryByDays();
        SysAccount legacy = account(null);

        LoginRes response = login(legacy);

        assertFalse(response.isMustChangePassword(), "pwdUpdateTime=null 的存量账户登录时回填为 now，不误判过期");
        verify(session, never()).set(eq(Constants.MUST_CHANGE_PASSWORD_KEY), any());
        ArgumentCaptor<SysAccount> captor = ArgumentCaptor.forClass(SysAccount.class);
        verify(passwordPolicyService).isPasswordExpired(captor.capture());
        assertNotNull(captor.getValue().getPwdUpdateTime(), "回填后交给过期判定，避免 null 被误判");
    }

    @Test
    void expiredPassword_afterChangePasswordFlagCleared_loginAgainNoForce() {
        stubExpiryByDays();
        SysAccount expired = account(LocalDateTime.now().minusDays(100));
        assertTrue(login(expired).isMustChangePassword());

        // 改密后 pwdUpdateTime=now、mustChangePassword=false；再次登录不应再被强制
        expired.setPwdUpdateTime(LocalDateTime.now());
        expired.setMustChangePassword(false);
        LoginRes afterChange = login(expired);
        assertFalse(afterChange.isMustChangePassword(), "改密后过期判定应恢复为不过期");
    }

    @Test
    void expiredAccount_changePasswordClearsForcedFlagAndSessionFlagAfterCommit() {
        UUID accountId = UUID.randomUUID();
        SysAccount expired = account(LocalDateTime.now().minusDays(100));
        expired.setId(accountId);
        expired.setMustChangePassword(true);
        when(sysAccountService.getById(accountId)).thenReturn(expired);

        ChangePasswordReq req = new ChangePasswordReq();
        req.setOldPassword("Passw0rd");
        req.setNewPassword("NewPassw0rd");

        @SuppressWarnings("unchecked")
        UpdateChain<SysAccount> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.util.LambdaGetter.class), any())).thenReturn(chain);
        @SuppressWarnings("unchecked")
        com.mybatisflex.core.query.QueryConditionBuilder<UpdateChain<SysAccount>> builder =
                mock(com.mybatisflex.core.query.QueryConditionBuilder.class);
        when(chain.where(any(com.mybatisflex.core.util.LambdaGetter.class))).thenReturn(builder);
        when(builder.eq(org.mockito.ArgumentMatchers.any(Object.class))).thenReturn(chain);
        when(chain.update()).thenReturn(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class);
             MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            service.changePassword(accountId, req);

            // 改密落库时 mustChangePassword 复位为 false（与密码更新同一链）
            @SuppressWarnings("unchecked")
            ArgumentCaptor<Object> values = ArgumentCaptor.forClass(Object.class);
            verify(chain, times(3)).set(any(com.mybatisflex.core.util.LambdaGetter.class), values.capture());
            assertTrue(values.getAllValues().stream().anyMatch(v -> Boolean.FALSE.equals(v)),
                    "改密必须把 mustChangePassword 复位为 false");
            assertTrue(values.getAllValues().stream().anyMatch(v -> "NewPassw0rd".equals(
                    v) || (v instanceof String s && s.startsWith("$2"))), "必须写入新密码哈希");
            verify(sysPasswordHistoryService).save(any());

            // 会话级强制标记在事务提交后才清除（回滚不误清）
            verify(session, never()).delete(Constants.MUST_CHANGE_PASSWORD_KEY);
            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size(), "清除会话强制标记必须延后到 afterCommit");
            synchronizations.get(0).afterCommit();
            verify(session).delete(Constants.MUST_CHANGE_PASSWORD_KEY);
        } finally {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }
}
