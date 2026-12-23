package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.ruanzh.ErrorCode;
import com.ruanzh.apikey.ApiKeyAuth;
import com.ruanzh.apikey.ApiKeyInterceptor;
import com.ruanzh.apikey.ApiKeySigner;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysApiKeyMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysApiKey;
import com.ruanzh.sys.entity.dto.SysApiKeyCreateDto;
import com.ruanzh.sys.entity.dto.SysApiKeyQueryDto;
import com.ruanzh.sys.entity.vo.SysApiKeyCreatedVO;
import com.ruanzh.sys.entity.vo.SysApiKeyVO;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysApiKeyService;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.sys.entity.table.SysApiKeyTableDef.SYS_API_KEY;

/**
 * API Key 生命周期服务实现（全局认证基建）。
 *
 * <p>关键约束：</p>
 * <ul>
 *     <li>key 字符串永不复用（每次创建/轮换重新生成 {@code pk_}；唯一键 {@code uk_sys_api_key_key}）；</li>
 *     <li>secret（{@code sk_}）仅创建/轮换时返回一次，库里只存 {@code secret_hash=hex(SHA-256(secret))}；</li>
 *     <li>吊销/轮换只置 {@code revoked=1} 并写 Redis 黑名单（{@code apikey:revoked:{sha256(key)}}），
 *         不物理删、不逻辑删行（历史审计按 key 归属）；</li>
 *     <li><b>黑名单先于事务提交，缓存失效在提交后</b>：吊销/轮换在事务内写黑名单（失败直接抛 503 → DB 回滚，
 *         不产生「已吊销但未入黑名单」的半生效）；事务回滚时 {@code afterCompletion(ROLLED_BACK)} 补偿删黑名单，
 *         事务提交后 {@code afterCommit} 做三件事：兜底补写黑名单（失败仅告警）、失效 key 元数据缓存
 *         {@code apikey:meta:{sha256(key)}}、失效账号快照缓存（递增代际）。<b>所有缓存失效都在提交后执行</b>，
 *         消除「清缓存后、提交前」并发请求把旧数据回填进缓存的竞态；失效失败只告警——黑名单已提交前写入
 *         保证吊销即时生效，meta 缓存 TTL 60s 仅作为失效失败时的兜底。{@code updateScopes} 的缓存失效
 *         同样在 afterCommit 执行（提交前旧 scope 仍可命中缓存，提交后立即失配）；</li>
 *     <li><b>fail-closed 取舍（小项 2，接受的风险）</b>：黑名单在 DB 提交<b>之前</b>写入 Redis，
 *         因此进程若在「写黑名单后、DB 提交前」崩溃/被杀（未走到 afterCompletion 回滚补偿），
 *         旧 key 会被黑名单挡到 TTL 过期（最长到 key 的 expires_at，永不过期 key 则一直挡到人工清理）——
 *         即 <b>false deny</b>：已吊销/轮换的旧 key 可能被误挡，但绝不会出现「DB 已吊销而黑名单未写」
 *         的 false allow。该取舍优先保证安全（不误放行），false deny 的恢复路径是人工删黑名单键；
 *         若反过来「先提交后写黑名单」，崩溃窗口会变成「旧 key 仍可用」，不可接受。</li>
 *     <li>轮换响应一定拿到新 secret（新 pk_ + 新 sk_ 只在提交成功后返回；提交失败整体回滚，旧 key 仍可用）；</li>
 *     <li>不写 sys_login_log。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysApiKeyServiceImpl extends BaseServiceImpl<SysApiKeyMapper, SysApiKey> implements SysApiKeyService {

    /** 公开标识随机部分：16 位小写 base36 字符（满足 pk_[0-9a-z]{8,28}）。 */
    private static final int KEY_RANDOM_LENGTH = 16;

    /** secret 随机字节数：256bit 熵（hex 64 位）。 */
    private static final int SECRET_RANDOM_BYTES = 32;

    private static final String BASE36 = "0123456789abcdefghijklmnopqrstuvwxyz";

    private static final SecureRandom RANDOM = new SecureRandom();

    /** 列表每页上限。 */
    private static final int MAX_PAGE_SIZE = 200;

    private final SysAccountService sysAccountService;
    private final RedisUtil redisUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysApiKeyCreatedVO create(SysApiKeyCreateDto dto) {
        IssuedKey issued = issueKey(dto.scopes());
        String secret = issued.secret();
        SysApiKey entity = new SysApiKey();
        entity.setAccountId(dto.accountId());
        entity.setName(dto.name() == null ? null : dto.name().trim());
        entity.setKey(issued.key());
        entity.setSecretHash(ApiKeySigner.secretHash(secret));
        entity.setScopes(scopesToJson(issued.scopes()));
        entity.setExpiresAt(dto.expiresAt());
        entity.setRevoked(0);
        // 走三步式创建：createCheck 校验绑定账号存在且状态正常（不存在 → DATA_NOT_FOUND，状态异常 → DATA_INVALID）
        createEntity(entity);
        return new SysApiKeyCreatedVO(entity.getId(), entity.getAccountId(), entity.getName(),
                entity.getKey(), secret, issued.scopes(), entity.getExpiresAt(), entity.getCreated());
    }

    @Override
    public Page<SysApiKeyVO> pageQuery(SysApiKeyQueryDto dto) {
        SysApiKeyQueryDto query = dto != null ? dto : new SysApiKeyQueryDto(null, null, null, null);
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (query.accountId() != null) {
            queryWrapper.and(SYS_API_KEY.ACCOUNT_ID.eq(query.accountId()));
        }
        if (query.name() != null && !query.name().isBlank()) {
            queryWrapper.and(SYS_API_KEY.NAME.like("%" + query.name().trim() + "%"));
        }
        queryWrapper.orderBy(SYS_API_KEY.CREATED.desc());
        int pageNum = query.pageNum() != null && query.pageNum() > 0 ? query.pageNum() : 1;
        int pageSize = query.pageSize() != null && query.pageSize() > 0
                ? Math.min(query.pageSize(), MAX_PAGE_SIZE) : 20;
        Page<SysApiKey> page = page(new Page<>(pageNum, pageSize), queryWrapper);
        List<SysApiKeyVO> rows = page.getRecords().stream().map(SysApiKeyServiceImpl::toVo).toList();
        Page<SysApiKeyVO> result = new Page<>(page.getPageNumber(), page.getPageSize(), page.getTotalRow());
        result.setRecords(rows);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(UUID id) {
        SysApiKey key = requireExisting(id);
        if (Integer.valueOf(1).equals(key.getRevoked())) {
            return;
        }
        // 重要-6：条件更新（WHERE revoked=0 AND version=?）——先读后写不加锁时两个并发请求都能读到
        // revoked=0 并各自成功；条件更新把「置 1」本身做成原子判定，只有 affected==1 的一方继续
        // 写黑名单/清缓存。
        if (!markRevokedConditionally(key)) {
            // 重要-6 复审（2B 最终）：条件未命中不能直接当「已吊销 = 幂等」返回。
            // 未命中的原因可能是并发 updateScopes 先提交（只改 scopes/version，revoked 仍 0）——
            // 此时旧 key 仍可继续调用，报成功会让调用方误以为已吊销。必须「当前读」最新行再判定：
            //   - 行已不存在 → 404
            //   - 最新行 revoked=1 → 确实已吊销，幂等返回（不重复写黑名单/清缓存）
            //   - 最新行 revoked=0（被并发修改/其他字段变化）→ 抛 CONFLICT(409)，让调用方刷新重试。
            SysApiKey latest = reloadForUpdate(id);
            if (latest == null) {
                throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "API Key 不存在: " + id);
            }
            if (Integer.valueOf(1).equals(latest.getRevoked())) {
                log.debug("[API Key] 吊销条件未命中但最新行已吊销（幂等返回）: id={}", id);
                return;
            }
            throw new BusinessException(ErrorCode.CONFLICT, "API Key 已被并发修改，请刷新后重试");
        }
        // 事务内先写黑名单 + 清元数据缓存 + 清账号快照缓存：失败直接抛 503 → DB 回滚
        // （不会「DB 已吊销但黑名单没写上」）；事务提交失败时由 afterCompletion(ROLLED_BACK) 补偿删黑名单，
        // 避免旧 key 被误杀。fail-closed 取舍见类注释：进程在「写黑名单后、DB 提交前」崩溃时，
        // 旧 key 会被黑名单挡到 TTL 过期（false deny，接受的风险）。
        writeBlacklistAndEvictMeta(key);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysApiKeyCreatedVO rotate(UUID id) {
        SysApiKey oldKey = requireExisting(id);
        if (Integer.valueOf(1).equals(oldKey.getRevoked())) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "API Key 已吊销，无法轮换");
        }
        // 1) 旧行条件吊销（WHERE revoked=0 AND version=?）：两个并发 rotate 只有 affected==1 的一方继续，
        //    另一方的 UPDATE 命中 0 行 → 抛 CONFLICT(409) 并回滚，绝不签发第二把有效新 key（重要-6）。
        //    条件更新失败直接抛 409 → 整体回滚（不会出现「旧 key 未失效就发新 secret」）。
        if (!markRevokedConditionally(oldKey)) {
            throw new BusinessException(ErrorCode.CONFLICT, "API Key 已被并发轮换或吊销，请刷新后重试");
        }
        writeBlacklistAndEvictMeta(oldKey);
        // 2) 新建一行（new pk_ + new sk_），同一账户名/scope/过期时间
        IssuedKey issued = issueKey(readScopes(oldKey.getScopes()));
        SysApiKey fresh = new SysApiKey();
        fresh.setAccountId(oldKey.getAccountId());
        fresh.setName(oldKey.getName());
        fresh.setKey(issued.key());
        fresh.setSecretHash(ApiKeySigner.secretHash(issued.secret()));
        fresh.setScopes(scopesToJson(issued.scopes()));
        fresh.setExpiresAt(oldKey.getExpiresAt());
        fresh.setRevoked(0);
        createEntity(fresh);
        return new SysApiKeyCreatedVO(fresh.getId(), fresh.getAccountId(), fresh.getName(),
                fresh.getKey(), issued.secret(), issued.scopes(), fresh.getExpiresAt(), fresh.getCreated());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysApiKeyVO updateScopes(UUID id, List<String> scopes) {
        SysApiKey key = requireExisting(id);
        List<String> normalized = normalizeScopes(scopes);
        // 重要-6：条件更新（WHERE id=? AND revoked=0 AND version=?）——防并发 rotate/revoke 已把旧行
        // 置 revoked=1 后本请求仍按旧读值改写已吊销行（写后到已吊销行属幽灵写入）；也防两个并发改 scope
        // 互相覆盖（乐观锁 version 递增）。affected==0 时按最新状态区分 409（已吊销/并发变更）与 404。
        boolean updated = UpdateChain.of(SysApiKey.class)
                .set(SYS_API_KEY.SCOPES, scopesToJson(normalized))
                .set(SYS_API_KEY.VERSION, nextVersion(key))
                .where(SYS_API_KEY.ID.eq(id))
                .and(SYS_API_KEY.REVOKED.eq(0))
                .and(SYS_API_KEY.VERSION.eq(currentVersion(key)))
                .update();
        if (!updated) {
            throw scopesConditionMissed(id);
        }
        key.setScopes(scopesToJson(normalized));
        key.setVersion(nextVersion(key));
        // 重要-2 闭环：scope 回收立即生效——失效 key 元数据缓存 + 账号快照缓存（旧快照里
        // roles/permissions 仍含旧值）。失效在事务提交后执行：避免「清缓存后、提交前」并发请求
        // 读到未提交前的旧 scopes 又把旧数据回填进缓存（竞态）。
        runAfterCommit(() -> {
            evictMetaCacheQuietly(key.getKey());
            evictAccountCacheQuietly(key.getAccountId());
        });
        return toVo(key);
    }

    /** version 为 null（历史行/测试夹具）按 0 处理：与 DB 默认值 0 对齐。 */
    private static long currentVersion(SysApiKey key) {
        return key.getVersion() == null ? 0L : key.getVersion();
    }

    /** 条件更新写入的下一个 version（乐观锁递增 1）。 */
    private static long nextVersion(SysApiKey key) {
        return currentVersion(key) + 1L;
    }

    /**
     * updateScopes 条件更新未命中（0 行）时判定原因：用「当前读」重新取最新行（避免 REPEATABLE READ
     * 旧快照把「行已不存在」误报成 409）——已不存在 → 404；已吊销或版本/状态变化（并发 rotate/revoke/
     * 并发改 scope）→ 409。
     */
    private BusinessException scopesConditionMissed(UUID id) {
        SysApiKey latest = reloadForUpdate(id);
        if (latest == null) {
            return new BusinessException(ErrorCode.DATA_NOT_FOUND, "API Key 不存在: " + id);
        }
        return new BusinessException(ErrorCode.CONFLICT, "API Key 已变更（已吊销/并发修改），请刷新后重试");
    }

    /**
     * 事务提交后执行（有事务同步器时注册 afterCommit；无事务时立即执行）：
     * 所有「缓存失效」类副作用统一在提交后执行，消除「清缓存后、提交前」并发回填旧缓存的竞态。
     */
    private static void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        action.run();
                    } catch (RuntimeException e) {
                        log.warn("[API Key] 事务提交后失效缓存异常（忽略，TTL 兜底）", e);
                    }
                }
            });
        } else {
            action.run();
        }
    }

    // ---------- 校验 / 常量 ----------

    @Override
    public SysApiKey createCheck(SysApiKey entity) {
        if (entity.getAccountId() == null) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "绑定账户不能为空");
        }
        // 重要-7（方案①）：绑定账号校验读 sys_account 必须在受控内部身份下——非超管的「系统管理员」
        // （持 sys:apikey:manage 但非 admin 角色）session 的 SELF_ONLY/DEPT 数据权限会对 sys_account
        // 注入 dept_id/owner 过滤，查不到未授权账号就误报「不存在」。该读取只做存在性/状态校验，
        // 是无行级可见性语义的基础设施校验，用 SystemContext.callAsInternal（受控、仅此一处）。
        SysAccount account = com.ruanzh.context.SystemContext.callAsInternal(
                () -> sysAccountService.getById(entity.getAccountId()));
        if (account == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "绑定账户不存在: " + entity.getAccountId());
        }
        if (account.getStatus() == null || account.getStatus() != 1) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "绑定账户状态异常，不能创建 API Key");
        }
        return entity;
    }

    /**
     * 认证器节流更新用：系统内部读取 key 行（认证上下文外，显式内部查询，避免匿名 1=0）。
     */
    public SysApiKey getByIdInInternalContext(UUID id) {
        if (id == null) {
            return null;
        }
        return com.ruanzh.context.SystemContext.callAsInternal(() -> getById(id));
    }

    /**
     * 读 key 行（生命周期操作入口）：{@code sys_api_key} 已注册元数据豁免表（重要-7 方案①），
     * 普通查询不再对非超管注入 1=0；此处仍按原样直接 getById（豁免已覆盖管理员权限访问的可见性）。
     */
    private SysApiKey requireExisting(UUID id) {
        SysApiKey key = id == null ? null : getById(id);
        if (key == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "API Key 不存在: " + id);
        }
        return key;
    }

    /**
     * 条件吊销（不删行，保留历史审计归属）：{@code UPDATE sys_api_key SET revoked=1, version=version+1
     * WHERE id=? AND revoked=0 AND version=?}，返回受影响行数是否为 1。
     *
     * <p><b>重要-6（并发无锁）</b>：先读 {@code requireExisting} 再无条件 {@code UPDATE ... WHERE id=?} 时，
     * 两个并发 rotate 都能读到 {@code revoked=0} 并各自成功 → 产生两把有效新 key。条件更新把「是否仍是
     * 未吊销的同一版本」交给 DB 原子判定：只有 affected==1 的一方继续写黑名单/签发新 key。</p>
     *
     * <p><b>条件未命中的判定由调用方负责</b>：本方法只返回 false（不抛业务异常）；调用方必须
     * 「当前读」最新行（{@link #reloadForUpdate(UUID)}）来区分「确实已吊销（幂等）」与
     * 「被并发修改、revoked 仍为 0（必须 409 让调用方刷新重试）」——见 {@link #revoke(UUID)}。
     * rotate 场景未命中直接 409（无论已吊销还是并发修改，结果都是拒绝轮换）。</p>
     *
     * @param key 当前读到的 key 行（提供 id 与 version）
     * @return true 表示本次成功置 revoked=1；false 表示条件未命中（需调用方判定原因）
     */
    private boolean markRevokedConditionally(SysApiKey key) {
        boolean updated = UpdateChain.of(SysApiKey.class)
                .set(SYS_API_KEY.REVOKED, 1)
                .set(SYS_API_KEY.VERSION, nextVersion(key))
                .where(SYS_API_KEY.ID.eq(key.getId()))
                .and(SYS_API_KEY.REVOKED.eq(0))
                .and(SYS_API_KEY.VERSION.eq(currentVersion(key)))
                .update();
        if (!updated) {
            return false;
        }
        key.setRevoked(1);
        key.setVersion(nextVersion(key));
        return true;
    }

    /**
     * 「当前读」最新行（重要-6 复审）：{@code SELECT ... WHERE id=? FOR UPDATE}。
     *
     * <p><b>为什么不能用普通 getById 复查</b>：条件更新（UPDATE）命中 0 行后，本事务若在 MySQL
     * REPEATABLE READ 下继续做普通 SELECT，会读到本事务第一次读建立的一致性快照（旧值）；
     * 并发请求已经提交了 revoke/updateScopes 新版本，普通 SELECT 仍返回旧行（revoked=0），
     * 会误判为「并发修改」或误判为 404。{@code FOR UPDATE} 是当前读：读取最新已提交版本并加行锁，
     * 与条件更新看到的最新状态一致。行已被删除时返回 null。</p>
     *
     * @param id key 主键
     * @return 最新行（不存在返回 null）
     */
    private SysApiKey reloadForUpdate(UUID id) {
        if (id == null) {
            return null;
        }
        return com.ruanzh.context.SystemContext.callAsInternal(() -> {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .from(SYS_API_KEY)
                    .where(SYS_API_KEY.ID.eq(id))
                    .forUpdate();
            return getMapper().selectOneByQuery(queryWrapper);
        });
    }

    /**
     * 事务内写吊销黑名单 + 提交后失效 key 元数据缓存 / 账号快照缓存。
     *
     * <p><b>黑名单</b>（提交前）：fail-closed 外部副作用，失败直接抛 503 业务异常 → 调用方
     * {@code @Transactional(rollbackFor = Exception.class)} 回滚 DB，不产生「DB 已吊销但黑名单没写上」的
     * 半生效状态。成功写入后注册 {@code afterCompletion}：事务回滚时补偿删黑名单，避免旧 key 被误杀。</p>
     *
     * <p><b>缓存失效</b>（提交后，重要-2 闭环）：key 元数据缓存 {@code apikey:meta:{sha256(key)}} 与
     * 账号快照缓存 {@code apikey:account:{accountId}} 的失效放到 {@code afterCommit}——若在事务内清、
     * 提交前并发请求读到旧 DB 数据又把旧值写回缓存，会形成「已清但又被回填」的竞态。
     * 提交后失效失败只告警（黑名单提交前已写，吊销仍即时生效；meta 缓存 TTL 60s 兜底）。</p>
     */
    private void writeBlacklistAndEvictMeta(SysApiKey key) {
        if (redisUtil == null) {
            throw new BusinessException(503, "吊销黑名单写入失败，操作未生效");
        }
        String blacklistKey = ApiKeyInterceptor.revokedKey(key.getKey());
        long ttlSeconds = blacklistTtlSeconds(key.getExpiresAt());
        boolean written;
        try {
            written = ttlSeconds < 0
                    ? redisUtil.set(blacklistKey, "1")
                    : redisUtil.set(blacklistKey, "1", ttlSeconds);
        } catch (RuntimeException e) {
            log.error("[API Key] 吊销黑名单写入 Redis 异常（fail-closed）: key={}", key.getKey(), e);
            throw new BusinessException(503, "吊销黑名单写入失败，操作未生效");
        }
        if (!written) {
            log.error("[API Key] 吊销黑名单写入 Redis 失败（fail-closed）: key={}", key.getKey());
            throw new BusinessException(503, "吊销黑名单写入失败，操作未生效");
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                        // 事务回滚（如后续步骤失败/提交失败）：补偿删掉黑名单，避免旧 key 被误杀
                        compensateBlacklist(blacklistKey, key.getKey());
                    }
                }

                @Override
                public void afterCommit() {
                    // 提交后失效缓存（元数据 + 账号快照）：失败只告警，不影响已提交结果
                    evictMetaCacheOrWarn(key.getKey(), "吊销");
                    evictAccountCacheOrWarn(key.getAccountId(), "吊销");
                    // 兜底：提交后若黑名单被外部误删（如误清 Redis），补写一次；失败只告警不抛，绝不影响响应
                    bestEffortBlacklistRetry(blacklistKey, ttlSeconds, key.getKey());
                }
            });
        } else {
            // 无事务同步器（单测/非事务调用）：立即失效缓存
            evictMetaCacheOrWarn(key.getKey(), "吊销");
            evictAccountCacheOrWarn(key.getAccountId(), "吊销");
        }
    }

    /** 黑名单 TTL：与 key 的 expires_at 一致（null=永不过期）；已过期按 1s 兜底。 */
    private static long blacklistTtlSeconds(LocalDateTime expiresAt) {
        if (expiresAt == null) {
            return -1L;
        }
        long remaining = Duration.between(LocalDateTime.now(), expiresAt).toSeconds();
        return Math.max(remaining, 1L);
    }

    /**
     * 事务回滚补偿：删掉事务内已写入的黑名单（三态 deleteOrThrow + 按结果告警，小项 1）。
     *
     * <p>补偿失败只告警不抛（事务已回滚，抛异常只会掩盖原始失败）；删除返回 false 表示键本不存在
     * （可能已被 TTL 清理），不视为故障但记录告警以便排查。</p>
     */
    private void compensateBlacklist(String blacklistKey, String apiKeyPublic) {
        try {
            boolean deleted = redisUtil.deleteOrThrow(blacklistKey);
            if (!deleted) {
                log.warn("[API Key] 事务回滚后补偿删黑名单未命中（键已不存在/已被清理，请人工确认）: key={}",
                        apiKeyPublic);
            }
        } catch (RuntimeException e) {
            log.warn("[API Key] 事务回滚后补偿删黑名单失败（请人工确认）: key={}", apiKeyPublic, e);
        }
    }

    /**
     * 提交后兜底重试：确认黑名单仍在（不存在则补写）；失败只告警，不再抛异常影响响应。
     *
     * <p>小项 1：{@code redisUtil.set} 返回 false（Redis 写了但失败/不可用）必须显式告警，
     * 不再静默忽略；抛异常同样只告警。</p>
     */
    private void bestEffortBlacklistRetry(String blacklistKey, long ttlSeconds, String apiKeyPublic) {
        try {
            boolean written = ttlSeconds < 0
                    ? redisUtil.set(blacklistKey, "1")
                    : redisUtil.set(blacklistKey, "1", ttlSeconds);
            if (!written) {
                log.warn("[API Key] 提交后兜底补写黑名单返回 false（不影响已提交的吊销，请人工确认）: key={}",
                        apiKeyPublic);
            }
        } catch (RuntimeException e) {
            log.warn("[API Key] 提交后兜底补写黑名单失败（不影响已提交的吊销）: key={}", apiKeyPublic, e);
        }
    }

    /**
     * 失效 key 元数据缓存（{@code apikey:meta:{sha256(key)}}）：递增该 key 的元数据代际并删除条目
     * （{@link ApiKeyAuthenticatorImpl#evictMetaCache}，复审第 2 条：代际使并发回填的旧条目失配）。
     * 失败只告警不向上抛（缓存 TTL 短，黑名单兜底）。
     */
    private void evictMetaCacheQuietly(String apiKeyPublic) {
        evictMetaCacheOrWarn(apiKeyPublic, "改 scope");
    }

    /**
     * 失效 key 元数据缓存并告警（递增代际 + 删除条目，小项 1 / 复审第 2 条）。
     * 正常未命中（条目本不存在）降为 debug，避免日志噪声（复审第 4 条）；异常仍 warn。
     */
    private void evictMetaCacheOrWarn(String apiKeyPublic, String scene) {
        if (apiKeyPublic == null || redisUtil == null) {
            return;
        }
        try {
            ApiKeyAuthenticatorImpl.evictMetaCache(apiKeyPublic, redisUtil);
        } catch (RuntimeException e) {
            log.warn("[API Key] 失效 key 元数据缓存失败（{}，忽略）: key={}", scene, apiKeyPublic, e);
        }
    }

    /**
     * 失效账号权限快照缓存（{@code apikey:account:{accountId}}，重要-2）：递增账号代际版本号（O(1) 使旧条目失配），
     * 异常只告警不向上抛。
     */
    private void evictAccountCacheQuietly(UUID accountId) {
        evictAccountCacheOrWarn(accountId, "改 scope");
    }

    /** 失效账号快照缓存并告警（递增账号代际版本号；三态 incrementOrThrow，异常只告警）。 */
    private void evictAccountCacheOrWarn(UUID accountId, String scene) {
        if (accountId == null || redisUtil == null) {
            return;
        }
        try {
            ApiKeyAuthenticatorImpl.evictAccountCache(accountId, redisUtil);
        } catch (RuntimeException e) {
            log.warn("[API Key] 失效账号快照缓存失败（{}，忽略，TTL 兜底）: accountId={}", scene, accountId, e);
        }
    }

    // ---------- 生成 / 编解码 ----------

    /** 生成一对新凭据：新 pk_（公开）+ 新 sk_（secret，仅本次返回）+ 初始空 scope 列表。 */
    private record IssuedKey(String key, String secret, List<String> scopes) {
    }

    private IssuedKey issueKey(List<String> scopes) {
        return new IssuedKey(newPublicKey(), newSecret(), normalizeScopes(scopes));
    }

    /** {@code pk_} + 16 位小写 base36（满足 pk_[0-9a-z]{8,28}）。 */
    static String newPublicKey() {
        StringBuilder sb = new StringBuilder(ApiKeyAuth.KEY_PREFIX);
        for (int i = 0; i < KEY_RANDOM_LENGTH; i++) {
            sb.append(BASE36.charAt(RANDOM.nextInt(BASE36.length())));
        }
        return sb.toString();
    }

    /** {@code sk_} + 64 位小写 hex（256bit 熵）。 */
    static String newSecret() {
        byte[] bytes = new byte[SECRET_RANDOM_BYTES];
        RANDOM.nextBytes(bytes);
        return ApiKeyAuth.SECRET_PREFIX + HexFormat.of().formatHex(bytes);
    }

    /** scope 列表规范化：去空白、去重、保持顺序；null 视为空列表。 */
    static List<String> normalizeScopes(List<String> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return List.of();
        }
        Set<String> seen = new LinkedHashSet<>();
        List<String> normalized = new ArrayList<>();
        for (String scope : scopes) {
            if (scope != null && !scope.isBlank()) {
                String trimmed = scope.trim();
                if (seen.add(trimmed)) {
                    normalized.add(trimmed);
                }
            }
        }
        return normalized;
    }

    /** 读取 scopes JSON 数组（脏数据/非数组按空列表处理，不阻断展示）。 */
    static List<String> readScopes(String scopesJson) {
        if (scopesJson == null || scopesJson.isBlank()) {
            return List.of();
        }
        try {
            List<String> parsed = new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(scopesJson, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {
                    });
            return parsed == null ? List.of() : parsed;
        } catch (Exception e) {
            return List.of();
        }
    }

    /** scope 列表转规范 JSON（去空白、去重、保持顺序；null → []）。 */
    public static String scopesToJson(List<String> scopes) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(normalizeScopes(scopes));
        } catch (Exception e) {
            throw new IllegalStateException("scope 序列化失败", e);
        }
    }

    private static SysApiKeyVO toVo(SysApiKey entity) {
        return new SysApiKeyVO(entity.getId(), entity.getAccountId(), entity.getName(), entity.getKey(),
                readScopes(entity.getScopes()), entity.getLastUsedAt(), entity.getExpiresAt(),
                entity.getRevoked(), entity.getCreated());
    }
}
