package com.ruanzh.auth.apikey;

import com.ruanzh.annotation.OperationLog;
import com.ruanzh.auth.annotation.RequirePermission;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.util.IpUtil;
import com.ruanzh.util.RedisUtil;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link ApiKeyInterceptor} 验收用例（§6 用例 3/4/5/8/10 及端到端认证流）。
 *
 * <p>纯单元测试（MockHttpServletRequest + 桩 authenticator/RedisUtil/IpUtil/EndpointRegistry），
 * 不启动 Spring、不连 Redis/DB。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class ApiKeyInterceptorTest {

    private static final String KEY = "pk_8f3a1b2c9d0e1f2a";
    private static final String SECRET = "sk_0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String CODE = "pm:module:access";
    private static final UUID KEY_ID = UUID.randomUUID();
    private static final UUID ACCOUNT_ID = UUID.randomUUID();

    /** 被保护端点：带 @RequirePermission + @OperationLog（进入 API Key 端点白名单）。 */
    @RequirePermission(CODE)
    @OperationLog(module = "m", action = "a")
    public void protectedEndpoint() {
    }

    public void otherEndpoint() {
    }

    private Map<String, Object> redisStore;
    private Map<String, Long> redisCounters;
    private ApiKeyProperties properties;
    private RedisUtil redisUtil;
    private IpUtil ipUtil;
    private ApiKeyEndpointRegistry registry;
    private StubAuthenticator authenticator;
    private ApiKeyInterceptor interceptor;

    @BeforeEach
    void setUp() throws Exception {
        redisStore = new HashMap<>();
        redisCounters = new HashMap<>();
        properties = new ApiKeyProperties();
        apiKey = buildCredential();

        redisUtil = mock(RedisUtil.class);
        when(redisUtil.isAvailable()).thenReturn(true);
        when(redisUtil.get(anyString())).thenAnswer(inv -> redisStore.get(inv.getArgument(0)));
        when(redisUtil.set(anyString(), anyString())).thenAnswer(inv -> {
            redisStore.put(inv.getArgument(0), inv.getArgument(1));
            return true;
        });
        when(redisUtil.setIfAbsentOrThrow(anyString(), anyString(), anyLong())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            if (redisStore.containsKey(key)) {
                return false;
            }
            redisStore.put(key, inv.getArgument(1));
            return true;
        });
        when(redisUtil.hasKeyOrThrow(anyString())).thenAnswer(inv -> redisStore.containsKey(inv.getArgument(0)));
        when(redisUtil.incrementWithExpireOrThrow(anyString(), anyLong(), anyLong())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            long limit = redisCounters.computeIfAbsent(key, k -> 0L) + 1;
            redisCounters.put(key, limit);
            return limit;
        });

        ipUtil = mock(IpUtil.class);
        when(ipUtil.getIpAddress(org.mockito.ArgumentMatchers.any())).thenReturn("10.0.0.1");

        registry = new ApiKeyEndpointRegistry(null);
        registry.registerForTest(ApiKeyInterceptorTest.class.getDeclaredMethod("protectedEndpoint"), CODE);
        // otherEndpoint 无 @RequirePermission，不进白名单

        authenticator = new StubAuthenticator();
        authenticator.credential = apiKey;
        interceptor = new ApiKeyInterceptor(properties, authenticator, redisUtil, ipUtil, registry, new ObjectMapper());
    }

    private ApiKeyAuthenticator.ApiKeyCredential apiKey;

    @AfterEach
    void tearDown() {
        ApiKeyBeanResolver.setApplicationContextForTest(null);
    }

    private ApiKeyAuthenticator.ApiKeyCredential buildCredential() {
        return new ApiKeyAuthenticator.ApiKeyCredential(KEY_ID, KEY, ACCOUNT_ID,
                ApiKeySigner.secretHash(SECRET), Set.of(CODE), false, false, null, 1);
    }

    // ---------- 用例 3：时间窗（边界含） ----------

    @Test
    void timestamp_boundaryInclusive_passes_boundaryPlusOneFails() throws Exception {
        // 固定时钟：|now - timestamp| == 300000ms（边界含）→ 通过；300001ms → 401（两个方向都按 |skew| 判）
        long fixedNow = 1_700_000_000_000L;
        ApiKeyInterceptor fixedClock = new ApiKeyInterceptor(properties, authenticator, redisUtil, ipUtil, registry, new ObjectMapper()) {
            @Override
            protected long currentTimeMillis() {
                return fixedNow;
            }
        };
        MockHttpServletRequest atBoundary = signedRequest(fixedNow - 300_000L, "11".repeat(16));
        assertTrue(fixedClock.preHandle(atBoundary, new MockHttpServletResponse(), handler("protectedEndpoint")),
                "时间窗边界含：|skew| == 300000ms 必须通过");
        assertNotNull(atBoundary.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY));

        MockHttpServletRequest tooOld = signedRequest(fixedNow - 300_001L, "12".repeat(16));
        MockHttpServletResponse failResponse = new MockHttpServletResponse();
        assertTrue(!fixedClock.preHandle(tooOld, failResponse, handler("protectedEndpoint")),
                "时间窗超出必须 401 终止");
        assertEquals(401, failResponse.getStatus());

        MockHttpServletRequest future = signedRequest(fixedNow + 300_000L, "14".repeat(16));
        assertTrue(fixedClock.preHandle(future, new MockHttpServletResponse(), handler("protectedEndpoint")),
                "未来方向边界含：|skew| == 300000ms 通过");
        MockHttpServletRequest tooFuture = signedRequest(fixedNow + 300_001L, "13".repeat(16));
        MockHttpServletResponse futureResponse = new MockHttpServletResponse();
        assertTrue(!fixedClock.preHandle(tooFuture, futureResponse, handler("protectedEndpoint")));
        assertEquals(401, futureResponse.getStatus());
    }

    // ---------- 用例 4：nonce 重放 401 与 Redis 故障 503 严格区分 ----------

    @Test
    void nonceReplay_secondRequest401_redisFailure503() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "14".repeat(16);
        MockHttpServletRequest first = signedRequest(now, nonce);
        assertTrue(interceptor.preHandle(first, new MockHttpServletResponse(), handler("protectedEndpoint")));

        MockHttpServletRequest replay = signedRequest(now, nonce);
        MockHttpServletResponse replayResponse = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(replay, replayResponse, handler("protectedEndpoint")));
        assertEquals(401, replayResponse.getStatus(), "同 key+nonce 二次请求 401（重放）");
        assertTrue(replayResponse.getContentAsString().contains("nonce"), replayResponse.getContentAsString());

        // Redis 故障（三态 setIfAbsentOrThrow 抛 RedisAccessException）→ 503，不是 401
        when(redisUtil.setIfAbsentOrThrow(anyString(), anyString(), anyLong()))
                .thenThrow(new RedisUtil.RedisAccessException("redis down"));
        MockHttpServletRequest broken = signedRequest(now, "b1".repeat(16));
        MockHttpServletResponse brokenResponse = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(broken, brokenResponse, handler("protectedEndpoint")));
        assertEquals(503, brokenResponse.getStatus(), "Redis 故障必须 503（fail-closed），不得与重放 401 混淆");
    }

    // ---------- 重要-5：nonce 在验签之后写 Redis（坏签名不产生 nonce key） ----------

    @Test
    void badSignature_doesNotCreateNonceKey_andDoesNotTouchRedisNonce() throws Exception {
        long now = System.currentTimeMillis();
        String nonce = "ab".repeat(16);
        MockHttpServletRequest badSig = signedRequest(now, nonce);
        // 篡改签名（等长替换：长度不变、内容非合法 HMAC）
        badSig.removeHeader(ApiKeyAuth.HEADER_SIGNATURE);
        badSig.addHeader(ApiKeyAuth.HEADER_SIGNATURE, "0".repeat(64));

        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(badSig, resp, handler("protectedEndpoint")), "坏签名必须 401");
        assertEquals(401, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("验签失败"), resp.getContentAsString());
        // 未认证的坏签名请求不得在 Redis 留下任何 nonce 键（不烧合法 nonce、不污染 Redis）
        assertTrue(redisStore.keySet().stream().noneMatch(k -> k.startsWith(ApiKeyInterceptor.NONCE_PREFIX)),
                "坏签名请求不得产生 apikey:nonce:* 键: " + redisStore.keySet());
    }

    @Test
    void expiredTimestamp_doesNotCreateNonceKey() throws Exception {
        long now = System.currentTimeMillis();
        long expired = now - 400_000L; // 超出 ±300000ms
        MockHttpServletRequest stale = signedRequest(expired, "cd".repeat(16));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(stale, resp, handler("protectedEndpoint")));
        assertEquals(401, resp.getStatus());
        assertTrue(redisStore.keySet().stream().noneMatch(k -> k.startsWith(ApiKeyInterceptor.NONCE_PREFIX)),
                "时间窗外的请求不得产生 nonce 键");
    }

    @Test
    void nonce_redisSingleWriteFailure_returns503_andSignatureVerifiedFirst() throws Exception {
        long now = System.currentTimeMillis();
        when(redisUtil.setIfAbsentOrThrow(anyString(), anyString(), anyLong()))
                .thenThrow(new RedisUtil.RedisAccessException("redis down"));
        MockHttpServletRequest request = signedRequest(now, "ef".repeat(16));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler("protectedEndpoint")),
                "验签通过的请求遇到 nonce Redis 异常必须 503 终止");
        assertEquals(503, resp.getStatus(), "Redis 单次写异常 → 503（fail-closed）");
        assertTrue(resp.getContentAsString().contains("防重放"), resp.getContentAsString());
        // 非 nonce 的此前 Redis 调用（黑名单 hasKeyOrThrow）已完成，说明坏签名根本走不到 nonce 写入
    }

    // ---------- 用例 5：凭据混用（全载体） ----------

    @Test
    void credentialMixing_anyUserTokenCarrierWithApiKey401() throws Exception {
        long now = System.currentTimeMillis();
        // Authorization: Bearer
        MockHttpServletRequest bearer = signedRequest(now, "c1".repeat(16));
        bearer.addHeader("Authorization", "Bearer some-user-token");
        reSign(bearer, now);
        assert401(bearer, "Bearer 混用");

        // token 头：先按合法请求签名，再附带 token 头（混用判定在验签之前）
        MockHttpServletRequest tokenHeader = signedRequest(now, "a1".repeat(16));
        tokenHeader.addHeader("token", "some-user-token");
        reSign(tokenHeader, now);
        assert401(tokenHeader, "token 头混用");

        // cookie token
        MockHttpServletRequest cookie = signedRequest(now, "a4".repeat(16));
        cookie.setCookies(new Cookie("token", "some-user-token"));
        reSign(cookie, now);
        assert401(cookie, "cookie token 混用");

        // query 参数 token
        MockHttpServletRequest query = signedRequest(now, "01".repeat(16));
        query.setQueryString("token=abc");
        query.addParameter("token", "abc");
        reSign(query, now);
        assert401(query, "query token 混用");

        // 对照：None token 载体 + 合法签名 → 通过
        MockHttpServletRequest clean = signedRequest(now, "f1".repeat(16));
        assertTrue(interceptor.preHandle(clean, new MockHttpServletResponse(), handler("protectedEndpoint")));
    }

    // ---------- 重复/空值 X-Api-Key → 401 ----------

    @Test
    void duplicateOrBlankApiKeyHeader401() throws Exception {
        MockHttpServletRequest blank = new MockHttpServletRequest("POST", "/api/x");
        blank.addHeader(ApiKeyAuth.HEADER_API_KEY, "  ");
        assert401(blank, "空值 X-Api-Key");

        MockHttpServletRequest duplicated = new MockHttpServletRequest("POST", "/api/x");
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        assert401(duplicated, "重复 X-Api-Key");
    }

    @Test
    void noApiKeyHeader_passesThroughAsWebRequest() throws Exception {
        MockHttpServletRequest web = new MockHttpServletRequest("POST", "/api/x");
        assertTrue(interceptor.preHandle(web, new MockHttpServletResponse(), handler("protectedEndpoint")));
        assertNull(web.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY), "无 X-Api-Key 不得写身份属性");
    }

    // ---------- 用例 8：端点白名单（未注册端点 403、路径变形不可绕过） ----------

    @Test
    void scopeWhitelist_unregisteredEndpoint403_andPathDeformationCannotBypass() throws Exception {
        long now = System.currentTimeMillis();
        // 未注册 handler（无 @RequirePermission）→ 403
        MockHttpServletRequest unregistered = signedRequest(now, "f2".repeat(16));
        MockHttpServletResponse unregisteredResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(unregistered, unregisteredResp, handler("otherEndpoint")));
        assertEquals(403, unregisteredResp.getStatus(), "未注册端点一律 403（默认拒绝）");
        // 非 HandlerMethod（静态资源等）→ 403
        MockHttpServletRequest staticHandler = signedRequest(now, "f3".repeat(16));
        MockHttpServletResponse staticResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(staticHandler, staticResp, new Object()));
        assertEquals(403, staticResp.getStatus());

        // 路径变形（尾斜杠/../matrix param）：容器归一化后仍是同一个已匹配 handler（otherEndpoint 未注册）→ 403；
        // 判定用 Spring 已匹配的 HandlerMethod + 注解表，不按原始 requestURI 字符串匹配
        int deformIndex = 0;
        for (String uri : new String[]{"/api/sys/apikey/", "/api/sys/apikey/../apikey", "/api/./sys/apikey;x=1"}) {
            MockHttpServletRequest deformed = new MockHttpServletRequest("POST", uri);
            sign(deformed, now, ("f4" + String.format("%02d", ++deformIndex)).repeat(8), ApiKeySigner.bodyHash(new byte[0]));
            MockHttpServletResponse resp = new MockHttpServletResponse();
            boolean pass = interceptor.preHandle(deformed, resp, handler("otherEndpoint"));
            assertTrue(!pass, "路径变形不改变 handler 判定（handler 未注册 → 403）: " + uri
                    + " status=" + resp.getStatus() + " body=" + resp.getContentAsString());
            assertEquals(403, resp.getStatus(), uri + " body=" + resp.getContentAsString() + " uri=" + deformed.getRequestURI());
        }

        // 白名单端点（key 的 allowedPermissionCodes 含该码，order85 只判端点白名单）→ 通过
        MockHttpServletRequest hit = signedRequest(now, "f5".repeat(16));
        assertTrue(interceptor.preHandle(hit, new MockHttpServletResponse(), handler("protectedEndpoint")));
    }

    // ---------- 用例 10：限流 429 + Retry-After / 吊销黑名单 / fail-closed ----------

    @Test
    void ipRateLimit_alreadyCountedByFilter_isNotCountedTwice() throws Exception {
        // 重要-4：Filter 已在缓冲 body 前完成同一 IP 限流计数，拦截器看到标记后不再重复计数（阈值不折半）
        properties.setIpRateLimitPerMinute(100);
        MockHttpServletRequest request = signedRequest(System.currentTimeMillis(), "77".repeat(16));
        request.setAttribute(ApiKeyAuth.ATTR_IP_RATE_LIMITED, Boolean.TRUE);
        // 若重复计数，incrementWithExpireOrThrow 会被调用（redisCounters 里出现 ip 键）；这里会被拦截器拒绝？
        // 用计数桩观察：计数键只应在单 key 限流阶段出现（key 维度），IP 维度不应出现
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), handler("protectedEndpoint")),
                "已由 Filter 计数的请求应通过（不重复计 IP 维）");
        assertTrue(redisCounters.keySet().stream().noneMatch(k -> k.startsWith(ApiKeyInterceptor.RATE_LIMIT_IP_PREFIX)),
                "拦截器不得再对 IP 维计数: " + redisCounters.keySet());
        assertTrue(redisCounters.keySet().stream().anyMatch(k -> k.startsWith(ApiKeyInterceptor.RATE_LIMIT_KEY_PREFIX)),
                "单 key 限流仍照常计数");
    }

    @Test
    void rateLimit_overThreshold429WithRetryAfter() throws Exception {
        properties.setKeyRateLimitPerMinute(2);
        properties.setIpRateLimitPerMinute(100);
        long now = System.currentTimeMillis();
        assertTrue(interceptor.preHandle(signedRequest(now, "a1".repeat(16)), new MockHttpServletResponse(), handler("protectedEndpoint")));
        assertTrue(interceptor.preHandle(signedRequest(now, "a2".repeat(16)), new MockHttpServletResponse(), handler("protectedEndpoint")));
        MockHttpServletResponse limited = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(signedRequest(now, "a3".repeat(16)), limited, handler("protectedEndpoint")));
        assertEquals(429, limited.getStatus(), "超阈值 429");
        assertEquals("60", limited.getHeader("Retry-After"), "429 必须带 Retry-After");
    }

    @Test
    void rateLimit_ipLimit429BeforeAuth() throws Exception {
        properties.setIpRateLimitPerMinute(1);
        long now = System.currentTimeMillis();
        assertTrue(interceptor.preHandle(signedRequest(now, "a4".repeat(16)), new MockHttpServletResponse(), handler("protectedEndpoint")));
        MockHttpServletResponse limited = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(signedRequest(now, "a5".repeat(16)), limited, handler("protectedEndpoint")));
        assertEquals(429, limited.getStatus(), "单 IP 限流超阈值 429");
        assertNotNull(limited.getHeader("Retry-After"));
    }

    @Test
    void revokedBlacklist_hit401_andRedisDown503() throws Exception {
        long now = System.currentTimeMillis();
        redisStore.put(ApiKeyInterceptor.revokedKey(KEY), "1");
        MockHttpServletRequest revoked = signedRequest(now, "91".repeat(16));
        reSign(revoked, now);
        MockHttpServletResponse revokedResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(revoked, revokedResp, handler("protectedEndpoint")));
        assertEquals(401, revokedResp.getStatus(), "黑名单命中 401");
        assertTrue(revokedResp.getContentAsString().contains("吊销"), revokedResp.getContentAsString());
        redisStore.clear();

        when(redisUtil.hasKeyOrThrow(anyString())).thenThrow(new RedisUtil.RedisAccessException("redis down"));
        MockHttpServletRequest broken = signedRequest(System.currentTimeMillis(), "92".repeat(16));
        MockHttpServletResponse brokenResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(broken, brokenResp, handler("protectedEndpoint")));
        assertEquals(503, brokenResp.getStatus(), "吊销检查 Redis 故障 fail-closed 503");
    }

    /**
     * 阻断-2 验收：Redis 抛异常（不是 isAvailable=false）时 revoked key 必须 503 拒绝；
     * 任一 Redis 环节（黑名单 / nonce / 限流）抛异常都统一 503 fail-closed，不得 fail-open 放行。
     */
    @Test
    void redisThrows_revokedKeyMust503_notFailOpen() throws Exception {
        long now = System.currentTimeMillis();
        // 即使 isAvailable() 仍返回 true（模拟「两步探测吞错」场景），hasKeyOrThrow 抛异常也必须 503
        when(redisUtil.hasKeyOrThrow(anyString())).thenThrow(new RuntimeException("boom"));
        MockHttpServletRequest hit = signedRequest(now, "93".repeat(16));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(hit, resp, handler("protectedEndpoint")), "Redis 抛异常必须拒绝，不得放行");
        assertEquals(503, resp.getStatus(), "黑名单 Redis 异常 → 503");
        assertTrue(resp.getContentAsString().contains("依赖"), resp.getContentAsString());
    }

    @Test
    void redisThrows_onNonceOrRateLimit_also503() throws Exception {
        long now = System.currentTimeMillis();
        // 非黑名单路径：nonce 写入抛异常 → 503
        when(redisUtil.hasKeyOrThrow(anyString())).thenReturn(false);
        org.mockito.Mockito.doThrow(new RuntimeException("nonce redis boom"))
                .when(redisUtil).setIfAbsentOrThrow(anyString(), anyString(), anyLong());
        MockHttpServletResponse nonceResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(signedRequest(now, "94".repeat(16)), nonceResp, handler("protectedEndpoint")));
        assertEquals(503, nonceResp.getStatus(), "nonce Redis 异常 → 503");

        // 限流计数抛异常 → 503
        org.mockito.Mockito.doReturn(true).when(redisUtil).setIfAbsentOrThrow(anyString(), anyString(), anyLong());
        org.mockito.Mockito.doThrow(new RuntimeException("rate redis boom"))
                .when(redisUtil).incrementWithExpireOrThrow(anyString(), anyLong(), anyLong());
        MockHttpServletResponse rateResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(signedRequest(now, "95".repeat(16)), rateResp, handler("protectedEndpoint")));
        assertEquals(503, rateResp.getStatus(), "限流 Redis 异常 → 503");
    }

    @Test
    void credentialState_revokedDeletedExpired_all401() throws Exception {
        long now = System.currentTimeMillis();
        useCredential(new ApiKeyAuthenticator.ApiKeyCredential(KEY_ID, KEY, ACCOUNT_ID, ApiKeySigner.secretHash(SECRET),
                Set.of(CODE), true, false, null, 1));
        assert401(signedRequest(now, "b11".repeat(11)), "revoked=1");

        useCredential(new ApiKeyAuthenticator.ApiKeyCredential(KEY_ID, KEY, ACCOUNT_ID, ApiKeySigner.secretHash(SECRET),
                Set.of(CODE), false, true, null, 1));
        assert401(signedRequest(now, "b22".repeat(11)), "deleted=1");

        useCredential(new ApiKeyAuthenticator.ApiKeyCredential(KEY_ID, KEY, ACCOUNT_ID, ApiKeySigner.secretHash(SECRET),
                Set.of(CODE), false, false, LocalDateTime.now().minusMinutes(1), 1));
        assert401(signedRequest(now, "b33".repeat(11)), "已过期");
    }

    /**
     * 复审第 3 条：账号状态以实时 {@code readAccountStatus} 为唯一权威——缓存凭据里的 accountStatus
     * 不得作为拒绝依据（否则「禁用→重新启用」在缓存期内被误拒 ≤60s）。
     *
     * <p>场景：账号禁用时缓存凭据 accountStatus=0 → 重新启用（实时状态=1）→ 首请求必须立即通过。</p>
     */
    @Test
    void cachedCredentialAccountStatus_isNotUsedForRejection_reenabledAccountPassesImmediately() throws Exception {
        long now = System.currentTimeMillis();
        // 缓存凭据里是「禁用时」的旧状态 0，但实时状态已恢复为 1（重新启用）
        useCredential(new ApiKeyAuthenticator.ApiKeyCredential(KEY_ID, KEY, ACCOUNT_ID, ApiKeySigner.secretHash(SECRET),
                Set.of(CODE), false, false, null, 0));
        authenticator.liveStatus = 1;
        authenticator.readStatusCount = 0;

        MockHttpServletRequest request = signedRequest(now, "b44".repeat(11));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler("protectedEndpoint")),
                "重新启用后首请求必须立即通过（缓存里的 accountStatus=0 不作拒绝依据）: "
                        + resp.getStatus() + " " + resp.getContentAsString());
        assertEquals(1, authenticator.readStatusCount, "实时状态查询是唯一权威");

        // 反向：实时状态为冻结（0）时，缓存凭据即使写 1 也必须 401
        useCredential(new ApiKeyAuthenticator.ApiKeyCredential(KEY_ID, KEY, ACCOUNT_ID, ApiKeySigner.secretHash(SECRET),
                Set.of(CODE), false, false, null, 1));
        authenticator.liveStatus = 0;
        MockHttpServletResponse frozenResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(signedRequest(now, "b55".repeat(11)), frozenResp, handler("protectedEndpoint")),
                "实时状态冻结必须 401（缓存凭据 accountStatus=1 不得放行）");
        assertEquals(401, frozenResp.getStatus());
    }

    @Test
    void unknownKey_401_neverFallsBackToWebChain() throws Exception {
        authenticator.credential = null;
        MockHttpServletRequest request = signedRequest(System.currentTimeMillis(), "c11".repeat(11));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler("protectedEndpoint")),
                "非法 key 必须 401 终止，不得 fallback 到 web 链");
        assertEquals(401, resp.getStatus());
    }

    @Test
    void preflightOptions_passesWithoutAuth() throws Exception {
        MockHttpServletRequest preflight = new MockHttpServletRequest("OPTIONS", "/api/x");
        preflight.addHeader("Access-Control-Request-Headers", "x-api-key");
        preflight.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_invalid");
        preflight.addHeader("Origin", "https://example.com");
        preflight.addHeader("Access-Control-Request-Method", "POST");
        assertTrue(interceptor.preHandle(preflight, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void requestAttributes_writtenOnSuccess_noSaTokenLogin() throws Exception {
        long now = System.currentTimeMillis();
        MockHttpServletRequest request = signedRequest(now, "c22".repeat(11));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, resp, handler("protectedEndpoint")),
                "status=" + resp.getStatus() + " body=" + resp.getContentAsString());
        ApiKeyIdentity identity = (ApiKeyIdentity) request.getAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY);
        assertNotNull(identity);
        assertEquals(KEY, identity.apiKeyPublic());
        assertEquals(ACCOUNT_ID, identity.accountId());
        assertEquals(ApiKeyAuth.AUTH_TYPE_APIKEY, request.getAttribute(ApiKeyAuth.ATTR_AUTH_TYPE));
        assertEquals(KEY, request.getAttribute(ApiKeyAuth.ATTR_API_KEY_PUBLIC));
        assertEquals(1, authenticator.touchCount, "认证成功后节流更新 last_used_at");
    }

    // ---------- 签名/头缺失 ----------

    @Test
    void missingSignatureHeaders401_andBadTimestamp401() throws Exception {
        MockHttpServletRequest missing = new MockHttpServletRequest("POST", "/api/x");
        missing.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        assert401(missing, "缺签名头");

        MockHttpServletRequest badTs = signedRequest(System.currentTimeMillis(), "c33".repeat(11));
        badTs.removeHeader(ApiKeyAuth.HEADER_TIMESTAMP);
        badTs.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, "not-a-number");
        assert401(badTs, "非法时间戳");

        MockHttpServletRequest shortNonce = signedRequest(System.currentTimeMillis(), "short");
        assert401(shortNonce, "nonce 不足 128bit");
    }

    // ---------- 用例 12：JSON/form body 可重放 + 超限 413 ----------

    @Test
    void jsonBody_repeatableRead_controllerStillReadsBody_andTooLarge413() throws Exception {
        long now = System.currentTimeMillis();
        String body = "{\"name\":\"demo\",\"projectId\":42}";
        MockHttpServletRequest raw = new MockHttpServletRequest("POST", "/api/x");
        raw.setContent(body.getBytes(StandardCharsets.UTF_8));
        raw.setContentType("application/json");
        sign(raw, now, "c44".repeat(16), ApiKeySigner.bodyHash(body.getBytes(StandardCharsets.UTF_8)));

        // 生产：ApiKeyRequestWrapperFilter 预先包装，拦截器验签读完 body 后 controller 仍可读完整 body
        RepeatableReadRequestWrapper wrapped = new RepeatableReadRequestWrapper(raw, properties.effectiveMaxBodyBytes());
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(wrapped, resp, handler("protectedEndpoint")),
                "JSON body 验签通过");
        assertEquals(body, new String(wrapped.getInputStream().readAllBytes(), StandardCharsets.UTF_8),
                "验签后 controller 仍能读到完整 body（可重放）");
        assertEquals(body, new String(wrapped.getCachedBody(), StandardCharsets.UTF_8));
        assertEquals(body.length(), wrapped.getContentLength());

        // 超限 → 413（413 在包装构造时抛出）
        ApiKeyProperties tiny = new ApiKeyProperties();
        tiny.setMaxBodyBytes(4);
        ApiKeyInterceptor tinyInterceptor = new ApiKeyInterceptor(tiny, authenticator, redisUtil, ipUtil, registry, new ObjectMapper());
        MockHttpServletRequest oversized = new MockHttpServletRequest("POST", "/api/x");
        oversized.setContent(body.getBytes(StandardCharsets.UTF_8));
        sign(oversized, now, "c55".repeat(16), ApiKeySigner.bodyHash(body.getBytes(StandardCharsets.UTF_8)));
        MockHttpServletResponse bigResp = new MockHttpServletResponse();
        assertTrue(!tinyInterceptor.preHandle(oversized, bigResp, handler("protectedEndpoint")));
        assertEquals(413, bigResp.getStatus(), "body 超上限必须 413");
    }

    @Test
    void signatureMismatch401() throws Exception {
        long now = System.currentTimeMillis();
        MockHttpServletRequest request = signedRequest(now, "c66".repeat(11));
        request.removeHeader(ApiKeyAuth.HEADER_SIGNATURE);
        request.addHeader(ApiKeyAuth.HEADER_SIGNATURE, "0".repeat(64));
        assert401(request, "签名不匹配");
    }

    // ---------- 复审第 2 条：头校验先于 body 包装（空白/重复/非法头 + 大 body 不读不缓冲） ----------

    /**
     * 复审第 2 条：重复/空白/格式非法 X-Api-Key —— 头校验失败直接 401，不能在验头之前包装/读取 body
     * （即便 body 超过 maxBodyBytes 也不该 413；即 body 流未被读）。
     */
    @Test
    void headerValidationFailsBeforeBodyWrapping_duplicateOrBlankOrMalformedHeader_401WithoutReadingBody() throws Exception {
        ApiKeyProperties tiny = new ApiKeyProperties();
        tiny.setMaxBodyBytes(4);
        ApiKeyInterceptor tinyInterceptor = new ApiKeyInterceptor(tiny, authenticator, redisUtil, ipUtil, registry, new ObjectMapper());

        // 1) 重复 X-Api-Key（两条头）+ 超大 body → 401（不是 413，因为没读 body）
        java.util.concurrent.atomic.AtomicBoolean bodyRead = new java.util.concurrent.atomic.AtomicBoolean(false);
        MockHttpServletRequest duplicated = new MockHttpServletRequest("POST", "/api/x") {
            @Override
            public jakarta.servlet.ServletInputStream getInputStream() {
                bodyRead.set(true);
                return super.getInputStream();
            }
        };
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        duplicated.setContent(new byte[64]);
        MockHttpServletResponse dupResp = new MockHttpServletResponse();
        assertTrue(!tinyInterceptor.preHandle(duplicated, dupResp, handler("protectedEndpoint")));
        assertEquals(401, dupResp.getStatus(), "重复 X-Api-Key 必须 401（头校验先于 body 包装）");
        assertFalse(bodyRead.get(), "头校验失败不得读取 body");

        // 2) 空白 X-Api-Key + 超大 body → 401，不读 body
        bodyRead.set(false);
        MockHttpServletRequest blank = new MockHttpServletRequest("POST", "/api/x") {
            @Override
            public jakarta.servlet.ServletInputStream getInputStream() {
                bodyRead.set(true);
                return super.getInputStream();
            }
        };
        blank.addHeader(ApiKeyAuth.HEADER_API_KEY, "   ");
        blank.setContent(new byte[64]);
        MockHttpServletResponse blankResp = new MockHttpServletResponse();
        assertTrue(!tinyInterceptor.preHandle(blank, blankResp, handler("protectedEndpoint")));
        assertEquals(401, blankResp.getStatus());
        assertFalse(bodyRead.get(), "空白头不得读取 body");

        // 3) 格式非法 X-Api-Key + 超大 body → 401，不读 body
        bodyRead.set(false);
        MockHttpServletRequest malformed = new MockHttpServletRequest("POST", "/api/x") {
            @Override
            public jakarta.servlet.ServletInputStream getInputStream() {
                bodyRead.set(true);
                return super.getInputStream();
            }
        };
        malformed.addHeader(ApiKeyAuth.HEADER_API_KEY, "not-a-pk");
        malformed.addHeader(ApiKeyAuth.HEADER_SIGNATURE, "a".repeat(64));
        malformed.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(System.currentTimeMillis()));
        malformed.addHeader(ApiKeyAuth.HEADER_NONCE, "ab".repeat(16));
        malformed.setContent(new byte[64]);
        MockHttpServletResponse malformedResp = new MockHttpServletResponse();
        assertTrue(!tinyInterceptor.preHandle(malformed, malformedResp, handler("protectedEndpoint")));
        assertEquals(401, malformedResp.getStatus());
        assertFalse(bodyRead.get(), "格式非法头不得读取 body");
    }

    // ---------- 复审第 4 条：timestamp 窗在 resolveCredential 之前；黑名单/账号状态在验签之后 ----------

    @Test
    void timestampWindow_checkedBeforeResolveCredential_andBeforeBodyRead() throws Exception {
        long now = System.currentTimeMillis();
        MockHttpServletRequest stale = signedRequest(now - 400_000L, "d1".repeat(16));
        java.util.concurrent.atomic.AtomicBoolean bodyRead = new java.util.concurrent.atomic.AtomicBoolean(false);
        MockHttpServletRequest spy = new MockHttpServletRequest("POST", "/api/x") {
            @Override
            public jakarta.servlet.ServletInputStream getInputStream() {
                bodyRead.set(true);
                return super.getInputStream();
            }
        };
        // 复制头（保证签名头齐备、时间戳过期）
        for (String name : new String[]{ApiKeyAuth.HEADER_API_KEY, ApiKeyAuth.HEADER_SIGNATURE,
                ApiKeyAuth.HEADER_TIMESTAMP, ApiKeyAuth.HEADER_NONCE}) {
            spy.addHeader(name, stale.getHeader(name));
        }
        spy.setQueryString(stale.getQueryString());
        authenticator.resolveCredentialCalled = false;
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(spy, resp, handler("protectedEndpoint")));
        assertEquals(401, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("时间戳"), resp.getContentAsString());
        assertFalse(authenticator.resolveCredentialCalled, "时间窗过期必须在校验凭据（resolveCredential/查库）之前被拒");
        assertFalse(bodyRead.get(), "时间窗过期不读 body");
    }

    @Test
    void revokedBlacklist_andAccountStatus_areCheckedAfterSignatureVerification() throws Exception {
        long now = System.currentTimeMillis();
        // 坏签名 + 黑名单命中：必须先报验签失败（401），而不是黑名单
        redisStore.put(ApiKeyInterceptor.revokedKey(KEY), "1");
        MockHttpServletRequest badSig = signedRequest(now, "d2".repeat(16));
        badSig.removeHeader(ApiKeyAuth.HEADER_SIGNATURE);
        badSig.addHeader(ApiKeyAuth.HEADER_SIGNATURE, "0".repeat(64));
        MockHttpServletResponse badResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(badSig, badResp, handler("protectedEndpoint")));
        assertEquals(401, badResp.getStatus());
        assertTrue(badResp.getContentAsString().contains("验签失败"), badResp.getContentAsString());

        // 坏签名 + 账号状态异常：必须先报验签失败（不查状态）
        redisStore.clear();
        authenticator.liveStatus = 0;
        authenticator.readStatusCount = 0;
        MockHttpServletRequest badSig2 = signedRequest(now, "d3".repeat(16));
        badSig2.removeHeader(ApiKeyAuth.HEADER_SIGNATURE);
        badSig2.addHeader(ApiKeyAuth.HEADER_SIGNATURE, "0".repeat(64));
        MockHttpServletResponse badResp2 = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(badSig2, badResp2, handler("protectedEndpoint")));
        assertEquals(401, badResp2.getStatus());
        assertTrue(badResp2.getContentAsString().contains("验签失败"), badResp2.getContentAsString());
        assertEquals(0, authenticator.readStatusCount, "验签失败不得查询账号状态");
    }

    @Test
    void accountStatusLiveCheck_afterSignature_401ForFrozen_and503OnReadFailure_andOnlyOneStatusQuery() throws Exception {
        long now = System.currentTimeMillis();
        // 账号冻结（实时状态 0，缓存凭据 accountStatus=1）：验签通过后实时校验 → 401
        authenticator.liveStatus = 0;
        authenticator.readStatusCount = 0;
        MockHttpServletRequest frozen = signedRequest(now, "d4".repeat(16));
        MockHttpServletResponse frozenResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(frozen, frozenResp, handler("protectedEndpoint")));
        assertEquals(401, frozenResp.getStatus(), "实时账号状态异常 → 401");
        assertTrue(frozenResp.getContentAsString().contains("账号状态"), frozenResp.getContentAsString());
        assertEquals(1, authenticator.readStatusCount, "同一请求只查询一次账号状态");

        // 依赖故障（readAccountStatus 抛 503 ApiKeyAuthException）：原样 503，不得转 401
        authenticator.liveStatus = 1;
        authenticator.statusReadFails = true;
        authenticator.readStatusCount = 0;
        MockHttpServletRequest broken = signedRequest(now, "d5".repeat(16));
        MockHttpServletResponse brokenResp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(broken, brokenResp, handler("protectedEndpoint")));
        assertEquals(503, brokenResp.getStatus(), "账号状态读取失败是依赖故障 → 503（不转 401）");
        assertTrue(brokenResp.getContentAsString().contains("账号状态"), brokenResp.getContentAsString());
    }

    @Test
    void resistant_headerFormatValidation_pkPattern_andDuplicateSignedHeaders401() throws Exception {
        long now = System.currentTimeMillis();
        // X-Api-Key 格式：必须 pk_[0-9a-z]{8,28}
        for (String badKey : new String[]{"pk_short", "pk_UPPER123", "pk_" + "a".repeat(29), "sk_1234567890", "pk_1234-5678"}) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/x");
            req.addHeader(ApiKeyAuth.HEADER_API_KEY, badKey);
            MockHttpServletResponse resp = new MockHttpServletResponse();
            assertTrue(!interceptor.preHandle(req, resp, handler("protectedEndpoint")), "非法格式 key 必须 401: " + badKey);
            assertEquals(401, resp.getStatus(), "非法格式 key 401: " + badKey);
            assertTrue(resp.getContentAsString().contains("格式"), resp.getContentAsString());
        }

        // 重复签名头 / 重复时间戳头 / 重复 nonce 头 → 401
        MockHttpServletRequest dupSig = signedRequest(now, "d6".repeat(16));
        dupSig.addHeader(ApiKeyAuth.HEADER_SIGNATURE, dupSig.getHeader(ApiKeyAuth.HEADER_SIGNATURE));
        assert401WithMessage(dupSig, "签名头重复");

        MockHttpServletRequest dupTs = signedRequest(now, "d7".repeat(16));
        dupTs.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(now));
        assert401WithMessage(dupTs, "签名头重复");

        MockHttpServletRequest dupNonce = signedRequest(now, "d8".repeat(16));
        dupNonce.addHeader(ApiKeyAuth.HEADER_NONCE, "ee".repeat(16));
        assert401WithMessage(dupNonce, "签名头重复");
    }

    private void assert401WithMessage(MockHttpServletRequest request, String expectedMessagePart) throws Exception {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler("protectedEndpoint")), "必须 401 终止");
        assertEquals(401, resp.getStatus());
        assertTrue(resp.getContentAsString().contains(expectedMessagePart),
                "期望包含 '" + expectedMessagePart + "'，实际: " + resp.getContentAsString());
    }

    @Test
    void filterToInterceptorChain_ipRateLimitMarked_preventsDoubleCount() throws Exception {
        // 复审「顺手一般项」跨类串联：Filter 前置限流通过并打标记 → 拦截器不再对 IP 维重复计数
        properties.setIpRateLimitPerMinute(100);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(properties, redisUtil, ipUtil);
        long now = System.currentTimeMillis();
        MockHttpServletRequest raw = new MockHttpServletRequest("POST", "/api/sys/apikey/file");
        raw.setQueryString("a=1&b=2");
        sign(raw, now, "f9".repeat(16), ApiKeySigner.bodyHash(new byte[0]));
        MockHttpServletResponse filterResp = new MockHttpServletResponse();
        jakarta.servlet.http.HttpServletRequest[] intercepted = new jakarta.servlet.http.HttpServletRequest[1];
        filter.doFilter(raw, filterResp, (req, res) -> intercepted[0] = (jakarta.servlet.http.HttpServletRequest) req);
        assertNotNull(intercepted[0], "Filter 应放行到后续链");
        // 清除前置计数（模拟 Filter 阶段完成）后进入拦截器：拦截器不应再计 IP 维
        Boolean marked = (Boolean) intercepted[0].getAttribute(ApiKeyAuth.ATTR_IP_RATE_LIMITED);
        assertEquals(Boolean.TRUE, marked, "Filter 前置限流通过后必须写标记");
        redisCounters.clear();
        assertTrue(interceptor.preHandle(intercepted[0], new MockHttpServletResponse(), handler("protectedEndpoint")));
        assertTrue(redisCounters.keySet().stream().noneMatch(k -> k.startsWith(ApiKeyInterceptor.RATE_LIMIT_IP_PREFIX)),
                "拦截器见到标记后不再对 IP 维重复计数: " + redisCounters.keySet());
    }

    @Test
    void authContextIsolation_clearedAfterSuccessAndFailure() throws Exception {
        MockHttpServletRequest ok = signedRequest(System.currentTimeMillis(), "c77".repeat(11));
        assertTrue(interceptor.preHandle(ok, new MockHttpServletResponse(), handler("protectedEndpoint")));
        assertTrue(!com.ruanzh.context.SystemContext.isAuthentication(), "认证结束后必须清理 AUTH_CONTEXT");

        authenticator.credential = null;
        MockHttpServletRequest fail = signedRequest(System.currentTimeMillis(), "c88".repeat(11));
        assertTrue(!interceptor.preHandle(fail, new MockHttpServletResponse(), handler("protectedEndpoint")));
        assertTrue(!com.ruanzh.context.SystemContext.isAuthentication(), "失败路径同样必须清理 AUTH_CONTEXT");
    }

    // ---------- helpers ----------

    @Test
    void properties_defaultsMatchDesignDecisions() {
        ApiKeyProperties p = new ApiKeyProperties();
        assertEquals(300_000L, p.effectiveTimeWindowMs(), "时间窗默认 300000ms");
        assertEquals(100, p.effectiveKeyRateLimitPerMinute(), "单 key 默认 100 次/min");
        assertEquals(200, p.effectiveIpRateLimitPerMinute(), "单 IP 默认 200 次/min");
        assertTrue(p.effectiveNonceTtlSeconds() >= 2 * (p.effectiveTimeWindowMs() / 1000L), "nonce TTL ≥ 2×时间窗");
        assertTrue(p.isEnabled());
    }

    private void useCredential(ApiKeyAuthenticator.ApiKeyCredential credential) {
        apiKey = credential;
        authenticator.credential = credential;
    }

    private void assert401(MockHttpServletRequest request, String label) throws Exception {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertTrue(!interceptor.preHandle(request, resp, handler("protectedEndpoint")), label + " 必须 401 终止");
        assertEquals(401, resp.getStatus(), label);
    }

    private HandlerMethod handler(String methodName) throws Exception {
        Method method = ApiKeyInterceptorTest.class.getDeclaredMethod(methodName);
        return new HandlerMethod(this, method);
    }

    /** 构造一个带完整合法签名头的请求（timestamp 取给定值，验签时 skew 需符合用例意图）。 */
    private MockHttpServletRequest signedRequest(long timestamp, String nonce) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/sys/apikey/file");
        request.setQueryString("a=1&b=2");
        sign(request, timestamp, nonce, ApiKeySigner.bodyHash(new byte[0]));
        // 用例大多用「当前时间」签名：统一把 timestamp 与签名绑定成调用方给定值
        return request;
    }

    /**
     * 按当前请求 URI/query/method + 最新头（headers 可能被用例追加）重签：
     * 便于「混用/黑名单」用例通过签名关，命中目标分支。
     */
    private void reSign(MockHttpServletRequest request, long timestamp) {
        String nonce = request.getHeader(ApiKeyAuth.HEADER_NONCE);
        String canonical = ApiKeySigner.buildCanonical(request.getMethod(), request.getRequestURI(),
                request.getQueryString(), timestamp, nonce, ApiKeySigner.bodyHash(new byte[0]));
        String signature = ApiKeySigner.sign(ApiKeySigner.secretHash(SECRET), canonical);
        request.removeHeader(ApiKeyAuth.HEADER_TIMESTAMP);
        request.removeHeader(ApiKeyAuth.HEADER_SIGNATURE);
        request.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(timestamp));
        request.addHeader(ApiKeyAuth.HEADER_SIGNATURE, signature);
    }

    private void sign(MockHttpServletRequest request, long timestamp, String nonce, String bodyHash) {
        String canonical = ApiKeySigner.buildCanonical(request.getMethod(), request.getRequestURI(),
                request.getQueryString(), timestamp, nonce, bodyHash);
        String signature = ApiKeySigner.sign(ApiKeySigner.secretHash(SECRET), canonical);
        request.addHeader(ApiKeyAuth.HEADER_API_KEY, KEY);
        request.addHeader(ApiKeyAuth.HEADER_SIGNATURE, signature);
        request.addHeader(ApiKeyAuth.HEADER_TIMESTAMP, String.valueOf(timestamp));
        request.addHeader(ApiKeyAuth.HEADER_NONCE, nonce);
    }

    /** 桩认证器：返回当前字段 credential（可置 null 模拟 key 不存在）。 */
    private class StubAuthenticator implements ApiKeyAuthenticator {
        ApiKeyCredential credential = apiKey;
        int touchCount;
        /** 实时状态读取次数（验证同一请求只查一次状态）。 */
        int readStatusCount;
        /** readAccountStatus 的返回值（默认 1 正常；0 模拟账号不存在/冻结）。 */
        int liveStatus = 1;
        /** 置 true：readAccountStatus 抛依赖故障（模拟 DB 不可用 → 503）。 */
        boolean statusReadFails;
        /** resolveCredential 被调用时记录时间点（验证顺序：timestamp 在 resolveCredential 之前）。 */
        boolean resolveCredentialCalled;

        @Override
        public ApiKeyCredential resolveCredential(String apiKeyPublic) {
            resolveCredentialCalled = true;
            if (credential == null) {
                return null;
            }
            return KEY.equals(apiKeyPublic) ? credential : null;
        }

        @Override
        public int readAccountStatus(UUID accountId) {
            readStatusCount++;
            if (statusReadFails) {
                throw ApiKeyAuthException.serviceUnavailable("账号状态读取失败");
            }
            return liveStatus;
        }

        @Override
        public LoginAccount buildLoginAccount(UUID accountId) {
            LoginAccount account = new LoginAccount();
            account.setId(accountId);
            account.setLoginName("agent");
            account.setNickname("agent");
            return account;
        }

        @Override
        public void touchLastUsed(UUID apiKeyId) {
            touchCount++;
        }
    }
}
