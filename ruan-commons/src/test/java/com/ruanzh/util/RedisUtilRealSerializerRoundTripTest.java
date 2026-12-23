package com.ruanzh.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisKeyCommands;
import org.springframework.data.redis.connection.RedisStringCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.types.Expiration;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 复审第 1 条（阻断）回归：<b>真实 RedisTemplate + 真实（JDK）序列化器</b>的往返测试。
 *
 * <p><b>根因</b>：Spring Boot 默认 {@code RedisTemplate<Object,Object>} 的 key/value 序列化器是
 * {@code JdkSerializationRedisSerializer}。旧实现用 {@code opsForValue().increment} 把代际版本号写成
 * Redis 原生 ASCII 整数（{@code "1"}，不经 valueSerializer），读取却用 {@code redisUtil.get(key)}
 * （JDK 反序列化器读 ASCII → {@code SerializationException} 被吞 → 返 null → 调用方读成 0）。
 * 单测当时 mock 了 RedisUtil，绕过了真实序列化，所以没发现代际失效在生产完全不生效。</p>
 *
 * <p><b>本测试</b>：不 mock RedisUtil，而是构造一个<b>真实的</b> {@code RedisTemplate}（默认 JDK 序列化器，
 * 与 Spring Boot 自动配置一致）+ 内存假 {@link RedisConnection}（只模拟用到的命令，键按模板 keySerializer
 * 产出的字节存放）。断言：{@link RedisUtil#incrementOrThrow} 写入后 {@link RedisUtil#getLongOrThrow}
 * 读回同一值（旧实现会得到 0）；{@link RedisUtil#set}/{@link RedisUtil#get} 的 JDK 对象往返仍正常。</p>
 */
class RedisUtilRealSerializerRoundTripTest {

    /** 内存假 Redis：key/value 都是原始字节（模拟真实 Redis 的二进制安全存储）。 */
    private final Map<String, byte[]> store = new ConcurrentHashMap<>();

    private RedisUtil redisUtil;

    /** 原始字节 key → 可比较的 map key（JDK 序列化键字节不是合法 UTF-8，不能用 String 直转）。 */
    private static String keyOf(byte[] raw) {
        return Base64.getEncoder().encodeToString(raw);
    }

    @SuppressWarnings("unchecked")
    private static RedisUtil realTemplateRedisUtil(Map<String, byte[]> store) {
        RedisConnectionFactory factory = mock(RedisConnectionFactory.class);
        RedisConnection connection = mock(RedisConnection.class);
        RedisStringCommands stringCommands = mock(RedisStringCommands.class);
        RedisKeyCommands keyCommands = mock(RedisKeyCommands.class);

        // GET：按模板 keySerializer 产出的字节读原始值
        when(stringCommands.get(any(byte[].class))).thenAnswer(inv -> {
            return store.get(keyOf(inv.getArgument(0)));
        });
        // opsForValue().get(key) 走 connection.get(byte[])（DefaultedRedisConnection 的默认方法，Mockito mock 需显式打桩）
        when(connection.get(any(byte[].class))).thenAnswer(inv -> store.get(keyOf(inv.getArgument(0))));
        // INCRBY：按 Redis 语义把 ASCII 整数自增（新 key 从 0 开始），把 ASCII 写回
        when(stringCommands.incrBy(any(byte[].class), anyLong())).thenAnswer(inv -> {
            byte[] keyBytes = inv.getArgument(0);
            long delta = ((Number) inv.getArgument(1)).longValue();
            String mapKey = keyOf(keyBytes);
            long next = parseAscii(store.get(mapKey)) + delta;
            store.put(mapKey, String.valueOf(next).getBytes(StandardCharsets.UTF_8));
            return next;
        });
        // opsForValue().set(key, value, ttl) 走 connection.set(key, value, SetCondition, Expiration)
        when(connection.set(any(byte[].class), any(byte[].class),
                any(org.springframework.data.redis.connection.SetCondition.class), any(Expiration.class)))
                .thenAnswer(inv -> {
                    store.put(keyOf(inv.getArgument(0)), inv.getArgument(1));
                    return Boolean.TRUE;
                });
        // opsForValue().set(key, value) 走 connection.set(key, value)
        when(connection.set(any(byte[].class), any(byte[].class))).thenAnswer(inv -> {
            store.put(keyOf(inv.getArgument(0)), inv.getArgument(1));
            return Boolean.TRUE;
        });
        when(keyCommands.del(any(byte[].class))).thenAnswer(inv ->
                store.remove(keyOf(inv.getArgument(0))) != null ? 1L : 0L);

        when(connection.stringCommands()).thenReturn(stringCommands);
        when(connection.keyCommands()).thenReturn(keyCommands);
        when(factory.getConnection()).thenReturn(connection);
        // isPipelined / isQueueing / isClosed / isAvailable 等 mock 默认值（false）即可

        // 真实的 RedisTemplate：默认 JDK 序列化器（与 Spring Boot 自动配置的 redisTemplate 一致）
        RedisTemplate<Object, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.afterPropertiesSet();

        ObjectProvider<RedisTemplate<Object, Object>> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(template);
        return new RedisUtil(provider);
    }

    private static long parseAscii(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return 0L;
        }
        return Long.parseLong(new String(raw, StandardCharsets.UTF_8).trim());
    }

    @BeforeEach
    void setUp() {
        store.clear();
        redisUtil = realTemplateRedisUtil(store);
    }

    // ---------- 第 1 条核心断言：真实序列化器下 increment → 读回同值 ----------

    @Test
    void incrementOrThrow_thenGetLongOrThrow_realJdkSerializerTemplate_roundTrips() {
        // 旧实现：opsForValue().increment 写 ASCII，get() 用 JDK 序列化器读 ASCII → SerializationException 被吞 → 0
        // 新实现：incrementOrThrow 用 INCRBY 写 ASCII；getLongOrThrow 用同一 keySerializer 取键、读原始 ASCII 字节 → 同值
        assertEquals(1L, redisUtil.incrementOrThrow("apikey:account:gen", 1L));
        assertEquals(1L, redisUtil.getLongOrThrow("apikey:account:gen"),
                "真实 JDK 序列化器模板下必须读回 1（旧实现被吞异常读成 0）");
        assertEquals(2L, redisUtil.incrementOrThrow("apikey:account:gen", 1L));
        assertEquals(2L, redisUtil.getLongOrThrow("apikey:account:gen"));

        // 值以 Redis 原生 ASCII 整数存储（不经 JDK 序列化）——INCR/GET 可读
        byte[] rawValue = store.values().stream().filter(v -> v.length == 1 && v[0] == '2').findFirst().orElse(null);
        org.junit.jupiter.api.Assertions.assertNotNull(rawValue, "值应为 ASCII 整数 \"2\"（不是 JDK 序列化流）");

        // 回归对照（旧实现的读路径）：用 JDK 反序列化的 redisUtil.get 读代际键 → 读不出（返回 null，旧实现被
        // SerializationException 吞掉 → 调用方读成 0）。这正是「必须用 getLongOrThrow 读代际」的原因
        assertEquals(null, redisUtil.get("apikey:account:gen"),
                "JDK 反序列化器读 ASCII 整数失败 → null（旧实现由此读成 0，代际失效在生产完全不生效）");
    }

    @Test
    void getLongOrThrow_missingKeyReturnsZero_andIncrementStartsFromZero() {
        assertEquals(0L, redisUtil.getLongOrThrow("no:such:key"), "key 不存在 → 0");
        assertEquals(1L, redisUtil.incrementOrThrow("fresh:key", 1L));
        assertEquals(1L, redisUtil.getLongOrThrow("fresh:key"));
        // 多 key 互不干扰（不同 key 的 JDK 序列化字节不同）
        assertEquals(1L, redisUtil.incrementOrThrow("fresh:key:2", 1L));
        assertEquals(1L, redisUtil.getLongOrThrow("fresh:key:2"));
    }

    @Test
    void incrementOrThrow_andGetLongOrThrow_useSameKeyAsJdkSetGet_ofSameKeyName() {
        // 键序列化一致性：同一 key 名，incrementOrThrow 写入的 Redis key 与 set/get 的 key 相同
        redisUtil.incrementOrThrow("shared:key", 5L);
        assertEquals(5L, redisUtil.getLongOrThrow("shared:key"));

        // 用 JDK 序列化器 set 一个对象到同 key（覆盖）：getLongOrThrow 读到 JDK 字节不是合法 ASCII 整数 → 0（不误读）
        redisUtil.set("shared:key", "5", 60);
        assertEquals(0L, redisUtil.getLongOrThrow("shared:key"),
                "JDK 序列化流字节不是合法 ASCII 整数 → 0（说明键空间一致、值按原始字节解析）");
    }

    // ---------- 对象往返：真实 JDK 序列化器 set/get 仍正常 ----------

    @Test
    void setThenGet_usesJdkSerializer_roundTripsObject() {
        String value = "hello-对象";
        redisUtil.set("obj:key", value, 60);
        assertEquals(value, redisUtil.get("obj:key"), "JDK 序列化器 set/get 往返一致");
        // 原始存储是 JDK 序列化流（非 ASCII）——与代际键的 ASCII 存储区分
        byte[] raw = store.get(keyOf(rawKeyBytesOf(redisUtil, "obj:key")));
        org.junit.jupiter.api.Assertions.assertNotNull(raw);
        org.junit.jupiter.api.Assertions.assertTrue(raw.length > 2);
        org.junit.jupiter.api.Assertions.assertEquals((byte) 0xAC, raw[0], "JDK 序列化魔数 0xACED");
    }

    private static byte[] rawKeyBytesOf(RedisUtil redisUtil, String key) {
        // 通过 incrementOrThrow 的 rawKey 逻辑不可直达，测试里用反射等价取：直接取模板 keySerializer
        RedisTemplate<Object, Object> template = templateOf(redisUtil);
        return ((org.springframework.data.redis.serializer.RedisSerializer<Object>) template.getKeySerializer()).serialize(key);
    }

    @SuppressWarnings("unchecked")
    private static RedisTemplate<Object, Object> templateOf(RedisUtil redisUtil) {
        try {
            java.lang.reflect.Field f = RedisUtil.class.getDeclaredField("redisTemplate");
            f.setAccessible(true);
            return (RedisTemplate<Object, Object>) f.get(redisUtil);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void errorPaths_incrementAndGetLong_throwRedisAccessException() {
        RedisConnectionFactory brokenFactory = mock(RedisConnectionFactory.class);
        when(brokenFactory.getConnection())
                .thenThrow(new org.springframework.data.redis.RedisConnectionFailureException("down"));
        RedisTemplate<Object, Object> brokenTemplate = new RedisTemplate<>();
        brokenTemplate.setConnectionFactory(brokenFactory);
        brokenTemplate.afterPropertiesSet();
        @SuppressWarnings("unchecked")
        ObjectProvider<RedisTemplate<Object, Object>> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(brokenTemplate);
        RedisUtil broken = new RedisUtil(provider);

        assertThrows(RedisUtil.RedisAccessException.class, () -> broken.incrementOrThrow("k", 1L),
                "连接故障 → RedisAccessException（不返回 0 误导调用方）");
        assertThrows(RedisUtil.RedisAccessException.class, () -> broken.getLongOrThrow("k"));

        // RedisTemplate 不可用（null）
        @SuppressWarnings("unchecked")
        ObjectProvider<RedisTemplate<Object, Object>> none = mock(ObjectProvider.class);
        when(none.getIfAvailable()).thenReturn(null);
        RedisUtil unavailable = new RedisUtil(none);
        assertThrows(RedisUtil.RedisAccessException.class, () -> unavailable.incrementOrThrow("k", 1L));
        assertThrows(RedisUtil.RedisAccessException.class, () -> unavailable.getLongOrThrow("k"));
    }
}
