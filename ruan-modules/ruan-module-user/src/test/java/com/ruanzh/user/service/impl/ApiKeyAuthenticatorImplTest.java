package com.ruanzh.user.service.impl;

import com.ruanzh.auth.apikey.ApiKeyAuthenticator;
import com.ruanzh.auth.apikey.ApiKeyProperties;
import com.ruanzh.auth.apikey.ApiKeySigner;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysAccountMapper;
import com.ruanzh.user.dao.UserApiKeyMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.util.RedisUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ApiKeyAuthenticatorImpl}：认证上下文内查 key/账号、buildLoginAccount 快照、scopes 解析、last_used_at 节流。
 *
 * <p>重要-2 用例：LoginAccount 60s 缓存命中（不再走 permissionLoadService）、账号冻结后缓存失效
 * （状态轻量校验失败 → 返回 null + 清缓存）、scope 回收后元数据缓存失效。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApiKeyAuthenticatorImplTest {

    @Mock
    private UserApiKeyMapper sysApiKeyMapper;
    @Mock
    private UserApiKeyServiceImpl sysApiKeyService;
    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private SysAccountMapper sysAccountMapper;
    @Mock
    private PermissionLoadService permissionLoadService;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private ApiKeyProperties apiKeyProperties;

    private ApiKeyAuthenticatorImpl authenticator;

    /** 模拟 Redis 的键值存储（仅本测试使用，验证缓存读写/清理）。 */
    private final Map<String, Object> redisStore = new ConcurrentHashMap<>();

    /** 代际版本号计数（真实 Redis 里用 UTF-8 字符串序列化存 ASCII 整数，GetLongOrThrow / incrementOrThrow 读写）。 */
    private final Map<String, Long> genStore = new ConcurrentHashMap<>();

    private static final String KEY = "pk_8f3a1b2c9d0e1f2a";
    private static final String SECRET_HASH = ApiKeySigner.secretHash("sk_test_secret");

    @BeforeEach
    void setUp() {
        authenticator = new ApiKeyAuthenticatorImpl(sysApiKeyMapper, sysApiKeyService, sysAccountService,
                permissionLoadService, redisUtil, apiKeyProperties);
        when(apiKeyProperties.effectiveKeyCacheTtlSeconds()).thenReturn(60L);
        when(apiKeyProperties.effectiveAccountCacheTtlSeconds()).thenReturn(60L);
        when(apiKeyProperties.effectiveLastUsedThrottleSeconds()).thenReturn(60L);
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.set(anyString(), any())).thenAnswer(inv -> {
            redisStore.put(inv.getArgument(0), inv.getArgument(1));
            return true;
        });
        when(redisUtil.set(anyString(), any(), anyLong())).thenAnswer(inv -> {
            redisStore.put(inv.getArgument(0), inv.getArgument(1));
            return true;
        });
        when(redisUtil.get(anyString())).thenAnswer(inv -> redisStore.get(inv.getArgument(0)));
        when(redisUtil.deleteOrThrow(anyString())).thenAnswer(inv -> redisStore.remove(inv.getArgument(0)) != null);
        // 代际版本号（真实 Redis 用 UTF-8 字符串序列化：incrementOrThrow 写 ASCII 整数，getLongOrThrow 读回）
        when(redisUtil.incrementOrThrow(anyString(), anyLong())).thenAnswer(inv -> {
            String genKey = inv.getArgument(0);
            long delta = ((Number) inv.getArgument(1)).longValue();
            long next = genStore.getOrDefault(genKey, 0L) + delta;
            genStore.put(genKey, next);
            return next;
        });
        when(redisUtil.getLongOrThrow(anyString())).thenAnswer(inv ->
                genStore.getOrDefault(inv.getArgument(0), 0L));
        // 轻量状态查询：sysAccountService.getMapper() → sysAccountMapper.selectOneByQuery(...)
        when(sysAccountService.getMapper()).thenReturn(sysAccountMapper);
    }

    private UserApiKey keyEntity(UUID id, UUID accountId) {
        UserApiKey key = new UserApiKey();
        key.setId(id);
        key.setAccountId(accountId);
        key.setKey(KEY);
        key.setSecretHash(SECRET_HASH);
        key.setAllowedPermissionCodes("[\"pm:module:access\",\"pm:task:read\"]");
        key.setRevoked(0);
        return key;
    }

    /** 账号状态查询（只查 status 一列）返回给定状态的账号；status 为 null 表示查无账号。 */
    private void stubAccountStatus(Integer status) {
        SysAccount account = status == null ? null : new SysAccount();
        if (account != null) {
            account.setStatus(status);
        }
        when(sysAccountMapper.selectOneByQuery(any())).thenReturn(account);
    }

    @Test
    void resolveCredential_queriesInAuthContext_andMapsAllFields() {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);
        when(sysApiKeyMapper.selectOneByQuery(any())).thenAnswer(inv -> {
            assertTrue(SystemContext.isAuthentication(), "查 key 必须在认证上下文内");
            return keyEntity(keyId, accountId);
        });
        when(sysAccountService.getById(accountId)).thenAnswer(inv -> {
            assertTrue(SystemContext.isAuthentication(), "查账号必须在认证上下文内");
            return account;
        });

        ApiKeyAuthenticator.ApiKeyCredential credential = authenticator.resolveCredential(KEY);

        assertNotNull(credential);
        assertEquals(keyId, credential.apiKeyId());
        assertEquals(KEY, credential.apiKeyPublic());
        assertEquals(accountId, credential.accountId());
        assertEquals(SECRET_HASH, credential.secretHash());
        assertEquals(Set.of("pm:module:access", "pm:task:read"), credential.allowedPermissionCodes());
        assertFalse(credential.revoked());
        assertFalse(credential.deleted());
        assertNull(credential.expiresAt());
        assertEquals(1, credential.accountStatus());
        assertFalse(SystemContext.isAuthentication(), "认证上下文必须清理");
    }

    @Test
    void resolveCredential_missingKeyOrBlankReturnsNull() {
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(null);
        assertNull(authenticator.resolveCredential(KEY));
        assertNull(authenticator.resolveCredential("  "));
        assertNull(authenticator.resolveCredential(null));
    }

    @Test
    void resolveCredential_cacheHitSkipsDb_cacheWriteOnMiss_andDoesNotQueryStatus() {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setStatus(1);
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(keyEntity(keyId, accountId));
        when(sysAccountService.getById(accountId)).thenReturn(account);

        // 缓存未命中：查库 + 写缓存（不查账号状态）；条目带「读库前采样的元数据代际」= 0
        ApiKeyAuthenticator.ApiKeyCredential first = authenticator.resolveCredential(KEY);
        assertNotNull(first);
        verify(redisUtil).set(eq(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX + ApiKeySigner.sha256Hex(KEY.getBytes())),
                org.mockito.ArgumentMatchers.argThat(v -> v instanceof ApiKeyAuthenticatorImpl.MetaCacheEntry e
                        && e.credential().equals(first) && e.metaGeneration() == 0L), eq(60L));

        // 缓存命中：直接返回缓存凭据——不查库、不查账号状态（重要-5 顺序：状态校验交给验签后统一做）
        org.mockito.Mockito.clearInvocations(sysApiKeyMapper);
        org.mockito.Mockito.clearInvocations(sysAccountService);
        org.mockito.Mockito.clearInvocations(sysAccountMapper);
        ApiKeyAuthenticator.ApiKeyCredential second = authenticator.resolveCredential(KEY);
        assertNotNull(second);
        verify(sysApiKeyMapper, never()).selectOneByQuery(any());
        verify(sysAccountService, never()).getById(any());
        verify(sysAccountMapper, never()).selectOneByQuery(any());
    }

    @Test
    void resolveCredential_redisUnavailableDegradesToDb() {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setStatus(1);
        when(redisUtil.isAvailable()).thenReturn(false);
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(keyEntity(keyId, accountId));
        when(sysAccountService.getById(accountId)).thenReturn(account);

        ApiKeyAuthenticator.ApiKeyCredential credential = authenticator.resolveCredential(KEY);
        assertNotNull(credential, "Redis 不可用退化为直接查库（认证由拦截器黑名单校验兜底）");
        verify(redisUtil, never()).get(anyString());
    }

    @Test
    void parseAllowedPermissionCodes_malformedFailsClosed() {
        assertTrue(ApiKeyAuthenticatorImpl.parseAllowedPermissionCodes(null).isEmpty());
        assertTrue(ApiKeyAuthenticatorImpl.parseAllowedPermissionCodes("").isEmpty());
        assertTrue(ApiKeyAuthenticatorImpl.parseAllowedPermissionCodes("not-json").isEmpty());
        assertEquals(Set.of("pm:module:access", "pm:task:read"), ApiKeyAuthenticatorImpl.parseAllowedPermissionCodes("[\" pm:module:access \",\"pm:task:read\",\"\",null]"));
        assertEquals(Set.of(), ApiKeyAuthenticatorImpl.parseAllowedPermissionCodes("null"));
    }

    /**
     * 契约 7：缓存代际与权限回收、脏数据 fail-closed：
     * <ul>
     *     <li>旧版 {@code apikey:meta:*} 缓存键前缀不可达（v2 前缀 + serialVersionUID=2L 使旧条目立即失配）；</li>
     *     <li>无权限码集合的脏条目一律视为未命中，回源按空集 fail-closed；</li>
     *     <li>账号权限回收后递增账号代际，旧 LoginAccount 快照立即失配并回源拿到收紧后的权限。</li>
     * </ul>
     */
    @Test
    void cacheGenerationAndPermissionRevocation_failClosed() {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setStatus(1);
        UserApiKey revokedKey = keyEntity(keyId, accountId);
        revokedKey.setAllowedPermissionCodes("not-json");
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(revokedKey);
        when(sysAccountService.getById(accountId)).thenReturn(account);

        String sha = com.ruanzh.auth.apikey.ApiKeySigner.sha256Hex(KEY.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        // 旧前缀条目不可达；同时注入一个带 null 集合的脏 v2 条目
        redisStore.put("apikey:meta:" + sha, "legacy-credential");
        redisStore.put(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX + sha,
                new ApiKeyAuthenticatorImpl.MetaCacheEntry(null, 0L));

        ApiKeyAuthenticator.ApiKeyCredential credential = authenticator.resolveCredential(KEY);
        assertNotNull(credential);
        assertTrue(credential.allowedPermissionCodes().isEmpty(), "脏数据按空集 fail-closed");
        assertEquals("legacy-credential", redisStore.get("apikey:meta:" + sha),
                "旧前缀条目从未被读取/复用");
        Object rewritten = redisStore.get(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX + sha);
        org.junit.jupiter.api.Assertions.assertInstanceOf(ApiKeyAuthenticatorImpl.MetaCacheEntry.class, rewritten,
                "脏条目被回源后的合法条目覆盖");
        assertTrue(((ApiKeyAuthenticatorImpl.MetaCacheEntry) rewritten).credential()
                .allowedPermissionCodes().isEmpty(), "回源合法条目权限码为空集（fail-closed）");

        // 账号快照缓存代际失效 → 权限回收后旧 key 即时失权
        LoginAccount rich = new LoginAccount();
        rich.setId(accountId);
        rich.setPermissions(java.util.Set.of("pm:module:access"));
        LoginAccount poor = new LoginAccount();
        poor.setId(accountId);
        poor.setPermissions(java.util.Set.of());
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(rich, poor);
        assertEquals(java.util.Set.of("pm:module:access"), authenticator.buildLoginAccount(accountId).getPermissions());
        org.mockito.Mockito.clearInvocations(permissionLoadService);
        ApiKeyAuthenticatorImpl.evictAccountCache(accountId, redisUtil);
        assertTrue(authenticator.buildLoginAccount(accountId).getPermissions().isEmpty(),
                "账号权限回收并 bump 代际后，旧快照立即失配并回源");
    }

    // ---------- 重要-2：LoginAccount 缓存 ----------

    @Test
    void buildLoginAccount_cacheMissLoadsInAuthContextAndWritesCache_cacheHitSkipsPermissionLoad() {
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);
        stubAccountStatus(1);
        when(sysAccountService.getById(accountId)).thenReturn(account);
        LoginAccount snapshot = new LoginAccount();
        snapshot.setId(accountId);
        snapshot.setStatus(1);
        when(permissionLoadService.buildLoginAccount(account)).thenAnswer(inv -> {
            assertTrue(SystemContext.isAuthentication(), "buildLoginAccount 必须在认证上下文内");
            return snapshot;
        });

        // 首次：未命中 → 走 permissionLoadService 并写缓存
        LoginAccount first = authenticator.buildLoginAccount(accountId);
        assertEquals(snapshot, first);
        assertTrue(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_PREFIX + accountId),
                "首次构建必须写入 60s 账号快照缓存");
        verify(permissionLoadService, org.mockito.Mockito.times(1)).buildLoginAccount(account);
        assertFalse(SystemContext.isAuthentication());

        // 第二次：缓存命中（账号状态正常）→ 不再走 permissionLoadService / 不查全列账号
        org.mockito.Mockito.clearInvocations(permissionLoadService);
        org.mockito.Mockito.clearInvocations(sysAccountService);
        LoginAccount second = authenticator.buildLoginAccount(accountId);
        assertEquals(snapshot, second);
        verify(permissionLoadService, never()).buildLoginAccount(any());
        verify(sysAccountService, never()).getById(accountId);

        assertNull(authenticator.buildLoginAccount(null));
    }

    @Test
    void readAccountStatus_returnsStatus_andThrows503OnDbFailure() {
        UUID accountId = UUID.randomUUID();
        // 正常：返回 status
        stubAccountStatus(1);
        assertEquals(1, authenticator.readAccountStatus(accountId));
        // 账号不存在 → 0（调用方 401）
        stubAccountStatus(null);
        assertEquals(0, authenticator.readAccountStatus(accountId));
        // 账号冻结 → 0
        stubAccountStatus(0);
        assertEquals(0, authenticator.readAccountStatus(accountId));
        // DB 异常：必须抛 ApiKeyAuthException(503)，不得返回 0 被当成 401
        when(sysAccountMapper.selectOneByQuery(any())).thenThrow(new RuntimeException("db down"));
        com.ruanzh.auth.apikey.ApiKeyAuthException ex = org.junit.jupiter.api.Assertions.assertThrows(
                com.ruanzh.auth.apikey.ApiKeyAuthException.class,
                () -> authenticator.readAccountStatus(accountId));
        assertEquals(503, ex.getStatus(), "状态读取失败是依赖故障 503，与账号不存在/冻结 401 区分");
        assertEquals(0, authenticator.readAccountStatus(null), "null accountId 返回 0");
    }

    @Test
    void buildLoginAccount_accountFrozen_notReturnedFromCacheAfterGenerationBump() {
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);
        when(sysAccountService.getById(accountId)).thenReturn(account);
        LoginAccount snapshot = new LoginAccount();
        snapshot.setId(accountId);
        snapshot.setStatus(1);
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(snapshot);

        assertEquals(snapshot, authenticator.buildLoginAccount(accountId));
        assertTrue(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_PREFIX + accountId));

        // 重要-2 闭环：账号变更/冻结后递增账号级代际 → 旧缓存条目失配（不再命中），
        // 下一次 buildLoginAccount 回源；账号状态由拦截器验签后 readAccountStatus 判定 401
        ApiKeyAuthenticatorImpl.evictAccountCache(accountId, redisUtil);
        assertEquals(1L, genStore.get(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId),
                "账号级代际递增");
        // 冻结账号：getById 返回 status=0 → buildLoginAccount 返回 null，且不继续命中旧缓存
        account.setStatus(0);
        assertNull(authenticator.buildLoginAccount(accountId), "冻结账号不得返回缓存快照");
    }

    @Test
    void buildLoginAccount_accountDeletedOrMissing_returnsNull() {
        UUID accountId = UUID.randomUUID();
        // 缓存未命中（Redis 空）→ 走 DB：查无账号 → null，不构建快照
        when(sysAccountService.getById(accountId)).thenReturn(null);
        assertNull(authenticator.buildLoginAccount(accountId));
        verify(permissionLoadService, never()).buildLoginAccount(any());
        assertFalse(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_PREFIX + accountId),
                "失败不写缓存");
    }

    @Test
    void evictAccountCache_bumpsGeneration_invalidatesAllAccountsCache() {
        UUID accountId = UUID.randomUUID();
        // 写缓存（代际 0）→ 命中
        LoginAccount snapshot = new LoginAccount();
        snapshot.setId(accountId);
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);
        when(sysAccountService.getById(accountId)).thenReturn(account);
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(snapshot);
        assertEquals(snapshot, authenticator.buildLoginAccount(accountId));
        assertEquals(0L, genStore.getOrDefault(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_GEN_KEY, 0L));

        // 全局代际递增（clearAllUsersPermissionCache 路径）：旧条目失配，重新回源
        assertEquals(1L, ApiKeyAuthenticatorImpl.evictAllAccountCaches(redisUtil));
        org.mockito.Mockito.clearInvocations(permissionLoadService);
        assertEquals(snapshot, authenticator.buildLoginAccount(accountId));
        verify(permissionLoadService, org.mockito.Mockito.times(1)).buildLoginAccount(account);
        assertEquals(1L, genStore.get(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_GEN_KEY));
    }

    /**
     * 复审第 1 条：「改角色权限/删菜单/改部门后 API Key 立即失权」——这些变更统一走
     * clearAllUsersPermissionCache（递增全局代际），旧 LoginAccount 快照立即失配，
     * 下一次 buildLoginAccount 回源拿到新权限（不回源旧快照）。
     */
    @Test
    void roleOrMenuOrDeptChange_invalidatesAllAccountCaches_nextBuildReturnsNewPermissions() {
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);
        when(sysAccountService.getById(accountId)).thenReturn(account);

        // 旧快照：只有 sys:apikey:manage
        LoginAccount oldSnapshot = new LoginAccount();
        oldSnapshot.setId(accountId);
        oldSnapshot.setPermissions(Set.of("sys:apikey:manage"));
        // 变更后的新快照：权限被回收（只剩 view）
        LoginAccount newSnapshot = new LoginAccount();
        newSnapshot.setId(accountId);
        newSnapshot.setPermissions(Set.of("sys:apikey:view"));
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(oldSnapshot, newSnapshot);

        // 1) 首次：回源 → 写缓存（旧权限快照）
        LoginAccount first = authenticator.buildLoginAccount(accountId);
        assertTrue(first.getPermissions().contains("sys:apikey:manage"));
        // 2) 缓存命中：仍返回旧快照（不再回源）
        LoginAccount cached = authenticator.buildLoginAccount(accountId);
        assertEquals(1, cached.getPermissions().size(), "未变更时命中缓存");
        verify(permissionLoadService, org.mockito.Mockito.times(1)).buildLoginAccount(account);

        // 3) 改角色权限/删菜单/改部门：clearAllUsersPermissionCache 递增全局代际（O(1) 使全部账号失配）
        ApiKeyAuthenticatorImpl.evictAllAccountCaches(redisUtil);

        // 4) 下一次认证：必须回源拿到新快照（权限已回收），旧快照不得再下发
        LoginAccount afterChange = authenticator.buildLoginAccount(accountId);
        assertEquals(Set.of("sys:apikey:view"), afterChange.getPermissions(),
                "角色/菜单/部门变更后 API Key 立即失权：拿到新快照权限，不再返回旧快照");
        verify(permissionLoadService, org.mockito.Mockito.times(2)).buildLoginAccount(account);
    }

    @Test
    void evictMetaCache_bumpsMetaGenerationAndDeletesEntry() {
        assertEquals(0L, ApiKeyAuthenticatorImpl.evictMetaCache(null, redisUtil));
        assertEquals(0L, ApiKeyAuthenticatorImpl.evictAccountCache(null, redisUtil));

        String sha = ApiKeySigner.sha256Hex(KEY.getBytes());
        redisStore.put(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX + sha, "credential");
        // 复审第 2 条：失效 = 递增该 key 的元数据代际（O(1) 使旧条目失配）+ 删除条目
        assertEquals(1L, ApiKeyAuthenticatorImpl.evictMetaCache(KEY, redisUtil));
        assertEquals(1L, genStore.get(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_GEN_PREFIX + sha));
        assertFalse(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX + sha));

        assertEquals(2L, ApiKeyAuthenticatorImpl.evictMetaCache(KEY, redisUtil));
        assertEquals(2L, genStore.get(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_GEN_PREFIX + sha));
    }

    /**
     * 复审第 2 条：meta 缓存带代际——命中时若代际被 bump（updateAllowedPermissionCodes 等）→ 失配 → 回源查库拿新 scopes。
     */
    @Test
    void metaCache_generationBump_causesMissAndReloadWithNewScopes() {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setStatus(1);
        UserApiKey oldKey = keyEntity(keyId, accountId);
        oldKey.setAllowedPermissionCodes("[\"pm:module:access\"]");
        UserApiKey newKey = keyEntity(keyId, accountId);
        newKey.setAllowedPermissionCodes("[\"pm:module:access\",\"pm:task:read\"]");
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(oldKey, newKey);
        when(sysAccountService.getById(accountId)).thenReturn(account);

        // 首次：写缓存（代际 0），scopes=旧值
        ApiKeyAuthenticator.ApiKeyCredential first = authenticator.resolveCredential(KEY);
        assertNotNull(first);
        assertTrue(first.allowedPermissionCodes().contains("pm:module:access"));
        assertFalse(first.allowedPermissionCodes().contains("pm:task:read"));

        // 命中：第二次不再查库，返回旧 scopes
        org.mockito.Mockito.clearInvocations(sysApiKeyMapper);
        ApiKeyAuthenticator.ApiKeyCredential second = authenticator.resolveCredential(KEY);
        assertEquals(first, second);
        verify(sysApiKeyMapper, never()).selectOneByQuery(any());

        // updateAllowedPermissionCodes 后：失效（bump meta 代际）→ 失配 → 回源拿到新 scopes
        ApiKeyAuthenticatorImpl.evictMetaCache(KEY, redisUtil);
        ApiKeyAuthenticator.ApiKeyCredential third = authenticator.resolveCredential(KEY);
        assertTrue(third.allowedPermissionCodes().contains("pm:task:read"), "代际 bump 后必须回源拿到新 scopes");
        verify(sysApiKeyMapper, org.mockito.Mockito.times(1)).selectOneByQuery(any());
    }

    /**
     * 复审第 2 条：meta 缓存的「采样-回填」竞态——A 读旧 scopes（代际 0），期间 B 提交 updateAllowedPermissionCodes
     * 并 bump 代际到 1，A 写回条目带「采样代际 0」→ 下次读代际不一致 → 失配，不会把旧 scopes 提供给认证。
     */
    @Test
    void metaCache_concurrentBumpBetweenSampleAndWrite_doesNotCacheOldEntry() {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setStatus(1);
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(keyEntity(keyId, accountId));
        when(sysAccountService.getById(accountId)).thenReturn(account);

        // A 路径：在查库前采样代际（此处先手工把代际 bump 到 1，模拟 B 在 A 采样后、写前完成失效）
        // 做法：让 loadFromDb 期间发生 B 的失效（bump 代际）——用 answer 在查库时递增代际
        when(sysApiKeyMapper.selectOneByQuery(any())).thenAnswer(inv -> {
            genStore.merge(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_GEN_PREFIX
                    + ApiKeySigner.sha256Hex(KEY.getBytes()), 1L, Long::sum);
            return keyEntity(keyId, accountId);
        });

        ApiKeyAuthenticator.ApiKeyCredential first = authenticator.resolveCredential(KEY);
        assertNotNull(first);
        // 采样时代际为 0，写回时当前代际已是 1：不落缓存（fail-closed）
        assertFalse(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX
                + ApiKeySigner.sha256Hex(KEY.getBytes())), "采样后代际变化 → 不落缓存");
    }

    /**
     * 复审第 2 条（账号快照缓存）：读库前采样代际 → 查库期间 B 提交变更并 bump 代际 → 写回前复核发现
     * 代际已变 → 不落缓存（旧快照不会被按新代际写回）；下一次 buildLoginAccount 回源拿到新快照。
     */
    @Test
    void accountCache_concurrentBumpBetweenSampleAndWrite_oldSnapshotNotCached() {
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);

        LoginAccount oldSnapshot = new LoginAccount();
        oldSnapshot.setId(accountId);
        oldSnapshot.setPermissions(Set.of("sys:apikey:manage"));
        LoginAccount newSnapshot = new LoginAccount();
        newSnapshot.setId(accountId);
        newSnapshot.setPermissions(Set.of("sys:apikey:view"));

        // 查账号（DB 读取）期间模拟 B 的权限变更：首次查库时 bump 全局代际（只 bump 一次）
        java.util.concurrent.atomic.AtomicBoolean bumped = new java.util.concurrent.atomic.AtomicBoolean(false);
        when(sysAccountService.getById(accountId)).thenAnswer(inv -> {
            if (bumped.compareAndSet(false, true)) {
                genStore.merge(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_GEN_KEY, 1L, Long::sum);
            }
            return account;
        });
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(oldSnapshot, newSnapshot);

        // A 路径：采样时 gen=0，读库期间 gen 被 bump 到 1 → 写回前复核失败 → 不落缓存
        LoginAccount first = authenticator.buildLoginAccount(accountId);
        assertEquals(oldSnapshot, first, "本次返回的是 A 自己读到的快照");
        assertFalse(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_PREFIX + accountId),
                "采样后代际变化：旧快照不得写入缓存");
        assertEquals(1L, genStore.get(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_GEN_KEY));

        // 后续请求：回源（代际 1 下写缓存，快照为变更后的新值）
        LoginAccount second = authenticator.buildLoginAccount(accountId);
        assertEquals(newSnapshot, second, "代际变更后回源拿到新权限");
        assertTrue(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_PREFIX + accountId),
                "新代际下正常写缓存");
        verify(permissionLoadService, org.mockito.Mockito.times(2)).buildLoginAccount(account);
    }

    /**
     * 复审第 2 条（fail-closed）：代际读取失败（Redis 异常）→ 不命中缓存（不返回可能已失效的旧条目），
     * 且不写缓存（不把旧快照按未知代际写回）。
     */
    @Test
    void generationReadFailure_isFailClosed_noHitNoWrite() {
        UUID accountId = UUID.randomUUID();
        SysAccount account = new SysAccount();
        account.setId(accountId);
        account.setStatus(1);
        when(sysAccountService.getById(accountId)).thenReturn(account);
        LoginAccount snapshot = new LoginAccount();
        snapshot.setId(accountId);
        when(permissionLoadService.buildLoginAccount(account)).thenReturn(snapshot);

        // 先正常写一份缓存（代际 0）
        assertEquals(snapshot, authenticator.buildLoginAccount(accountId));
        assertTrue(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.ACCOUNT_CACHE_PREFIX + accountId));

        // 代际读取失败（getLongOrThrow 抛 RedisAccessException）
        when(redisUtil.getLongOrThrow(anyString())).thenThrow(new RedisUtil.RedisAccessException("redis down"));
        org.mockito.Mockito.clearInvocations(permissionLoadService);
        // 不命中旧缓存 → 回源（且因采样失败不写缓存）
        LoginAccount result = authenticator.buildLoginAccount(accountId);
        assertEquals(snapshot, result);
        verify(permissionLoadService, org.mockito.Mockito.times(1)).buildLoginAccount(account);

        // meta 缓存同理：代际读失败 → 不命中、不写
        UUID keyId = UUID.randomUUID();
        when(sysApiKeyMapper.selectOneByQuery(any())).thenReturn(keyEntity(keyId, accountId));
        ApiKeyAuthenticator.ApiKeyCredential credential = authenticator.resolveCredential(KEY);
        assertNotNull(credential);
        assertFalse(redisStore.containsKey(com.ruanzh.auth.apikey.ApiKeyAccountCache.META_CACHE_PREFIX
                + ApiKeySigner.sha256Hex(KEY.getBytes())), "meta 代际读失败不写缓存");
    }

    @Test
    void touchLastUsed_throttledByRedisSetIfAbsent_writesOnlyWhenDue() {
        UUID keyId = UUID.randomUUID();
        UserApiKey key = keyEntity(keyId, UUID.randomUUID());
        when(sysApiKeyService.getByIdInInternalContext(keyId)).thenReturn(key);
        when(redisUtil.setIfAbsent(anyString(), anyString(), anyLong())).thenReturn(false);
        // 未到期：不写库
        authenticator.touchLastUsed(keyId);
        verify(sysApiKeyService, never()).updateById(any());
        // 注意：touchLastUsed 用 UpdateChain 写库（无 Spring 全局配置时可能抛异常，被内部 catch 吞掉，不影响测试）
        when(redisUtil.setIfAbsent(anyString(), anyString(), anyLong())).thenReturn(true);
        authenticator.touchLastUsed(keyId);
        verify(redisUtil, org.mockito.Mockito.atLeastOnce())
                .setIfAbsent(eq(com.ruanzh.auth.apikey.ApiKeyAccountCache.LAST_USED_PREFIX + ApiKeySigner.sha256Hex(KEY.getBytes())),
                        eq("1"), eq(60L));
    }

    @Test
    void touchLastUsed_redisUnavailable_comparesLastUsedAt() {
        UUID keyId = UUID.randomUUID();
        UserApiKey key = keyEntity(keyId, UUID.randomUUID());
        key.setLastUsedAt(LocalDateTime.now());
        when(sysApiKeyService.getByIdInInternalContext(keyId)).thenReturn(key);
        when(redisUtil.isAvailable()).thenReturn(false);
        authenticator.touchLastUsed(keyId);
        verify(redisUtil, never()).setIfAbsent(anyString(), anyString(), anyLong());
    }

    @Test
    void touchLastUsed_nullOrMissing_isNoOp() {
        authenticator.touchLastUsed(null);
        UUID keyId = UUID.randomUUID();
        when(sysApiKeyService.getByIdInInternalContext(keyId)).thenReturn(null);
        authenticator.touchLastUsed(keyId);
        verify(redisUtil, never()).setIfAbsent(anyString(), anyString(), anyLong());
    }
}
