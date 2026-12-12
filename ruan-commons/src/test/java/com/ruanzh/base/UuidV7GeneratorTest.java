package com.ruanzh.base;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link UuidV7Generator} RFC 9562 版本/变体位、时间有序性与唯一性测试。
 */
class UuidV7GeneratorTest {

    @Test
    void next_producesVersion7Variant10() {
        for (int i = 0; i < 100; i++) {
            UUID uuid = UuidV7Generator.next();
            assertEquals(7, uuid.version(), "UUID 版本位必须是 7");
            assertEquals(2, uuid.variant(), "UUID 变体位必须是 RFC 4122 (10)");
        }
    }

    @Test
    void next_isTimeOrdered() {
        long previous = 0;
        for (int i = 0; i < 500; i++) {
            long msb = UuidV7Generator.next().getMostSignificantBits();
            // 实现只在毫秒粒度保证有序，同毫秒内的 12 位随机位不保证单调
            assertTrue((msb >>> 16) >= (previous >>> 16), "UUID v7 的时间戳前缀应随时间单调不减");
            previous = msb;
        }
    }

    @Test
    void next_isUnique() {
        Set<UUID> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            assertTrue(seen.add(UuidV7Generator.next()), "生成的 UUID 必须全局唯一");
        }
        assertEquals(2000, seen.size());
    }

    @Test
    void generate_delegatesToNext() {
        UuidV7Generator generator = new UuidV7Generator();
        Object key = generator.generate(new Object(), "id");
        assertInstanceOf(UUID.class, key);
        assertEquals(7, ((UUID) key).version());
    }
}
