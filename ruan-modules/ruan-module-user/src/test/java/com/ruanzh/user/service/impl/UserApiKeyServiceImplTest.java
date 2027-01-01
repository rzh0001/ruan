package com.ruanzh.user.service.impl;

import com.ruanzh.user.service.biz.UserApiKeyPermissionBizService;

import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyInterceptor;
import com.ruanzh.auth.apikey.ApiKeySigner;
import com.ruanzh.user.dao.UserApiKeyMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.user.entity.dto.UserApiKeyCreateDto;
import com.ruanzh.user.entity.vo.UserApiKeyCreatedVO;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * API Key 生命周期（§5 / 设计决策 E）：创建（secret 仅一次、只存 hash、key 格式、绑定账号校验）、
 * 吊销（revoked=1 + 黑名单）、轮换（新建一行 + 旧行立即吊销）、改 scope、删除标记（不逻辑删）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserApiKeyServiceImplTest {

    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private UserApiKeyPermissionBizService permissionBizService;
    @Mock
    private UserApiKeyMapper mapper;

    private UserApiKeyServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserApiKeyServiceImpl(sysAccountService, redisUtil, permissionBizService);
        ReflectionTestUtils.setField(service, "mapper", mapper);
        when(redisUtil.set(anyString(), any())).thenReturn(true);
        when(redisUtil.set(anyString(), any(), anyLong())).thenReturn(true);
        when(redisUtil.deleteOrThrow(anyString())).thenReturn(true);
        when(redisUtil.incrementOrThrow(anyString(), anyLong())).thenReturn(1L);
        // 默认登录上下文：普通用户（自管归属当前登录账户）
        loginAs(UUID.randomUUID());
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        LoginAccountContext.clear();
    }

    /** 绑定当前登录账户（登录上下文：create/page 归属、rotate 归属都取此处）。 */
    private static void loginAs(UUID accountId) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    private static void logout() {
        LoginAccountContext.clear();
    }

    private static String accountGenKey(UUID accountId) {
        return com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId;
    }

    private static String metaCacheKey(String apiKeyPublic) {
        return com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX
                + ApiKeySigner.sha256Hex(apiKeyPublic.getBytes(StandardCharsets.UTF_8));
    }

    /** 模拟 @Transactional 的代理边界：同步器存在时返回已注册的 synchronizations。 */
    private static List<TransactionSynchronization> clearAndGetSynchronizations() {
        List<TransactionSynchronization> copy =
                new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
        TransactionSynchronizationManager.clearSynchronization();
        return copy;
    }

    @SuppressWarnings("unchecked")
    private static UpdateChain<UserApiKey> mockUpdateChain(boolean updated) {
        UpdateChain<UserApiKey> chain = mock(UpdateChain.class);
        when(chain.set(any(com.mybatisflex.core.query.QueryColumn.class), any())).thenReturn(chain);
        when(chain.where(any(com.mybatisflex.core.query.QueryCondition.class))).thenReturn(chain);
        when(chain.and(any(com.mybatisflex.core.query.QueryCondition.class))).thenReturn(chain);
        when(chain.update()).thenReturn(updated);
        return chain;
    }

    private SysAccount activeAccount(UUID id) {
        SysAccount account = new SysAccount();
        account.setId(id);
        account.setLoginName("agent");
        account.setStatus(1);
        return account;
    }

    private UserApiKey existingKey(UUID id, UUID accountId, String pk, int revoked) {
        // 当前登录账户 = key 的归属账户（自管：越权 id 会被 provider/防御纵深过滤掉）
        loginAs(accountId);
        UserApiKey key = new UserApiKey();
        key.setId(id);
        key.setAccountId(accountId);
        key.setName("agent-key");
        key.setKey(pk);
        key.setSecretHash(ApiKeySigner.secretHash("sk_old"));
        key.setAllowedPermissionCodes("[\"file:upload\"]");
        key.setRevoked(revoked);
        return key;
    }

    private void insertAssignsId() {
        when(mapper.insert(any(UserApiKey.class))).thenAnswer(inv -> {
            UserApiKey entity = inv.getArgument(0);
            entity.setId(UUID.randomUUID());
            return 1;
        });
    }

    @Test
    void create_generatesKeyAndSecretOnce_hashesSecretAndNeverStoresPlaintext() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);
        when(sysAccountService.getById(accountId)).thenReturn(activeAccount(accountId));
        insertAssignsId();

        UserApiKeyCreatedVO created = service.create(
                new UserApiKeyCreateDto(" agent-key ", List.of("pm:module:access", " pm:task:read ", "pm:module:access"), null));

        assertNotNull(created.id());
        assertTrue(created.key().matches("pk_[0-9a-z]{8,28}"), "key 格式 pk_[0-9a-z]{8,28}: " + created.key());
        assertTrue(created.secret().matches("sk_[0-9a-f]{64}"), "secret 256bit hex: " + created.secret());
        assertEquals("agent-key", created.name());
        assertEquals(List.of("pm:module:access", "pm:task:read"), created.allowedPermissionCodes(), "scope 去空白去重保持顺序");

        ArgumentCaptor<UserApiKey> captor = ArgumentCaptor.forClass(UserApiKey.class);
        verify(mapper).insert(captor.capture());
        UserApiKey saved = captor.getValue();
        assertEquals(ApiKeySigner.secretHash(created.secret()), saved.getSecretHash(), "库里只存 secret_hash");
        assertNotEquals(created.secret(), saved.getSecretHash(), "不得存明文 secret");
        assertEquals(0, saved.getRevoked());
        assertEquals("[\"pm:module:access\",\"pm:task:read\"]", saved.getAllowedPermissionCodes());
        assertEquals("[]", saved.getScopes(), "废弃 scopes 列恒写 []");
        assertEquals(accountId, saved.getAccountId(), "归属当前登录账户（自管，不接受 accountId 入参）");
        assertEquals(accountId, created.accountId());
    }

    @Test
    void create_rejectsMissingOrInactiveAccount() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);
        when(sysAccountService.getById(accountId)).thenReturn(null);
        BusinessException missing = assertThrows(BusinessException.class,
                () -> service.create(new UserApiKeyCreateDto("k", null, null)));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), missing.getCode());
        verify(mapper, never()).insert(any());

        SysAccount inactive = new SysAccount();
        inactive.setId(accountId);
        inactive.setStatus(0);
        when(sysAccountService.getById(accountId)).thenReturn(inactive);
        BusinessException inactiveEx = assertThrows(BusinessException.class,
                () -> service.create(new UserApiKeyCreateDto("k", null, null)));
        assertEquals(ErrorCode.DATA_INVALID.getCode(), inactiveEx.getCode());
        verify(mapper, never()).insert(any());
    }

    @Test
    void revoke_writesBlacklistAndEvictsMetaCache_inTransaction() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        String pk = "pk_8f3a1b2caaaaaaaaaaaaaaaa";
        UserApiKey key = existingKey(id, accountId, pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            service.revoke(id);

            // 事务内（回滚前）只写黑名单：DB 已置 revoked=1，黑名单必须同步写上，否则半生效
            verify(redisUtil).set(eq(ApiKeyInterceptor.revokedKey(pk)), eq("1"));
            // 缓存失效（meta + 账号快照代际）在提交后才执行：事务内不清，消除「清缓存后、提交前」回填竞态
            verify(redisUtil, never()).deleteOrThrow(metaCacheKey(pk));
            verify(redisUtil, never()).incrementOrThrow(accountGenKey(accountId), 1L);

            List<TransactionSynchronization> syncs = clearAndGetSynchronizations();
            assertEquals(1, syncs.size(), "吊销注册了提交后同步器");
            // 提交后：失效 meta 缓存 + 递增账号快照代际（O(1)）
            syncs.get(0).afterCommit();
            verify(redisUtil).deleteOrThrow(metaCacheKey(pk));
            verify(redisUtil).incrementOrThrow(accountGenKey(accountId), 1L);
            // 事务回滚：补偿删黑名单（清掉事务内写入，避免旧 key 被误杀）
            syncs.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(redisUtil, org.mockito.Mockito.atLeast(1)).deleteOrThrow(ApiKeyInterceptor.revokedKey(pk));
        } finally {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void revoke_blacklistWriteFalse_throws503_soDbTransactionRollsBack() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2caaaaaaaaaaaaaaaa", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);
        // 黑名单写失败（Redis 返回 false）：必须抛 503 业务异常，调用方 @Transactional(rollbackFor=Exception.class) 回滚 DB
        when(redisUtil.set(anyString(), any())).thenReturn(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            BusinessException ex = assertThrows(BusinessException.class, () -> service.revoke(id));
            assertEquals(503, ex.getCode(), "黑名单写失败必须 fail-closed 503，让 DB 回滚");
            verify(redisUtil, never()).deleteOrThrow(anyString());
        }
    }

    @Test
    void revoke_blacklistWriteThrows_throws503_notRawRedisException() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2caaaaaaaaaaaaaaaa", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);
        when(redisUtil.set(anyString(), any())).thenThrow(new RuntimeException("redis down"));

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            BusinessException ex = assertThrows(BusinessException.class, () -> service.revoke(id));
            assertEquals(503, ex.getCode());
        }
    }

    /**
     * requireExisting 的归属校验必须严格 null-safe：key 的 accountId 为 null（脏数据/无主行）也按 404 拒绝，
     * 不能用 `key.getAccountId() != null && ...` 跳过校验放行无主行。
     */
    @Test
    void revoke_keyWithNullAccountId_isRejectedAsNotFound() {
        UUID id = UUID.randomUUID();
        loginAs(UUID.randomUUID()); // 当前登录账户
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2cnullnullnullnull", 0);
        key.setAccountId(null); // 脏数据：无主行
        when(mapper.selectOneById(id)).thenReturn(key);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.revoke(id));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode(),
                "accountId 为 null 的脏行必须按 404 拒绝（严格 null-safe 归属校验）");
        verify(redisUtil, never()).set(anyString(), any());
    }

    @Test
    void revoke_alreadyRevoked_noOp() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2cbbbbbbbbbbbbbbbb", 1);
        when(mapper.selectOneById(id)).thenReturn(key);
        service.revoke(id);
        verify(redisUtil, never()).set(anyString(), any());
        verify(redisUtil, never()).deleteOrThrow(anyString());
    }

    @Test
    void revoke_afterCommitBestEffortRetryFailure_doesNotThrow() {
        UUID id = UUID.randomUUID();
        String pk = "pk_8f3a1b2cffffffffffffffff";
        UserApiKey key = existingKey(id, UUID.randomUUID(), pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.revoke(id);

            List<TransactionSynchronization> syncs = clearAndGetSynchronizations();
            // 提交后兜底补写黑名单时 Redis 故障：只告警、不抛异常（不能影响响应）
            when(redisUtil.set(anyString(), any())).thenThrow(new RuntimeException("redis down"));
            syncs.get(0).afterCommit();
            verify(redisUtil, org.mockito.Mockito.atLeastOnce()).set(eq(ApiKeyInterceptor.revokedKey(pk)), eq("1"));
        } finally {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void rotate_revokesOldKeyAndIssuesNewRow_withNewPkAndSk() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);
        String oldPk = "pk_8f3a1b2cccccccccccccccc";
        UserApiKey old = existingKey(id, accountId, oldPk, 0);
        when(mapper.selectOneById(id)).thenReturn(old);
        when(sysAccountService.getById(accountId)).thenReturn(activeAccount(accountId));
        insertAssignsId();
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            UserApiKeyCreatedVO rotated = service.rotate(id);

            assertNotEquals(oldPk, rotated.key(), "轮换必须生成新 pk_（key 永不复用）");
            assertTrue(rotated.key().matches("pk_[0-9a-z]{8,28}"));
            assertTrue(rotated.secret().matches("sk_[0-9a-f]{64}"));
            ArgumentCaptor<UserApiKey> captor = ArgumentCaptor.forClass(UserApiKey.class);
            verify(mapper).insert(captor.capture());
            assertEquals(ApiKeySigner.secretHash(rotated.secret()), captor.getValue().getSecretHash());
            assertEquals(0, captor.getValue().getRevoked());
            // 事务内：旧 key 黑名单 + 旧 key 元数据缓存清理
            verify(redisUtil).set(eq(ApiKeyInterceptor.revokedKey(oldPk)), eq("1"));
            verify(redisUtil).deleteOrThrow(metaCacheKey(oldPk));
        }
    }

    @Test
    void rotate_blacklistWriteFailed_throws503_noNewSecretIssued() {
        UUID id = UUID.randomUUID();
        String oldPk = "pk_8f3a1b2c5555555555555555";
        UserApiKey old = existingKey(id, UUID.randomUUID(), oldPk, 0);
        when(mapper.selectOneById(id)).thenReturn(old);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);
        // 黑名单写失败：事务内先写黑名单 → 抛 503 → 整个轮换回滚（旧 key 仍有效，也不会发新 secret）
        when(redisUtil.set(anyString(), any())).thenReturn(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            BusinessException ex = assertThrows(BusinessException.class, () -> service.rotate(id));
            assertEquals(503, ex.getCode());
            verify(mapper, never()).insert(any(UserApiKey.class));
        }
    }

    @Test
    void rotate_rejectsAlreadyRevoked() {
        UUID id = UUID.randomUUID();
        UserApiKey revoked = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2cdddddddddddddddd", 1);
        when(mapper.selectOneById(id)).thenReturn(revoked);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.rotate(id));
        assertEquals(ErrorCode.DATA_INVALID.getCode(), ex.getCode());
        verify(mapper, never()).insert(any());
    }

    /**
     * 重要-6：并发 rotate 无锁 → 两把有效新 key 的根因是「先读 revoked 再无条件 UPDATE」。
     * 修复后旧行吊销走条件更新 {@code WHERE id=? AND revoked=0 AND version=?}：
     * 两个并发请求都读到同一 revoked=0 旧行时，只有 affected==1 的一方（拿到锁后改到 1 行）继续
     * 签发新 key；另一方条件 UPDATE 命中 0 行 → 抛 CONFLICT(409) 并回滚，绝不 insert 第二把 key。
     *
     * <p>本测试模拟两个并发请求：请求 A 的 UpdateChain 返回 true（先到、改到 1 行），
     * 请求 B 的 UpdateChain 返回 false（与 A 同时读到旧行，但 A 已把 revoked 置 1 → 命中 0 行）。
     * 断言 B 抛 409、不写黑名单、不 insert 新行，并且条件里带 revoked=0。</p>
     */
    @Test
    void rotate_concurrentTwoRequests_onlyOneSucceeds_otherGets409_noSecondKeyInserted() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);
        String oldPk = "pk_8f3a1b2c8888888888888888";
        UserApiKey oldA = existingKey(id, accountId, oldPk, 0);
        UserApiKey oldB = existingKey(id, accountId, oldPk, 0);
        // 两个并发请求各自读到同一旧行（revoked=0）
        when(mapper.selectOneById(id)).thenReturn(oldA, oldB);
        when(sysAccountService.getById(accountId)).thenReturn(activeAccount(accountId));
        insertAssignsId();
        UpdateChain<UserApiKey> chainA = mockUpdateChain(true);
        UpdateChain<UserApiKey> chainB = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            // 请求 A：条件更新命中 1 行 → 继续轮换
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chainA);
            UserApiKeyCreatedVO rotatedA = service.rotate(id);
            assertNotNull(rotatedA.key());
            assertNotEquals(oldPk, rotatedA.key());

            // 请求 B：并发读到同一旧行，但条件更新命中 0 行（A 已把 revoked 置 1 / version 递增）
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chainB);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.rotate(id));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode(), "并发轮换失败方必须 409 冲突");
            assertEquals(409, ErrorCode.CONFLICT.getCode());
            // 失败方绝不写旧 key 黑名单、绝不 insert 第二把有效 key
            verify(mapper, times(1)).insert(any(UserApiKey.class));
            // 请求 A 轮换时（提交前）写旧 key 黑名单 1 次；失败方 B 不得再写（黑名单只写 1 次）
            verify(redisUtil, times(1)).set(eq(ApiKeyInterceptor.revokedKey(oldPk)), eq("1"));
        }
    }

    /**
     * 重要-6：条件更新的 WHERE 必须同时带 {@code revoked=0} 与 {@code version=?}（不是只按 id 无条件更新），
     * 并且以 version 的现有值做条件、写回 version+1（乐观锁）。用 mock 捕获链式调用的条件参数。
     */
    @Test
    void markRevoked_conditionCarriesRevokedZeroAndVersion_andBumpsVersion() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2c9999999999999999", 0);
        key.setVersion(7L);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.revoke(id);

            // set 调用：revoked=1 与 version=8（current 7 + 1）
            verify(chain).set(org.mockito.ArgumentMatchers.eq(
                    com.ruanzh.user.entity.table.UserApiKeyTableDef.USER_API_KEY.REVOKED), eq(1));
            verify(chain).set(org.mockito.ArgumentMatchers.eq(
                    com.ruanzh.user.entity.table.UserApiKeyTableDef.USER_API_KEY.VERSION), eq(8L));
            // where / and 条件必须被调用（共 1 个 where + 3 个 and：account_id、revoked=0、version=7）
            ArgumentCaptor<com.mybatisflex.core.query.QueryCondition> condCaptor =
                    ArgumentCaptor.forClass(com.mybatisflex.core.query.QueryCondition.class);
            verify(chain).where(condCaptor.capture());
            verify(chain, times(3)).and(condCaptor.capture());
            com.mybatisflex.core.query.QueryWrapper rendered = com.mybatisflex.core.query.QueryWrapper.create()
                    .where(condCaptor.getAllValues().stream()
                            .reduce(null, (acc, c) -> acc == null ? c : acc.and(c)));
            String sql = rendered.toSQL();
            assertTrue(sql.contains("`revoked` = 0"), "条件必须带 revoked=0（防并发已吊销仍更新）: " + sql);
            assertTrue(sql.contains("`version` = 7"), "条件必须带乐观锁 version=旧值: " + sql);
            assertTrue(sql.contains("`account_id` ="), "防御纵深：WHERE 必须显式带 account_id: " + sql);
        }
    }

    /**
     * 重要-6 复审（2B 最终）：revoke 条件未命中后，必须「当前读」（FOR UPDATE）最新行再判定。
     * 本用例：最新行确实已被并发请求置 revoked=1 → 才是幂等返回（不重复写黑名单/不清缓存）。
     */
    @Test
    void revoke_concurrentSecondRequest_latestRevoked_isIdempotentNoBlacklistWrite() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2caaaaaaaaaaaaaaaaa", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        // 当前读（FOR UPDATE）拿到最新行：revoked=1（另一并发 revoke 已提交）
        UserApiKey latest = existingKey(id, key.getAccountId(), key.getKey(), 1);
        when(mapper.selectOneByQuery(any(com.mybatisflex.core.query.QueryWrapper.class))).thenReturn(latest);
        UpdateChain<UserApiKey> chain = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            // 不抛异常：最新行确实已吊销 → 幂等返回，不重复写黑名单
            service.revoke(id);
            verify(redisUtil, never()).set(anyString(), anyString());
        }
    }

    /**
     * 重要-6 复审（2B 最终·实质缺陷）：revoke 条件未命中不能直接当幂等成功——
     * 若并发 updateAllowedPermissionCodes 先提交（只改 scopes/version，revoked 仍 0），条件更新 0 行；
     * 此时「当前读」最新行仍是 revoked=0 → 必须抛 CONFLICT(409)，不能返回成功让调用方以为已吊销。
     */
    @Test
    void revoke_conditionMiss_latestStillActiveConcurrentlyModified_throws409_notSilentSuccess() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2caaaaaaaaaaaaaaa1", 0);
        key.setVersion(0L);
        when(mapper.selectOneById(id)).thenReturn(key);
        // 当前读（FOR UPDATE）拿到最新行：version 已被并发 updateAllowedPermissionCodes 从 0 改成 1，revoked 仍 0
        UserApiKey latest = existingKey(id, key.getAccountId(), key.getKey(), 0);
        latest.setVersion(1L);
        when(mapper.selectOneByQuery(any(com.mybatisflex.core.query.QueryWrapper.class))).thenReturn(latest);
        UpdateChain<UserApiKey> chain = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.revoke(id));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode(),
                    "最新行仍 revoked=0（被并发修改）必须 409，不能静默成功返回");
            assertEquals(409, ex.getCode());
            verify(redisUtil, never()).set(anyString(), anyString());
        }
    }

    /** 重要-6 复审：revoke 条件未命中且当前读发现行已不存在 → 404。 */
    @Test
    void revoke_conditionMiss_latestRowGone_throwsNotFound() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2caaaaaaaaaaaaaaa2", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        when(mapper.selectOneByQuery(any(com.mybatisflex.core.query.QueryWrapper.class))).thenReturn(null);
        UpdateChain<UserApiKey> chain = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.revoke(id));
            assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
        }
    }

    /**
     * 重要-6 复审：条件未命中的复查是「当前读」——传给 mapper.selectOneByQuery 的 QueryWrapper 必须是
     * {@code SELECT ... WHERE id=? FOR UPDATE}（不是普通 SELECT：REPEATABLE READ 下普通 SELECT 读到
     * 事务旧快照，会把已提交的并发变更看漏/误判）。
     */
    @Test
    void revoke_conditionMiss_reloadUsesCurrentReadForUpdate() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2caaaaaaaaaaaaaaa3", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UserApiKey latest = existingKey(id, key.getAccountId(), key.getKey(), 0);
        ArgumentCaptor<com.mybatisflex.core.query.QueryWrapper> captor =
                ArgumentCaptor.forClass(com.mybatisflex.core.query.QueryWrapper.class);
        when(mapper.selectOneByQuery(captor.capture())).thenReturn(latest);
        UpdateChain<UserApiKey> chain = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            assertThrows(BusinessException.class, () -> service.revoke(id));
        }
        String sql = captor.getValue().toSQL();
        assertTrue(sql.toUpperCase(java.util.Locale.ROOT).contains("FOR UPDATE"),
                "条件未命中复查必须是当前读（FOR UPDATE）: " + sql);
        assertTrue(sql.contains("sys_api_key"), "复查必须查 sys_api_key: " + sql);
    }

    /**
     * 重要-6：updateAllowedPermissionCodes 也走条件更新（WHERE revoked=0 AND version=?），并递增 version：
     * 并发 revoke/rotate 已把旧行置 1 后，改 scope 命中 0 行 → 当前读确认最新行存在 → 抛 409，不写已吊销行。
     */
    @Test
    void updateAllowedPermissionCodes_conditionMiss_whenRevokedConcurrently_throws409_notSilentUpdate() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2cbbbbbbbbbbbbbbbb", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        // 条件更新命中 0 行；当前读（FOR UPDATE）复查最新行已吊销 → 409
        UserApiKey latest = existingKey(id, key.getAccountId(), key.getKey(), 1);
        when(mapper.selectOneByQuery(any(com.mybatisflex.core.query.QueryWrapper.class))).thenReturn(latest);
        UpdateChain<UserApiKey> chain = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateAllowedPermissionCodes(id, List.of("pm:task:read")));
            assertEquals(ErrorCode.CONFLICT.getCode(), ex.getCode());
            verify(redisUtil, never()).deleteOrThrow(anyString());
        }
    }

    /** updateAllowedPermissionCodes 条件未命中且行已不存在 → 404（与并发冲突 409 区分）。 */
    @Test
    void updateAllowedPermissionCodes_conditionMiss_rowGone_throwsNotFound() {
        UUID id = UUID.randomUUID();
        UserApiKey key = existingKey(id, UUID.randomUUID(), "pk_8f3a1b2cccccccccccccccc", 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        // 条件更新命中 0 行；当前读（FOR UPDATE）发现行已不存在 → 404
        when(mapper.selectOneByQuery(any(com.mybatisflex.core.query.QueryWrapper.class))).thenReturn(null);
        UpdateChain<UserApiKey> chain = mockUpdateChain(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.updateAllowedPermissionCodes(id, List.of("pm:task:read")));
            assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
        }
    }

    /**
     * 防御纵深：updateAllowedPermissionCodes 的 UpdateChain WHERE 必须带 account_id = 当前登录账户（即使 provider 规则缺失，
     * 也不能改到他人 key）+ revoked=0 + version 乐观锁。
     */
    @Test
    void updateAllowedPermissionCodes_updateChainWhereCarriesCurrentAccountId() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        String pk = "pk_8f3a1b2cabababababababab";
        UserApiKey key = existingKey(id, accountId, pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.updateAllowedPermissionCodes(id, List.of("pm:task:read"));

            ArgumentCaptor<com.mybatisflex.core.query.QueryCondition> condCaptor =
                    ArgumentCaptor.forClass(com.mybatisflex.core.query.QueryCondition.class);
            verify(chain).where(condCaptor.capture());
            verify(chain, times(3)).and(condCaptor.capture());
            com.mybatisflex.core.query.QueryWrapper rendered = com.mybatisflex.core.query.QueryWrapper.create()
                    .where(condCaptor.getAllValues().stream()
                            .reduce(null, (acc, c) -> acc == null ? c : acc.and(c)));
            String sql = rendered.toSQL();
            assertTrue(sql.contains("`account_id` ="), "updateAllowedPermissionCodes WHERE 必须带 account_id: " + sql);
            assertTrue(sql.contains("`revoked` = 0"), "updateAllowedPermissionCodes WHERE 必须带 revoked=0: " + sql);
            assertTrue(sql.contains("`version` = 0"), "updateAllowedPermissionCodes WHERE 必须带乐观锁 version: " + sql);
        }
    }

    @Test
    void updateAllowedPermissionCodes_evictsMetaCacheAndAccountCache() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        String pk = "pk_8f3a1b2ceeeeeeeeeeeeeeee";
        UserApiKey key = existingKey(id, accountId, pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            // 无活动事务（同步器未激活）：runAfterCommit 立即执行缓存失效
            service.updateAllowedPermissionCodes(id, List.of("pm:task:read"));

            verify(redisUtil).deleteOrThrow(metaCacheKey(pk));
            // 重要-2 闭环：改 scope 同时失效账号权限快照缓存（递增账号级代际，旧快照立即失配）
            verify(redisUtil).incrementOrThrow(accountGenKey(accountId), 1L);
        }
    }

    /**
     * 复审第 1 条：updateAllowedPermissionCodes 的缓存失效在事务提交后才执行——事务内（提交前）不得提前失效，
     * afterCommit 才删 meta 缓存 + 递增账号快照代际，消除「清缓存后、提交前」并发回填竞态。
     */
    @Test
    void updateAllowedPermissionCodes_inTransaction_invalidatesOnlyAfterCommit() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        String pk = "pk_8f3a1b2c7777777777777777";
        UserApiKey key = existingKey(id, accountId, pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            service.updateAllowedPermissionCodes(id, List.of("pm:task:read"));

            // 事务内：不得提前清缓存/递增代际
            verify(redisUtil, never()).deleteOrThrow(metaCacheKey(pk));
            verify(redisUtil, never()).incrementOrThrow(accountGenKey(accountId), 1L);

            List<TransactionSynchronization> syncs = clearAndGetSynchronizations();
            assertFalse(syncs.isEmpty(), "updateAllowedPermissionCodes 必须注册 afterCommit 同步器");
            for (TransactionSynchronization sync : syncs) {
                sync.afterCommit();
            }
            verify(redisUtil).deleteOrThrow(metaCacheKey(pk));
            verify(redisUtil).incrementOrThrow(accountGenKey(accountId), 1L);
        } finally {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void updateAllowedPermissionCodes_evictMetaCacheFailure_isIgnored() {
        UUID id = UUID.randomUUID();
        String pk = "pk_8f3a1b2c1111111111111111";
        UserApiKey key = existingKey(id, UUID.randomUUID(), pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);
        when(redisUtil.deleteOrThrow(anyString())).thenThrow(new RuntimeException("redis down"));

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            // 缓存清理失败只告警，不影响改 scope 结果
            assertEquals(id, service.updateAllowedPermissionCodes(id, List.of("pm:task:read")).id());
        }
    }

    @Test
    void updateAllowedPermissionCodes_deleteOrThrowReturnsFalse_isWarnedButStillSucceeds() {
        UUID id = UUID.randomUUID();
        String pk = "pk_8f3a1b2c2222222222222222";
        UserApiKey key = existingKey(id, UUID.randomUUID(), pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);
        // 小项 1：deleteOrThrow 返回 false（键不存在）也按结果告警，不影响结果
        when(redisUtil.deleteOrThrow(anyString())).thenReturn(false);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);

            assertEquals(id, service.updateAllowedPermissionCodes(id, List.of("pm:task:read")).id());
            verify(redisUtil).deleteOrThrow(metaCacheKey(pk));
        }
    }

    @Test
    void revoke_evictsAccountCacheToo() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        String pk = "pk_8f3a1b2c3333333333333333";
        UserApiKey key = existingKey(id, accountId, pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.revoke(id);

            verify(redisUtil).deleteOrThrow(metaCacheKey(pk));
            verify(redisUtil).incrementOrThrow(accountGenKey(accountId), 1L);
        }
    }

    @Test
    void rotate_evictsAccountCacheToo() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        loginAs(accountId);
        String oldPk = "pk_8f3a1b2c4444444444444444";
        UserApiKey old = existingKey(id, accountId, oldPk, 0);
        when(mapper.selectOneById(id)).thenReturn(old);
        when(sysAccountService.getById(accountId)).thenReturn(activeAccount(accountId));
        insertAssignsId();
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.rotate(id);

            verify(redisUtil).deleteOrThrow(metaCacheKey(oldPk));
            verify(redisUtil).incrementOrThrow(accountGenKey(accountId), 1L);
        }
    }

    @Test
    void revoke_afterCommitBestEffortSetReturnsFalse_isHandled() {
        UUID id = UUID.randomUUID();
        String pk = "pk_8f3a1b2c5555555555555555";
        UserApiKey key = existingKey(id, UUID.randomUUID(), pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.revoke(id);

            List<TransactionSynchronization> syncs = clearAndGetSynchronizations();
            // 小项 1：提交后兜底补写时 redisUtil.set 返回 false（Redis 写了但失败）：只告警、不抛
            when(redisUtil.set(anyString(), any())).thenReturn(false);
            syncs.get(0).afterCommit();
            verify(redisUtil, org.mockito.Mockito.atLeastOnce()).set(eq(ApiKeyInterceptor.revokedKey(pk)), eq("1"));
        } finally {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void revoke_compensateBlacklistDeleteOrThrowFailure_isHandledSilently() {
        UUID id = UUID.randomUUID();
        String pk = "pk_8f3a1b2c6666666666666666";
        UserApiKey key = existingKey(id, UUID.randomUUID(), pk, 0);
        when(mapper.selectOneById(id)).thenReturn(key);
        UpdateChain<UserApiKey> chain = mockUpdateChain(true);
        when(redisUtil.deleteOrThrow(anyString())).thenThrow(new RuntimeException("redis down"));

        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<UpdateChain> updateChain = mockStatic(UpdateChain.class)) {
            updateChain.when(() -> UpdateChain.of(UserApiKey.class)).thenReturn(chain);
            service.revoke(id);

            List<TransactionSynchronization> syncs = clearAndGetSynchronizations();
            // 小项 1：回滚补偿用 deleteOrThrow；抛异常只告警、不向上抛
            syncs.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            verify(redisUtil, org.mockito.Mockito.atLeastOnce()).deleteOrThrow(ApiKeyInterceptor.revokedKey(pk));
        } finally {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
    }

    @Test
    void revoke_missingKey_throwsNotFound() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.revoke(id));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void newPublicKeyAndSecret_areWellFormedAndUnique() {
        java.util.Set<String> keys = new java.util.HashSet<>();
        java.util.Set<String> secrets = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) {
            String pk = UserApiKeyServiceImpl.newPublicKey();
            String sk = UserApiKeyServiceImpl.newSecret();
            assertTrue(pk.matches("pk_[0-9a-z]{8,28}"), pk);
            assertTrue(sk.matches("sk_[0-9a-f]{64}"), sk);
            assertTrue(keys.add(pk), "pk 不得重复");
            assertTrue(secrets.add(sk), "secret 不得重复");
        }
    }

    @Test
    void scopesJson_roundTrip_normalizationAndMalformedFallback() {
        assertEquals("[]", UserApiKeyServiceImpl.allowedPermissionCodesToJson(null));
        assertEquals("[\"pm:task:read\",\"pm:module:access\"]", UserApiKeyServiceImpl.allowedPermissionCodesToJson(List.of(" pm:task:read ", "pm:module:access", "pm:task:read", " ")),
                "去空白、去重、保持首次出现顺序");
        assertEquals(List.of("pm:module:access", "pm:task:read"), UserApiKeyServiceImpl.readAllowedPermissionCodes("[\"pm:module:access\",\"pm:task:read\"]"));
        assertTrue(UserApiKeyServiceImpl.readAllowedPermissionCodes(null).isEmpty());
        assertTrue(UserApiKeyServiceImpl.readAllowedPermissionCodes("not-json").isEmpty(), "脏数据按空列表 fail-closed");
    }
}
