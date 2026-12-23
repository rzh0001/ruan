package com.ruanzh.util;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link RedisUtil} 三态接口（{@code hasKeyOrThrow / setIfAbsentOrThrow / incrementWithExpireOrThrow}）：
 * 正常结果（true/false/计数值）原样返回；Redis 不可用（无 RedisTemplate）或命令抛异常时
 * <b>抛出</b> {@link RedisUtil.RedisAccessException}，与「key 不存在 / SETNX 未写入」严格区分（供 fail-closed 使用）。
 */
class RedisUtilOrThrowTest {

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
    void hasKeyOrThrow_returnsTrueFalse_andThrowsOnErrorOrUnavailable() {
        RedisTemplate<Object, Object> template = template();
        when(template.hasKey("present")).thenReturn(Boolean.TRUE);
        when(template.hasKey("absent")).thenReturn(Boolean.FALSE);
        when(template.hasKey("broken")).thenThrow(new RuntimeException("connection refused"));
        RedisUtil redisUtil = redisUtil(template);

        assertTrue(redisUtil.hasKeyOrThrow("present"));
        assertFalse(redisUtil.hasKeyOrThrow("absent"), "key 不存在是正常结果 false，不是异常");

        assertThrows(RedisUtil.RedisAccessException.class, () -> redisUtil.hasKeyOrThrow("broken"),
                "命令异常不得返回 false，必须抛 RedisAccessException");
        assertThrows(RedisUtil.RedisAccessException.class, () -> redisUtil( null).hasKeyOrThrow("absent"),
                "RedisTemplate 不可用不得返回 false，必须抛 RedisAccessException");
    }

    @Test
    @SuppressWarnings("unchecked")
    void setIfAbsentOrThrow_returnsTrueFalse_andThrowsOnErrorOrUnavailable() {
        RedisTemplate<Object, Object> template = template();
        ValueOperations<Object, Object> valueOps = mock(ValueOperations.class);
        when(template.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(any(), any(), any(Duration.class))).thenReturn(Boolean.TRUE, Boolean.FALSE);
        RedisUtil redisUtil = redisUtil(template);

        assertTrue(redisUtil.setIfAbsentOrThrow("k", "1", 60));
        assertFalse(redisUtil.setIfAbsentOrThrow("k", "1", 60), "key 已存在返回 false（重放），不是异常");

        when(valueOps.setIfAbsent(any(), any(), any(Duration.class))).thenThrow(new RuntimeException("boom"));
        assertThrows(RedisUtil.RedisAccessException.class, () -> redisUtil.setIfAbsentOrThrow("k", "1", 60));
        assertThrows(RedisUtil.RedisAccessException.class, () -> redisUtil(null).setIfAbsentOrThrow("k", "1", 60));
    }

    @Test
    void incrementWithExpireOrThrow_returnsCount_andThrowsOnErrorNullOrUnavailable() {
        RedisTemplate<Object, Object> template = template();
        when(template.execute(any(RedisScript.class), any(RedisSerializer.class), any(RedisSerializer.class),
                anyList(), any(), any())).thenReturn(4L);
        RedisUtil redisUtil = redisUtil(template);

        assertTrue(redisUtil.incrementWithExpireOrThrow("rl", 1L, 60L) == 4L);

        when(template.execute(any(RedisScript.class), any(RedisSerializer.class), any(RedisSerializer.class),
                anyList(), any(), any())).thenThrow(new RuntimeException("connection refused"));
        assertThrows(RedisUtil.RedisAccessException.class,
                () -> redisUtil.incrementWithExpireOrThrow("rl", 1L, 60L));

        RedisTemplate<Object, Object> nullResult = template();
        when(nullResult.execute(any(RedisScript.class), any(RedisSerializer.class), any(RedisSerializer.class),
                anyList(), any(), any())).thenReturn(null);
        assertThrows(RedisUtil.RedisAccessException.class,
                () -> redisUtil(nullResult).incrementWithExpireOrThrow("rl", 1L, 60L));

        assertThrows(RedisUtil.RedisAccessException.class,
                () -> redisUtil(null).incrementWithExpireOrThrow("rl", 1L, 60L));
    }

    @Test
    void deleteOrThrow_returnsTrueFalse_andThrowsOnErrorOrUnavailable() {
        RedisTemplate<Object, Object> template = template();
        when(template.delete("present")).thenReturn(Boolean.TRUE);
        when(template.delete("absent")).thenReturn(Boolean.FALSE);
        when(template.delete("broken")).thenThrow(new RuntimeException("connection refused"));
        RedisUtil redisUtil = redisUtil(template);

        assertTrue(redisUtil.deleteOrThrow("present"), "key 被删除返回 true");
        assertFalse(redisUtil.deleteOrThrow("absent"), "key 原本不存在返回 false（正常结果）");
        assertThrows(RedisUtil.RedisAccessException.class, () -> redisUtil.deleteOrThrow("broken"),
                "命令异常不得返回 false，必须抛 RedisAccessException");
        assertThrows(RedisUtil.RedisAccessException.class, () -> redisUtil(null).deleteOrThrow("absent"),
                "RedisTemplate 不可用不得返回 false，必须抛 RedisAccessException");
    }

    @Test
    void legacyMethods_keepDegradeSemantics_unchanged() {
        RedisTemplate<Object, Object> template = template();
        when(template.hasKey(anyString())).thenThrow(new RuntimeException("boom"));
        RedisUtil redisUtil = redisUtil(template);
        // 旧方法保持原降级语义（返回 false），不受三态接口影响
        assertFalse(redisUtil.hasKey("k"));
    }
}
