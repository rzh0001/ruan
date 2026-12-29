package com.ruanzh.auth.apikey;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自研可重复读包装 {@link RepeatableReadRequestWrapper}（bytes 缓存 + 大小上限/413）与
 * {@link ApiKeyRequestWrapperFilter} 测试（阮老师注意项 ①：不用 ContentCachingRequestWrapper）。
 */
class RepeatableReadAndFilterTest {

    @Test
    void wrapper_repeatableRead_readerAndStream_limitsAnd413() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setContent("hello world".getBytes(StandardCharsets.UTF_8));
        request.setContentType("text/plain;charset=UTF-8");

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);
        assertEquals(11, wrapper.getCachedBodyLength());
        assertEquals("hello world", new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        // 第二次读仍完整（可重放）
        assertEquals("hello world", new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals("hello world", wrapper.getReader().readLine());
        assertEquals(11, wrapper.getContentLength());
        assertEquals(11L, wrapper.getContentLengthLong());
        assertNotNull(wrapper.getCachedBody());
        assertFalse(wrapper.getInputStream().isFinished());

        // 超上限（Content-Length 声明超）→ 413 异常
        MockHttpServletRequest big = new MockHttpServletRequest("POST", "/api/x");
        big.setContent(new byte[2048]);
        assertThrows(ApiKeyPayloadTooLargeException.class, () -> new RepeatableReadRequestWrapper(big, 10));
        // 未声明长度但实际流超上限 → 同样 413
        MockHttpServletRequest streamed = new MockHttpServletRequest("POST", "/api/x") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        streamed.setContent(new byte[64]);
        assertThrows(ApiKeyPayloadTooLargeException.class, () -> new RepeatableReadRequestWrapper(streamed, 10));

        try {
            wrapper.getInputStream().setReadListener(null);
        } catch (Throwable ignored) {
            // setReadListener 为 no-op 即可，不强制
        }
    }

    @Test
    void filter_skipsNonApiKeyAndMultipart_wrapsApiKeyBody_and413OnTooLarge() throws Exception {
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(1024);

        // 无 X-Api-Key：不包装
        MockHttpServletRequest plain = new MockHttpServletRequest("POST", "/api/x");
        plain.setContent("abc".getBytes(StandardCharsets.UTF_8));
        AtomicReference<Boolean> wrapped = new AtomicReference<>(false);
        filter.doFilter(plain, new MockHttpServletResponse(), (req, res) -> {
            wrapped.set(req instanceof RepeatableReadRequestWrapper);
            assertEquals("abc", new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        });
        assertFalse(wrapped.get(), "不带 X-Api-Key 的请求不包装");

        // multipart：走容器解析，不包装
        MockHttpServletRequest multipart = new MockHttpServletRequest("POST", "/api/x");
        multipart.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        multipart.setContentType("multipart/form-data; boundary=xyz");
        filter.doFilter(multipart, new MockHttpServletResponse(), (req, res) ->
                assertFalse(req instanceof RepeatableReadRequestWrapper, "multipart 不包装"));

        // 带 X-Api-Key 的 JSON 请求：包装并可重放
        MockHttpServletRequest apiKey = new MockHttpServletRequest("POST", "/api/x");
        apiKey.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        apiKey.setContent("{\"a\":1}".getBytes(StandardCharsets.UTF_8));
        apiKey.setContentType("application/json");
        filter.doFilter(apiKey, new MockHttpServletResponse(), (req, res) -> {
            assertTrue(req instanceof RepeatableReadRequestWrapper, "API Key 请求包装");
            assertEquals("{\"a\":1}", new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("{\"a\":1}", new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        });

        // 超限：直接 413，不进入后续链
        ApiKeyRequestWrapperFilter tiny = new ApiKeyRequestWrapperFilter(4);
        MockHttpServletRequest tooLarge = new MockHttpServletRequest("POST", "/api/x");
        tooLarge.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        tooLarge.setContent("0123456789".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        FilterChain never = (req, res) -> {
            throw new AssertionError("超限不得继续 filter 链");
        };
        tiny.doFilter(tooLarge, resp, never);
        assertEquals(413, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("413"), resp.getContentAsString());

        // shouldNotFilter：空 X-Api-Key 视为 web 请求
        MockHttpServletRequest blank = new MockHttpServletRequest("POST", "/api/x");
        blank.addHeader(ApiKeyAuth.HEADER_API_KEY, " ");
        filter.doFilter(blank, new MockHttpServletResponse(), (req, res) ->
                assertFalse(req instanceof RepeatableReadRequestWrapper));
    }

    @Test
    void errorWriters_resultAnd413Json() throws Exception {
        // ApiKeyAuthException 携带状态码 + 静态工厂
        assertEquals(401, ApiKeyAuthException.unauthorized("x").getStatus());
        assertEquals(403, ApiKeyAuthException.forbidden("x").getStatus());
        assertEquals(429, ApiKeyAuthException.tooManyRequests("x").getStatus());
        assertEquals(503, ApiKeyAuthException.serviceUnavailable("x").getStatus());
        // ApiKeyIdentity 规范化 scopes（null → 空集，防御性拷贝）
        ApiKeyIdentity identity = new ApiKeyIdentity(java.util.UUID.randomUUID(), "pk_x",
                java.util.UUID.randomUUID(), new com.ruanzh.common.LoginAccount(), null);
        assertTrue(identity.allowedPermissionCodes().isEmpty());
        assertEquals("pk_x", identity.apiKeyPublic());
        assertEquals("pk_", ApiKeyAuth.KEY_PREFIX);
        assertEquals("sk_", ApiKeyAuth.SECRET_PREFIX);
        assertEquals(413, ApiKeyAuth.CODE_PAYLOAD_TOO_LARGE);
    }

    // ---------- 重要-3：form-urlencoded 参数还原（query + body 多值合并） ----------

    @Test
    void wrapper_formUrlEncoded_mergesQueryAndBodyParameters_withMultiValues() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setQueryString("a=1&b=q1&b=q2&token=keep");
        request.setParameter("a", "1");
        request.setParameter("b", "q1", "q2");
        request.setParameter("token", "keep");
        request.setContentType("application/x-www-form-urlencoded;charset=UTF-8");
        request.setContent("a=body-a&_apikey=api-key-value&b=body-b&b=body-b2&empty=&noeq".getBytes(StandardCharsets.UTF_8));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        assertTrue(wrapper.hasFormParameters(), "urlencoded 请求必须解析 body 参数");
        // getParameter / getParameterValues：query 值在前、body 值在后（多值保序）
        assertEquals("1", wrapper.getParameter("a"), "同名参数 query 值优先");
        assertEquals("api-key-value", wrapper.getParameter("_apikey"), "_apikey 表单参数不再丢失");
        assertArrayEquals(new String[]{"q1", "q2", "body-b", "body-b2"}, wrapper.getParameterValues("b"),
                "多值合并：query 在前后 body 在后，顺序保持");
        assertArrayEquals(new String[]{"1", "body-a"}, wrapper.getParameterValues("a"));
        assertEquals("", wrapper.getParameter("empty"), "空值参数存在且值为空串");
        assertEquals("", wrapper.getParameter("noeq"), "无 '=' 的参数值按空串");
        assertNull(wrapper.getParameter("absent"));
        assertNull(wrapper.getParameterValues("absent"));

        // getParameterMap 完整合并表
        java.util.Map<String, String[]> map = wrapper.getParameterMap();
        assertArrayEquals(new String[]{"1", "body-a"}, map.get("a"));
        assertArrayEquals(new String[]{"q1", "q2", "body-b", "body-b2"}, map.get("b"));
        assertArrayEquals(new String[]{"api-key-value"}, map.get("_apikey"));
        assertArrayEquals(new String[]{"keep"}, map.get("token"), "query 参数保留");

        // getParameterNames 覆盖全部合并键
        java.util.Set<String> names = new java.util.LinkedHashSet<>(
                java.util.Collections.list(wrapper.getParameterNames()));
        assertTrue(names.containsAll(java.util.Set.of("a", "b", "_apikey", "empty", "noeq", "token")),
                "参数名集合 = query 名 ∪ body 名: " + names);

        // body 仍可重放（验签读完后 controller 拿到完整原 body）
        assertEquals("a=body-a&_apikey=api-key-value&b=body-b&b=body-b2&empty=&noeq",
                new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }

    @Test
    void wrapper_formUrlEncoded_decodesPlusAndPercentEncoding_andImplicitCharset() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setContentType("application/x-www-form-urlencoded");
        request.setContent("name=%E5%BC%A0%E4%B8%89&note=a+b&x=%E4%B8%AD".getBytes(StandardCharsets.UTF_8));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        assertEquals("张三", wrapper.getParameter("name"), "percent-encoded UTF-8 名");
        assertEquals("a b", wrapper.getParameter("note"), "'+' 解码为空格");
        assertEquals("中", wrapper.getParameter("x"));
    }

    @Test
    void wrapper_nonFormContentType_delegatesParameterMethodsToOriginalRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setQueryString("a=1&a=2");
        request.setParameter("a", "1", "2");
        request.setContentType("application/json");
        request.setContent("{\"a\":3}".getBytes(StandardCharsets.UTF_8));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        assertFalse(wrapper.hasFormParameters());
        assertArrayEquals(new String[]{"1", "2"}, wrapper.getParameterValues("a"), "非表单请求原样委派（query 多值）");
        assertEquals("1", wrapper.getParameter("a"));
        assertNotNull(wrapper.getParameterNames());
        assertNotNull(wrapper.getParameterMap());
        // body 仍可重放
        assertEquals("{\"a\":3}", new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }

    @Test
    void wrapper_formUrlEncoded_malformedPercentEscape_doesNotThrow() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setContentType("application/x-www-form-urlencoded");
        request.setContent("bad=%ZZ&ok=1".getBytes(StandardCharsets.UTF_8));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);
        assertEquals("%ZZ", wrapper.getParameter("bad"), "非法转义原样返回，不 500");
        assertEquals("1", wrapper.getParameter("ok"));
    }

    /**
     * 复审第 3 条：charset 必须真的生效——GBK 编码的 percent-escape（%C4%E3 是「你」的 GBK 字节）
     * 在 {@code charset=GBK} 请求下必须按 GBK 解码（原实现 formDecode 硬编码 UTF-8 会解成乱码）。
     */
    @Test
    void wrapper_formUrlEncoded_gbkCharset_decodesNameAndValueWithGbk() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setCharacterEncoding("GBK");
        request.setContentType("application/x-www-form-urlencoded;charset=GBK");
        // 「你好」的 GBK percent-encoding：%C4%E3%BA%C3；变量名也用 GBK 编码的「名」=%C3%FB
        String body = "%C3%FB=%C4%E3%BA%C3&value=%C4%E3";
        request.setContent(body.getBytes(StandardCharsets.US_ASCII));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        assertEquals("你好", wrapper.getParameter("名"), "name 按 charset（GBK）解码");
        assertEquals("你好", wrapper.getParameterValues("名")[0], "value 按 charset（GBK）解码");
        assertEquals("你", wrapper.getParameter("value"));
    }

    /**
     * 复审第 4 条：query 与 body 的字符集相互独立——GBK body + UTF-8 query 各自按自己的编码解码。
     * （旧实现用 body charset 解 query：「%E5%BC%A0%E4%B8%89」被 GBK 解成乱码；用 request charset 解 query 是错的）
     */
    @Test
    void wrapper_formUrlEncoded_gbkBodyWithUtf8Query_decodesIndependently() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setCharacterEncoding("GBK");
        request.setContentType("application/x-www-form-urlencoded;charset=GBK");
        // query 为 UTF-8 percent-encoded「张三」=%E5%BC%A0%E4%B8%89
        request.setQueryString("q=%E5%BC%A0%E4%B8%89");
        // body 为 GBK percent-encoded「你好」=%C4%E3%BA%C3 + name「名」=%C3%FB
        String body = "%C3%FB=%C4%E3%BA%C3";
        request.setContent(body.getBytes(StandardCharsets.US_ASCII));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        assertEquals("张三", wrapper.getParameter("q"), "query 按 UTF-8（URI encoding）解码，不受 GBK body 影响");
        assertEquals("你好", wrapper.getParameter("名"), "body 按 GBK（request charset）解码");
        assertEquals("你好", wrapper.getParameterValues("名")[0]);
    }

    /**
     * 复审第 4 条：query 的 URI encoding 可配置（系统属性 app.apikey.uri-charset）；默认 UTF-8。
     */
    @Test
    void wrapper_queryUriCharset_configurableViaSystemProperty() throws Exception {
        String previous = System.getProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY);
        try {
            System.setProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY, "GBK");
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
            request.setContentType("application/x-www-form-urlencoded");
            // query 用 GBK percent-encoded「你」=%C4%E3（按配置的 URI 编码解码）
            request.setQueryString("q=%C4%E3");
            request.setContent("a=1".getBytes(StandardCharsets.UTF_8));

            RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);
            assertEquals("你", wrapper.getParameter("q"), "URI encoding 配置为 GBK 后 query 按 GBK 解码");
        } finally {
            if (previous == null) {
                System.clearProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY);
            } else {
                System.setProperty(RepeatableReadRequestWrapper.URI_CHARSET_PROPERTY, previous);
            }
        }
    }

    /**
     * 复审第 4 条：getReader() 的非法 charset 兜底为 UTF-8（旧实现 Charset.forName 直接抛
     * UnsupportedCharsetException / IllegalCharsetNameException → 500）。
     */
    @Test
    void wrapper_getReader_invalidCharsetName_fallsBackToUtf8() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setContentType("application/json");
        request.setContent("中文body".getBytes(StandardCharsets.UTF_8));
        request.setCharacterEncoding("not-a-real-charset-!!");

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        String line = wrapper.getReader().readLine();
        assertEquals("中文body", line, "非法 charset 名兜底 UTF-8，不抛异常");
    }

    /**
     * 复审第 3 条：query 参数直接从 queryString 解析（不依赖 getParameterMap() 时序），
     * 且 query/body 同名多值合并顺序为「query 在前、body 在后」。
     * 本例故意<b>不</b>调用 MockHttpServletRequest.setParameter（模拟容器 getParameterMap 不可用），
     * 仅设置 queryString。
     */
    @Test
    void wrapper_formUrlEncoded_queryParsedFromQueryString_withoutGetParameterMap_orderQueryThenBody() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setQueryString("tag=q1&tag=q2&onlyQuery=yes");
        request.setContentType("application/x-www-form-urlencoded");
        request.setContent("tag=body1&tag=body2&onlyBody=x".getBytes(StandardCharsets.UTF_8));

        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        assertArrayEquals(new String[]{"q1", "q2", "body1", "body2"}, wrapper.getParameterValues("tag"),
                "同名多值：query 值在前、body 值在后，且从 queryString 解析不依赖 getParameterMap");
        assertEquals("yes", wrapper.getParameter("onlyQuery"), "仅 query 的参数保留");
        assertEquals("x", wrapper.getParameter("onlyBody"), "仅 body 的参数保留");
        assertEquals("q1", wrapper.getParameter("tag"), "getParameter 取合并后第一个值");
    }

    /** 复审「顺手一般项」：getParameterMap 返回深拷贝（值数组 clone），调用方修改不得污染包装内部状态。 */
    @Test
    void wrapper_formUrlEncoded_getParameterMapReturnsDefensiveCopy() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.setContentType("application/x-www-form-urlencoded");
        request.setContent("a=1&a=2".getBytes(StandardCharsets.UTF_8));
        RepeatableReadRequestWrapper wrapper = new RepeatableReadRequestWrapper(request, 1024);

        java.util.Map<String, String[]> map = wrapper.getParameterMap();
        map.get("a")[0] = "tampered";
        assertEquals("1", wrapper.getParameter("a"), "改返回的数组不得污染内部状态");
        assertArrayEquals(new String[]{"1", "2"}, wrapper.getParameterValues("a"));

        String[] values = wrapper.getParameterValues("a");
        values[1] = "tampered";
        assertArrayEquals(new String[]{"1", "2"}, wrapper.getParameterValues("a"), "getParameterValues 亦是拷贝");
    }

    // ---------- 重要-4：预认证 DoS 前置控制 ----------

    @Test
    void filter_enabledFalse_skipsEverything() throws Exception {
        ApiKeyProperties disabled = new ApiKeyProperties();
        disabled.setEnabled(false);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(disabled, null, null);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/x");
        request.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        request.setContent(new byte[16]);
        AtomicReference<Boolean> wrapped = new AtomicReference<>(false);
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> wrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(wrapped.get(), "enabled=false 时 Filter 不包装不读 body");
    }

    @Test
    void filter_blankOrDuplicateApiKey_notWrapped() throws Exception {
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(new ApiKeyProperties(), null, null);

        MockHttpServletRequest blank = new MockHttpServletRequest("POST", "/api/x");
        blank.addHeader(ApiKeyAuth.HEADER_API_KEY, "   ");
        AtomicReference<Boolean> blankWrapped = new AtomicReference<>(false);
        filter.doFilter(blank, new MockHttpServletResponse(), (req, res) -> blankWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(blankWrapped.get(), "空白 X-Api-Key 视为 web 请求，不包装");

        MockHttpServletRequest duplicated = new MockHttpServletRequest("POST", "/api/x");
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_a");
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_b");
        AtomicReference<Boolean> dupWrapped = new AtomicReference<>(false);
        filter.doFilter(duplicated, new MockHttpServletResponse(), (req, res) -> dupWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(dupWrapped.get(), "重复 X-Api-Key 由拦截器 401，Filter 不预读 body");

        // 复审第 2 条：格式非法（非 pk_[0-9a-z]{8,28}）同样不包装
        MockHttpServletRequest malformed = new MockHttpServletRequest("POST", "/api/x");
        malformed.addHeader(ApiKeyAuth.HEADER_API_KEY, "not-a-valid-key");
        AtomicReference<Boolean> malformedWrapped = new AtomicReference<>(false);
        filter.doFilter(malformed, new MockHttpServletResponse(), (req, res) -> malformedWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(malformedWrapped.get(), "格式非法 X-Api-Key 不包装 body");
    }

    /**
     * 复审第 2 条（重要-4 边界）：空白/重复 {@code X-Api-Key} 不再被 Filter 完全跳过——仍要计入 IP 限流，
     * 且大 body 不被缓冲（不包装、不读流），通过后交拦截器 401。
     */
    @Test
    void filter_blankAndDuplicateApiKey_stillCountIpRateLimit_butDoNotBufferBody() throws Exception {
        ApiKeyProperties props = new ApiKeyProperties();
        props.setIpRateLimitPerMinute(100);
        com.ruanzh.util.RedisUtil redis = org.mockito.Mockito.mock(com.ruanzh.util.RedisUtil.class);
        com.ruanzh.util.IpUtil ip = org.mockito.Mockito.mock(com.ruanzh.util.IpUtil.class);
        org.mockito.Mockito.when(ip.getIpAddress(org.mockito.ArgumentMatchers.any())).thenReturn("10.8.8.8");
        org.mockito.Mockito.when(redis.incrementWithExpireOrThrow(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(1L);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(props, redis, ip);

        // 空白头 + 大 body：不包装（不读 body），但 IP 计数为 1 次
        MockHttpServletRequest blank = new MockHttpServletRequest("POST", "/api/x");
        blank.addHeader(ApiKeyAuth.HEADER_API_KEY, "   ");
        blank.setContent(new byte[4096]);
        AtomicReference<Boolean> blankWrapped = new AtomicReference<>(false);
        filter.doFilter(blank, new MockHttpServletResponse(), (req, res) -> blankWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(blankWrapped.get(), "空白头不包装 body（不缓冲大 body）");
        org.mockito.Mockito.verify(redis, org.mockito.Mockito.times(1))
                .incrementWithExpireOrThrow(org.mockito.ArgumentMatchers.eq(ApiKeyInterceptor.RATE_LIMIT_IP_PREFIX + "10.8.8.8"),
                        org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.anyLong());

        // 重复头 + 大 body：同样计数、不包装
        MockHttpServletRequest duplicated = new MockHttpServletRequest("POST", "/api/x");
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        duplicated.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_87654321");
        duplicated.setContent(new byte[4096]);
        AtomicReference<Boolean> dupWrapped = new AtomicReference<>(false);
        filter.doFilter(duplicated, new MockHttpServletResponse(), (req, res) -> dupWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(dupWrapped.get(), "重复头不包装 body");
        org.mockito.Mockito.verify(redis, org.mockito.Mockito.times(2))
                .incrementWithExpireOrThrow(org.mockito.ArgumentMatchers.eq(ApiKeyInterceptor.RATE_LIMIT_IP_PREFIX + "10.8.8.8"),
                        org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.anyLong());
    }

    /** 复审第 2 条：前置 IP 限流超阈值时，空白/重复头请求同样被 429（不会因「将被 401」而绕过限流）。 */
    @Test
    void filter_blankApiKey_overIpRateLimit_returns429() throws Exception {
        ApiKeyProperties props = new ApiKeyProperties();
        props.setIpRateLimitPerMinute(1);
        com.ruanzh.util.RedisUtil redis = org.mockito.Mockito.mock(com.ruanzh.util.RedisUtil.class);
        com.ruanzh.util.IpUtil ip = org.mockito.Mockito.mock(com.ruanzh.util.IpUtil.class);
        org.mockito.Mockito.when(ip.getIpAddress(org.mockito.ArgumentMatchers.any())).thenReturn("10.7.7.7");
        org.mockito.Mockito.when(redis.incrementWithExpireOrThrow(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(2L);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(props, redis, ip);

        MockHttpServletRequest blank = new MockHttpServletRequest("POST", "/api/x");
        blank.addHeader(ApiKeyAuth.HEADER_API_KEY, " ");
        blank.setContent(new byte[128]);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        filter.doFilter(blank, resp, (req, res) -> chainCalled.set(true));
        assertEquals(429, resp.getStatus(), "空白头请求同样受前置 IP 限流约束");
        assertFalse(chainCalled.get(), "超限直接 429 不进入后续链");
    }

    @Test
    void filter_contentLengthExceedsMaxBody_rejects413BeforeReadingBody() throws Exception {
        ApiKeyProperties props = new ApiKeyProperties();
        props.setMaxBodyBytes(8);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(props, null, null);

        // 声明 Content-Length 超限：不读流直接 413
        MockHttpServletRequest big = new MockHttpServletRequest("POST", "/api/x");
        big.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        big.setContent("0123456789".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse resp = new MockHttpServletResponse();
        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        filter.doFilter(big, resp, (req, res) -> chainCalled.set(true));
        assertEquals(413, resp.getStatus(), "Content-Length 超限直接 413");
        assertTrue(resp.getContentAsString().contains("413"), resp.getContentAsString());
        assertFalse(chainCalled.get(), "超限不得进入后续 filter 链");
    }

    @Test
    void filter_ipRateLimitPreAuth_429BeforeBufferingBody_andRedisFailure503() throws Exception {
        ApiKeyProperties props = new ApiKeyProperties();
        props.setIpRateLimitPerMinute(1);
        com.ruanzh.util.RedisUtil redis = org.mockito.Mockito.mock(com.ruanzh.util.RedisUtil.class);
        com.ruanzh.util.IpUtil ip = org.mockito.Mockito.mock(com.ruanzh.util.IpUtil.class);
        org.mockito.Mockito.when(ip.getIpAddress(org.mockito.ArgumentMatchers.any())).thenReturn("10.9.9.9");
        org.mockito.Mockito.when(redis.incrementWithExpireOrThrow(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(1L, 2L);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(props, redis, ip);

        MockHttpServletRequest first = new MockHttpServletRequest("POST", "/api/x");
        first.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        first.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse firstResp = new MockHttpServletResponse();
        AtomicReference<Boolean> firstWrapped = new AtomicReference<>(false);
        filter.doFilter(first, firstResp, (req, res) -> firstWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertTrue(firstWrapped.get(), "首个请求正常包装");
        assertEquals(Boolean.TRUE, first.getAttribute(ApiKeyAuth.ATTR_IP_RATE_LIMITED),
                "前置限流通过后写标记，拦截器不再重复计同一固定窗口键");

        MockHttpServletRequest second = new MockHttpServletRequest("POST", "/api/x");
        second.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        second.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse secondResp = new MockHttpServletResponse();
        AtomicReference<Boolean> secondWrapped = new AtomicReference<>(false);
        filter.doFilter(second, secondResp, (req, res) -> secondWrapped.set(true));
        assertEquals(429, secondResp.getStatus(), "IP 限流前置：超阈值 429，且在缓冲 body 之前");
        assertEquals("60", secondResp.getHeader("Retry-After"));
        assertFalse(secondWrapped.get(), "限流拒绝不得进入后续链");

        // Redis 故障：前置限流 fail-closed 503
        org.mockito.Mockito.when(redis.incrementWithExpireOrThrow(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong()))
                .thenThrow(new com.ruanzh.util.RedisUtil.RedisAccessException("redis down"));
        MockHttpServletRequest broken = new MockHttpServletRequest("POST", "/api/x");
        broken.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        broken.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse brokenResp = new MockHttpServletResponse();
        filter.doFilter(broken, brokenResp, (req, res) -> { });
        assertEquals(503, brokenResp.getStatus(), "前置限流 Redis 故障 → 503");
    }

    @Test
    void filter_multipartWithApiKey_contentLengthOverThreshold413_beforeContainerParsing() throws Exception {
        ApiKeyProperties props = new ApiKeyProperties();
        props.setMultipartMaxRequestBytes(100);
        ApiKeyRequestWrapperFilter filter = new ApiKeyRequestWrapperFilter(props, null, null);

        // 带 X-Api-Key 的 multipart 声明长度超阈值 → 413，不进入后续链（不给容器解析 100MB 的机会）
        MockHttpServletRequest multipart = new MockHttpServletRequest("POST", "/api/file/upload") {
            @Override
            public long getContentLengthLong() {
                return 1000L;
            }
        };
        multipart.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        multipart.setContentType("multipart/form-data; boundary=xyz");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        filter.doFilter(multipart, resp, (req, res) -> chainCalled.set(true));
        assertEquals(413, resp.getStatus(), "multipart 超阈值 413");
        assertFalse(chainCalled.get(), "超阈值不得进入容器解析");

        // 阈值内 multipart：不包装、不读流，正常放行
        MockHttpServletRequest small = new MockHttpServletRequest("POST", "/api/file/upload");
        small.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        small.setContentType("multipart/form-data; boundary=xyz");
        small.setContent("--xyz--".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse smallResp = new MockHttpServletResponse();
        AtomicReference<Boolean> smallWrapped = new AtomicReference<>(true);
        filter.doFilter(small, smallResp, (req, res) -> smallWrapped.set(req instanceof RepeatableReadRequestWrapper));
        assertFalse(smallWrapped.get(), "multipart 不包装");
    }
}
