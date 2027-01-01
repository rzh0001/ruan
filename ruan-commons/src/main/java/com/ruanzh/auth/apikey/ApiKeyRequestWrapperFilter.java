package com.ruanzh.auth.apikey;

import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;

/**
 * API Key 请求体可重复读包装 Filter（在 Spring multipart 解析之前执行）。
 *
 * <p><b>预认证 DoS 前置控制（重要-4，全部在缓冲 body 之前，复审第 2 条边界闭环）</b>：</p>
 * <ol>
 *     <li>{@code app.apikey.enabled=false}：直接放行（不包装、不读 body），由之后的拦截器按未启用处理；</li>
 *     <li>不带 {@code X-Api-Key}：不是 API Key 请求，不进入本 Filter；</li>
 *     <li><b>空白 / 重复 / 格式非法 {@code X-Api-Key}：不包装、不读 body，但<b>仍</b>进入 IP 限流与
 *         Content-Length 阈值检查</b>（失败 413/429/503），通过后交给拦截器 401——不能因「将被 401」
 *         就跳过限流，否则攻击者用重复头即可无限探测；</li>
 *     <li><b>IP 限流前置</b>：所有带 {@code X-Api-Key} 的请求先在 Filter 最前对 IP 计数（三态
 *         {@link RedisUtil#incrementWithExpireOrThrow}），超阈值直接 429，绝不先读 body；通过后写请求属性
 *         {@link ApiKeyAuth#ATTR_IP_RATE_LIMITED}，拦截器据此跳过重复计数（同一固定窗口键不 +2）；
 *         无 Redis 依赖（单测直接构造）时跳过；</li>
 *     <li><b>Content-Length 阈值</b>：非 multipart 请求声明长度 &gt; {@code maxBodyBytes} 直接 413，
 *         不读流；multipart 请求声明长度 &gt; {@code multipartMaxRequestBytes} 直接 413，
 *         避免 100MB multipart 在拦截器/限流前被容器解析；</li>
 *     <li>通过后再用 {@link RepeatableReadRequestWrapper} 把 body 读入内存（仍受上限约束，
 *         声明长度缺失时按块读超限同样 413）。</li>
 * </ol>
 *
 * <p><b>只处理带 {@code X-Api-Key} 且非 multipart 的请求</b>（不包装 multipart）：Spring 的
 * {@code checkMultipart} 在 {@code applyPreHandle} 之前已用容器层解析（{@code spring.servlet.multipart.*}
 * 约束），拦截器拿到的是已解析的 {@code MultipartHttpServletRequest}，按 canonicalMultipartMeta 重算
 * bodyHash（不签 raw body），controller 仍可读文件流；未包装的请求由拦截器补做包装（单测路径）。</p>
 *
 * <p><b>已记录的边界（复审第 2 条）</b>：</p>
 * <ul>
 *     <li><b>multipart + chunked（无 Content-Length）</b>：前置阈值只对<b>声明了</b> Content-Length 的请求生效；
 *         chunked 请求无声明长度时本 Filter 无法提前拒绝（{@code declaredContentLength} 返回 -1 不拒），
 *         仍依赖容器层 {@code spring.servlet.multipart.max-request-size}（100MB）与拦截器
 *         {@code maxBodyBytes}（multipart 走容器解析、按 meta 重算，不再走 raw body 上限）。该组合下
 *         容器解析前无法拦截超大流，是已知边界（实际部署可关 chunked 上传、或容器层先限流）。</li>
 *     <li><b>Filter 早期响应的 CORS 头</b>：本 Filter 注册在 {@code CorsFilter}（-10000）<b>之前</b>
 *         （ORDER=-15000），因此 Filter 写出的 413 / 429 / 503 响应<b>不带</b> CORS 头；浏览器侧这类
 *         预认证失败会被当作 CORS 错误（仍是非 2xx，不会放行）。接入方的 API Key 客户端为服务端调用，
 *         不依赖浏览器 CORS；如需浏览器直连拿到可读错误，应在网关层或把本 Filter 挪到 CorsFilter 之后
 *         （但那样 CORS 会先读/检查 Origin，仍不读 body）。此处按服务端调用定位记录为已知边界。</li>
 * </ul>
 *
 * <p>注册顺序：{@code TraceIdFilter} 之后、{@code CorsFilter} 之前（见 {@code WebMvcConfig}）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class ApiKeyRequestWrapperFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyRequestWrapperFilter.class);

    /** Filter 顺序：trace（-20000）之后、CORS（-10000）之前。 */
    public static final int ORDER = -15000;

    private final ApiKeyProperties properties;
    private final RedisUtil redisUtil;
    private final IpUtil ipUtil;

    /** 兼容旧构造（仅体积上限）：不接 IP 限流，按默认配置处理。 */
    public ApiKeyRequestWrapperFilter(long maxBodyBytes) {
        this(defaultProperties(maxBodyBytes), null, null);
    }

    public ApiKeyRequestWrapperFilter(ApiKeyProperties properties) {
        this(properties, null, null);
    }

    /**
     * @param properties 认证配置（为 null 时取默认值）
     * @param redisUtil  用于前置 IP 限流（可为 null：跳过限流，仍执行体积前置检查）
     * @param ipUtil     客户端 IP 解析（为 null 时退回 {@code request.getRemoteAddr()}）
     */
    public ApiKeyRequestWrapperFilter(ApiKeyProperties properties, RedisUtil redisUtil, IpUtil ipUtil) {
        this.properties = properties == null ? new ApiKeyProperties() : properties;
        this.redisUtil = redisUtil;
        this.ipUtil = ipUtil;
    }

    private static ApiKeyProperties defaultProperties(long maxBodyBytes) {
        ApiKeyProperties p = new ApiKeyProperties();
        if (maxBodyBytes > 0) {
            p.setMaxBodyBytes(maxBodyBytes);
        }
        return p;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.isEnabled()) {
            // 未启用：不包装、不读 body（拦截器会按 enabled=false 统一拒绝）
            return true;
        }
        String apiKey = request.getHeader(ApiKeyAuth.HEADER_API_KEY);
        // 重要-4 边界（复审第 2 条）：不带 X-Api-Key 的请求不是 API Key 请求，不进入本 Filter；
        // 但「带 X-Api-Key 且为空白 / 重复 / 格式非法」的请求<b>不得</b>因此跳过 IP 限流与
        // Content-Length 阈值——它们仍要进入 doFilterInternal 计数/阈值检查，只是不包装 body
        // （交给拦截器 401）。见 isInvalidApiKeyHeader。
        return apiKey == null;
    }

    /** {@code X-Api-Key} 头是否「语法无效」（空白 / 重复 / 非法格式）：此类请求不包装 body，但仍做 IP 限流与阈值。 */
    private static boolean isInvalidApiKeyHeader(HttpServletRequest request) {
        String apiKey = request.getHeader(ApiKeyAuth.HEADER_API_KEY);
        if (apiKey == null || apiKey.isBlank()) {
            return true;
        }
        if (isDuplicateHeader(request)) {
            return true;
        }
        return !ApiKeyInterceptor.isValidPublicKey(apiKey.trim());
    }

    /** {@code X-Api-Key} 是否重复（多值头，或容器已合并成逗号串）。 */
    private static boolean isDuplicateHeader(HttpServletRequest request) {
        java.util.Enumeration<String> headers = request.getHeaders(ApiKeyAuth.HEADER_API_KEY);
        if (headers != null) {
            int count = 0;
            while (headers.hasMoreElements()) {
                String value = headers.nextElement();
                count++;
                if (value != null && value.indexOf(',') >= 0) {
                    return true;
                }
            }
            if (count != 1) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMultipart(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("multipart/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 1) 前置 IP 限流：带 X-Api-Key 的请求在缓冲 body 之前计数（三态，Redis 故障 fail-closed 503）
        //    重要-4 边界：空白/重复/非法 X-Api-Key 也在这里计数（不因「将被 401」而跳过限流，
        //    否则攻击者用重复头就能无限探测）；随后这类请求不包装 body 直接交给拦截器 401
        try {
            checkIpRateLimitPreAuth(request);
        } catch (PreAuthRejected e) {
            writeError(response, e.status, e.getMessage());
            return;
        }
        if (redisUtil != null) {
            // 标记「IP 限流已在前置完成」，拦截器据此跳过重复计数（同一固定窗口键不 +2）
            request.setAttribute(ApiKeyAuth.ATTR_IP_RATE_LIMITED, Boolean.TRUE);
        }

        if (isInvalidApiKeyHeader(request)) {
            // 空白/重复/格式非法：不读 body（不包装、不做 Content-Length 阈值），交由拦截器 401
            chain.doFilter(request, response);
            return;
        }

        if (isMultipart(request)) {
            // multipart：不包装不读流，只做 Content-Length 前置阈值（超限 413，避免容器先解析 100MB）
            long declared = declaredContentLength(request);
            long multipartLimit = properties.effectiveMultipartMaxRequestBytes();
            if (declared > multipartLimit) {
                writeError(response, ApiKeyAuth.CODE_PAYLOAD_TOO_LARGE,
                        "请求体超过上限: " + declared + " > " + multipartLimit);
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // 2) 非 multipart：Content-Length 先验（超限直接 413，不读流），再包装读入内存（仍受上限约束）
        long declared = declaredContentLength(request);
        long maxBody = properties.effectiveMaxBodyBytes();
        if (declared > maxBody) {
            writeError(response, ApiKeyAuth.CODE_PAYLOAD_TOO_LARGE,
                    "请求体超过上限: " + declared + " > " + maxBody);
            return;
        }
        HttpServletRequest wrapped;
        try {
            // 小项 1：uriCharset 来自 Spring 绑定的 ApiKeyProperties.effectiveUriCharset()（系统属性优先兜底）
            wrapped = new RepeatableReadRequestWrapper(request, maxBody, properties.effectiveUriCharset());
        } catch (ApiKeyPayloadTooLargeException e) {
            writeError(response, ApiKeyAuth.CODE_PAYLOAD_TOO_LARGE, e.getMessage());
            return;
        }
        chain.doFilter(wrapped, response);
    }

    /** 声明长度（未知返回 -1；只用于「声明已超限」的快速拒绝，不因未知而拒绝）。 */
    private static long declaredContentLength(HttpServletRequest request) {
        long declared = request.getContentLengthLong();
        return declared > 0 ? declared : -1L;
    }

    /**
     * 前置 IP 限流：与拦截器同一前缀/窗口/阈值（固定窗口，{@code apikey:rl:ip:{ip}}），三态计数；
     * 无 Redis（单测/配置缺失）时跳过（拦截器仍会 fail-closed 503），不因依赖缺失在这里误伤。
     */
    private void checkIpRateLimitPreAuth(HttpServletRequest request) throws PreAuthRejected {
        if (redisUtil == null) {
            return;
        }
        String clientIp = ipUtil == null
                ? (request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr())
                : ipUtil.getIpAddress(request);
        String key = ApiKeyInterceptor.RATE_LIMIT_IP_PREFIX + clientIp;
        long count;
        try {
            count = redisUtil.incrementWithExpireOrThrow(key, 1,
                    properties.effectiveRateLimitWindowSeconds());
        } catch (RuntimeException e) {
            log.error("[API Key] 前置限流依赖故障（fail-closed 503）: key={}", key, e);
            throw new PreAuthRejected(ApiKeyAuth.CODE_SERVICE_UNAVAILABLE, "限流依赖不可用");
        }
        if (count > properties.effectiveIpRateLimitPerMinute()) {
            throw new PreAuthRejected(ApiKeyAuth.CODE_TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试");
        }
    }

    /** 前置拒绝（状态码 + 文案），由 doFilterInternal 统一写 JSON 响应。 */
    private static final class PreAuthRejected extends Exception {
        private static final long serialVersionUID = 1L;
        private final int status;

        PreAuthRejected(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        if (status == ApiKeyAuth.CODE_TOO_MANY_REQUESTS) {
            response.setHeader("Retry-After", String.valueOf(properties.effectiveRateLimitWindowSeconds()));
        }
        response.setContentType(org.springframework.http.MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(java.nio.charset.StandardCharsets.UTF_8.name());
        String safeMessage = message == null ? "请求失败" : message.replace("\"", "'");
        response.getWriter().write("{\"code\":" + status + ",\"message\":\"" + safeMessage + "\"}");
        response.getWriter().flush();
    }
}
