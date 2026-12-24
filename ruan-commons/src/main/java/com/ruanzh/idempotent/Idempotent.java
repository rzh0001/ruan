package com.ruanzh.idempotent;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 防重复提交标记注解（芋道式：key 由服务端自动生成，客户端零改动）。
 *
 * <p>标注在需要防重的<b>业务方法</b>（Controller 或 Service 的公开方法）上，由
 * {@link IdempotentAspect} 拦截：</p>
 * <ol>
 *     <li>自动生成 Redis 防重 key：{@code idempotent:{accountPart}:{methodHash}:{argHash}}，
 *         其中 {@code accountPart} 为当前登录账户 UUID 或 {@code anonymous}（绝不拼原始 loginName），
 *         {@code methodHash}/{@code argHash} 分别为「类全名 + 方法名 + 参数类型」与
 *         「按参数类型稳定序列化后的参数」的 SHA-256 hex；</li>
 *     <li>Redis {@code SETNX(key, "1", TTL)}（默认 10 秒）：成功 → 执行业务方法；key 已存在 →
 *         抛 {@code BusinessException(ErrorCode.REPEAT_REQUEST)}（消息「重复请求，请勿重复提交」或
 *         {@link #message()}），业务方法不执行；</li>
 *     <li>业务方法<b>成功</b> → 保留 key 到 TTL 自然过期（不主动删除，刻意不是分布式锁）；</li>
 *     <li>业务方法<b>抛异常</b>（含 {@code BusinessException} 与 {@code RuntimeException}）→ 删除 key，
 *         允许客户端重试；删 key 失败只 warn，原异常照常传播；</li>
 *     <li>Redis 故障 → <b>fail-closed</b>：拒绝请求（503，消息「防重复提交服务不可用」），业务方法不执行。</li>
 * </ol>
 *
 * <p><b>身份与 key 口径</b>：当前账户取请求级快照（{@code LoginAccountContext}，兼容 web 会话与
 * API Key 两种认证），同一账户的 web 与 API Key 同参数请求会互挡（统一一套防重的预期行为）。
 * 无登录账户（匿名/未登录）按 {@code anonymous} + 方法签名 + 参数摘要参与防重，<b>不静默放行</b>：
 * 同参数重复请求同样被拒，不同参数互不阻挡。账户维度只取 UUID，不使用原始 loginName，避免特殊字符/超长 key。</p>
 *
 * <p><b>参数序列化</b>：普通 DTO/record/基本类型/Collection/Map 按参数类型稳定序列化（字段名按字母序、
 * Map key 排序、无缩进）；Servlet 对象（HttpServletRequest/Response、ServletContext 等）跳过不参与摘要；
 * 不可序列化参数（含 Jackson 无法序列化的对象）按 <b>fail-closed</b> 拒绝（503），绝不降级为
 * {@code identityHashCode} 之类的弱摘要而放行。</p>
 *
 * <p><b>切面顺序</b>：{@code IdempotentAspect} 的 order 为
 * {@code Ordered.HIGHEST_PRECEDENCE + 100}，位于 {@code @Transactional} 默认
 * {@code LOWEST_PRECEDENCE} <b>外层</b>：先占防重 key、再开事务；业务失败抛异常时先删 key
 * 再让事务回滚，避免事务边界内占着 key 空转、也避免长事务把防重 key 拖过 TTL。仅对经 Spring 代理的
 * 外部调用生效（同类自调用不生效，与 {@code @Transactional}/{@code @Cacheable} 同一限制）。</p>
 *
 * <p><b>适用范围</b>：由各模块/接口按需显式标注，基础设施不内置路径白名单、不自动给任何现有接口加注解。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Idempotent {

    /**
     * 防重窗口（秒），默认 10 秒。允许单接口覆盖；非正数时告警并回落默认 10 秒
     * （仍有防重保护，不静默放行）。
     *
     * @return 防重 key 的 TTL 秒数
     */
    int ttlSeconds() default 10;

    /**
     * 重复请求时的提示消息，默认「重复请求，请勿重复提交」。
     *
     * @return 中文提示消息
     */
    String message() default "重复请求，请勿重复提交";
}
