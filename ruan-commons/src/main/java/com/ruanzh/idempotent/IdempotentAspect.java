package com.ruanzh.idempotent;

import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * {@link Idempotent} 的 AOP 切面（芋道式：服务端自动生成 key，客户端零改动）。
 *
 * <p><b>执行语义</b>：</p>
 * <ol>
 *     <li>按「账户 + 方法签名 + 参数摘要」生成固定长度 key（{@link IdempotentKeys}）；</li>
 *     <li>Redis {@code SETNX(key, "1", ttlSeconds)}（{@link RedisUtil#setIfAbsentOrThrow}，三态接口）：
 *         成功 → 执行业务方法；key 已存在 → 抛 {@code BusinessException(ErrorCode.REPEAT_REQUEST)}，
 *         业务方法不执行；Redis 故障 → 抛 {@code BusinessException(503, "防重复提交服务不可用")}（fail-closed）；</li>
 *     <li>业务方法成功 → <b>保留 key 到 TTL 过期</b>（不主动删除，刻意不是分布式锁）；</li>
 *     <li>业务方法抛异常（含 {@code BusinessException} 与 {@code RuntimeException}）→ 删除 key
 *         （{@link RedisUtil#deleteOrThrow}），允许客户端重试；删 key 失败只 warn，原异常照常传播；</li>
 *     <li>参数无法稳定序列化 → fail-closed（503），业务方法不执行。</li>
 * </ol>
 *
 * <p><b>切面顺序</b>：{@code Ordered.HIGHEST_PRECEDENCE + 100}，位于 {@code @Transactional} 默认
 * {@code Ordered.LOWEST_PRECEDENCE} 的<b>外层</b>。理由：① 先占防重 key 再开事务，事务回滚/长事务
 * 不会把 key 的占用拖过 TTL；② 业务失败时先删 key 再让事务回滚，避免「事务已回滚但 key 仍在 TTL 内
 * 空转」；③ 位于安全拦截器（order 85~110，Servlet 层）之后，身份快照已由
 * {@code LoginAccountContextInterceptor} 绑定。</p>
 *
 * <p><b>身份读取</b>：读请求级快照 {@link LoginAccountContext#get()}（web 会话与 API Key 两条认证链
 * 都已 bind），取 {@code LoginAccount.id} 的 UUID 字符串作为账户段；无快照/未登录/无账户 →
 * {@code anonymous}（仍参与防重，不静默放行）。绝不使用原始 loginName 拼 key。</p>
 *
 * <p><b>已知边界</b>：仅对经 Spring 代理的外部调用生效（同类自调用不生效，与
 * {@code @Transactional}/{@code @Cacheable} 同一限制）；请求内参数含 Servlet 对象时跳过该参数，
 * 仅按其余参数生成摘要。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Aspect
@Component
@Order(IdempotentAspect.ORDER)
public class IdempotentAspect {

    /**
     * 切面顺序：位于 {@code @Transactional}（默认 {@code LOWEST_PRECEDENCE}）外层，
     * 确保先占防重 key、再开事务；业务失败先删 key 再回滚。
     */
    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 100;

    /** 默认防重窗口（秒），与 {@link Idempotent#ttlSeconds()} 默认值一致。 */
    public static final int DEFAULT_TTL_SECONDS = 10;

    /** 重复请求默认提示消息，与 {@link Idempotent#message()} 默认值一致。 */
    public static final String DEFAULT_MESSAGE = "重复请求，请勿重复提交";

    /** Redis 故障/序列化失败的 fail-closed 提示消息。 */
    public static final String SERVICE_UNAVAILABLE_MESSAGE = "防重复提交服务不可用";

    private final RedisUtil redisUtil;

    public IdempotentAspect(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @Around("@annotation(com.ruanzh.idempotent.Idempotent)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = resolveMethod(joinPoint);
        Idempotent annotation = resolveAnnotation(method, joinPoint);
        if (annotation == null) {
            // 注解解析异常（理论不可达）：按配置错误 fail-closed，不放行
            throw new BusinessException(ApiKeyAuth.CODE_SERVICE_UNAVAILABLE, SERVICE_UNAVAILABLE_MESSAGE);
        }

        long ttlSeconds = resolveTtlSeconds(annotation);
        String key;
        try {
            key = buildKey(joinPoint, method);
        } catch (RuntimeException e) {
            // 参数无法稳定序列化等：fail-closed 拒绝，业务方法不执行
            log.error("防重复提交 key 生成失败（fail-closed 拒绝）: {}", method, e);
            throw new BusinessException(ApiKeyAuth.CODE_SERVICE_UNAVAILABLE, SERVICE_UNAVAILABLE_MESSAGE);
        }

        // 三态 SETNX：Redis 故障抛 RedisAccessException，与「key 已存在（重复请求）」严格区分
        boolean acquired;
        try {
            acquired = redisUtil.setIfAbsentOrThrow(key, "1", ttlSeconds);
        } catch (RuntimeException e) {
            log.error("防重复提交依赖故障（fail-closed 503）: key={}", key, e);
            throw new BusinessException(ApiKeyAuth.CODE_SERVICE_UNAVAILABLE, SERVICE_UNAVAILABLE_MESSAGE);
        }
        if (!acquired) {
            throw new BusinessException(ErrorCode.REPEAT_REQUEST, annotation.message());
        }

        try {
            return joinPoint.proceed();
        } catch (Throwable businessException) {
            // 业务失败（含 BusinessException 与 RuntimeException）：删 key 允许重试；删 key 失败只 warn
            releaseKeyQuietly(key);
            throw businessException;
        }
        // 业务成功：保留 key 到 TTL 过期（刻意不主动删除，不是分布式锁）
    }

    /** 解析 TTL：注解显式值（默认 10 秒）；非正数视为配置错误，按默认 10 秒并告警。 */
    private long resolveTtlSeconds(Idempotent annotation) {
        int ttl = annotation.ttlSeconds();
        if (ttl <= 0) {
            log.warn("@Idempotent ttlSeconds={} 非正数，按默认 {} 秒处理", ttl, DEFAULT_TTL_SECONDS);
            return DEFAULT_TTL_SECONDS;
        }
        return ttl;
    }

    /** 生成防重 key：账户 + 方法签名 + 参数摘要（固定长度）。 */
    private String buildKey(ProceedingJoinPoint joinPoint, Method method) {
        Class<?>[] paramTypes = method.getParameterTypes();
        String methodKey = IdempotentKeys.methodSignature(method.getDeclaringClass(), method.getName(), paramTypes);
        return IdempotentKeys.build(currentAccountId(), methodKey, paramTypes, joinPoint.getArgs());
    }

    /**
     * 当前请求账户 UUID（字符串）；无登录账户返回 null（由 {@link IdempotentKeys} 归为 {@code anonymous}）。
     *
     * <p>快照优先（web 会话与 API Key 认证都在请求入口 bind 到 {@link LoginAccountContext}）：
     * 快照 loggedIn 且 loginAccount 有 id → 该 UUID；否则（未登录/无快照/无账户）→ anonymous。
     * 不读原始 loginName（避免特殊字符/超长/注入性 key）。</p>
     */
    private String currentAccountId() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot == null || !snapshot.loggedIn() || snapshot.loginAccount() == null) {
            return null;
        }
        UUID id = snapshot.loginAccount().getId();
        return id == null ? null : id.toString();
    }

    /** 删除防重 key（业务失败后允许重试）；删 key 失败只 warn，不影响原异常传播。 */
    private void releaseKeyQuietly(String key) {
        try {
            redisUtil.deleteOrThrow(key);
        } catch (RuntimeException e) {
            log.warn("防重复提交 key 删除失败（已忽略，原异常继续传播）: key={}", key, e);
        }
    }

    /**
     * 解析被拦截的业务方法（实现方法优先）：
     * <ul>
     *     <li>JDK 接口代理：{@code MethodSignature.getMethod()} 返回<b>接口方法</b>（无注解、无实现类型），
     *         这里用 {@code AopUtils.getMostSpecificMethod} 还原到目标实现方法，注解与类全名签名
     *         都取实现方法，避免「接口方法上无 @Idempotent → 注解解析失败 fail-closed」；</li>
     *     <li>CGLIB 代理：{@code getMethod()} 已是实现方法（非 private 的注解方法可正常拦截）。</li>
     * </ul>
     * 注解写在接口方法上而实现方法未标注时，回退到签名方法（接口方法）上的注解。
     */
    private Method resolveMethod(ProceedingJoinPoint joinPoint) {
        if (!(joinPoint.getSignature() instanceof MethodSignature signature)) {
            return null;
        }
        Method signatureMethod = signature.getMethod();
        Object target = joinPoint.getTarget();
        if (target != null && signatureMethod != null) {
            Method specific = AopUtils.getMostSpecificMethod(signatureMethod, target.getClass());
            if (specific != null) {
                return specific;
            }
        }
        return signatureMethod;
    }

    /** 读取 @Idempotent：实现方法优先，回退到签名方法（接口方法）。 */
    private Idempotent resolveAnnotation(Method method, ProceedingJoinPoint joinPoint) {
        if (method != null) {
            Idempotent annotation = method.getAnnotation(Idempotent.class);
            if (annotation != null) {
                return annotation;
            }
        }
        if (joinPoint.getSignature() instanceof MethodSignature signature) {
            Method signatureMethod = signature.getMethod();
            if (signatureMethod != null) {
                return signatureMethod.getAnnotation(Idempotent.class);
            }
        }
        return null;
    }
}
