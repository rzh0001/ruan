package com.ruanzh.auth.apikey;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.FormContentFilter;

import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 小项 3：PUT/PATCH/DELETE 的 {@code application/x-www-form-urlencoded} 请求经 Spring
 * {@code FormContentFilter}（默认启用，order -9900）二次包装时参数<b>不重复</b>。
 *
 * <p>链路：{@link ApiKeyRequestWrapperFilter}(-15000) 先包成 {@link RepeatableReadRequestWrapper}，
 * 随后 {@code FormContentFilter} 解析 body 并包成 {@code FormContentRequestWrapper}（合并
 * super.getParameterValues() + 解析的 body）。若本包装也解析 body，同一 body 会被合并两次 →
 * 参数重复。修复：本包装对 PUT/PATCH/DELETE 只解析 query，body 交给 FormContentFilter；
 * 最终 query 在前、body 在后、各一份。</p>
 */
class RepeatableReadAndFilterFormPutTest {

    private static MockHttpServletRequest put(String method) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api/sys/apikey/1/scopes");
        request.setQueryString("a=q1&q=only-query");
        request.setContentType("application/x-www-form-urlencoded;charset=UTF-8");
        request.setContent("a=body1&b=2&b=3".getBytes(StandardCharsets.UTF_8));
        return request;
    }

    @FunctionalInterface
    interface ReqAssertion {
        void accept(HttpServletRequest request) throws IOException;
    }

    /** 驱动 ApiKeyRequestWrapperFilter(-15000) → FormContentFilter(-9900) 的真实链路，返回 FormContentFilter 之后看到的 request。 */
    private static MockHttpServletRequest throughFilterChain(String method, ReqAssertion assertInside) throws Exception {
        MockHttpServletRequest original = put(method);
        AtomicReference<jakarta.servlet.http.HttpServletRequest> afterFormFilter = new AtomicReference<>();
        ApiKeyRequestWrapperFilter wrapperFilter = new ApiKeyRequestWrapperFilter(new ApiKeyProperties(), null, null) {
            // 简化：直接以 maxBody 包装（无 X-Api-Key 时 shouldNotFilter 会跳过，测试直接调用包装 + FormContentFilter）
        };
        // 1) 我们的包装（与生产 ApiKeyRequestWrapperFilter 同一类，X-Api-Key 触发包装）
        original.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        wrapperFilter.doFilter(original, new MockHttpServletResponse(), (wrappedServletReq, wrappedResp) -> {
            HttpServletRequest wrappedReq = (HttpServletRequest) wrappedServletReq;
            assertTrue(wrappedReq instanceof RepeatableReadRequestWrapper, "先经我们的包装");
            // 2) Spring FormContentFilter 再包一层（生产按 order -9900 自动生效）
            new FormContentFilter().doFilter(wrappedReq, wrappedResp, (formServletReq, formResp) -> {
                HttpServletRequest formReq = (HttpServletRequest) formServletReq;
                afterFormFilter.set(formReq);
                if (assertInside != null) {
                    assertInside.accept(formReq);
                }
            });
        });
        // 返回的是 FormContentFilter 之后的 request（可能是 FormContentRequestWrapper），测试断言已在链内完成
        return null;
    }

    @Test
    void putFormUrlEncoded_throughFormContentFilter_parametersNotDuplicated() throws Exception {
        throughFilterChain("PUT", req -> {
            // 修复前：a=[q1, body1, body1]（body 被两边各合并一次）；修复后：a=[q1, body1]
            assertArrayEquals(new String[]{"q1", "body1"}, req.getParameterValues("a"),
                    "PUT urlencoded 经 FormContentFilter 后同名参数不得重复: " + Arrays.toString(req.getParameterValues("a")));
            assertArrayEquals(new String[]{"2", "3"}, req.getParameterValues("b"),
                    "仅 body 的多值参数保持 [2, 3] 不重复");
            assertEquals("q1", req.getParameter("a"), "getParameter 取合并后第一个（query 在前）");
            assertEquals("only-query", req.getParameter("q"), "仅 query 参数保留");
            // body 仍完整可读（可重放）
            assertEquals("a=body1&b=2&b=3", new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        });
    }

    @Test
    void patchAndDeleteFormUrlEncoded_throughFormContentFilter_parametersNotDuplicated() throws Exception {
        for (String method : new String[]{"PATCH", "DELETE"}) {
            throughFilterChain(method, req -> {
                assertArrayEquals(new String[]{"q1", "body1"}, req.getParameterValues("a"),
                        method + " urlencoded 参数不得重复");
                assertArrayEquals(new String[]{"2", "3"}, req.getParameterValues("b"),
                        method + " 仅 body 多值参数不得重复");
            });
        }
    }

    /**
     * POST urlencoded 不受 FormContentFilter 影响（它只处理 PUT/PATCH/DELETE）：
     * 本包装照旧解析 query+body（query 在前、body 在后），多值正确、无重复。
     */
    @Test
    void postFormUrlEncoded_notAffectedByFormContentFilter_singleMerge() throws Exception {
        MockHttpServletRequest original = new MockHttpServletRequest("POST", "/api/x");
        original.addHeader(ApiKeyAuth.HEADER_API_KEY, "pk_12345678");
        original.setQueryString("a=q1&q=only-query");
        original.setContentType("application/x-www-form-urlencoded;charset=UTF-8");
        original.setContent("a=body1&b=2&b=3".getBytes(StandardCharsets.UTF_8));
        AtomicReference<jakarta.servlet.http.HttpServletRequest> seen = new AtomicReference<>();
        new ApiKeyRequestWrapperFilter(new ApiKeyProperties(), null, null)
                .doFilter(original, new MockHttpServletResponse(), (wrapped, resp) -> {
                    new FormContentFilter().doFilter(wrapped, resp, (formReq, formResp) ->
                            seen.set((HttpServletRequest) formReq));
                });
        HttpServletRequest req = seen.get();
        assertArrayEquals(new String[]{"q1", "body1"}, req.getParameterValues("a"),
                "POST：query + body 各一份，无重复");
        assertArrayEquals(new String[]{"2", "3"}, req.getParameterValues("b"));
    }
}
