package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link LoginAttemptLimiter}：账号/IP 失败计数原子自增、达阈值原子锁定（SET NX）同步判定。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoginAttemptLimiterTest {

    @Mock
    private RedisUtil redisUtil;
    @Mock
    private SysConfigService sysConfigService;

    private final Map<String, String> configs = new HashMap<>();
    private LoginAttemptLimiter limiter;

    @BeforeEach
    void setUp() {
        limiter = new LoginAttemptLimiter(redisUtil, sysConfigService);
        lenient().when(sysConfigService.getConfigValue(anyString(), anyString()))
                .thenAnswer(inv -> configs.getOrDefault(inv.getArgument(0), inv.getArgument(1)));
        // 默认不存在锁定
        lenient().when(redisUtil.hasKey(anyString())).thenReturn(false);
        lenient().when(redisUtil.incrementWithExpire(anyString(), anyLong(), anyLong())).thenReturn(1L);
        lenient().when(redisUtil.setIfAbsent(anyString(), anyString(), anyLong())).thenReturn(true);
    }

    private void put(String key, Object value) {
        configs.put(key, String.valueOf(value));
    }

    @Test
    void checkLocked_accountOrIpLocked_throwsGenericMessage() {
        when(redisUtil.hasKey(LoginAttemptLimiter.ACCOUNT_LOCK_PREFIX + "alice")).thenReturn(true);
        BusinessException accountLocked = assertThrows(BusinessException.class,
                () -> limiter.checkLocked("alice", "203.0.113.5"));
        assertTrue(accountLocked.getMessage().contains("登录失败次数过多"));

        when(redisUtil.hasKey(LoginAttemptLimiter.ACCOUNT_LOCK_PREFIX + "bob")).thenReturn(false);
        when(redisUtil.hasKey(LoginAttemptLimiter.IP_LOCK_PREFIX + "203.0.113.6")).thenReturn(true);
        BusinessException ipLocked = assertThrows(BusinessException.class,
                () -> limiter.checkLocked("bob", "203.0.113.6"));
        assertTrue(ipLocked.getMessage().contains("登录失败次数过多"));

        when(redisUtil.hasKey(LoginAttemptLimiter.IP_LOCK_PREFIX + "203.0.113.7")).thenReturn(false);
        limiter.checkLocked("bob", "203.0.113.7"); // 不抛
    }

    @Test
    void checkLocked_disabledFlag_skipsAllRedisChecks() {
        put(LoginAttemptLimiter.KEY_LOCK_ENABLED, false);
        limiter.checkLocked("alice", "1.2.3.4");
        verifyNoInteractions(redisUtil);
    }

    @Test
    void recordFailure_accountCounterAtomicallyReachesThresholdAndLocks() {
        put(LoginAttemptLimiter.KEY_MAX_COUNT, 3);
        put(LoginAttemptLimiter.KEY_LOCK_MINUTES, 30);
        put(LoginAttemptLimiter.KEY_LOCK_WINDOW, 15);
        put(LoginAttemptLimiter.KEY_IP_MAX_COUNT, 999); // 聚焦账号维度

        when(redisUtil.incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L)).thenReturn(3L);
        when(redisUtil.setIfAbsent("login:lock:account:alice", "1", 1800L)).thenReturn(true);

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");

        assertTrue(result.accountLocked());
        assertTrue(result.accountNewlyLocked());
        assertEquals(1800L, result.lockSeconds());
        verify(redisUtil).incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L);
        verify(redisUtil).setIfAbsent("login:lock:account:alice", "1", 1800L);
        // 原子锁定必须用 SET NX（不是普通 SET，避免并发重复发邮件/重复锁定）
        verify(redisUtil, never()).set(eq("login:lock:account:alice"), anyString(), anyLong());
        verify(redisUtil, never()).set(eq("login:lock:account:alice"), anyString());
    }

    @Test
    void recordFailure_firstFailure_setsCounterWindowAndDoesNotLock() {
        put(LoginAttemptLimiter.KEY_MAX_COUNT, 5);
        put(LoginAttemptLimiter.KEY_LOCK_WINDOW, 15);
        put(LoginAttemptLimiter.KEY_IP_MAX_COUNT, 999);
        when(redisUtil.incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L)).thenReturn(1L);

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");

        assertFalse(result.accountLocked());
        // 原子 INCR + 首次 EXPIRE 由 incrementWithExpire（Lua 脚本）一次完成
        verify(redisUtil).incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L);
        verify(redisUtil, never()).increment(anyString(), anyLong());
        verify(redisUtil, never()).expire(anyString(), anyLong());
        verify(redisUtil, never()).setIfAbsent(eq("login:lock:account:alice"), anyString(), anyLong());

        // 第 2 次失败：同一原子计数返回 2，仍低于阈值
        when(redisUtil.incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L)).thenReturn(2L);
        assertFalse(limiter.recordFailure("alice", "203.0.113.5").accountLocked());
        verify(redisUtil, never()).setIfAbsent(eq("login:lock:account:alice"), anyString(), anyLong());
    }

    @Test
    void recordFailure_alreadyLockedStillReportsLockedButNotNewly() {
        put(LoginAttemptLimiter.KEY_MAX_COUNT, 3);
        put(LoginAttemptLimiter.KEY_IP_MAX_COUNT, 999);
        when(redisUtil.incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L)).thenReturn(4L);
        when(redisUtil.setIfAbsent("login:lock:account:alice", "1", 1800L)).thenReturn(false);

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");

        assertTrue(result.accountLocked());
        assertFalse(result.accountNewlyLocked(), "并发时只有首个写入锁标记的线程 newlyLocked=true");
    }

    @Test
    void recordFailure_ipDimensionReachesThreshold_blocksIpEvenWhenAccountNotLocked() {
        put(LoginAttemptLimiter.KEY_MAX_COUNT, 5);
        put(LoginAttemptLimiter.KEY_IP_MAX_COUNT, 2);
        put(LoginAttemptLimiter.KEY_LOCK_MINUTES, 30);
        when(redisUtil.incrementWithExpire("login:fail:account:user1", 1L, 15 * 60L)).thenReturn(1L);
        when(redisUtil.incrementWithExpire("login:fail:ip:203.0.113.5", 1L, 15 * 60L)).thenReturn(2L);
        when(redisUtil.setIfAbsent("login:lock:ip:203.0.113.5", "1", 1800L)).thenReturn(true);

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("user1", "203.0.113.5");

        assertFalse(result.accountLocked());
        assertTrue(result.ipLocked());
        verify(redisUtil).incrementWithExpire("login:fail:ip:203.0.113.5", 1L, 15 * 60L);
        verify(redisUtil).setIfAbsent("login:lock:ip:203.0.113.5", "1", 1800L);
        verify(redisUtil, never()).setIfAbsent(eq("login:lock:account:user1"), anyString(), anyLong());
    }

    @Test
    void recordFailure_lowercasesLoginNameSoCaseVariantsShareCounter() {
        put(LoginAttemptLimiter.KEY_IP_MAX_COUNT, 999);
        limiter.recordFailure("  Alice  ", "203.0.113.5");
        verify(redisUtil).incrementWithExpire("login:fail:account:alice", 1L, 15 * 60L);
    }

    @Test
    void recordFailure_ipDimensionSkipsUnknownOrBlankIp() {
        put(LoginAttemptLimiter.KEY_IP_MAX_COUNT, 1);
        limiter.recordFailure("alice", "unknown");
        limiter.recordFailure("alice", "  ");
        verify(redisUtil, never()).incrementWithExpire(eq("login:fail:ip:unknown"), anyLong(), anyLong());
        verify(redisUtil, never()).incrementWithExpire(eq("login:fail:ip:  "), anyLong(), anyLong());
    }

    @Test
    void recordFailure_disabled_shortCircuitsWithoutRedis() {
        put(LoginAttemptLimiter.KEY_LOCK_ENABLED, false);
        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");
        assertFalse(result.accountLocked());
        assertFalse(result.ipLocked());
        verifyNoInteractions(redisUtil);
    }

    @Test
    void recordFailure_redisUnavailable_doesNotLockAnyone() {
        // RedisUtil 不可用时 increment 返回 -1、setIfAbsent 返回 false：不能把正常用户误锁
        when(redisUtil.incrementWithExpire(anyString(), anyLong(), anyLong())).thenReturn(-1L);
        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");
        assertFalse(result.accountLocked());
        assertFalse(result.ipLocked());
        verify(redisUtil, never()).setIfAbsent(anyString(), anyString(), anyLong());
    }

    @Test
    void clearAccountFailures_deletesAccountCounterOnly() {
        limiter.clearAccountFailures("Alice");
        verify(redisUtil).delete("login:fail:account:alice");
        verify(redisUtil, never()).delete(org.mockito.ArgumentMatchers.startsWith("login:fail:ip:"));
        limiter.clearAccountFailures(null);
        limiter.clearAccountFailures("   ");
    }

    // ==================== Redis 故障 fail-open ====================
    // 配置读取走 SysConfigServiceImpl.getConfigValue（@Cacheable(cacheManager = "redisCacheManager",
    // sync = true)），Redis 断连时抛 RedisConnectionFailureException；必须在限流入口降级为「限流关闭」，
    // 不能 500、也不能误锁。

    @Test
    void checkLocked_configReadRedisFailure_failsOpenWithoutException() {
        when(sysConfigService.getConfigValue(anyString(), anyString()))
                .thenThrow(new RedisConnectionFailureException("Unable to connect to Redis"));

        // 不抛异常：fail-open 视为未锁定，继续走正常密码校验
        limiter.checkLocked("alice", "203.0.113.5");
        verify(redisUtil, never()).hasKey(anyString());
    }

    @Test
    void recordFailure_configReadRedisFailure_returnsNoneWithoutException() {
        when(sysConfigService.getConfigValue(anyString(), anyString()))
                .thenThrow(new RedisConnectionFailureException("Unable to connect to Redis"));

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");

        assertFalse(result.accountLocked());
        assertFalse(result.ipLocked());
        assertFalse(result.accountNewlyLocked());
        assertEquals(0L, result.lockSeconds());
        verify(redisUtil, never()).incrementWithExpire(anyString(), anyLong(), anyLong());
        verify(redisUtil, never()).setIfAbsent(anyString(), anyString(), anyLong());
    }

    @Test
    void checkLocked_redisOperationFailure_failsOpenWithoutException() {
        when(redisUtil.hasKey(anyString())).thenThrow(new RedisConnectionFailureException("connection reset"));

        // Redis 命令本身抛异常也必须降级，不能冒泡 500
        limiter.checkLocked("alice", "203.0.113.5");
    }

    @Test
    void recordFailure_redisOperationFailure_returnsNoneWithoutException() {
        when(redisUtil.incrementWithExpire(anyString(), anyLong(), anyLong()))
                .thenThrow(new RedisConnectionFailureException("connection reset"));

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");

        assertFalse(result.accountLocked());
        assertFalse(result.ipLocked());
        verify(redisUtil, never()).setIfAbsent(anyString(), anyString(), anyLong());
    }

    @Test
    void recordFailure_cacheExceptionFromConfig_failsOpenAndDoesNotLock() {
        // Spring Cache 在缓存读写异常时可能包一层非 Redis 专属的运行时异常
        when(sysConfigService.getConfigValue(anyString(), anyString()))
                .thenThrow(new IllegalStateException("cache unavailable"));

        LoginAttemptLimiter.FailureResult result = limiter.recordFailure("alice", "203.0.113.5");

        assertFalse(result.accountLocked());
        assertFalse(result.ipLocked());
    }

    @Test
    void checkLocked_lockedStateStillThrowsBusinessExceptionDespiteFailOpen() {
        // fail-open 不能吞掉真正的锁定拒绝
        when(redisUtil.hasKey(LoginAttemptLimiter.ACCOUNT_LOCK_PREFIX + "alice")).thenReturn(true);

        assertThrows(BusinessException.class, () -> limiter.checkLocked("alice", "203.0.113.5"));
    }

    @Test
    void clearAccountFailures_redisFailure_isSwallowed() {
        doThrow(new RedisConnectionFailureException("connection reset"))
                .when(redisUtil).delete(anyString());

        limiter.clearAccountFailures("alice"); // 不抛：登录成功后的清计数失败不能把登录变 500
    }
}
