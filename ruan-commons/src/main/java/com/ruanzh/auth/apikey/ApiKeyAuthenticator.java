package com.ruanzh.auth.apikey;

import com.ruanzh.common.LoginAccount;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * API Key 认证的数据访问 SPI：由业务模块（{@code ruan-module-system}）实现，基建层（{@code ruan-commons}）拦截器调用。
 *
 * <p>本接口的方法都在 {@code SystemContext.callAsAuthentication(...)} 认证上下文中执行
 * （方言只放行 {@code AUTH_METADATA_TABLES} 白名单表）。实现方负责：</p>
 * <ul>
 *     <li>{@link #resolveCredential(String)}：在认证上下文内查 {@code sys_api_key} + {@code sys_account}，
 *         返回 key 元数据（含 revoked / deleted / expires_at / allowed_permission_codes / secret_hash / 账号状态与账号ID）；</li>
 *     <li>{@link #buildLoginAccount(UUID)}：在认证上下文内为绑定账号加载 {@link LoginAccount} 快照
 *         （权限/角色/部门），供 {@code LoginAccountContextInterceptor} 直接 bind。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
public interface ApiKeyAuthenticator {

    /**
     * 解析 key 公开标识对应的凭据元数据（含绑定账号）。
     *
     * @param apiKeyPublic 公开标识（pk_...）
     * @return 凭据元数据；key 不存在或账号不存在时返回 null（调用方按 401 处理）
     */
    ApiKeyCredential resolveCredential(String apiKeyPublic);

    /**
     * 在认证上下文内为绑定账号加载 {@link LoginAccount} 快照。
     *
     * <p><b>重要-2 闭环</b>：实现方对该账号的快照做 60s 短 TTL 缓存；缓存值记录写入时的「代际版本号」
     * （全局代际 {@code apikey:account:gen} + 账号级代际 {@code apikey:account:gen:{accountId}}），
     * 权限/角色/部门/菜单/账号变更时由失效入口递增代际使旧缓存立即失配；TTL 60s 仅作为失效失败时的兜底。
     * 写缓存以「读库前采样的代际」为准（采样后再读库 + 写缓存，写入的条目带采样代际，避免采样与写之间的
     * 失效被回填旧数据）。缓存命中时不查询账号状态——状态校验由调用方在验签后通过
     * {@link #readAccountStatus(UUID)} 统一完成（一次请求仅一次状态查询）。</p>
     *
     * <p><b>小项 2（参数清理）</b>：原签名 {@code buildLoginAccount(UUID accountId, int accountStatus)}
     * 的 {@code accountStatus} 参数在实现中已不使用（账号状态校验唯一权威是拦截器验签后调用的
     * {@link #readAccountStatus(UUID)}，缓存命中直接返回快照）；已清理为单参数 {@code buildLoginAccount(UUID)}，
     * 不再传调用方已校验的冗余状态。</p>
     *
     * @param accountId sys_account.id
     * @return 登录账户快照；账号缺失或加载失败返回 null（调用方 fail-closed）
     */
    LoginAccount buildLoginAccount(UUID accountId);

    /**
     * 轻量读取绑定账号当前状态（单列查询 {@code sys_account.status}）：用于验签后做**实时**状态校验，
     * 是账号状态的<b>唯一权威</b>（缓存凭据里的 {@link ApiKeyCredential#accountStatus()} 不得作为拒绝依据，
     * 否则「账号禁用→重新启用」在缓存期内会被误拒）。
     *
     * <p>返回 {@code sys_account.status} 原始值；账号不存在返回 {@code 0}（与「状态异常」同档，
     * 调用方按 401 拒绝）。**依赖/读取失败必须抛出异常**（不得吞掉返回 0——调用方据此区分
     * 「账号不存在/已冻结(401)」与「依赖故障(503)」）。</p>
     *
     * @param accountId sys_account.id
     * @return sys_account.status（不存在返回 0）
     * @throws RuntimeException 依赖故障时抛出（拦截器转 503 fail-closed）
     */
    default int readAccountStatus(UUID accountId) {
        // 兼容旧实现/测试桩：无实时状态源时按「状态正常」处理（真实实现必须覆盖）
        return 1;
    }

    /**
     * 认证成功后节流记录 {@code last_used_at}（>60s 才写库，避免每请求写放大）。异常由调用方吞掉，不影响认证结果。
     *
     * @param apiKeyId sys_api_key.id
     */
    void touchLastUsed(UUID apiKeyId);

    /**
     * key 元数据（sys_api_key 一行 + 绑定账号状态）。
     *
     * <p><b>必须可 JDK 序列化</b>：{@code ApiKeyAuthenticatorImpl} 把本对象写入 Redis 元数据缓存
     * （{@code apikey:meta:v2:{sha256(key)}}），{@code RedisUtil} 默认使用
     * {@code JdkSerializationRedisSerializer}。不实现 {@link java.io.Serializable} 会在写入/读取时
     * 抛 {@code NotSerializableException}，缓存永远不命中。字段全部是 JDK 可序列化类型
     * （{@code UUID}/{@code String}/{@code Set}/{@code LocalDateTime}/{@code boolean}/{@code int}），
     * 其中 {@code allowedPermissionCodes} 由紧凑构造器规范化为不可变集合（空集合 fail-closed）。
     * {@code serialVersionUID=2L} 与 {@code apikey:meta:v2:} 缓存键前缀共同使旧版缓存条目立即失配。</p>
     *
     * @param apiKeyId               sys_api_key.id
     * @param apiKeyPublic           公开标识 pk_...
     * @param accountId              绑定的 sys_account.id
     * @param secretHash             hex(SHA-256(secret))，64 位小写 hex
     * @param allowedPermissionCodes 允许的三段式接口权限码集合（key 侧上限，空集 fail-closed）
     * @param revoked                是否吊销
     * @param deleted                是否逻辑删除
     * @param expiresAt              过期时间，null=永不过期
     * @param accountStatus          绑定账号状态（sys_account.status）**仅供参考**：不作为拒绝依据，
     *                               实时状态以 {@link #readAccountStatus(UUID)} 为唯一权威（复审第 3 条）
     */
    record ApiKeyCredential(UUID apiKeyId,
                            String apiKeyPublic,
                            UUID accountId,
                            String secretHash,
                            Set<String> allowedPermissionCodes,
                            boolean revoked,
                            boolean deleted,
                            LocalDateTime expiresAt,
                            int accountStatus) implements java.io.Serializable {

        private static final long serialVersionUID = 2L;

        public ApiKeyCredential {
            allowedPermissionCodes = allowedPermissionCodes == null
                    ? Set.of() : Set.copyOf(allowedPermissionCodes);
        }
    }
}
