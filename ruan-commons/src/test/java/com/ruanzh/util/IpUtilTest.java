package com.ruanzh.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * {@link IpUtil}：默认不信任任何转发头（只看 remoteAddr）；仅配置可信代理时才解析 X-Forwarded-For。
 */
class IpUtilTest {

    /** 无参构造（未配置可信代理）：转发头一律忽略。 */
    private final IpUtil util = new IpUtil();

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static MockHttpServletRequest request(String remoteAddr) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddr);
        return request;
    }

    @Test
    void getIpAddress_nullRequest_returnsUnknown() {
        assertEquals("unknown", util.getIpAddress(null));
    }

    @Test
    void getIpAddress_untrusted_ignoresForwardedForAndUsesRemoteAddr() {
        MockHttpServletRequest request = request("203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        request.addHeader("X-Real-IP", "5.6.7.8");

        assertEquals("203.0.113.9", util.getIpAddress(request), "未配置可信代理时伪造转发头必须无效");
    }

    @Test
    void getIpAddress_trustedProxy_parsesForwardedForFromRight() {
        IpUtil proxyAware = new IpUtil(List.of("10.0.0.1"));
        MockHttpServletRequest request = request("10.0.0.1");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 198.51.100.7");

        assertEquals("198.51.100.7", proxyAware.getIpAddress(request),
                "可信代理才解析 XFF，且取右侧真实客户端（忽略攻击者伪造的左侧值）");
    }

    @Test
    void getIpAddress_trustedProxyCidr_parsesForwardedFor() {
        IpUtil proxyAware = new IpUtil(List.of("10.0.0.0/8"));
        MockHttpServletRequest request = request("10.1.2.3");
        request.addHeader("X-Forwarded-For", "203.0.113.5");

        assertEquals("203.0.113.5", proxyAware.getIpAddress(request));
    }

    @Test
    void getIpAddress_trustedProxyWithoutHeader_usesRemoteAddr() {
        IpUtil proxyAware = new IpUtil(List.of("10.0.0.1"));
        assertEquals("10.0.0.1", proxyAware.getIpAddress(request("10.0.0.1")));
    }

    @Test
    void getRequest_withoutContext_returnsNull() {
        assertNull(util.getRequest());
        assertEquals("unknown", util.getIp());
    }

    @Test
    void getIp_withRequestContext_usesRemoteAddrWhenUntrusted() {
        MockHttpServletRequest request = request("203.0.113.10");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertEquals("203.0.113.10", util.getIp());
        assertSame(request, util.getRequest());
    }
}
