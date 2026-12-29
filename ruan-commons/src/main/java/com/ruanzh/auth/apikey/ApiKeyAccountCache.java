package com.ruanzh.auth.apikey;

import com.ruanzh.util.RedisUtil;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * API Key 认证缓存键与统一失效入口（commons 层共享，避免 system ↔ user 的类依赖）。
 *
 * <p>API Key 认证的元数据缓存（{@code apikey:meta:v2:{sha256(key)}}）、账号快照缓存
 * （{@code apikey:account:{accountId}}）与 last_used 节流标记（{@code apikey:lastused:{sha256(key)}}）
 * 的键前缀集中在此；失效入口（{@link #evictMetaCache}/{@link #evictAccountCache}/
 * {@link #evictAllAccountCaches}）由认证实现类（{@code ruan-module-user} 的
 * {@code ApiKeyAuthenticatorImpl}）和系统模块（{@code SysAccountServiceImpl}、
 * {@code SysAccountBizService}）共同调用——这样 {@code ruan-module-system} 不再 import
 * {@code ruan-module-user} 的实现类，依赖方向保持 user → system → commons，无循环。</p>
 *
 * <p>失效方式：递增代际版本号（O(1) 使旧条目立即失配；代际键不带 TTL，只增不减，体量固定），
 * 缓存条目记录写入时的代际，读取时比对不一致即视为未命中。实现细节见
 * {@code ApiKeyAuthenticatorImpl}。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class ApiKeyAccountCache {

    private ApiKeyAccountCache() {
    }

    /**
     * key 元数据短 TTL 缓存键前缀：{@code apikey:meta:v2:{sha256(key)}}。
     *
     * <p>v2 前缀（配合 {@link ApiKeyAuthenticator.ApiKeyCredential} 的 {@code serialVersionUID=2L}
     * 与 {@code allowedPermissionCodes} 字段）使旧版 {@code apikey:meta:*} 缓存条目立即失配，
     * 不解析旧粗码、不做粗码映射。</p>
     */
    public static final String META_CACHE_PREFIX = "apikey:meta:v2:";

    /** key 元数据缓存的「按 key 代际版本」键前缀：{@code apikey:meta:v2:gen:{sha256(key)}}。 */
    public static final String META_CACHE_GEN_PREFIX = META_CACHE_PREFIX + "gen:";

    /** LoginAccount 短 TTL 缓存键前缀：{@code apikey:account:{accountId}}。 */
    public static final String ACCOUNT_CACHE_PREFIX = "apikey:account:";

    /** 账号快照缓存全局代际版本键（失效 = INCR）：{@code apikey:account:gen}。 */
    public static final String ACCOUNT_CACHE_GEN_KEY = ACCOUNT_CACHE_PREFIX + "gen";

    /** 账号快照缓存账号级代际版本键前缀：{@code apikey:account:gen:{accountId}}。 */
    public static final String ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX = ACCOUNT_CACHE_PREFIX + "gen:";

    /** last_used_at 节流标记键前缀：{@code apikey:lastused:{sha256(key)}}。 */
    public static final String LAST_USED_PREFIX = "apikey:lastused:";

    /**
     * 使 key 元数据缓存（{@code apikey:meta:v2:{sha256(key)}}）立即失效：递增该 key 的元数据代际
     * （{@code apikey:meta:v2:gen:{sha256(key)}}）并删除缓存条目。
     *
     * <p>仅删除条目不够——并发「A 读旧 allowedPermissionCodes → B 删 meta → A 写回旧值」会让旧权限
     * 存活 ≤60s；代际递增后 A 写回的旧代际条目下次读取即失配。删除失败/未命中不视为错误
     * （代际递增才是失效的权威）。</p>
     *
     * @param apiKeyPublic key 公开标识（pk_...）
     * @param redisUtil    Redis 工具
     * @return 新的元数据代际值
     * @throws RedisUtil.RedisAccessException Redis 不可用/执行异常（调用方决定告警/回滚）
     */
    public static long evictMetaCache(String apiKeyPublic, RedisUtil redisUtil) {
        if (apiKeyPublic == null || redisUtil == null) {
            return 0L;
        }
        String sha = sha256(apiKeyPublic);
        long gen = redisUtil.incrementOrThrow(META_CACHE_GEN_PREFIX + sha, 1L);
        try {
            redisUtil.deleteOrThrow(META_CACHE_PREFIX + sha);
        } catch (RuntimeException e) {
            // 删除失败不视为错误：代际已递增，旧条目已失配
            org.slf4j.LoggerFactory.getLogger(ApiKeyAccountCache.class)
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
     * @param accountId 账号 ID（null 返回 0，不做任何事）
     * @param redisUtil Redis 工具
     * @return 新的代际版本号
     * @throws RedisUtil.RedisAccessException Redis 不可用/执行异常
     */
    public static long evictAccountCache(UUID accountId, RedisUtil redisUtil) {
        if (accountId == null || redisUtil == null) {
            return 0L;
        }
        return redisUtil.incrementOrThrow(ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId, 1L);
    }

    /**
     * 使全部账号的快照缓存立即失效：递增全局代际版本号（{@code apikey:account:gen}）。
     *
     * @param redisUtil Redis 工具
     * @return 新的全局代际版本号
     */
    public static long evictAllAccountCaches(RedisUtil redisUtil) {
        if (redisUtil == null) {
            return 0L;
        }
        return redisUtil.incrementOrThrow(ACCOUNT_CACHE_GEN_KEY, 1L);
    }

    /** 对 key 公开标识求 SHA-256 hex（与缓存键/节流键的 sha256(key) 口径一致）。 */
    public static String sha256(String key) {
        return ApiKeySigner.sha256Hex(key.getBytes(StandardCharsets.UTF_8));
    }
}
