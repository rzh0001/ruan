package com.ruanzh.web.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.jsontype.PolymorphicTypeValidator;

import java.time.Duration;

/**
 * 双级缓存配置。
 *
 * <p><b>缓存分配规则（显式决策表）：</b>
 * <ul>
 *   <li><b>{@code redisCacheManager}（默认，{@code @Primary}）</b> —— 需要跨实例共享、主动失效的
 *       数据：会话、权限码、分布式锁、计数等。注解未显式指定 manager 时一律走 Redis。</li>
 *   <li><b>{@code caffeineCacheManager}（本地）</b> —— 低频变化、纯本地读取的数据：系统配置（sys:config）、
 *       部门树（sys:dept:tree）等。需显式指定 {@code cacheManager = "caffeineCacheManager"} 才会命中。</li>
 * </ul>
 *
 * <p>Redis 连接采用 Lettuce 惰性连接：仅配置了 host 即创建工厂，实际访问时才建立连接，
 * 因此 Redis 短暂不可用时不会阻塞应用启动（与 {@code RedisUtil} 的降级哲学一致）。
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class CacheConfig {

    /**
     * 默认缓存管理器：Redis。
     *
     * <p>作为 {@code @Primary}，使所有未显式指定 {@code cacheManager} 的 {@code @Cacheable}
     * 默认落入 Redis，实现「Redis 为主」的缓存策略。值采用 Jackson3 泛型 JSON 序列化，
     * 以携带类型信息可靠地反序列化集合与 DTO；键采用 String 序列化便于运维检索。
     *
     * <p><b>类型信息的关键：</b>全局 Spring Boot 注入的 {@code ObjectMapper}
     * 默认未启用 default typing（为安全），直接传给 {@code GenericJacksonJsonRedisSerializer}
     * 会导致 {@code @Cacheable} 缓存 {@code List<T>} 反序列化时丢失元素类型、退化为
     * {@code LinkedHashMap}，进而引发 {@code ClassCastException}。因此此处基于全局 mapper
     * {@link ObjectMapper#rebuild()}（保留全局 LocalDateTime 模块、时区等配置）复制一份，
     * 仅对<b>缓存专用</b>的实例启用 default typing，实现集合与 DTO 的类型安全往返。
     */
    @Bean
    @Primary
    public CacheManager redisCacheManager(RedisConnectionFactory connectionFactory, ObjectMapper objectMapper) {
        // 复用全局 ObjectMapper 配置（含 javaTime 模块），仅在此缓存实例上开启 default typing；
        // validator 显式放行业务 DTO 包与数组，避免 Jackson 反序列化漏洞面
        PolymorphicTypeValidator validator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("com.ruanzh.")
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .allowIfSubTypeIsArray()
                .build();
        ObjectMapper cacheMapper = objectMapper.rebuild()
                .activateDefaultTyping(validator, DefaultTyping.NON_FINAL_AND_ENUMS)
                .build();
        RedisSerializer<Object> valueSerializer = new GenericJacksonJsonRedisSerializer(cacheMapper);

        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(RedisSerializer.string()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(valueSerializer))
                .disableCachingNullValues();

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                .enableCreateOnMissingCache()
                .build();
    }

    /**
     * 本地缓存管理器：Caffeine（原 spring.cache 配置迁移至此）。
     *
     * <p>容量上限 10000，写入后 10 分钟过期；纯 JVM 内存，无网络开销，
     * 适用于系统配置、字典、部门树等「低频更新、单机读」数据。
     */
    @Bean
    public CacheManager caffeineCacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(Duration.ofMinutes(10)));
        return cacheManager;
    }
}