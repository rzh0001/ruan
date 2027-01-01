package com.ruanzh.auth.apikey;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * API Key 认证配置（{@code app.apikey.*}）。
 *
 * <p>时间窗、限流阈值、请求体上限、缓存与 nonce TTL 均集中在此，便于按环境调优；
 * 默认值即 v0.5 设计决策（时间窗 300000ms、单 key 100 次/min、单 IP 200 次/min）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.apikey")
public class ApiKeyProperties {

    /** 是否启用 API Key 认证（默认启用；关闭时携带 X-Api-Key 的请求直接 401，不影响 web 链路）。 */
    private boolean enabled = true;

    /** 时间窗：{@code |now - timestamp| <= timeWindowMs} 通过（边界含）。默认 5 分钟。 */
    private long timeWindowMs = 300_000L;

    /** nonce 防重放 TTL（秒），须 ≥ 2×时间窗；默认 15 分钟。 */
    private long nonceTtlSeconds = 900L;

    /** key 元数据短 TTL 缓存（秒），默认 60s。 */
    private long keyCacheTtlSeconds = 60L;

    /** buildLoginAccount 缓存（秒），默认 60s。 */
    private long accountCacheTtlSeconds = 60L;

    /** 单 key 限流：每分钟最大请求数（固定窗口），默认 100。 */
    private int keyRateLimitPerMinute = 100;

    /** 单 IP 限流：每分钟最大请求数（固定窗口），默认 200。 */
    private int ipRateLimitPerMinute = 200;

    /** 限流窗口（秒），默认 60。 */
    private long rateLimitWindowSeconds = 60L;

    /** last_used_at 节流更新间隔（秒）：超过该间隔才写库，默认 60。 */
    private long lastUsedThrottleSeconds = 60L;

    /**
     * 非 multipart 请求体大小上限（字节），默认 1MB（重要-4：原 10MB 在预认证阶段即整包读入内存，
     * 是「任意非空 X-Api-Key → 读满 10MB」DoS 的主因）；超限 413。确有更大 JSON 体的端点按端点放宽。
     */
    private long maxBodyBytes = 1024L * 1024;

    /**
     * 带 {@code X-Api-Key} 的 multipart 请求 Content-Length 前置阈值（字节），默认 100MB
     * （与 {@code spring.servlet.multipart.max-request-size} 对齐）；超限在 Filter 最前直接 413，
     * 不让容器/拦截器先解析 multipart。按端点有更大上传需求时调大本值。
     */
    private long multipartMaxRequestBytes = 100L * 1024 * 1024;

    /** 认证器 Bean 名称，默认 {@code apiKeyAuthenticator}。 */
    private String authenticatorBean = "apiKeyAuthenticator";

    /**
     * query string 的 URI 编码（表单参数还原用）：默认 UTF-8。
     *
     * <p><b>小项 1（uriCharset）</b>：原实现只读 JVM 系统属性 {@code app.apikey.uri-charset}
     * （{@link RepeatableReadRequestWrapper} 的 {@code System.getProperty}），application.yml 里写
     * {@code app.apikey.uri-charset} 不生效。现纳入 Spring 属性绑定（{@code app.apikey.uri-charset}），
     * 并保留 JVM 系统属性兜底（系统属性优先于 yml，便于部署时按容器 URI 编码覆盖）：
     * 解析顺序 = 系统属性 {@code app.apikey.uri-charset} → 本配置 → UTF-8；
     * 非法/空白编码名一律回退 UTF-8。</p>
     */
    private String uriCharset = "UTF-8";

    /**
     * 配置值兜底：负值/0 一律回退默认，避免误配导致常量窗口失效。
     */
    public long effectiveTimeWindowMs() {
        return timeWindowMs > 0 ? timeWindowMs : 300_000L;
    }

    public long effectiveNonceTtlSeconds() {
        long window = Math.max(effectiveTimeWindowMs() / 1000L, 1L);
        return nonceTtlSeconds > 0 ? Math.max(nonceTtlSeconds, 2 * window) : Math.max(900L, 2 * window);
    }

    public int effectiveKeyRateLimitPerMinute() {
        return keyRateLimitPerMinute > 0 ? keyRateLimitPerMinute : 100;
    }

    public int effectiveIpRateLimitPerMinute() {
        return ipRateLimitPerMinute > 0 ? ipRateLimitPerMinute : 200;
    }

    public long effectiveRateLimitWindowSeconds() {
        return rateLimitWindowSeconds > 0 ? rateLimitWindowSeconds : 60L;
    }

    public long effectiveLastUsedThrottleSeconds() {
        return lastUsedThrottleSeconds > 0 ? lastUsedThrottleSeconds : 60L;
    }

    public long effectiveMaxBodyBytes() {
        return maxBodyBytes > 0 ? maxBodyBytes : 1024L * 1024;
    }

    public long effectiveMultipartMaxRequestBytes() {
        return multipartMaxRequestBytes > 0 ? multipartMaxRequestBytes : 100L * 1024 * 1024;
    }

    public long effectiveKeyCacheTtlSeconds() {
        return keyCacheTtlSeconds > 0 ? keyCacheTtlSeconds : 60L;
    }

    public long effectiveAccountCacheTtlSeconds() {
        return accountCacheTtlSeconds > 0 ? accountCacheTtlSeconds : 60L;
    }

    /**
     * query string 的 URI 编码（小项 1）：系统属性 {@code app.apikey.uri-charset}（JVM 参数）
     * 优先，其次本配置（Spring 绑定 {@code app.apikey.uri-charset}），都未配置或非法 → UTF-8。
     * 非法编码名不抛异常，回退 UTF-8。
     *
     * @return 非空的 charset（UTF-8 兜底）
     */
    public java.nio.charset.Charset effectiveUriCharset() {
        String fromProperty = System.getProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY);
        if (fromProperty != null && !fromProperty.isBlank()) {
            java.nio.charset.Charset parsed = parseCharsetOrNull(fromProperty);
            if (parsed != null) {
                return parsed;
            }
        }
        if (uriCharset != null && !uriCharset.isBlank()) {
            java.nio.charset.Charset parsed = parseCharsetOrNull(uriCharset);
            if (parsed != null) {
                return parsed;
            }
        }
        return java.nio.charset.StandardCharsets.UTF_8;
    }

    private static java.nio.charset.Charset parseCharsetOrNull(String name) {
        try {
            return java.nio.charset.Charset.forName(name.trim());
        } catch (RuntimeException ignored) {
            // 非法/空白编码名：由调用方回退下一来源或 UTF-8
            return null;
        }
    }
}
