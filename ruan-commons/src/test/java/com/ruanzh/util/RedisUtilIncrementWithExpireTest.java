package com.ruanzh.util;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link RedisUtil#incrementWithExpire}：通过单个 Lua 脚本原子完成 INCR + 首次 EXPIRE，
 * Redis 不可用/执行异常时返回 -1（降级语义与其它方法一致）。
 *
 * <p>回归点：RedisTemplate&lt;Object, Object&gt; 默认 valueSerializer 是 JDK 序列化，
 * 直接 execute(script, keys, args) 会把 ARGV 写成 Java 序列化字节，Lua 里 tonumber 拿不到数字；
 * 必须显式传 StringRedisSerializer，且 KEYS/ARGV 以 UTF-8 字符串字节传给 Lua。</p>
 */
class RedisUtilIncrementWithExpireTest {

    @SuppressWarnings("unchecked")
    private static RedisTemplate<Object, Object> template() {
        return mock(RedisTemplate.class);
    }

    @SuppressWarnings("unchecked")
    private static RedisUtil redisUtil(RedisTemplate<Object, Object> template) {
        ObjectProvider<RedisTemplate<Object, Object>> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(template);
        return new RedisUtil(provider);
    }

    @Test
    void incrementWithExpire_executesLuaScriptOnceAndReturnsCount() {
        RedisTemplate<Object, Object> template = template();
        when(template.execute(any(RedisScript.class), any(RedisSerializer.class), any(RedisSerializer.class),
                anyList(), any(), any())).thenReturn(3L);
        RedisUtil redisUtil = redisUtil(template);

        long result = redisUtil.incrementWithExpire("login:fail:account:alice", 1L, 900L);

        assertEquals(3L, result);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<RedisScript<Long>> scriptCaptor = ArgumentCaptor.forClass(RedisScript.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<RedisSerializer<?>> argsSerializerCaptor = ArgumentCaptor.forClass(RedisSerializer.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<RedisSerializer<Long>> resultSerializerCaptor = ArgumentCaptor.forClass(RedisSerializer.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Object>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(template).execute(scriptCaptor.capture(), argsSerializerCaptor.capture(),
                resultSerializerCaptor.capture(), keysCaptor.capture(), eq("1"), eq("900"));
        assertEquals(List.of("login:fail:account:alice"), keysCaptor.getValue());
        String lua = scriptCaptor.getValue().getScriptAsString();
        // 单脚本内完成 INCR 与「仅首次（TTL<0）」EXPIRE，不存在两条命令之间的失败窗口
        assertTrue(lua.contains("INCRBY") && lua.contains("EXPIRE") && lua.contains("TTL"), lua);
        assertEquals(Long.class, scriptCaptor.getValue().getResultType());

        // 关键回归断言：KEYS/ARGV 必须用 StringRedisSerializer 序列化，而不是 JDK 序列化
        RedisSerializer<?> keyOrArgsSerializer = argsSerializerCaptor.getValue();
        assertInstanceOf(StringRedisSerializer.class, keyOrArgsSerializer,
                "必须显式指定 StringRedisSerializer，否则 KEYS/ARGV 被 JDK 序列化成字节导致 Lua 执行报错");
        // 结果类型为 Long（INTEGER）时结果原样返回，不经过 resultSerializer 反序列化
        @SuppressWarnings("unchecked")
        RedisSerializer<String> stringSerializer = (RedisSerializer<String>) keyOrArgsSerializer;
        byte[] serializedArg = stringSerializer.serialize("900");
        assertEquals("900", new String(serializedArg, StandardCharsets.UTF_8));
        assertFalse(serializedArg.length > 4 && serializedArg[0] == (byte) 0xAC,
                "不得出现 Java 序列化流魔数 0xACED");
    }

    @Test
    void incrementWithExpire_stringSerializerRoundTripsAsPlainText() {
        StringRedisSerializer serializer = StringRedisSerializer.UTF_8;
        byte[] bytes = serializer.serialize("login:fail:account:admin");
        assertEquals("login:fail:account:admin", new String(bytes, StandardCharsets.UTF_8));
        // 与 redis-cli 写入的原始字符串 key 完全一致（无 JDK 序列化前缀）
        assertEquals("1", new String(serializer.serialize("1"), StandardCharsets.UTF_8));
    }

    @Test
    void incrementWithExpire_redisUnavailable_returnsMinusOne() {
        RedisUtil redisUtil = redisUtil(null);
        assertEquals(-1L, redisUtil.incrementWithExpire("k", 1L, 60L));
    }

    @Test
    void incrementWithExpire_redisError_returnsMinusOne() {
        RedisTemplate<Object, Object> template = template();
        when(template.execute(any(RedisScript.class), any(RedisSerializer.class), any(RedisSerializer.class),
                anyList(), any(), any()))
                .thenThrow(new RuntimeException("connection refused"));
        RedisUtil redisUtil = redisUtil(template);

        assertEquals(-1L, redisUtil.incrementWithExpire("k", 1L, 60L));
    }

    @Test
    void incrementWithExpire_nullResult_returnsMinusOne() {
        RedisTemplate<Object, Object> template = template();
        when(template.execute(any(RedisScript.class), any(RedisSerializer.class), any(RedisSerializer.class),
                anyList(), any(), any())).thenReturn(null);
        RedisUtil redisUtil = redisUtil(template);

        assertEquals(-1L, redisUtil.incrementWithExpire("k", 1L, 60L));
    }
}
