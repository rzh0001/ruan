package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.apikey.ApiKeyAuthenticator;
import com.ruanzh.apikey.ApiKeyAuthException;
import com.ruanzh.apikey.ApiKeyProperties;
import com.ruanzh.apikey.ApiKeySigner;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.SystemContext;
import com.ruanzh.sys.dao.SysApiKeyMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysApiKey;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysApiKeyService;
import com.ruanzh.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;
import static com.ruanzh.sys.entity.table.SysApiKeyTableDef.SYS_API_KEY;

/**
 * {@link ApiKeyAuthenticator} 实现：API Key 认证的数据访问（sys_api_key / sys_account / buildLoginAccount）。
 *
 * <p>所有查询都在 {@link SystemContext#callAsAuthentication} 认证上下文中执行（方言只放行
 * {@code AUTH_METADATA_TABLES} 白名单：sys_api_key / sys_account / 角色权限部门链路），
 * 不建 Sa-Token 会话。<b>key 元数据 60s 短 TTL 缓存</b>（Redis，键 {@code apikey:meta:{sha256(key)}}）
 * 减少每请求查库；吊销即时性由 {@code apikey:revoked:{sha256(key)}} 黑名单保证（拦截器校验时
 * 缓存命中也查黑名单，吊销写黑名单失败 fail-closed）。Redis 不可用时退化为直接查库（认证不中断），
 * 但缓存写入失败不影响结果。</p>
 *
 * <p><b>LoginAccount 60s 短 TTL 缓存（重要-2 闭环）</b>（Redis，键 {@code apikey:account:{accountId}}，
 * 值为 JDK 序列化的 {@link LoginAccount}）：{@code buildLoginAccount} 每请求要查
 * 账号+角色+权限+部门+职位+菜单多条权限表，命中缓存后免掉整条链路。</p>
 *
 * <p><b>失效（代际版本号）</b>：缓存值 {@link AccountCacheEntry} 记录写入时的<b>全局代际</b>
 * {@code apikey:account:gen} 与<b>账号级代际</b> {@code apikey:account:gen:{accountId}}；{@link MetaCacheEntry}
 * 记录<b>按 key 的元数据代际</b> {@code apikey:meta:gen:{sha256(key)}}。读取时用
 * {@link RedisUtil#getLongOrThrow}（UTF-8 字符串 key + 原始 ASCII 字节值，与
 * {@link RedisUtil#incrementOrThrow} 同一序列化，避开 JDK 序列化器与 ASCII 整数不匹配的坑）比对当前代际，
 * 不一致即视为未命中。失效 = {@code INCR} 对应代际键（O(1) 使旧条目立即失配；<b>代际键不带 TTL</b>，
 * 是常驻计数器——无 TTL 是有意的：它只增不减、体量固定为每账号/每 key 一个整数，若带 TTL 过期归零会让
 * 旧代际条目重新命中，绝不可以）。由 {@code SysAccountBizService.clearAllUsersPermissionCache}（角色/权限/部门/
 * 菜单变更统一入口）与 {@code clearUserPermissionCache}、{@code SysAccountServiceImpl.updateSuccess}（账号变更）、
 * {@code SysApiKeyServiceImpl}（updateScopes/revoke/rotate）在<b>事务提交后</b>触发，避免「清缓存后、提交前」
 * 并发回填旧快照的竞态。</p>
 *
 * <p><b>采样-回填竞态闭环（复审第 2 条）</b>：读库<b>之前</b>先采样代际，写入的条目带「采样代际」；写入前
 * 再复核当前代际仍等于采样值，不等（采样后发生过失效）或代际读取失败则<b>不写缓存</b>（fail-closed）。
 * 这样并发「A 读旧数据 → B 提交变更并 bump → A 写回」不会把旧数据按旧代际写回并被命中。</p>
 *
 * <p><b>账号状态不在此缓存里判定</b>：{@link #resolveCredential(String)} 命中缓存直接返回
 * 缓存凭据（其中 {@code accountStatus} 仅供参考、<b>不作为拒绝依据</b>——否则「账号禁用→重新启用」在
 * 缓存期内被误拒 ≤60s），{@link #buildLoginAccount(UUID)} 命中缓存直接返回快照；
 * 实时账号状态由拦截器在验签通过后调用 {@link #readAccountStatus(UUID)} 统一校验一次且为唯一权威
 * （避免同一请求多次状态查询，同时避免 60s 缓存期间账号被冻结仍放行）。</p>
 *
 * <p><b>TTL 60s 仅作为失效失败时的兜底</b>（失效命令异常只告警，缓存自然过期）。</p>
 *
 * <p><b>last_used_at 节流</b>：同一 key 超过 {@code lastUsedThrottleSeconds}（默认 60s）才写库一次
 * （Redis 记录上次写入时间，取不到时退回查库比较 last_used_at）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service("apiKeyAuthenticator")
@RequiredArgsConstructor
public class ApiKeyAuthenticatorImpl implements ApiKeyAuthenticator {

    /** key 元数据短 TTL 缓存键前缀：{@code apikey:meta:{sha256(key)}}。 */
    public static final String META_CACHE_PREFIX = "apikey:meta:";

    /** key 元数据缓存的「按 key 代际版本」键前缀：{@code apikey:meta:gen:{sha256(key)}}（复审第 2 条）。 */
    public static final String META_CACHE_GEN_PREFIX = META_CACHE_PREFIX + "gen:";

    /** LoginAccount 短 TTL 缓存键前缀：{@code apikey:account:{accountId}}（重要-2）。 */
    public static final String ACCOUNT_CACHE_PREFIX = "apikey:account:";

    /** 账号快照缓存全局代际版本键（失效 = INCR）：{@code apikey:account:gen}。 */
    public static final String ACCOUNT_CACHE_GEN_KEY = ACCOUNT_CACHE_PREFIX + "gen";

    /** 账号快照缓存账号级代际版本键前缀：{@code apikey:account:gen:{accountId}}。 */
    public static final String ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX = ACCOUNT_CACHE_PREFIX + "gen:";

    /** last_used_at 节流标记键前缀：{@code apikey:lastused:{sha256(key)}}。 */
    public static final String LAST_USED_PREFIX = "apikey:lastused:";

    private final SysApiKeyMapper sysApiKeyMapper;
    private final SysApiKeyService sysApiKeyService;
    private final SysAccountService sysAccountService;
    private final PermissionLoadService permissionLoadService;
    private final RedisUtil redisUtil;
    private final ApiKeyProperties apiKeyProperties;

    @Override
    public ApiKeyCredential resolveCredential(String apiKeyPublic) {
        if (apiKeyPublic == null || apiKeyPublic.isBlank()) {
            return null;
        }
        String key = apiKeyPublic.trim();
        // 1) 短 TTL 缓存（Redis 可用时）：命中直接返回缓存凭据（实时账号状态由拦截器验签后统一校验）
        ApiKeyCredential cached = readCache(key);
        if (cached != null) {
            return cached;
        }
        // 2) 复审第 2 条：读库前先采样「元数据代际」（GET 走 UTF-8 字符串序列化，见 RedisUtil.getLongOrThrow）
        //    采到的代际随条目写入——若采样后、写入前发生失效（bump 代际），本条目的代际即旧值，
        //    下次读取代际不一致 → 失配。采样失败（Redis 不可用/读取异常）返回 null → 不写缓存（fail-closed）
        Long sampledGen = sampleMetaGen(key);
        // 3) 认证上下文内查库：sys_api_key（QueryWrapper，方言白名单表）+ sys_account
        ApiKeyCredential credential = SystemContext.callAsAuthentication(() -> loadFromDb(key));
        if (credential != null && sampledGen != null) {
            writeCache(key, credential, sampledGen);
        }
        return credential;
    }

    private ApiKeyCredential loadFromDb(String key) {
        // 原生 QueryWrapper（BaseMapper 生成），不写 @Select（NativeSelectGuard 门禁）
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_API_KEY.KEY.eq(key));
        SysApiKey entity = sysApiKeyMapper.selectOneByQuery(queryWrapper);
        if (entity == null) {
            return null;
        }
        SysAccount account = sysAccountService.getById(entity.getAccountId());
        int accountStatus = account == null || account.getStatus() == null ? 0 : account.getStatus();
        return new ApiKeyCredential(entity.getId(), entity.getKey(), entity.getAccountId(),
                entity.getSecretHash(), parseScopes(entity.getScopes()),
                Integer.valueOf(1).equals(entity.getRevoked()),
                Integer.valueOf(1).equals(entity.getDeleted()),
                entity.getExpiresAt(), accountStatus);
    }

    /**
     * 轻量读取账号当前状态（单列查询）：供拦截器在验签后做实时状态校验（重要-5 顺序调整）。
     *
     * <p>返回 {@code sys_account.status}；账号不存在返回 0（调用方按 401）。<b>读取异常不吞</b>：
     * 抛 {@link ApiKeyAuthException#serviceUnavailable} → 拦截器写 503（与「账号异常/不存在 401」区分）。</p>
     */
    @Override
    public int readAccountStatus(UUID accountId) {
        if (accountId == null) {
            return 0;
        }
        try {
            return SystemContext.callAsAuthentication(() -> {
                QueryWrapper query = QueryWrapper.create()
                        .select(SYS_ACCOUNT.STATUS)
                        .where(SYS_ACCOUNT.ID.eq(accountId));
                SysAccount account = sysAccountService.getMapper().selectOneByQuery(query);
                if (account == null || account.getStatus() == null) {
                    return 0;
                }
                return account.getStatus();
            });
        } catch (RuntimeException e) {
            log.error("[API Key] 读取账号状态失败（fail-closed 503）: accountId={}", accountId, e);
            throw ApiKeyAuthException.serviceUnavailable("账号状态读取失败");
        }
    }

    /**
     * 为绑定账号加载 {@link LoginAccount} 快照（60s 短 TTL 缓存 + 代际版本失效）。
     *
     * <p>缓存命中直接返回缓存快照；未命中认证上下文内查账号（状态必须为 1）+ 构建快照，非空则写缓存。
     * <b>复审第 2 条</b>：代际在查库之前采样（{@code sampledGlobalGen}/{@code sampledAccountGen}），
     * 写入的条目带采样代际——「读旧 DB 快照 → 并发提交变更并 bump 代际 → 旧快照按新代际写回」的
     * 回填竞态由此消除（写回的是旧代际，下次读取代际不一致即失配）。采样失败不写缓存（fail-closed）。</p>
     *
     * <p>账号状态校验由拦截器在验签后调用 {@link #readAccountStatus(UUID)} 统一完成（本方法不重复查询）。</p>
     */
    @Override
    public LoginAccount buildLoginAccount(UUID accountId) {
        if (accountId == null) {
            return null;
        }
        LoginAccount cached = readAccountCache(accountId);
        if (cached != null) {
            return cached;
        }
        // 复审第 2 条：查库前先采样代际（采样值与条目一起写入，避免写入时采到 bump 后的新代际）
        Long sampledGlobalGen = currentGenOrNull(ACCOUNT_CACHE_GEN_KEY);
        Long sampledAccountGen = currentGenOrNull(ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId);
        return SystemContext.callAsAuthentication(() -> {
            SysAccount account = sysAccountService.getById(accountId);
            if (account == null || account.getStatus() == null || account.getStatus() != 1) {
                return null;
            }
            LoginAccount snapshot = permissionLoadService.buildLoginAccount(account);
            if (snapshot != null) {
                writeAccountCache(accountId, snapshot, sampledGlobalGen, sampledAccountGen);
            }
            return snapshot;
        });
    }

    @Override
    public void touchLastUsed(UUID apiKeyId) {
        if (apiKeyId == null) {
            return;
        }
        try {
            SysApiKey key = sysApiKeyService.getByIdInInternalContext(apiKeyId);
            if (key == null) {
                return;
            }
            long throttleSeconds = apiKeyProperties == null ? 60L : apiKeyProperties.effectiveLastUsedThrottleSeconds();
            String throttleKey = LAST_USED_PREFIX + ApiKeySigner.sha256Hex(key.getKey().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            // Redis 节流标记：SET NX 成功才写库（>60s 才写一次）；Redis 不可用时退回 last_used_at 比较
            boolean due;
            if (redisUtil != null && redisUtil.isAvailable()) {
                due = redisUtil.setIfAbsent(throttleKey, "1", throttleSeconds);
            } else {
                due = key.getLastUsedAt() == null
                        || key.getLastUsedAt().isBefore(LocalDateTime.now().minusSeconds(throttleSeconds));
            }
            if (!due) {
                return;
            }
            SystemContext.runAsInternal(() -> UpdateChain.of(SysApiKey.class)
                    .set(SYS_API_KEY.LAST_USED_AT, LocalDateTime.now())
                    .where(SYS_API_KEY.ID.eq(apiKeyId))
                    .update());
        } catch (Exception e) {
            // 节流更新失败不影响认证结果
            log.debug("[API Key] 更新 last_used_at 失败（已忽略）: keyId={}", apiKeyId, e);
        }
    }

    // ---------- 统一失效入口（供权限变更钩子 / Key 生命周期服务调用） ----------

    /**
     * 使 key 元数据缓存（{@code apikey:meta:{sha256(key)}}）立即失效：递增该 key 的元数据代际
     * （{@code apikey:meta:gen:{sha256(key)}}）并删除缓存条目。
     *
     * <p><b>复审第 2 条</b>：仅删除条目不够——并发「A 读旧 scopes → B 删 meta → A 写回旧 scopes」
     * 会让旧 scope 存活 ≤60s；代际递增后 A 写回的旧代际条目下次读取即失配（见 {@link MetaCacheEntry}）。
     * 删除失败/未命中不视为错误（代际递增才是失效的权威）。</p>
     *
     * @param apiKeyPublic key 公开标识（pk_...）
     * @return 新的元数据代际值
     * @throws RedisUtil.RedisAccessException Redis 不可用/执行异常（调用方决定告警/回滚）
     */
    public static long evictMetaCache(String apiKeyPublic, RedisUtil redisUtil) {
        if (apiKeyPublic == null || redisUtil == null) {
            return 0L;
        }
        byte[] keyBytes = apiKeyPublic.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String sha = ApiKeySigner.sha256Hex(keyBytes);
        long gen = redisUtil.incrementOrThrow(META_CACHE_GEN_PREFIX + sha, 1L);
        try {
            redisUtil.deleteOrThrow(META_CACHE_PREFIX + sha);
        } catch (RuntimeException e) {
            // 删除失败不视为错误：代际已递增，旧条目已失配
            org.slf4j.LoggerFactory.getLogger(ApiKeyAuthenticatorImpl.class)
                    .debug("[API Key] 删除元数据缓存失败（代际已递增，旧条目已失配，忽略）: sha={}", sha, e);
        }
        return gen;
    }

    /**
     * 使指定账号的快照缓存立即失效：递增该账号的代际版本号（{@code apikey:account:gen:{accountId}}）。
     *
     * <p>代际版本号写入的是「当前缓存条目对应的版本」——写缓存时记录当时的账号代际 gen，
     * 读取时 gen 不等即失配。{@code INCR} 后旧条目立即失配。</p>
     *
     * @return 新的代际版本号
     * @throws RedisUtil.RedisAccessException Redis 不可用/执行异常
     */
    public static long evictAccountCache(UUID accountId, RedisUtil redisUtil) {
        if (accountId == null || redisUtil == null) {
            return 0L;
        }
        return redisUtil.incrementOrThrow(ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId, 1L);
    }

    /** 使全部账号的快照缓存立即失效：递增全局代际版本号（{@code apikey:account:gen}）。 */
    public static long evictAllAccountCaches(RedisUtil redisUtil) {
        if (redisUtil == null) {
            return 0L;
        }
        return redisUtil.incrementOrThrow(ACCOUNT_CACHE_GEN_KEY, 1L);
    }

    // ---------- 缓存 / 解析（复审第 1/2 条：统一字符串序列化代际 + 采样-回填竞态闭环） ----------

    /**
     * 读 key 元数据缓存（带代际校验）：缓存条目 {@link MetaCacheEntry} 记录写入时的「该 key 的元数据代际」；
     * 读取时用与写入一致的字符串序列化读取当前代际（{@link RedisUtil#getLongOrThrow}），不一致即失配。
     *
     * <p><b>fail-closed</b>：代际读取失败（Redis 异常/不可用）→ 视为未命中（不返回可能已失效的缓存）；
     * 缓存值不是 {@link MetaCacheEntry}（旧格式/脏数据）→ 未命中。读取缓存本身失败 → 未命中（回退查库）。</p>
     */
    private ApiKeyCredential readCache(String key) {
        if (redisUtil == null || !redisUtil.isAvailable()) {
            return null;
        }
        try {
            Object value = redisUtil.get(META_CACHE_PREFIX + sha256(key));
            if (value instanceof MetaCacheEntry entry) {
                Long gen = sampleMetaGen(key);
                if (gen == null) {
                    // 代际读取失败：fail-closed 不命中（不返回可能已失效的旧凭据）
                    log.debug("[API Key] 元数据缓存代际读取失败（fail-closed 视为未命中）: key={}", key);
                    return null;
                }
                if (entry.metaGeneration() == gen) {
                    return entry.credential();
                }
                log.debug("[API Key] 元数据缓存代际失配（视为未命中）: key={}", key);
            }
        } catch (Exception e) {
            log.debug("[API Key] 读取元数据缓存失败（回退查库）: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 写 key 元数据缓存：写入的条目带「读库前采样的代际」（{@code sampledGen}）。
     *
     * <p>写入前再次校验当前代际仍等于采样值——若采样后、写前已发生失效（updateScopes 等 bump 了代际），
     * <b>不写</b>（否则会把旧 scopes 按旧代际写回，而下次读取会因代际更新而失配——本可避免的无效写入；
     * 更重要的是：只写「代际未变」的条目才能保证缓存条目总是与 DB 版本一致）。</p>
     */
    private void writeCache(String key, ApiKeyCredential credential, long sampledGen) {
        if (redisUtil == null) {
            return;
        }
        try {
            Long currentGen = sampleMetaGen(key);
            if (currentGen == null || currentGen != sampledGen) {
                // 采样后已失效（或代际读取失败）：不落缓存（fail-closed，避免把旧值按旧代际写回）
                log.debug("[API Key] 元数据代际在采样后变化（不落缓存）: key={}", key);
                return;
            }
            long ttl = apiKeyProperties == null ? 60L : apiKeyProperties.effectiveKeyCacheTtlSeconds();
            redisUtil.set(META_CACHE_PREFIX + sha256(key), new MetaCacheEntry(credential, sampledGen), ttl);
        } catch (Exception e) {
            log.debug("[API Key] 写入元数据缓存失败（忽略）: {}", e.getMessage());
        }
    }

    /**
     * 采样 key 元数据代际：{@code apikey:meta:gen:{sha256(key)}}（UTF-8 原样字符串 key，与
     * {@link RedisUtil#getLongOrThrow}/{@link RedisUtil#incrementOrThrow} 的序列化方式一致）。
     *
     * @return 代际值（键不存在→0）；Redis 不可用/读取异常返回 null（调用方按 fail-closed 不写/不命中）
     */
    private Long sampleMetaGen(String key) {
        if (redisUtil == null) {
            return null;
        }
        try {
            return redisUtil.getLongOrThrow(META_CACHE_GEN_PREFIX + sha256(key));
        } catch (RuntimeException e) {
            log.debug("[API Key] 读取元数据代际失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 读账号快照缓存：缓存条目记录写入时的「全局代际 + 账号代际」；读取时与当前代际不一致即失配
     * （失效后旧条目视为未命中，不再返回）。<b>fail-closed</b>：代际读取失败（Redis 异常）→ 未命中。
     */
    private LoginAccount readAccountCache(UUID accountId) {
        if (redisUtil == null || !redisUtil.isAvailable()) {
            return null;
        }
        try {
            Object value = redisUtil.get(ACCOUNT_CACHE_PREFIX + accountId);
            if (value instanceof AccountCacheEntry entry) {
                Long globalGen = currentGenOrNull(ACCOUNT_CACHE_GEN_KEY);
                Long accountGen = currentGenOrNull(ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId);
                if (globalGen == null || accountGen == null) {
                    // 代际读取失败：fail-closed 不命中
                    log.debug("[API Key] 账号快照缓存代际读取失败（fail-closed 视为未命中）: accountId={}", accountId);
                    return null;
                }
                if (entry.globalGeneration() == globalGen && entry.accountGeneration() == accountGen) {
                    return entry.account();
                }
                log.debug("[API Key] 账号快照缓存代际失配（视为未命中）: accountId={}", accountId);
            }
        } catch (Exception e) {
            log.debug("[API Key] 读取账号缓存失败（回退查询）: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 写账号快照缓存：使用「读库前采样的代际」（{@code sampledGlobalGen}/{@code sampledAccountGen}）。
     * 写入前再次校验当前代际仍等于采样值——采样后已失效（bump 过）或无法读取代际则不落缓存（fail-closed）。
     *
     * @param sampledGlobalGen  读库前采样的全局代际；null = 采样失败（不写）
     * @param sampledAccountGen 读库前采样的账号级代际；null = 采样失败（不写）
     */
    private void writeAccountCache(UUID accountId, LoginAccount snapshot,
                                   Long sampledGlobalGen, Long sampledAccountGen) {
        if (redisUtil == null || sampledGlobalGen == null || sampledAccountGen == null) {
            return;
        }
        try {
            Long curGlobal = currentGenOrNull(ACCOUNT_CACHE_GEN_KEY);
            Long curAccount = currentGenOrNull(ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId);
            if (curGlobal == null || curAccount == null
                    || curGlobal.longValue() != sampledGlobalGen || curAccount.longValue() != sampledAccountGen) {
                // 采样后已失效（或代际读取失败）：不落缓存
                log.debug("[API Key] 账号代际在采样后变化（不落缓存）: accountId={}", accountId);
                return;
            }
            long ttl = apiKeyProperties == null ? 60L : apiKeyProperties.effectiveAccountCacheTtlSeconds();
            AccountCacheEntry entry = new AccountCacheEntry(snapshot, sampledGlobalGen, sampledAccountGen);
            redisUtil.set(ACCOUNT_CACHE_PREFIX + accountId, entry, ttl);
        } catch (Exception e) {
            log.debug("[API Key] 写入账号缓存失败（忽略）: {}", e.getMessage());
        }
    }

    /** 读取代际版本号（UTF-8 字符串序列化，与 incrementOrThrow 配套）；读取失败/Redis 不可用返回 null。 */
    private Long currentGenOrNull(String genKey) {
        if (redisUtil == null) {
            return null;
        }
        try {
            return redisUtil.getLongOrThrow(genKey);
        } catch (RuntimeException e) {
            log.debug("[API Key] 读取缓存代际失败: key={}, {}", genKey, e.getMessage());
            return null;
        }
    }

    private static String sha256(String key) {
        return ApiKeySigner.sha256Hex(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * key 元数据缓存条目：凭据 + 写入时的「该 key 的元数据代际」。
     *
     * <p>读取时仅当代际与当前一致才命中；失效入口只需递增对应 key 的代际
     * （{@link #META_CACHE_GEN_PREFIX}+sha256(key)），O(1) 使旧条目立即失配。</p>
     */
    public record MetaCacheEntry(ApiKeyCredential credential,
                                 long metaGeneration) implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
    }

    /**
     * 账号快照缓存条目：快照 + 写入时的全局/账号代际版本号（JDK 序列化写入 Redis）。
     *
     * <p>读取时仅当代际与当前一致才命中；失效入口只需 {@code INCR} 代际键，O(1) 使旧条目立即失配。</p>
     */
    public record AccountCacheEntry(LoginAccount account,
                                    long globalGeneration,
                                    long accountGeneration) implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
    }

    /** 解析 scopes JSON 数组（脏数据/非数组按空集处理：fail-closed，不放行任何 scope）。 */
    static Set<String> parseScopes(String scopesJson) {
        if (scopesJson == null || scopesJson.isBlank()) {
            return Set.of();
        }
        try {
            List<String> parsed = new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(scopesJson, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {
                    });
            if (parsed == null) {
                return Set.of();
            }
            return parsed.stream().filter(s -> s != null && !s.isBlank()).map(String::trim).collect(java.util.stream.Collectors.toSet());
        } catch (Exception e) {
            log.warn("[API Key] scopes JSON 解析失败，按空集 fail-closed: {}", e.getMessage());
            return Set.of();
        }
    }
}
