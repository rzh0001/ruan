package com.ruanzh.util;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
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

    /**
     * 原子自增并在键首次创建时设置窗口过期时间（INCR + 首次 EXPIRE 在同一个 Lua 脚本内执行）。
     *
     * <p>相比调用方分两步执行 {@code INCR} 与 {@code EXPIRE}：Lua 脚本在 Redis 内原子执行，
     * 不会出现「INCR 成功后进程异常/命令失败导致计数器永不过期」或并发下重复重置 TTL 的问题；
     * 已存在的键只自增、不续期（固定窗口）。</p>
     *
     * @param key           计数键
     * @param delta         自增步长
     * @param windowSeconds 窗口秒数，仅在键首次创建（或没有 TTL）时生效
     * @return 自增后的值；Redis 不可用或执行异常时返回 -1
     */
    public long incrementWithExpire(String key, long delta, long windowSeconds) {
        if (unavailable()) {
            return -1L;
        }
        try {
            // 必须显式指定字符串序列化：RedisTemplate<Object,Object> 默认的 valueSerializer 是
            // JdkSerializationRedisSerializer，会把 KEYS/ARGV 写成 Java 序列化字节，Lua 里 tonumber(ARGV[1])
            // 拿到乱码后 redis.call 直接报 "Lua redis lib command arguments must be strings or integers"。
            // 结果类型为 Long（ReturnType.INTEGER）时结果由 Lettuce 以整型返回、不会被反序列化器处理，
            // 这里 resultSerializer 仅用于满足 API 签名。
            Long value = redisTemplate.execute(INCR_WITH_EXPIRE_SCRIPT,
                    StringRedisSerializer.UTF_8, LONG_RESULT_SERIALIZER,
                    java.util.List.of(key), String.valueOf(delta), String.valueOf(windowSeconds));
            return value == null ? -1L : value;
        } catch (Exception e) {
            log.error("Redis incrementWithExpire error, key={}", key, e);
            return -1L;
        }
    }

    /**
     * INCR + 仅当键没有 TTL 时 EXPIRE；返回自增后的值。
     * KEYS/ARGV 均按 UTF-8 字符串传给 Lua，脚本内用 tonumber 转换。
     */
    private static final RedisScript<Long> INCR_WITH_EXPIRE_SCRIPT = new DefaultRedisScript<>(
            "local c = redis.call('INCRBY', KEYS[1], tonumber(ARGV[1])) "
                    + "if redis.call('TTL', KEYS[1]) < 0 then "
                    + "redis.call('EXPIRE', KEYS[1], tonumber(ARGV[2])) "
                    + "end "
                    + "return c",
            Long.class);

    /**
     * Lua 返回整型时 Spring 的 deserializeResult 对非 byte[] 结果原样返回，不会调用本序列化器；
     * 仅用于满足 {@code execute(script, argsSerializer, resultSerializer, ...)} 的类型签名。
     */
    private static final RedisSerializer<Long> LONG_RESULT_SERIALIZER = new RedisSerializer<>() {
        @Override
        public byte[] serialize(Long value) {
            return value == null ? new byte[0]
                    : String.valueOf(value).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }

        @Override
        public Long deserialize(byte[] bytes) {
            return bytes == null || bytes.length == 0 ? null
                    : Long.valueOf(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        }
    };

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
