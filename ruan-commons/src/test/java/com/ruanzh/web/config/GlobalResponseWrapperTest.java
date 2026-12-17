package com.ruanzh.web.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;

import tools.jackson.databind.ObjectMapper;

/** 全局响应包装器把当前链路 traceId 写入响应体的契约。 */
@ExtendWith(MockitoExtension.class)
class GlobalResponseWrapperTest {

    @Mock
    private MethodParameter returnType;

    @Mock
    private MethodParameter outside;

    @Mock
    private HttpMessageConverter<?> converter;

    @Mock
    private ServerHttpRequest request;

    @Mock
    private ServerHttpResponse response;

    private GlobalResponseWrapper wrapper;

    @BeforeEach
    void setUp() {
        MDC.clear();
        wrapper = new GlobalResponseWrapper(new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void supports_onlyWrapsProjectPackages() throws Exception {
        assertTrue(wrapper.supports(new MethodParameter(WrapperSample.class.getMethod("result"), -1), converterClass()));
        doReturn(java.util.HashMap.class).when(outside).getContainingClass();
        assertFalse(wrapper.supports(outside, converterClass()));
    }

    @Test
    void beforeBodyWrite_wrapsStringNullAndRawObject() throws Exception {
        MDC.put(Result.TRACE_ID_KEY, "trace-wrap");
        when(response.getHeaders()).thenReturn(new org.springframework.http.HttpHeaders());
        Object stringBody = wrapper.beforeBodyWrite("plain", new MethodParameter(WrapperSample.class.getMethod("string"), -1),
                org.springframework.http.MediaType.TEXT_PLAIN, converterClass(), request, response);
        assertTrue(stringBody instanceof String);
        com.jayway.jsonpath.DocumentContext parsed = com.jayway.jsonpath.JsonPath.parse((String) stringBody);
        assertEquals("plain", parsed.read("$.data"));
        assertEquals("trace-wrap", parsed.read("$.traceId"));
        assertEquals(org.springframework.http.MediaType.APPLICATION_JSON, response.getHeaders().getContentType());

        Result<?> nullBody = (Result<?>) wrapper.beforeBodyWrite(null,
                new MethodParameter(WrapperSample.class.getMethod("result"), -1),
                org.springframework.http.MediaType.APPLICATION_JSON, converterClass(), request, response);
        assertNull(nullBody.getData());
        assertEquals("trace-wrap", nullBody.getTraceId());

        Result<?> rawBody = (Result<?>) wrapper.beforeBodyWrite(new Object(),
                new MethodParameter(WrapperSample.class.getMethod("result"), -1),
                org.springframework.http.MediaType.APPLICATION_JSON, converterClass(), request, response);
        assertNotNull(rawBody.getData());
        assertEquals("trace-wrap", rawBody.getTraceId());
    }

    @Test
    void beforeBodyWrite_injectsTraceIdIntoExistingResult() {
        MDC.put(Result.TRACE_ID_KEY, "trace-123");
        Result<String> body = Result.success("payload");

        Object wrapped = wrapper.beforeBodyWrite(body, returnType, org.springframework.http.MediaType.APPLICATION_JSON,
                converterClass(), request, response);

        assertSame(body, wrapped);
        assertEquals("trace-123", body.getTraceId());
    }

    @Test
    void beforeBodyWrite_withoutTraceIdKeepsResultUsable() {
        Object wrapped = wrapper.beforeBodyWrite(Result.success("payload"), returnType,
                org.springframework.http.MediaType.APPLICATION_JSON, converterClass(), request, response);

        assertInstanceOf(Result.class, wrapped);
        assertNull(((Result<?>) wrapped).getTraceId());
    }

    public static class WrapperSample {
        public Result<String> result() {
            return null;
        }

        public String string() {
            return "";
        }
    }


    @SuppressWarnings("unchecked")
    private Class<? extends HttpMessageConverter<?>> converterClass() {
        return (Class<? extends HttpMessageConverter<?>>) converter.getClass();
    }
}
