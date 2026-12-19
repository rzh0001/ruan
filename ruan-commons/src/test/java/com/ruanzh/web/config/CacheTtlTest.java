package com.ruanzh.web.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link CacheTtl} TTL 抖动：基础 TTL + [0, 20%) 随机增量，防缓存雪崩。
 */
class CacheTtlTest {

    @Test
    void jitter_neverBelowBaseAndAtMostBasePlusJitterRatio() {
        Duration base = Duration.ofMinutes(10);
        long baseMillis = base.toMillis();
        long maxMillis = baseMillis + (long) Math.floor(baseMillis * CacheTtl.JITTER_RATIO);

        for (double r : new double[]{0, 0.25, 0.5, 0.75, 0.999999}) {
            Duration ttl = CacheTtl.jitter(base, () -> r);
            assertTrue(ttl.toMillis() >= baseMillis, "TTL 不得短于基础 TTL: " + ttl);
            assertTrue(ttl.toMillis() <= maxMillis, "TTL 不得超过基础 TTL + 20%: " + ttl);
        }
    }

    @Test
    void jitter_spreadsAcrossRangeForDifferentRandomValues() {
        Duration base = Duration.ofMinutes(10);
        Duration low = CacheTtl.jitter(base, () -> 0.0);
        Duration high = CacheTtl.jitter(base, () -> 0.99);
        assertEquals(base, low, "随机值 0 时等于基础 TTL");
        assertTrue(high.toMillis() > low.toMillis(), "不同随机值应产生不同 TTL（抖动生效）");
    }

    @Test
    void jitter_defaultRandomProducesVarianceWithinRange() {
        Duration base = Duration.ofSeconds(30);
        Set<Long> observed = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            Duration ttl = CacheTtl.jitter(base);
            assertTrue(ttl.toMillis() >= base.toMillis());
            assertTrue(ttl.toMillis() <= base.toMillis() + (long) Math.floor(base.toMillis() * CacheTtl.JITTER_RATIO));
            observed.add(ttl.toMillis());
        }
        assertTrue(observed.size() > 1, "默认随机源应使抖动值分散，而不是固定同一 TTL");
    }

    @Test
    void jitter_nullOrNonPositiveBaseReturnedAsIs() {
        assertSame(null, CacheTtl.jitter(null, () -> 0.5));
        assertEquals(Duration.ZERO, CacheTtl.jitter(Duration.ZERO, () -> 0.5));
        Duration negative = Duration.ofSeconds(-5);
        assertEquals(negative, CacheTtl.jitter(negative, () -> 0.5));
    }

    @Test
    void jitter_clampsOutOfRangeRandomValues() {
        Duration base = Duration.ofSeconds(100);
        // 小于 0 按 0 处理，>=1 按 1 处理（不会超过上限也不会小于基础值）
        assertEquals(base, CacheTtl.jitter(base, () -> -1.0));
        Duration max = Duration.ofMillis(100_000 + 20_000);
        assertEquals(max, CacheTtl.jitter(base, () -> 1.0));
        assertEquals(max, CacheTtl.jitter(base, () -> 5.0));
    }

    @Test
    void shortEmptyTtlIsMuchShorterThanDefault() {
        assertTrue(CacheTtl.SHORT_EMPTY_TTL.toSeconds() <= 60,
                "空结果哨兵 TTL 必须短（防穿透同时不让空值长期占用缓存）");
        assertTrue(CacheTtl.SHORT_EMPTY_TTL.compareTo(CacheTtl.DEFAULT_TTL) < 0);
    }
}
