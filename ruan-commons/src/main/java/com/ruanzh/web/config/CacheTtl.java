package com.ruanzh.web.config;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * 缓存 TTL 工具：在基础 TTL 上叠加随机抖动，避免大量缓存条目同一时刻集体过期（缓存雪崩）。
 *
 * <p>抖动策略：{@code 实际 TTL = 基础 TTL + [0, 基础 TTL × 20%)} 的随机增量。
 * 只增不减，保证任何条目的存活时间都不短于基础 TTL；多个 key 的过期时间被摊开，
 * 不会在同一秒集中回源。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class CacheTtl {

    /** 默认缓存基础 TTL（10 分钟）。 */
    public static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    /** 空结果哨兵缓存的基础 TTL（30 秒）：短 TTL 防穿透，避免不存在的 key 反复回源。 */
    public static final Duration SHORT_EMPTY_TTL = Duration.ofSeconds(30);

    /** 抖动比例上限：最多在基础 TTL 上叠加 20%。 */
    public static final double JITTER_RATIO = 0.2;

    private CacheTtl() {
    }

    /** 基础 TTL + [0, 20%) 随机抖动。 */
    public static Duration jitter(Duration baseTtl) {
        return jitter(baseTtl, () -> ThreadLocalRandom.current().nextDouble());
    }

    /**
     * 可注入随机源的抖动计算，便于单元测试锁定区间与分布。
     *
     * @param baseTtl 基础 TTL；null 或非正数时原样返回
     * @param random  返回 [0,1) 的随机数供给器
     */
    public static Duration jitter(Duration baseTtl, DoubleSupplier random) {
        if (baseTtl == null || baseTtl.isNegative() || baseTtl.isZero()) {
            return baseTtl;
        }
        double r = random.getAsDouble();
        if (r < 0) {
            r = 0;
        } else if (r > 1) {
            r = 1;
        }
        long baseMillis = baseTtl.toMillis();
        long extraMillis = (long) Math.floor(baseMillis * JITTER_RATIO * r);
        return Duration.ofMillis(baseMillis + extraMillis);
    }
}
