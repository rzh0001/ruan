package com.ruanzh.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ClientIpResolver}：只有可信代理才解析转发头；X-Forwarded-For 从右往左取第一个非可信代理地址，
 * 客户端伪造的左侧地址不生效；CIDR / IPv6 匹配。
 */
class ClientIpResolverTest {

    private static final List<String> PROXY = List.of("10.0.0.1");

    private static MockHttpServletRequest request(String remoteAddr) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddr);
        return request;
    }

    @Test
    void untrustedRemoteAddr_ignoresSpoofedForwardedHeaders() {
        MockHttpServletRequest request = request("203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        request.addHeader("X-Real-IP", "5.6.7.8");

        assertEquals("203.0.113.9", ClientIpResolver.resolve(request, PROXY),
                "非可信代理的请求，伪造的 XFF/X-Real-IP 必须被忽略");
    }

    @Test
    void emptyTrustedProxies_ignoresForwardedHeaders() {
        MockHttpServletRequest request = request("203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.2.3.4");

        assertEquals("203.0.113.9", ClientIpResolver.resolve(request, List.of()));
        assertEquals("203.0.113.9", ClientIpResolver.resolve(request, null));
    }

    @Test
    void trustedProxy_usesRightmostUntrustedForwardedForHop() {
        // 攻击者伪造左侧 1.2.3.4；代理在右侧追加真实客户端 198.51.100.7
        MockHttpServletRequest request = request("10.0.0.1");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 198.51.100.7");

        assertEquals("198.51.100.7", ClientIpResolver.resolve(request, PROXY));
    }

    @Test
    void trustedProxy_skipsChainedTrustedProxiesFromRight() {
        MockHttpServletRequest request = request("10.0.0.1");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 203.0.113.5, 10.0.0.2");
        List<String> proxies = List.of("10.0.0.0/8");

        assertEquals("203.0.113.5", ClientIpResolver.resolve(request, proxies));
    }

    @Test
    void trustedProxy_withoutForwardedFor_fallsBackToXRealIpThenRemoteAddr() {
        MockHttpServletRequest withRealIp = request("10.0.0.1");
        withRealIp.addHeader("X-Real-IP", "198.51.100.20");
        assertEquals("198.51.100.20", ClientIpResolver.resolve(withRealIp, PROXY));

        MockHttpServletRequest noHeaders = request("10.0.0.1");
        assertEquals("10.0.0.1", ClientIpResolver.resolve(noHeaders, PROXY));
    }

    @Test
    void trustedProxy_invalidForwardedValuesAreIgnored() {
        MockHttpServletRequest request = request("10.0.0.1");
        request.addHeader("X-Forwarded-For", "not-an-ip, unknown, 198.51.100.30");

        assertEquals("198.51.100.30", ClientIpResolver.resolve(request, PROXY));

        MockHttpServletRequest allBad = request("10.0.0.1");
        allBad.addHeader("X-Forwarded-For", "evil<script>, unknown");
        assertEquals("10.0.0.1", ClientIpResolver.resolve(allBad, PROXY),
                "非法值不得透传，回退 remoteAddr");
    }

    @Test
    void cidrTrustedProxyRange_matchesOnlyWithinNetwork() {
        assertTrue(ClientIpResolver.isTrustedProxy("10.1.2.3", List.of("10.0.0.0/8")));
        assertFalse(ClientIpResolver.isTrustedProxy("11.1.2.3", List.of("10.0.0.0/8")));
        assertTrue(ClientIpResolver.isTrustedProxy("127.0.0.1", List.of("127.0.0.0/8")));
        assertFalse(ClientIpResolver.isTrustedProxy("127.0.0.1", List.of("10.0.0.0/8")));
        // IPv6
        assertTrue(ClientIpResolver.isTrustedProxy("::1", List.of("::1")));
        assertTrue(ClientIpResolver.isTrustedProxy("fd12::5", List.of("fd00::/8")));
        assertFalse(ClientIpResolver.isTrustedProxy("fd12::5", List.of("::1")));
        // 非法规则 / 非法 IP 不会误匹配
        assertFalse(ClientIpResolver.isTrustedProxy("10.0.0.1", List.of("bad/99")));
        assertFalse(ClientIpResolver.isTrustedProxy("not-ip", List.of("10.0.0.0/8")));
    }

    @Test
    void ipv6BracketAndMappedAddressesAreNormalized() {
        MockHttpServletRequest request = request("10.0.0.1");
        request.addHeader("X-Forwarded-For", "[2001:db8::1]");
        assertEquals("2001:db8::1", ClientIpResolver.resolve(request, PROXY));

        assertTrue(ClientIpResolver.isTrustedProxy("::ffff:10.0.0.1", List.of("10.0.0.0/8")));
    }

    @Test
    void ipv4MappedIpv6Address_matchesIpv4CidrRuleAndViceVersa() {
        // 回归：CIDR 分支必须先把 ::ffff:10.0.0.1 归一化为 4 字节，再与 10.0.0.0/8 比较
        assertTrue(ClientIpResolver.isTrustedProxy("::ffff:10.0.0.1", List.of("10.0.0.0/8")));
        assertTrue(ClientIpResolver.isTrustedProxy("::ffff:10.255.0.9", List.of("10.255.0.0/16")));
        assertFalse(ClientIpResolver.isTrustedProxy("::ffff:11.0.0.1", List.of("10.0.0.0/8")));
        // mapped 地址但网段不同：不能误匹配
        assertFalse(ClientIpResolver.isTrustedProxy("::ffff:192.168.1.1", List.of("10.0.0.0/8")));
        // 反向：规则写成 IPv4-mapped CIDR 时也应归一化后比较
        assertTrue(ClientIpResolver.isTrustedProxy("10.0.0.7", List.of("0:0:0:0:0:ffff:10.0.0.0/104")));
        // IPv6 原生地址不受影响
        assertTrue(ClientIpResolver.isTrustedProxy("2001:db8::1", List.of("2001:db8::/32")));
        assertFalse(ClientIpResolver.isTrustedProxy("2001:db9::1", List.of("2001:db8::/32")));
    }

    @Test
    void nullRequest_returnsUnknown() {
        assertEquals("unknown", ClientIpResolver.resolve(null, PROXY));
    }

    @Test
    void sanitizeTrustedProxies_trimsAndDropsBlank() {
        assertEquals(List.of("10.0.0.1", "192.168.0.0/16"),
                ClientIpResolver.sanitizeTrustedProxies(java.util.Arrays.asList("  10.0.0.1 ", "", null, "192.168.0.0/16")));
    }
}
