package com.ruanzh.base;
import java.util.UUID;

import com.mybatisflex.core.keygen.IKeyGenerator;

import java.security.SecureRandom;

/**
 * UUID v7 主键生成器（RFC 9562）。
 * <p>
 * 结构：48 位 Unix 毫秒时间戳 + 4 位版本(0111) + 12 位随机 + 2 位变体(10) + 62 位随机。
 * 时间有序，对 InnoDB 聚簇索引友好；全局唯一，无需 workerId 与中心服务。
 * <p>
 * 通过 {@code KeyGeneratorFactory.register("uuidV7", ...)} 接入 MyBatis-Flex，
 * 实体使用 {@code @Id(keyType = KeyType.Generator, value = "uuidV7")} 即可。
 */
public class UuidV7Generator implements IKeyGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 生成一个 UUID v7。
     */
    public static UUID next() {
        long ts = System.currentTimeMillis(); // 48 位内安全（毫秒纪元，直到 10889 年）

        byte[] r = new byte[10];
        RANDOM.nextBytes(r);

        // 12 位 rand_a：取 r[0] 低 4 位 + r[1]
        int randA = ((r[0] & 0x0F) << 8) | (r[1] & 0xFF);

        // 62 位 rand_b：取 r[2..9]（8 字节）后截断为 62 位
        long randB = 0L;
        for (int i = 2; i < 10; i++) {
            randB = (randB << 8) | (r[i] & 0xFF);
        }
        randB &= 0x3FFFFFFFFFFFFFFFL;

        long msb = (ts << 16) | (0x7L << 12) | (randA & 0x0FFFL);
        long lsb = (0x8L << 60) | randB; // 变体位固定为 10
        return new UUID(msb, lsb);
    }

    @Override
    public Object generate(Object entity, String keyColumn) {
        return next();
    }
}
