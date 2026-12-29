package com.ruanzh.auth.apikey;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.stp.StpUtil;
import tools.jackson.databind.ObjectMapper;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.domain.Result;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * API Key 认证拦截器（order 85，注册在 {@code LoginAccountContextInterceptor}(90) 之前）。
 *
 * <p>职责：证明「这个请求代表哪个 sys_account」——不建立 Sa-Token 会话，只写请求属性：</p>
 * <ul>
 *     <li>{@code API_KEY_IDENTITY}（{@link ApiKeyIdentity}）、{@code AUTH_TYPE=apikey}、
 *         {@code API_KEY_PUBLIC}；</li>
 *     <li>{@code LoginAccountContextInterceptor}（90）检测到 {@code API_KEY_IDENTITY} 直接把快照
 *         {@code bind} 到 {@code LoginAccountContext}，之后方言/SaTokenUtils/OperationLogAspect 均读快照。</li>
 * </ul>
 *
 * <p><b>校验顺序（写死，重要-5 / 重要-4 边界闭环）</b>：</p>
 * <ol>
 *     <li><b>纯头阶段（不读 body，先于任何 body 包装）</b>：enabled → X-Api-Key 头数量/非空/格式
 *         （{@code pk_[0-9a-z]{8,28}}）→ 全载体凭据混用 → 签名/时间戳/nonce 头数量与语法 →
 *         IP 限流 → 时间窗（|now - timestamp| ≤ ±5min）；</li>
 *     <li><b>body 阶段</b>（头校验通过后才包装/读取 body）：查 key 元数据 → revoked/deleted/expires →
 *         重算 HMAC 验签 → 吊销黑名单 → 账号状态（实时 readAccountStatus 为唯一权威，一次轻量查询）→ nonce SETNX
 *         （三态区分 503/401）→ 端点白名单 → buildLoginAccount → 单 key 限流 → 写请求属性；</li>
 *     <li>任何一步失败立即用 {@code Result} JSON 响应并返回 false（绝不放行到 web 链）。</li>
 * </ol>
 *
 * <p><b>nonce 在验签之后写 Redis（重要-5）</b>：未认证的坏签名请求在时间窗/验签阶段即被拒，
 * 不会产生 {@code apikey:nonce:*} 键，无法烧掉合法 nonce 或向 Redis 写入任意条目。</p>
 *
 * <p><b>不带 {@code X-Api-Key} 的请求直接 return true</b>（走原 web 链路，本拦截器完全不碰）；带非法 key
 * 则必须 401 终止，不得 fallback 到 web 链。</p>
 *
 * <p>CORS 预检（OPTIONS + Origin + Access-Control-Request-Method）不带凭据、不进 controller，
 * 放行避免误伤浏览器预检。</p>
 *
 * <p><b>请求体可重放</b>：非 multipart 请求优先使用 {@link ApiKeyRequestWrapperFilter}（或补做）的
 * {@link RepeatableReadRequestWrapper} 字节缓存（上限 {@code app.apikey.max-body-bytes}，超限 413），
 * 不用 Spring {@code ContentCachingRequestWrapper}；multipart 由 Spring {@code checkMultipart}
 * 在 {@code applyPreHandle} 之前解析出 {@code MultipartHttpServletRequest}，按 canonicalMultipartMeta
 * 重算（不签 raw body），controller 仍可读文件流。</p>
 *
 * <p><b>Fail-closed</b>：认证期任何未预期异常统一 503 JSON；Redis 不可用区分「nonce 重放（401）」
 * 与「依赖故障（503）」；缺 {@code authenticator} 等依赖 Bean 返回 503。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class ApiKeyInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyInterceptor.class);

    /** Redis 限流键前缀（IP 维度，认证前）。 */
    public static final String RATE_LIMIT_IP_PREFIX = "apikey:rl:ip:";
    /** Redis 限流键前缀（key 维度）。 */
    public static final String RATE_LIMIT_KEY_PREFIX = "apikey:rl:key:";
    /** Redis nonce 防重放键前缀（按 key 隔离）。 */
    public static final String NONCE_PREFIX = "apikey:nonce:";
    /** Redis 吊销黑名单前缀：{@code apikey:revoked:{sha256(key)}}。 */
    public static final String REVOKED_PREFIX = "apikey:revoked:";

    /**
     * 时钟（毫秒）：默认 {@link System#currentTimeMillis()}；单测可覆写以精确校验时间窗边界。
     */
    protected long currentTimeMillis() {
        return System.currentTimeMillis();
    }

    private ApiKeyProperties properties;
    private ApiKeyAuthenticator authenticator;
    private RedisUtil redisUtil;
    private IpUtil ipUtil;
    private ApiKeyEndpointRegistry endpointRegistry;
    private ObjectMapper objectMapper;

    /** 由 {@code SaTokenConfiguration} 以无参构造注册，依赖首次认证时惰性解析（可为空，单测场景）。 */
    public ApiKeyInterceptor() {
    }

    public ApiKeyInterceptor(ApiKeyProperties properties,
                             ApiKeyAuthenticator authenticator,
                             RedisUtil redisUtil,
                             IpUtil ipUtil,
                             ApiKeyEndpointRegistry endpointRegistry,
                             ObjectMapper objectMapper) {
        applyDependencies(properties, authenticator, redisUtil, ipUtil, endpointRegistry, objectMapper);
    }

    private void applyDependencies(ApiKeyProperties properties,
                                   ApiKeyAuthenticator authenticator,
                                   RedisUtil redisUtil,
                                   IpUtil ipUtil,
                                   ApiKeyEndpointRegistry endpointRegistry,
                                   ObjectMapper objectMapper) {
        this.properties = properties == null ? new ApiKeyProperties() : properties;
        this.authenticator = authenticator;
        this.redisUtil = redisUtil;
        this.ipUtil = ipUtil;
        this.endpointRegistry = endpointRegistry;
        this.objectMapper = objectMapper;
    }

    /**
     * 首次认证时解析依赖（仅无参构造的 Spring 场景；已显式注入的字段不覆盖）：
     * 数据依赖全部来自容器，缺失时认证流程按 fail-closed 处理（authenticator 为空 → 503）。
     */
    private void resolveDependencies() {
        if (properties == null || authenticator == null || redisUtil == null || ipUtil == null) {
            ApiKeyBeanResolver.Resolution resolution = ApiKeyBeanResolver.resolve(properties, authenticator, redisUtil, ipUtil,
                    endpointRegistry, objectMapper);
            if (resolution == null) {
                // 无容器（纯单测/非 Web 线程）：保持 fail-closed（缺 authenticator → 503）；避免 properties 空指针
                if (properties == null) {
                    properties = new ApiKeyProperties();
                }
                return;
            }
            if (properties == null) {
                properties = resolution.properties();
            }
            if (authenticator == null) {
                authenticator = resolution.authenticator();
            }
            if (redisUtil == null) {
                redisUtil = resolution.redisUtil();
            }
            if (ipUtil == null) {
                ipUtil = resolution.ipUtil();
            }
            if (endpointRegistry == null) {
                endpointRegistry = resolution.endpointRegistry();
            }
            if (objectMapper == null) {
                objectMapper = resolution.objectMapper();
            }
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String apiKeyHeader = request.getHeader(ApiKeyAuth.HEADER_API_KEY);
        if (apiKeyHeader == null) {
            // 没有任何 X-Api-Key 头：不是 API Key 请求，走原 web 链路
            return true;
        }
        if (isPreflight(request)) {
            // CORS 预检不带凭据、不进 controller；放行，避免误伤浏览器预检
            return true;
        }
        resolveDependencies();
        try {
            // 重要-4 边界：先做纯头校验（enabled / 头数量 / 非空 / 格式 / 混用 / 签名头语法 / 时间窗 / IP 限流），
            // 校验不通过直接 401/429/503，绝不先包装读 body——否则「空白/重复/非法 X-Api-Key + 大 body」
            // 会在验头前被缓冲。只有头校验通过的请求才做可重复读包装（若 Filter 尚未包装）。
            authenticateHeaders(request);
            if (!(request instanceof MultipartHttpServletRequest) && !hasRepeatableWrapper(request)) {
                // 非 multipart 且未包装的请求：补做一次可重复读包装（生产由 ApiKeyRequestWrapperFilter 完成），
                // 保证验签读出的 body 在 controller 仍可读；受 maxBodyBytes 上限约束（超限 413）
                request = new RepeatableReadRequestWrapper(request, properties.effectiveMaxBodyBytes(),
                        properties.effectiveUriCharset());
            }
            authenticateBodyAndIdentity(request, handler);
            return true;
        } catch (ApiKeyAuthException e) {
            writeError(response, e);
            return false;
        } catch (ApiKeyPayloadTooLargeException e) {
            writeError(response, new ApiKeyAuthException(ApiKeyAuth.CODE_PAYLOAD_TOO_LARGE, e.getMessage()));
            return false;
        } catch (RuntimeException e) {
            // 认证期任何未预期异常（依赖故障等）一律 fail-closed：401 会掩盖故障，统一 503
            log.error("[API Key] 认证过程未预期异常", e);
            writeError(response, ApiKeyAuthException.serviceUnavailable("API Key 认证服务异常"));
            return false;
        }
    }

    /**
     * 完整认证流程（兼容旧测试入口）：等价于 {@link #authenticateHeaders(HttpServletRequest)} +
     * {@link #authenticateBodyAndIdentity(HttpServletRequest, Object)}。
     */
    void authenticate(HttpServletRequest request, Object handler) throws Exception {
        authenticateHeaders(request);
        authenticateBodyAndIdentity(request, handler);
    }

    /**
     * 纯头校验阶段（不读 body）：enabled → X-Api-Key 头数量/非空/格式 → 全载体凭据混用 →
     * 签名头（签名/时间戳/nonce）数量与语法 → IP 限流 → 时间窗（|now - timestamp|）。
     *
     * <p><b>重要-5 顺序到位</b>：时间窗是纯头字段校验，前移到 resolveCredential 之前（不查库、
     * 不读 body）；黑名单与账号状态校验移到 HMAC 验签之后（见 {@link #authenticateBodyAndIdentity}）。</p>
     */
    void authenticateHeaders(HttpServletRequest request) {
        if (properties == null) {
            properties = new ApiKeyProperties();
        }
        if (!properties.isEnabled()) {
            throw ApiKeyAuthException.unauthorized("API Key 认证未启用");
        }
        // 1) 头解析：重复（多值）或空值 → 401；格式必须 pk_[0-9a-z]{8,28}
        List<String> apiKeyValues = headerValues(request, ApiKeyAuth.HEADER_API_KEY);
        if (apiKeyValues.size() != 1) {
            throw ApiKeyAuthException.unauthorized("X-Api-Key 头重复");
        }
        String apiKeyPublic = apiKeyValues.get(0);
        if (apiKeyPublic == null || apiKeyPublic.isBlank()) {
            throw ApiKeyAuthException.unauthorized("X-Api-Key 为空");
        }
        apiKeyPublic = apiKeyPublic.trim();
        if (!isValidPublicKey(apiKeyPublic)) {
            throw ApiKeyAuthException.unauthorized("X-Api-Key 格式非法");
        }

        // 2) 全载体凭据混用判定：同时出现 X-Api-Key 与任一用户 token 载体 → 401（在任何验签/查库之前）
        if (hasUserTokenCarrier(request)) {
            throw ApiKeyAuthException.unauthorized("凭据混用：X-Api-Key 不能与用户 token 同时携带");
        }

        // 3) 签名头解析：重复签名/时间戳/nonce 头一律 401（不得取第一个值蒙混过关）
        List<String> signatureValues = headerValues(request, ApiKeyAuth.HEADER_SIGNATURE);
        List<String> timestampValues = headerValues(request, ApiKeyAuth.HEADER_TIMESTAMP);
        List<String> nonceValues = headerValues(request, ApiKeyAuth.HEADER_NONCE);
        if (signatureValues.size() > 1 || timestampValues.size() > 1 || nonceValues.size() > 1) {
            throw ApiKeyAuthException.unauthorized("API Key 签名头重复");
        }
        String signature = signatureValues.isEmpty() ? null : signatureValues.get(0);
        String timestampRaw = timestampValues.isEmpty() ? null : timestampValues.get(0);
        String nonce = nonceValues.isEmpty() ? null : nonceValues.get(0);
        if (signature == null || signature.isBlank() || timestampRaw == null || timestampRaw.isBlank()
                || nonce == null || nonce.isBlank()) {
            throw ApiKeyAuthException.unauthorized("缺少 API Key 签名头");
        }
        long timestamp;
        try {
            timestamp = Long.parseLong(timestampRaw.trim());
        } catch (NumberFormatException e) {
            throw ApiKeyAuthException.unauthorized("X-Api-Timestamp 非法");
        }
        nonce = nonce.trim();
        if (!isValidNonce(nonce)) {
            throw ApiKeyAuthException.unauthorized("X-Api-Nonce 非法");
        }
        signature = signature.trim();
        if (!isValidSignature(signature)) {
            throw ApiKeyAuthException.unauthorized("X-Api-Signature 格式非法");
        }

        // 4) 认证前按 IP 限流（防 key 探测打满 DB）；Redis 故障 fail-closed（503）
        // 重要-4：若 ApiKeyRequestWrapperFilter 已在缓冲 body 之前完成同一 IP 限流计数（请求属性标记），
        // 这里不再重复计数（否则同一固定窗口键被 +2，有效阈值减半）
        String clientIp = ipUtil == null ? "unknown" : ipUtil.getIpAddress(request);
        if (!Boolean.TRUE.equals(request.getAttribute(ApiKeyAuth.ATTR_IP_RATE_LIMITED))) {
            checkRateLimit(RATE_LIMIT_IP_PREFIX + clientIp, properties.effectiveIpRateLimitPerMinute());
        }

        // 5) 时间窗（纯头字段，前移到查库之前）：|now - timestamp| <= timeWindowMs（边界含）通过，超出 401
        long now = currentTimeMillis();
        long window = properties.effectiveTimeWindowMs();
        long skew = Math.abs(now - timestamp);
        if (skew > window) {
            throw ApiKeyAuthException.unauthorized("请求时间戳超出允许窗口");
        }
    }

    /**
     * 验签与身份阶段（在读 body 之后）：查 key 元数据 → revoked/deleted/expires → 重算 HMAC 验签 →
     * 吊销黑名单 → 账号状态（实时）→ nonce SETNX → scope → buildLoginAccount → 单 key 限流 → 写属性。
     */
    void authenticateBodyAndIdentity(HttpServletRequest request, Object handler) throws Exception {
        if (properties == null) {
            properties = new ApiKeyProperties();
        }
        // 与 authenticateHeaders 的解析逻辑保持一致（本阶段可独立调用时也能取到完整头）
        String apiKeyPublic = headerValues(request, ApiKeyAuth.HEADER_API_KEY).get(0).trim();
        String signature = headerValues(request, ApiKeyAuth.HEADER_SIGNATURE).get(0).trim();
        long timestamp = Long.parseLong(headerValues(request, ApiKeyAuth.HEADER_TIMESTAMP).get(0).trim());
        String nonce = headerValues(request, ApiKeyAuth.HEADER_NONCE).get(0).trim();

        // 6) 查 key 元数据：显式在认证上下文（AUTH_CONTEXT）内执行（方言只放行 AUTH_METADATA_TABLES 白名单表，
        // 业务表仍 1=0；不借用内部查询标记）；不存在 → 401
        if (authenticator == null) {
            throw ApiKeyAuthException.serviceUnavailable("API Key 认证器未就绪");
        }
        final String resolvedKeyPublic = apiKeyPublic;
        ApiKeyAuthenticator.ApiKeyCredential credential =
                com.ruanzh.context.SystemContext.callAsAuthentication(() -> authenticator.resolveCredential(resolvedKeyPublic));
        if (credential == null) {
            throw ApiKeyAuthException.unauthorized("API Key 不存在");
        }
        if (credential.deleted() || credential.revoked()) {
            throw ApiKeyAuthException.unauthorized("API Key 已被吊销");
        }
        if (credential.expiresAt() != null && credential.expiresAt().isBefore(LocalDateTime.now())) {
            throw ApiKeyAuthException.unauthorized("API Key 已过期");
        }

        // 7) 重算 HMAC 验签（重要-5：必须在 nonce SETNX / 黑名单 / 账号状态之前——未认证者不得烧掉
        //    合法 nonce、不得触碰黑名单/账号状态查询）；时间窗已在头校验阶段通过
        String bodyHash = computeBodyHash(request);
        String canonical = ApiKeySigner.buildCanonical(request.getMethod(), request.getRequestURI(),
                request.getQueryString(), timestamp, nonce, bodyHash);
        String expected;
        try {
            expected = ApiKeySigner.sign(credential.secretHash(), canonical);
        } catch (IllegalArgumentException e) {
            log.error("[API Key] secret_hash 非法: key={}", credential.apiKeyPublic(), e);
            throw ApiKeyAuthException.unauthorized("API Key 凭据异常");
        }
        if (!ApiKeySigner.verifySignature(expected, signature)) {
            throw ApiKeyAuthException.unauthorized("API Key 验签失败");
        }

        // 8) 吊销黑名单（验签之后）：命中 → 401；Redis 故障 503
        checkRevokedBlacklist(apiKeyPublic);

        // 9) 账号状态（验签之后，实时轻量查询一次）：**实时状态是唯一权威**。
        //    复审第 3 条：不再用缓存凭据里的 accountStatus 做拒绝判定——账号禁用时缓存的 status=0 在
        //    重新启用后不会立即刷新（meta 缓存 60s），若先按缓存值 401 会导致「禁用→重新启用」被误拒 ≤60s。
        //    读取失败是依赖故障（503），与「账号不存在/已冻结（401）」严格区分
        int liveStatus = authenticator.readAccountStatus(credential.accountId());
        if (liveStatus != 1) {
            throw ApiKeyAuthException.unauthorized("绑定账号状态异常");
        }

        // 10) nonce 防重放（验签之后）：同 key+nonce 二次请求 401；Redis 故障 503（三态，与重复严格区分）
        checkNonce(apiKeyPublic, nonce, properties.effectiveNonceTtlSeconds());

        // 11) 端点白名单（Spring 已匹配的 HandlerMethod + @RequirePermission 注册表；未注册端点 403）
        //     key 侧权限码上限由 order95 RequirePermissionInterceptor 与 Service 层按 allowedPermissionCodes 判定
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            throw ApiKeyAuthException.forbidden("API Key 不可访问该端点");
        }
        if (endpointRegistry == null || !endpointRegistry.isAllowed(handlerMethod.getMethod())) {
            throw ApiKeyAuthException.forbidden("API Key 不可访问该端点");
        }

        // 12) buildLoginAccount：认证上下文内加载权限/角色/部门快照（AUTH_METADATA_TABLES 白名单）；失败 fail-closed
        //     小项 2：accountStatus 参数已清理（实时状态校验的唯一权威是上面第 9 步的 readAccountStatus，
        //     缓存命中直接返回快照，不需要再传一份调用方已校验的状态）
        com.ruanzh.common.LoginAccount loginAccount;
        try {
            loginAccount = com.ruanzh.context.SystemContext.callAsAuthentication(
                    () -> authenticator.buildLoginAccount(credential.accountId()));
        } catch (ApiKeyAuthException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("[API Key] buildLoginAccount 失败: key={}", credential.apiKeyPublic(), e);
            throw new ApiKeyAuthException(ApiKeyAuth.CODE_SERVICE_UNAVAILABLE, "权限信息加载失败");
        }
        if (loginAccount == null) {
            throw ApiKeyAuthException.unauthorized("绑定账号不存在或无法加载权限");
        }

        // 13) 单 key 限流（固定窗口）；Redis 故障 fail-closed 503
        checkRateLimit(RATE_LIMIT_KEY_PREFIX + credential.apiKeyId(), properties.effectiveKeyRateLimitPerMinute());

        // 14) 写请求属性（不调用 StpUtil.login）；LoginAccountContextInterceptor(90) 按快照 bind
        ApiKeyIdentity identity = new ApiKeyIdentity(credential.apiKeyId(), credential.apiKeyPublic(),
                credential.accountId(), loginAccount, credential.allowedPermissionCodes());
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY, identity);
        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_PUBLIC, credential.apiKeyPublic());

        // 12) 节流更新 last_used_at（异常不影响认证结果）
        try {
            authenticator.touchLastUsed(credential.apiKeyId());
        } catch (RuntimeException e) {
            log.debug("[API Key] 更新 last_used_at 失败（已忽略）: key={}", credential.apiKeyPublic(), e);
        }
    }

    // ---------- 凭据载体 / 头解析 ----------

    /**
     * 全载体凭据混用判定：同时出现 X-Api-Key 与任一用户 token 载体
     * （{@code Authorization: Bearer}、{@code token} 头、cookie {@code token}、query 参数 token）→ true。
     */
    static boolean hasUserTokenCarrier(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.trim().toLowerCase(java.util.Locale.ROOT).startsWith("bearer ")) {
            return true;
        }
        // 用户 token 载体：Sa-Token 配置的 token 名（缺省/纯单测回退 token）；另外 yml 约定 token-name=token，
        // 即便配置读取到占位默认值也一并探测，避免混用请求绕过判定。
        for (String tokenName : tokenNameCandidates()) {
            String header = request.getHeader(tokenName);
            if (header != null && !header.isBlank()) {
                return true;
            }
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if (tokenName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                        return true;
                    }
                }
            }
            String[] queryTokens = request.getParameterValues(tokenName);
            if (queryTokens != null) {
                for (String t : queryTokens) {
                    if (t != null && !t.isBlank()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** token 名候选：Sa-Token 配置名 + 缺省 {@code token}（去重、非空）。 */
    static java.util.Set<String> tokenNameCandidates() {
        java.util.Set<String> names = new java.util.LinkedHashSet<>();
        String configured = tokenName();
        if (configured != null && !configured.isBlank()) {
            names.add(configured);
        }
        names.add("token");
        return names;
    }

    /** Sa-Token 配置的 token 名称（缺省回落到 yml 约定的 {@code token}）。 */
    static String tokenName() {
        try {
            SaTokenConfig config = SaManager.getConfig();
            if (config != null && config.getTokenName() != null && !config.getTokenName().isBlank()) {
                return config.getTokenName();
            }
            return StpUtil.getTokenName();
        } catch (Throwable ignored) {
            // 无 Sa-Token 上下文（纯单测）回退
        }
        return "token";
    }

    /** 取单个头的全部值（重复头 → 多值列表；无 → 空）。 */
    static List<String> headerValues(HttpServletRequest request, String name) {
        List<String> values = new ArrayList<>();
        Enumeration<String> headers = request.getHeaders(name);
        if (headers != null) {
            while (headers.hasMoreElements()) {
                values.add(headers.nextElement());
            }
        }
        // 某些容器把重复头合并为逗号串：拆分后视为多值（视为重复 → 401）
        if (values.size() == 1 && values.get(0) != null && values.get(0).contains(",")) {
            String[] parts = values.get(0).split(",", -1);
            List<String> split = new ArrayList<>(parts.length);
            for (String part : parts) {
                split.add(part.trim());
            }
            return split;
        }
        return values;
    }

    /**
     * 公开标识格式：{@code pk_[0-9a-z]{8,28}}（与 {@code UserApiKeyServiceImpl.newPublicKey} 生成规则一致）。
     * 头校验阶段即拒绝非法格式，非法 key 不进入查库/验签流程。
     */
    static boolean isValidPublicKey(String apiKeyPublic) {
        if (apiKeyPublic == null || !apiKeyPublic.startsWith(ApiKeyAuth.KEY_PREFIX)) {
            return false;
        }
        String random = apiKeyPublic.substring(ApiKeyAuth.KEY_PREFIX.length());
        if (random.length() < 8 || random.length() > 28) {
            return false;
        }
        for (int i = 0; i < random.length(); i++) {
            char c = random.charAt(i);
            boolean ok = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z');
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** 签名头格式：HMAC-SHA256 hex，固定 64 位 hex 字符（大小写均可）。 */
    static boolean isValidSignature(String signature) {
        if (signature == null || signature.length() != 64) {
            return false;
        }
        for (int i = 0; i < signature.length(); i++) {
            char c = signature.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    /** nonce ≥128bit hex：至少 32 位 hex 字符（大小写均可，服务端原样用于 Redis 键与签名校验）。 */
    static boolean isValidNonce(String nonce) {
        if (nonce == null || nonce.length() < 32) {
            return false;
        }
        for (int i = 0; i < nonce.length(); i++) {
            char c = nonce.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPreflight(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                && request.getHeader("Origin") != null
                && request.getHeader("Access-Control-Request-Method") != null;
    }

    // ---------- 限流 / nonce / 黑名单（Redis 故障一律 fail-closed 503） ----------

    /**
     * 固定窗口限流：用三态接口 {@link RedisUtil#incrementWithExpireOrThrow}，Redis 不可用或执行异常
     * 直接抛 {@link RedisUtil.RedisAccessException} → 503（不再把 -1 当普通计数结果，也不做额外探测）。
     */
    private void checkRateLimit(String redisKey, int limitPerWindow) {
        if (redisUtil == null) {
            throw ApiKeyAuthException.serviceUnavailable("限流依赖不可用");
        }
        long window = properties.effectiveRateLimitWindowSeconds();
        long count;
        try {
            count = redisUtil.incrementWithExpireOrThrow(redisKey, 1, window);
        } catch (RuntimeException e) {
            log.error("[API Key] 限流依赖故障（fail-closed 503）: key={}", redisKey, e);
            throw ApiKeyAuthException.serviceUnavailable("限流依赖不可用");
        }
        if (count > limitPerWindow) {
            throw new ApiKeyAuthException(ApiKeyAuth.CODE_TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试");
        }
    }

    /**
     * nonce 防重放（三态 SETNX）：写入成功 → 通过；key 已存在 → 401 重放；
     * Redis 不可用/执行异常 → 503（不再用 isAvailable() 二次探测区分，异常与「已存在」严格分开）。
     */
    private void checkNonce(String apiKeyPublic, String nonce, long ttlSeconds) {
        if (redisUtil == null) {
            throw ApiKeyAuthException.serviceUnavailable("防重放依赖不可用");
        }
        String key = NONCE_PREFIX + sha256Hex(apiKeyPublic) + ":" + nonce;
        boolean first;
        try {
            first = redisUtil.setIfAbsentOrThrow(key, "1", ttlSeconds);
        } catch (RuntimeException e) {
            log.error("[API Key] 防重放依赖故障（fail-closed 503）: nonce={}", nonce, e);
            throw ApiKeyAuthException.serviceUnavailable("防重放依赖不可用");
        }
        if (!first) {
            throw ApiKeyAuthException.unauthorized("nonce 重复（疑似重放请求）");
        }
    }

    /**
     * 吊销黑名单（三态 hasKey）：{@code apikey:revoked:{sha256(key)}} 存在 → 401；
     * Redis 不可用/执行异常 → 503 fail-closed（不再用 isAvailable()+hasKey 两步探测吞错）。
     */
    private void checkRevokedBlacklist(String apiKeyPublic) {
        if (redisUtil == null) {
            throw ApiKeyAuthException.serviceUnavailable("吊销检查依赖不可用");
        }
        boolean revoked;
        try {
            revoked = redisUtil.hasKeyOrThrow(REVOKED_PREFIX + sha256Hex(apiKeyPublic));
        } catch (RuntimeException e) {
            log.error("[API Key] 吊销检查依赖故障（fail-closed 503）: key={}", apiKeyPublic, e);
            throw ApiKeyAuthException.serviceUnavailable("吊销检查依赖不可用");
        }
        if (revoked) {
            throw ApiKeyAuthException.unauthorized("API Key 已被吊销");
        }
    }

    /** 吊销黑名单 Redis 键（写侧由密钥生命周期服务使用）。 */
    public static String revokedKey(String apiKeyPublic) {
        return REVOKED_PREFIX + sha256Hex(apiKeyPublic);
    }

    private static String sha256Hex(String value) {
        return ApiKeySigner.sha256Hex(value.getBytes(StandardCharsets.UTF_8));
    }

    // ---------- body hash / multipart ----------

    /**
     * 计算 bodyHash：
     * <ul>
     *     <li>multipart/form-data：Spring {@code checkMultipart} 已在 {@code applyPreHandle} 之前解析出
     *         {@code MultipartHttpServletRequest}，按其字段与文件重算 canonicalMultipartMeta 的 SHA-256；</li>
     *     <li>其它：从 {@link RepeatableReadRequestWrapper} 取缓存 body（未包装时补读并缓存），
     *         SHA-256(raw body)；空 body 固定值。</li>
     * </ul>
     */
    String computeBodyHash(HttpServletRequest request) throws IOException {
        if (request instanceof MultipartHttpServletRequest multipart) {
            return multipartBodyHash(multipart);
        }
        byte[] body = cachedBody(request);
        return ApiKeySigner.bodyHash(body);
    }

    /**
     * 非 multipart 的 body 读取：优先从 {@link RepeatableReadRequestWrapper} 取缓存；
     * 若请求未被包装（例如单测直接传入 MockHttpServletRequest），读流并按上限缓存。
     */
    private byte[] cachedBody(HttpServletRequest request) throws IOException {
        RepeatableReadRequestWrapper repeatable = findRepeatableWrapper(request);
        if (repeatable != null) {
            return repeatable.getCachedBody();
        }
        // 未被包装：读出 body（受上限约束）；生产由 filter 保证包装
        RepeatableReadRequestWrapper temporary = new RepeatableReadRequestWrapper(request,
                properties.effectiveMaxBodyBytes(), properties.effectiveUriCharset());
        return temporary.getCachedBody();
    }

    /** 请求（或其包装链）上是否已有 {@link RepeatableReadRequestWrapper}。 */
    static boolean hasRepeatableWrapper(HttpServletRequest request) {
        return findRepeatableWrapper(request) != null;
    }

    private static RepeatableReadRequestWrapper findRepeatableWrapper(HttpServletRequest request) {
        HttpServletRequest current = request;
        while (current != null) {
            if (current instanceof RepeatableReadRequestWrapper repeatable) {
                return repeatable;
            }
            if (current instanceof HttpServletRequestWrapper wrapper) {
                current = (HttpServletRequest) wrapper.getRequest();
            } else {
                break;
            }
        }
        return null;
    }

    /**
     * multipart 的 canonicalMultipartMeta 重算：<b>仅表单 part</b>（非文件字段）+ 全部文件
     * （fieldName/filename/size/SHA256）。
     *
     * <p>Spring 7 的 {@code MultipartHttpServletRequest.getParameterMap()} 会合并 query string 参数，
     * 不能用来取「表单字段」：query 参数已单独进 canonicalQuery，若同时混入 multipart meta 会与客户端
     * 约定（meta 只含表单字段）不一致。这里只枚举真正的 multipart 表单 part（提交文件名被忽略的字段），
     * 优先按 {@code getParts()} 过滤 {@code submittedFileName == null}；无 part（如 MockMultipart 请求）
     * 或 part 名不在 multipart 表单名集合内时，回退到非 query 的表单参数写法。</p>
     */
    private String multipartBodyHash(MultipartHttpServletRequest multipart) throws IOException {
        // 小项 2（复审）：query 参数名按 properties.effectiveUriCharset() 解码（Spring 绑定 yml 的
        // app.apikey.uri-charset，系统属性优先）——与 RepeatableReadRequestWrapper / 表单路径同一口径，
        // 不再依赖只读 JVM 系统属性的静态 uriCharset()。
        LinkedHashMap<String, List<String>> fieldsByName = multipartFormFields(multipart,
                properties.effectiveUriCharset());
        List<ApiKeySigner.MultipartField> fields = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : fieldsByName.entrySet()) {
            fields.add(new ApiKeySigner.MultipartField(e.getKey(), e.getValue()));
        }
        List<ApiKeySigner.MultipartFileMeta> files = new ArrayList<>();
        for (Map.Entry<String, List<MultipartFile>> entry : multipart.getMultiFileMap().entrySet()) {
            String fieldName = entry.getKey();
            List<MultipartFile> list = entry.getValue();
            if (list == null) {
                continue;
            }
            for (MultipartFile file : list) {
                String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
                String digest;
                try (java.io.InputStream in = file.getInputStream()) {
                    digest = ApiKeySigner.sha256Hex(in);
                }
                files.add(new ApiKeySigner.MultipartFileMeta(fieldName, filename, file.getSize(), digest));
            }
        }
        return ApiKeySigner.multipartBodyHash(fields, files);
    }

    /**
     * 真正的 multipart 表单字段（name → values，按 part 提交顺序）：只含非文件 part
     * （{@code Part.getSubmittedFileName() == null}）；不含 query string 参数、不含文件 part。
     *
     * <p>容器解析出 part 时（生产 StandardMultipartHttpServletRequest / Tomcat），以 part 为唯一来源，
     * 与 query 同名的表单字段也只按 part 取；无 part 的请求（如单测的
     * {@code MockMultipartHttpServletRequest}）才回退到参数表，并排除 query 中出现的参数名，
     * 保证 query 参数不进入 canonicalMultipartMeta。</p>
     *
     * <p><b>part 文本编码协议（钉死）</b>：表单 part 的文本值按 <b>UTF-8</b> 解码（协议约定，
     * 与客户端签名口径一致，客户端必须用 UTF-8 编码字段与文件名）；请求显式声明了
     * {@code charset}（{@code request.getCharacterEncoding()}）时按其解码，否则回退 UTF-8。
     * 客户端应按声明的 charset 一致地编码表单字段，避免同一份表单在不同 charset 下算出不同
     * bodyHash 造成验签分歧。</p>
     *
     * <p><b>getParts 不可用回退</b>：{@code getParts()} 在已解析/不可用场景可能抛
     * {@link IllegalStateException}（如容器未解析或非 multipart 包装）或
     * {@link UnsupportedOperationException}（如某些 mock/框架包装），与
     * {@link jakarta.servlet.ServletException} 一并回退到参数表（排除 query 名），
     * 不再让异常冒泡成 500（应为 401 验签失败或正常校验）。</p>
     */
    private static LinkedHashMap<String, List<String>> multipartFormFields(MultipartHttpServletRequest multipart,
                                                                             java.nio.charset.Charset queryCharset)
            throws IOException {
        LinkedHashMap<String, List<String>> out = new LinkedHashMap<>();
        Set<String> formPartNames = new java.util.LinkedHashSet<>();
        try {
            java.util.Collection<jakarta.servlet.http.Part> parts = multipart.getParts();
            if (parts != null) {
                for (jakarta.servlet.http.Part part : parts) {
                    if (part == null || part.getSubmittedFileName() != null) {
                        continue;
                    }
                    String name = part.getName();
                    if (name == null || name.isEmpty()) {
                        continue;
                    }
                    formPartNames.add(name);
                    out.computeIfAbsent(name, k -> new ArrayList<>()).add(readFormPartValue(part, multipart));
                }
            }
        } catch (jakarta.servlet.ServletException | IllegalStateException | UnsupportedOperationException e) {
            log.debug("[API Key] multipart 表单 part 解析不可用（回退表单字段）：{}", e.getMessage());
            out.clear();
            formPartNames.clear();
        }
        if (!formPartNames.isEmpty()) {
            return out;
        }
        // 无 part（或解析失败）：从参数表排除 query 参数名，避免 query 参数混入 canonicalMultipartMeta
        Map<String, String[]> parameterMap = multipart.getParameterMap();
        if (parameterMap == null) {
            return out;
        }
        Set<String> queryNames = queryParameterNames(multipart, queryCharset);
        for (Map.Entry<String, String[]> e : parameterMap.entrySet()) {
            String name = e.getKey();
            if (name == null || name.isEmpty() || queryNames.contains(name)) {
                continue;
            }
            String[] values = e.getValue();
            out.put(name, values == null ? List.of() : new ArrayList<>(Arrays.asList(values)));
        }
        return out;
    }

    /**
     * 读取非文件 part 的文本值：默认 UTF-8（协议钉死）；请求显式声明 charset 时按其解码，
     * 与 client 签名时使用的编码保持一致。
     */
    private static String readFormPartValue(jakarta.servlet.http.Part part, HttpServletRequest request)
            throws IOException {
        Charset charset = requestCharset(request);
        try (java.io.InputStream in = part.getInputStream()) {
            return new String(in.readAllBytes(), charset);
        }
    }

    /**
     * query string 中的参数名（URL 解码后），仅在无 part 的兜底路径用于从参数表排除 query。
     * 复审第 4 条：query 的编码由 URI encoding 决定（默认 UTF-8，可由 {@code app.apikey.uri-charset}
     * 配置）；小项 2（复审）：charset 由调用方传入 {@code properties.effectiveUriCharset()}（Spring 绑定
     * yml + 系统属性优先，与表单还原/包装器同一口径），不再在此处只读 JVM 系统属性。
     */
    private static Set<String> queryParameterNames(MultipartHttpServletRequest multipart,
                                                   java.nio.charset.Charset charset) {
        Set<String> names = new java.util.LinkedHashSet<>();
        String query = multipart.getQueryString();
        if (query == null || query.isEmpty()) {
            return names;
        }
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String raw = eq >= 0 ? pair.substring(0, eq) : pair;
            try {
                names.add(java.net.URLDecoder.decode(raw, charset));
            } catch (Exception e) {
                names.add(raw);
            }
        }
        return names;
    }

    /** part 文本的 request charset（{@code getCharacterEncoding()}，未声明/非法时回退 UTF-8）。 */
    private static Charset requestCharset(HttpServletRequest request) {
        String encoding = request == null ? null : request.getCharacterEncoding();
        if (encoding != null && !encoding.isBlank()) {
            try {
                return Charset.forName(encoding.trim());
            } catch (RuntimeException ignored) {
                // 非法编码名：回退 UTF-8
            }
        }
        return StandardCharsets.UTF_8;
    }

    // ---------- 响应写出 ----------

    private void writeError(HttpServletResponse response, ApiKeyAuthException e) throws IOException {
        if (response == null) {
            return;
        }
        response.setStatus(e.getStatus());
        if (e.getStatus() == ApiKeyAuth.CODE_TOO_MANY_REQUESTS) {
            response.setHeader("Retry-After", String.valueOf(properties.effectiveRateLimitWindowSeconds()));
        }
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        Result<Object> body = Result.error(e.getStatus(), e.getMessage());
        try {
            String json = objectMapper != null
                    ? objectMapper.writeValueAsString(body)
                    : "{\"code\":" + e.getStatus() + ",\"message\":\"" + e.getMessage() + "\"}";
            response.getWriter().write(json);
            response.getWriter().flush();
        } catch (Exception writeError) {
            log.debug("[API Key] 写认证失败响应失败", writeError);
        }
    }
}
