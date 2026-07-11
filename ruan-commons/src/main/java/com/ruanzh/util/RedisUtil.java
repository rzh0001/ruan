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
 * Redis 不可用时（如未启动），所有方法自动返回空值/默认值，不影响应用启动。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
public class RedisUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisUtil(ObjectProvider<RedisTemplate<String, Object>> redisTemplateProvider) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        if (this.redisTemplate == null) {
            log.warn("RedisTemplate not available - Redis is disabled, all Redis operations will return defaults");
        }
    }

    // ============================= common =============================

    /**
     * 指定缓存失效时间
     */
    public boolean expire(String key,
                          long time) {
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
        return redisTemplate.getExpire(key, TimeUnit.SECONDS);
    }

    /**
     * 判断 key 是否存在
     */
    public boolean hasKey(String key) {
        try {
            return redisTemplate.hasKey(key);
        } catch (Exception e) {
            log.error("Redis hasKey error, key={}", key, e);
            return false;
        }
    }

    /**
     * 删除缓存
     */
    public boolean delete(String key) {
        try {
            return redisTemplate.delete(key);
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
        return key == null ? null : redisTemplate.opsForValue().get(key);
    }

    /**
     * 普通缓存放入
     */
    public boolean set(String key,
                       Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            log.error("Redis set error, key={}", key, e);
            return false;
        }
    }

    /**
     * 普通缓存放入并设置时间
     */
    public boolean set(String key,
                       Object value,
                       long time) {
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
        try {
            if (redisTemplate == null) {
                log.warn("Redis unavailable, setIfAbsent returns false for key={}", key);
                return false;
            }
            Boolean result = redisTemplate.opsForValue().setIfAbsent(key, value, Duration.ofSeconds(time));
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.error("Redis setIfAbsent error, key={}", key, e);
            return false;
        }
    }

    // ============================ Hash =============================

    public Object hget(String key,
                       String item) {
        return redisTemplate.opsForHash().get(key, item);
    }

    public boolean hset(String key,
                        String item,
                        Object value) {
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
