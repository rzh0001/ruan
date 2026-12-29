package com.ruanzh.auth.apikey;

/**
 * API Key 认证协议常量（请求头、请求属性、认证方式取值）。
 *
 * <p>集中钉死编码与键名，避免拦截器/工具类/切面各处硬编码漂移。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class ApiKeyAuth {

    private ApiKeyAuth() {
    }

    // ---------- 请求头 ----------

    /** API Key 公开标识（pk_...）。 */
    public static final String HEADER_API_KEY = "X-Api-Key";

    /** HMAC-SHA256 签名（hex 小写）。 */
    public static final String HEADER_SIGNATURE = "X-Api-Signature";

    /** 请求时间戳（unix 毫秒）。 */
    public static final String HEADER_TIMESTAMP = "X-Api-Timestamp";

    /** 一次性随机串（≥128bit hex）。 */
    public static final String HEADER_NONCE = "X-Api-Nonce";

    /** 密钥前缀（公开标识，中性前缀，非 PM 专属）。 */
    public static final String KEY_PREFIX = "pk_";

    /** 密钥 secret 前缀。 */
    public static final String SECRET_PREFIX = "sk_";

    // ---------- 业务错误码 ----------

    /** 认证失败（401）统一业务码，与 ErrorCode.UNAUTHORIZED 保持一致。 */
    public static final int CODE_UNAUTHORIZED = 401;

    /** scope 白名单未命中/未注册端点（403）。 */
    public static final int CODE_FORBIDDEN = 403;

    /** 请求体超限（413）。 */
    public static final int CODE_PAYLOAD_TOO_LARGE = 413;

    /** 限流（429）。 */
    public static final int CODE_TOO_MANY_REQUESTS = 429;

    /** 依赖不可用（Redis 故障，503），与「nonce 重复」的 401 严格区分。 */
    public static final int CODE_SERVICE_UNAVAILABLE = 503;

    // ---------- 请求属性（整个请求生命周期可读；afterCompletion 清理由容器回收） ----------

    /** 认证身份对象（{@link ApiKeyIdentity}），存在即代表本请求由 API Key 认证通过。 */
    public static final String ATTR_API_KEY_IDENTITY = "API_KEY_IDENTITY";

    /** 认证方式：apikey / web。 */
    public static final String ATTR_AUTH_TYPE = "AUTH_TYPE";

    /** API Key 公开标识（审计 api_key 列取值）。 */
    public static final String ATTR_API_KEY_PUBLIC = "API_KEY_PUBLIC";

    /**
     * 请求属性：IP 限流已由 {@code ApiKeyRequestWrapperFilter} 在缓冲 body 之前完成计数（重要-4），
     * 拦截器读到该标记则跳过自身 IP 限流，避免同一固定窗口键被重复计数（阈值减半）。
     */
    public static final String ATTR_IP_RATE_LIMITED = "API_KEY_IP_RATE_LIMITED";

    /** auth_type 取值：API Key。 */
    public static final String AUTH_TYPE_APIKEY = "apikey";

    /** auth_type 取值：普通 Web 会话。 */
    public static final String AUTH_TYPE_WEB = "web";
}
