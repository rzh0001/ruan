package com.ruanzh.web.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.ruanzh.web.domain.Result;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 上游 traceId 白名单校验与 MDC 清理测试。 */
class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @BeforeEach
    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void acceptsSafeUpstreamTraceId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TraceIdFilter.TRACE_ID_HEADER, "gateway.abc-123_01");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertDoesNotThrow(() -> filter.doFilter(request, response, captureMdcChain()));

        assertEquals("gateway.abc-123_01", response.getHeader(TraceIdFilter.TRACE_ID_HEADER));
        assertNull(MDC.get(Result.TRACE_ID_KEY));
    }

    @Test
    void regeneratesInvalidUpstreamTraceId() throws Exception {
        for (String invalid : new String[]{"a".repeat(65), "bad\nvalue", "bad value", "bad;value"}) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader(TraceIdFilter.TRACE_ID_HEADER, invalid);
            MockHttpServletResponse response = new MockHttpServletResponse();

            assertDoesNotThrow(() -> filter.doFilter(request, response, captureMdcChain()));

            String traceId = response.getHeader(TraceIdFilter.TRACE_ID_HEADER);
            assertTrue(traceId.matches("[0-9a-f]{32}"));
            assertNotEquals(invalid, traceId);
        }
    }

    private FilterChain captureMdcChain() {
        return (request, response) -> {
            String traceId = MDC.get(Result.TRACE_ID_KEY);
            assertTrue(traceId != null && !traceId.isBlank());
            assertFalse(traceId.contains("\n"));
            assertTrue(traceId.length() <= 64);
        };
    }
}
