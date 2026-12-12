package com.ruanzh.util;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * {@link IpUtil} 代理头解析、回环地址过滤及请求上下文获取行为。
 */
class IpUtilTest {

    private final IpUtil util = new IpUtil();

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void getIpAddress_nullRequest_returnsUnknown() {
        assertEquals("unknown", util.getIpAddress(null));
    }

    @Test
    void getIpAddress_readsForwardedForHeader() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.5");
        assertEquals("203.0.113.5", util.getIpAddress(request));
    }

    @Test
    void getIpAddress_commaSeparated_usesFirstAddress() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn(" 198.51.100.7 , 203.0.113.5");
        assertEquals("198.51.100.7", util.getIpAddress(request));
    }

    @Test
    void getIpAddress_skipsUnknownAndLoopback_thenFallsBackToNextHeader() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("unknown");
        when(request.getHeader("X-Real-IP")).thenReturn("127.0.0.1");
        when(request.getHeader("Proxy-Client-IP")).thenReturn("198.51.100.9");
        assertEquals("198.51.100.9", util.getIpAddress(request));
    }

    @Test
    void getIpAddress_ipv6LoopbackIsSkipped() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("0:0:0:0:0:0:0:1");
        when(request.getHeader("X-Real-IP")).thenReturn("2001:db8::1");
        assertEquals("2001:db8::1", util.getIpAddress(request));
    }

    @Test
    void getIpAddress_fallsBackToRemoteAddr() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("10.0.0.1");
        assertEquals("10.0.0.1", util.getIpAddress(request));
    }

    @Test
    void getRequest_withoutContext_returnsNull() {
        assertNull(util.getRequest());
        assertEquals("unknown", util.getIp());
    }

    @Test
    void getIp_withRequestContext_readsHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.10");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertEquals("203.0.113.10", util.getIp());
        assertSame(request, util.getRequest());
    }
}
