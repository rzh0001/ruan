package com.ruanzh.web.config;

import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.jsontype.PolymorphicTypeValidator;

/**
 * 缓存配置（统一 Redis 缓存管理器）。
 *
 * <p><b>为什么统一走 Redis：</b>系统配置（{@code sys:config}，含密码策略/锁定阈值）与部门树
 * （{@code sys:dept:tree}，影响数据权限）都必须多实例一致：本地缓存（Caffeine）只清本 JVM，
 * 多实例部署时其它节点会脏读最长一个 TTL。统一放进 Redis 后，任一实例的 {@code clear()} 立即对
 * 所有实例生效；key 失效由 Redis 统一管理。</p>
 *
 * <p><b>防雪崩：</b>每个缓存条目写入时由 {@link CacheTtl} 在基础 TTL 上叠加 [0, 20%) 随机抖动，
 * 避免同一批条目同时过期集中回源。</p>
 *
 * <p><b>防击穿：</b>使用 {@link RedisCacheWriter#lockingRedisCacheWriter(RedisConnectionFactory)}，
 * 使 {@code @Cacheable(sync = true)} 生效（非锁定 writer 在 sync 路径不会串行化加载）。</p>
 *
 * <p><b>防穿透：</b>空结果缓存进短 TTL 的哨兵缓存（{@link #CACHE_PERMISSION_CODES_EMPTY}，30 秒 + 抖动），
 * 既不反复回源，也不会让空值长时间占据正常缓存。</p>
 *
 * <p>序列化：值采用 Jackson3 泛型 JSON（携带类型信息，集合/DTO 可靠反序列化），键使用 String。
 * 类型校验器仅放行业务 DTO 包、java.util、java.time 及数组，避免反序列化漏洞面。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class CacheConfig {

    /** 用户权限码缓存名。 */
    public static final String CACHE_PERMISSION_CODES = "permission:codes";

    /** 用户权限码「空结果」哨兵缓存名（短 TTL）。 */
    public static final String CACHE_PERMISSION_CODES_EMPTY = "permission:codes:empty";

    /** PM 项目域动态权限缓存名（{@code (accountId, projectId) → Set<权限码>}，60 秒 + 抖动）。 */
    public static final String CACHE_PM_PROJECT_PERMISSIONS = "pm:project:permissions";

    /** PM 项目域动态权限缓存基础 TTL：60 秒（清缓存失败时的最大陈旧窗口）。 */
    public static final java.time.Duration PM_PROJECT_PERMISSIONS_TTL = java.time.Duration.ofSeconds(60);

    /**
     * 默认缓存管理器：Redis。
     *
     * <p>作为 {@code @Primary}，使所有未显式指定 {@code cacheManager} 的 {@code @Cacheable}
     * 默认落入 Redis。</p>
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

        RedisCacheConfiguration base = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(RedisSerializer.string()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(valueSerializer))
                .disableCachingNullValues();

        // 每条缓存写入时按 TtlFunction 计算 TTL（基础值 + 随机抖动），而不是所有条目同一个到期时刻
        RedisCacheConfiguration defaults = base.entryTtl(
                (key, value) -> CacheTtl.jitter(CacheTtl.DEFAULT_TTL));
        RedisCacheConfiguration shortEmpty = base.entryTtl(
                (key, value) -> CacheTtl.jitter(CacheTtl.SHORT_EMPTY_TTL));
        // PM 项目域动态权限缓存：60 秒 + 抖动（短 TTL 是清缓存失败时的最大陈旧窗口；失效仍走 afterCommit 显式 evict）
        RedisCacheConfiguration pmProjectPermissions = base.entryTtl(
                (key, value) -> CacheTtl.jitter(PM_PROJECT_PERMISSIONS_TTL));

        // 锁定 writer：让 @Cacheable(sync = true) 的并发加载在同一 key 上串行（防击穿）
        RedisCacheWriter cacheWriter = RedisCacheWriter.lockingRedisCacheWriter(connectionFactory);
        return RedisCacheManager.builder(cacheWriter)
                .cacheDefaults(defaults)
                .withCacheConfiguration(CACHE_PERMISSION_CODES_EMPTY, shortEmpty)
                .withCacheConfiguration(CACHE_PM_PROJECT_PERMISSIONS, pmProjectPermissions)
                .enableCreateOnMissingCache()
                .build();
    }
}
