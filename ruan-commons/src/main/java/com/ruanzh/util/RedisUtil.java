package com.ruanzh.util;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * Redis工具类
 * <p>
 * Redis 不可用时（如未启动、连接失败），所有方法自动返回空值/默认值，不影响应用启动。
 *
 * <p><b>注意：</b>字段类型使用 {@code RedisTemplate<Object, Object>} 而非 {@code <String, Object>}，
 * 因为 Spring Boot 自动配置产出的 {@code redisTemplate} bean 类型为 {@code RedisTemplate<Object, Object>}，
 * 泛型不变匹配；若写成 {@code <String, Object>} 会因泛型不匹配导致 {@code ObjectProvider.getIfAvailable()}
 * 永远返回 null，使本工具类被错误地判定为"Redis 已禁用"。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class RedisUtil {

    private final RedisTemplate<Object, Object> redisTemplate;

    public RedisUtil(ObjectProvider<RedisTemplate<Object, Object>> redisTemplateProvider) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        if (this.redisTemplate == null) {
            log.warn("RedisTemplate not available - Redis is disabled, all Redis operations will return defaults");
        }
    }

    private boolean unavailable() {
        return redisTemplate == null;
    }

    /**
     * Redis 是否可用。
     *
     * <p>供调用方在「必须依赖 Redis 正确性」的场景（如邮箱验证码）中区分
     * 「频率限制命中」与「Redis 不可用」，避免给出误导性提示。</p>
     *
     * @return RedisTemplate 存在时返回 true，否则返回 false
     */
    public boolean isAvailable() {
        if (unavailable()) {
            return false;
        }
        // 真实探测连接，避免 RedisTemplate 存在但连接断开时误报可用。
        try {
            redisTemplate.hasKey("__ruan_redis_health__");
            return true;
        } catch (Exception e) {
            log.warn("Redis health check failed: {}", e.getMessage());
            return false;
        }
    }

    // ============================= common =============================

    /**
     * 指定缓存失效时间
     */
    public boolean expire(String key,
                          long time) {
        if (unavailable()) {
            return false;
        }
        try {
            if (time > 0) {
                redisTemplate.expire(key, Duration.ofSeconds(time));
            }
            return true;
        } catch (Exception e) {
            log.error("Redis expire error, key={}", key, e);
            return false;
        }
    }

    /**
     * 根据 key 获取过期时间
     */
    public long getExpire(String key) {
        if (unavailable()) {
            return -1;
        }
        try {
            return redisTemplate.getExpire(key, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("Redis getExpire error, key={}", key, e);
            return -1;
        }
    }

    /**
     * 判断 key 是否存在
     */
    public boolean hasKey(String key) {
        if (unavailable()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.error("Redis hasKey error, key={}", key, e);
            return false;
        }
    }

    /**
     * 删除缓存
     */
    public boolean delete(String key) {
        if (unavailable()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.delete(key));
        } catch (Exception e) {
            log.error("Redis delete error, key={}", key, e);
            return false;
        }
    }

    // ============================ String =============================

    /**
     * 普通缓存获取
     */
    public Object get(String key) {
        if (unavailable()) {
            return null;
        }
        try {
            return key == null ? null : redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.error("Redis get error, key={}", key, e);
            return null;
        }
    }

    /**
     * 普通缓存放入
     */
    public boolean set(String key,
                       Object value) {
        if (unavailable()) {
            return false;
        }
        try {
            redisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            log.error("Redis set error, key={}, value={}", key, value, e);
            return false;
        }
    }

    /**
     * 普通缓存放入并设置时间
     */
    public boolean set(String key,
                       Object value,
                       long time) {
        if (unavailable()) {
            return false;
        }
        try {
            if (time > 0) {
                redisTemplate.opsForValue().set(key, value, time, TimeUnit.SECONDS);
            } else {
                set(key, value);
            }
            return true;
        } catch (Exception e) {
            log.error("Redis set error, key={}, time={}", key, time, e);
            return false;
        }
    }

    /**
     * 原子性写入（SET NX）：仅当 key 不存在时写入并设置过期时间
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间（秒）
     * @return true=写入成功（key 原本不存在），false=key 已存在或写入失败
     */
    public boolean setIfAbsent(String key,
                               Object value,
                               long time) {
        if (unavailable()) {
            log.warn("Redis unavailable, setIfAbsent returns false for key={}", key);
            return false;
        }
        try {
            Boolean result = redisTemplate.opsForValue().setIfAbsent(key, value, Duration.ofSeconds(time));
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.error("Redis setIfAbsent error, key={}", key, e);
            return false;
        }
    }

    /**
     * 原子自增，用于验证码错误次数计数。
     *
     * @return 自增后的值；Redis 不可用时返回 -1
     */
    public long increment(String key, long delta) {
        if (unavailable()) {
            return -1L;
        }
        try {
            Long value = redisTemplate.opsForValue().increment(key, delta);
            return value == null ? -1L : value;
        } catch (Exception e) {
            log.error("Redis increment error, key={}", key, e);
            return -1L;
        }
    }

    // ============================ Hash =============================

    public Object hget(String key,
                       String item) {
        if (unavailable()) {
            return null;
        }
        try {
            return redisTemplate.opsForHash().get(key, item);
        } catch (Exception e) {
            log.error("Redis hget error, key={}, item={}", key, item, e);
            return null;
        }
    }

    public boolean hset(String key,
                        String item,
                        Object value) {
        if (unavailable()) {
            return false;
        }
        try {
            redisTemplate.opsForHash().put(key, item, value);
            return true;
        } catch (Exception e) {
            log.error("Redis hset error, key={}, item={}", key, item, e);
            return false;
        }
    }

    // 可以继续添加 List、Set、ZSet 等方法...
}
