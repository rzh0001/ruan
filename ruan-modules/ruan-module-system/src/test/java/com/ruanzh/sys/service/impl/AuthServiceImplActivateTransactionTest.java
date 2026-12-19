package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryConditionBuilder;
import com.mybatisflex.core.update.UpdateChain;
import com.mybatisflex.core.util.LambdaGetter;
import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.AppProperties;
import com.ruanzh.util.PasswordUtil;
import org.springframework.transaction.annotation.Transactional;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.SysAccountConstant;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.ChangePasswordReq;
import com.ruanzh.sys.event.ActivateEvent;
import com.ruanzh.sys.service.PasswordPolicyService;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysPasswordHistoryService;
import com.ruanzh.sys.service.biz.DataScopeMergeService;
import com.ruanzh.sys.service.biz.EmailVerificationCodeService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RandomUtils;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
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

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AuthServiceImpl#activate(String)} 的事务与事件边界：
 * 激活写入在事务内完成，事件只在 afterCommit 发布，不影响失败回滚路径。
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplActivateTransactionTest {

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

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void activate_registersAfterCommitSynchronizationAndDoesNotPublishBeforeCommit() {
        SysAccount account = activeCandidate();
        when(sysAccountBizService.findByActivationToken("token")).thenReturn(Optional.of(account));
        UpdateChain<SysAccount> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            assertTrue(service.activate("token"));

            // 事务提交前绝不能发布激活事件（监听器会发欢迎邮件）
            verify(eventPublisher, never()).publishEvent(any(ActivateEvent.class));

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size(), "激活必须在事务同步器注册 afterCommit 发布");

            synchronizations.get(0).afterCommit();
            ArgumentCaptor<ActivateEvent> captor = ArgumentCaptor.forClass(ActivateEvent.class);
            verify(eventPublisher).publishEvent(captor.capture());
            assertSame(account, captor.getValue().getSysAccount());
        }
    }

    @Test
    void activate_rolledBackTransactionNeverPublishesEvent() {
        SysAccount account = activeCandidate();
        when(sysAccountBizService.findByActivationToken("token")).thenReturn(Optional.of(account));
        UpdateChain<SysAccount> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            service.activate("token");
            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());

            synchronizations.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(eventPublisher, never()).publishEvent(any());
        }
    }

    @Test
    void activate_updateAffectsNoRow_throwsAndPublishesNothing() {
        SysAccount account = activeCandidate();
        when(sysAccountBizService.findByActivationToken("token")).thenReturn(Optional.of(account));
        UpdateChain<SysAccount> chain = mockUpdateChain(false);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            BusinessException ex = assertThrows(BusinessException.class, () -> service.activate("token"));

            assertEquals("激活链接已失效", ex.getMessage());
            assertEquals(0, TransactionSynchronizationManager.getSynchronizations().size(),
                    "更新 0 行时不应注册任何事件发布回调");
            verify(eventPublisher, never()).publishEvent(any());
        }
    }

    @Test
    void activate_publishesImmediatelyWithoutTransactionContext() {
        SysAccount account = activeCandidate();
        when(sysAccountBizService.findByActivationToken("token")).thenReturn(Optional.of(account));
        UpdateChain<SysAccount> chain = mockUpdateChain(true);

        assertFalse(TransactionSynchronizationManager.isSynchronizationActive());
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            service.activate("token");
            verify(eventPublisher).publishEvent(any(ActivateEvent.class));
        }
    }

    @Test
    void activate_tokenLookupIsMarkedInternal() {
        SysAccount account = activeCandidate();
        AtomicBoolean internal = new AtomicBoolean();
        when(sysAccountBizService.findByActivationToken("token")).thenAnswer(inv -> {
            internal.set(SystemContext.isInternalQuery());
            return Optional.of(account);
        });
        UpdateChain<SysAccount> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);
            service.activate("token");
        }

        assertTrue(internal.get(), "匿名激活按 token 查账号必须是显式内部查询");
        assertFalse(SystemContext.isInternalQuery(), "内部标记必须在请求结束后恢复");
    }

    @Test
    void activate_updateRunsUnderInternalContextNotAnonymousDenyAll() {
        // 回归：匿名激活时 UpdateChain.update() 若不在内部查询身份下，
        // 数据权限方言会对 UPDATE 注入 1=0 → 更新 0 行 → 有效 token 也恒抛「激活链接已失效」。
        SysAccount account = activeCandidate();
        when(sysAccountBizService.findByActivationToken("token")).thenReturn(Optional.of(account));
        AtomicBoolean internalDuringUpdate = new AtomicBoolean();
        UpdateChain<SysAccount> chain = mockUpdateChain(true);
        when(chain.update()).thenAnswer(inv -> {
            internalDuringUpdate.set(SystemContext.isInternalQuery());
            return true;
        });

        boolean result;
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);
            result = service.activate("token");
        }

        assertTrue(result);
        assertTrue(internalDuringUpdate.get(), "匿名激活的 UPDATE 必须在内部查询身份下执行，否则会被数据权限注入 1=0");
        assertFalse(SystemContext.isInternalQuery(), "内部标记必须在请求结束后恢复");
    }

    @Test
    void activate_restoresInternalContextWhenUpdateThrows() {
        // 激活失败（抛出）路径也不能把内部标记泄漏到后续请求
        SysAccount account = activeCandidate();
        when(sysAccountBizService.findByActivationToken("token")).thenReturn(Optional.of(account));
        UpdateChain<SysAccount> chain = mockUpdateChain(true);
        when(chain.update()).thenThrow(new RuntimeException("db down"));

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);
            assertThrows(RuntimeException.class, () -> service.activate("token"));
        }

        assertFalse(SystemContext.isInternalQuery(), "异常路径必须恢复内部标记");
    }

    @Test
    void changePassword_passwordHistoryFailurePropagatesAndRollsBackUpdate() {
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setPassword(PasswordUtil.encryptPassword("OldPassw0rd"));
        when(sysAccountService.getById(accountId)).thenReturn(account);

        ChangePasswordReq req = new ChangePasswordReq();
        req.setOldPassword("OldPassw0rd");
        req.setNewPassword("NewPassw0rd");
        when(sysPasswordHistoryService.save(any())).thenThrow(new RuntimeException("history table down"));

        UpdateChain<SysAccount> chain = mockUpdateChain(true);
        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> service.changePassword(accountId, req));

            assertEquals("history table down", ex.getMessage());
            verify(chain).update();
            verify(sysPasswordHistoryService).save(any());
            verify(sysPasswordHistoryService, never()).pruneHistory(any(), any());
            assertEquals(0, TransactionSynchronizationManager.getSynchronizations().size(),
                    "密码历史失败时不应注册任何提交后回调");
        }
    }

    @Test
    void resetPassword_passwordHistoryFailurePropagates() {
        UUID accountId = UUID.randomUUID();
        when(sysPasswordHistoryService.save(any())).thenThrow(new RuntimeException("history table down"));
        UpdateChain<SysAccount> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class);
             MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            assertThrows(RuntimeException.class, () -> service.resetPassword(accountId, "NewPassw0rd"));

            verify(chain).update();
            stp.verify(() -> StpUtil.kickout(accountId), never());
            assertEquals(0, TransactionSynchronizationManager.getSynchronizations().size());
        }
    }

    @Test
    void resetPassword_kickoutIsDeferredToAfterCommit() {
        UUID accountId = UUID.randomUUID();
        UpdateChain<SysAccount> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class);
             MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            updateChain.when(() -> UpdateChain.of(SysAccount.class)).thenReturn(chain);

            service.resetPassword(accountId, "NewPassw0rd");

            stp.verify(() -> StpUtil.kickout(accountId), never());
            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size(), "踢下线必须等事务提交后执行");
            synchronizations.get(0).afterCommit();
            stp.verify(() -> StpUtil.kickout(accountId));
        }
    }

    @Test
    void activate_hasRollbackForExceptionTransactional() throws Exception {
        Method method = AuthServiceImpl.class.getMethod("activate", String.class);
        Transactional tx =
                method.getAnnotation(Transactional.class);
        assertNotNull(tx);
        assertArrayEquals(
                new Class<?>[]{Exception.class}, tx.rollbackFor());
    }

    @Test
    void changePasswordAndResetPassword_haveRollbackForExceptionTransactional() throws Exception {
        for (String name : List.of("changePassword", "resetPassword")) {
            Method method = Arrays.stream(AuthServiceImpl.class.getMethods())
                    .filter(m -> m.getName().equals(name))
                    .findFirst().orElseThrow();
            Transactional tx =
                    method.getAnnotation(Transactional.class);
            assertNotNull(tx, name + " 必须在服务层开启事务");
            assertArrayEquals(
                    new Class<?>[]{Exception.class}, tx.rollbackFor(),
                    name + " 必须对受检异常也回滚，避免历史写入异常留下半状态");
        }
    }

    private SysAccount activeCandidate() {
        SysAccount account = new SysAccount();
        account.setId(UUID.randomUUID());
        account.setStatus(SysAccountConstant.STATUS_INACTIVATE);
        account.setActivationExpired(LocalDateTime.now().plusDays(1));
        return account;
    }

    @SuppressWarnings("unchecked")
    private UpdateChain<SysAccount> mockUpdateChain(boolean updated) {
        UpdateChain<SysAccount> chain = mock(UpdateChain.class);
        // UpdateChain 的 set/where 是链式调用：Mockito 默认返回 null，这里让链式调用自引用
        when(chain.set(any(LambdaGetter.class), any())).thenReturn(chain);
        when(chain.where(any(LambdaGetter.class))).thenAnswer(inv ->
                mockConditionBuilder(chain));
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    @SuppressWarnings("unchecked")
    private static QueryConditionBuilder<UpdateChain<SysAccount>> mockConditionBuilder(
            UpdateChain<SysAccount> chain) {
        QueryConditionBuilder<UpdateChain<SysAccount>> builder =
                mock(QueryConditionBuilder.class);
        when(builder.eq(org.mockito.ArgumentMatchers.any(Object.class))).thenReturn(chain);
        return builder;
    }
}
