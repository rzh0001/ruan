package com.ruanzh.util;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 客户端 IP 解析：仅当直连对端（{@code request.getRemoteAddr()}）是「可信代理」时才解析转发头。
 *
 * <p><b>为什么不能直接信任 X-Forwarded-For：</b>该头由客户端任意伪造。若业务（例如邮箱验证码
 * 单 IP 限流）直接用它做键，攻击者每次换一个伪造 IP 就能绕过限流。正确做法：</p>
 * <ol>
 *   <li>若 {@code remoteAddr} 不在可信代理列表内 → 忽略所有转发头，直接返回 {@code remoteAddr}
 *       （客户端伪造的 XFF/X-Real-IP 一律无效）；</li>
 *   <li>若 {@code remoteAddr} 是可信代理 → 解析 {@code X-Forwarded-For}（逗号分隔），
 *       <b>从右往左</b>找第一个「非可信代理」地址作为真实客户端（代理在右侧追加真实对端，
 *       左侧可能含客户端伪造值）；全是可信代理或缺失时再看 {@code X-Real-IP}；</li>
 *   <li>非法/空/unknown 地址一律忽略，最终回退 {@code remoteAddr}。</li>
 * </ol>
 */
public final class ClientIpResolver {

    /** 未识别到 IP 时的返回值。 */
    public static final String UNKNOWN = "unknown";

    /** 仅允许 IP 字面量字符（IPv4/IPv6），避免把任意字符串（含注入字符）当 IP；也避免触发 DNS 解析。 */
    private static final Pattern IP_LITERAL_ALLOWED = Pattern.compile("^[0-9a-fA-F:.]+$");

    private ClientIpResolver() {
    }

    /**
     * 解析客户端 IP。
     *
     * @param request        当前请求
     * @param trustedProxies 可信代理配置（支持精确 IP 或 CIDR，如 {@code 10.0.0.0/8}、{@code 127.0.0.1}）
     * @return 客户端 IP；无法解析为 {@code unknown}
     */
    public static String resolve(HttpServletRequest request, Collection<String> trustedProxies) {
        if (request == null) {
            return UNKNOWN;
        }
        String remoteAddr = normalize(request.getRemoteAddr());
        if (UNKNOWN.equals(remoteAddr)) {
            return UNKNOWN;
        }
        if (trustedProxies == null || trustedProxies.isEmpty() || !isTrustedProxy(remoteAddr, trustedProxies)) {
            // 非可信代理：忽略所有可伪造的转发头，业务只信 TCP 对端地址
            return remoteAddr;
        }
        String forwarded = resolveFromForwardedFor(request.getHeader("X-Forwarded-For"), trustedProxies);
        if (forwarded != null) {
            return forwarded;
        }
        String realIp = normalize(request.getHeader("X-Real-IP"));
        if (!UNKNOWN.equals(realIp) && !isTrustedProxy(realIp, trustedProxies)) {
            return realIp;
        }
        return remoteAddr;
    }

    /**
     * 从 X-Forwarded-For 右侧向左解析：跳过空值/unknown/非法值以及可信代理跳点，
     * 返回第一个非可信代理地址。
     *
     * @return 解析出的客户端 IP；无法解析返回 null
     */
    static String resolveFromForwardedFor(String headerValue, Collection<String> trustedProxies) {
        if (headerValue == null || headerValue.isBlank()) {
            return null;
        }
        String[] hops = headerValue.split(",");
        for (int i = hops.length - 1; i >= 0; i--) {
            String candidate = normalize(hops[i]);
            if (UNKNOWN.equals(candidate)) {
                continue;
            }
            if (!isTrustedProxy(candidate, trustedProxies)) {
                return candidate;
            }
        }
        return null;
    }

    /** 规整：trim、去方括号（IPv6 字面量常见 {@code [::1]}）、校验为合法 IP 字面量；否则返回 unknown。 */
    static String normalize(String raw) {
        if (raw == null) {
            return UNKNOWN;
        }
        String value = raw.trim();
        if (value.startsWith("[") && value.endsWith("]") && value.length() > 2) {
            value = value.substring(1, value.length() - 1);
        }
        if (value.isEmpty() || UNKNOWN.equalsIgnoreCase(value)) {
            return UNKNOWN;
        }
        // 只有 IP 允许的字符才尝试解析，避免触发主机名 DNS 查询
        if (value.length() > 64 || !IP_LITERAL_ALLOWED.matcher(value).matches()) {
            return UNKNOWN;
        }
        return parseIp(value) == null ? UNKNOWN : value;
    }

    /**
     * 判断给定 IP 是否命中可信代理配置（精确匹配或 CIDR 网段匹配）。
     */
    public static boolean isTrustedProxy(String ip, Collection<String> trustedProxies) {
        if (ip == null || trustedProxies == null || trustedProxies.isEmpty()) {
            return false;
        }
        byte[] address = parseIp(ip.trim());
        if (address == null) {
            return false;
        }
        for (String entry : trustedProxies) {
            if (entry == null) {
                continue;
            }
            String rule = entry.trim();
            if (rule.isEmpty()) {
                continue;
            }
            if (matchesRule(address, rule)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesRule(byte[] address, String rule) {
        int slash = rule.indexOf('/');
        if (slash < 0) {
            byte[] exact = parseIp(stripBrackets(rule));
            return exact != null && sameAddress(exact, address);
        }
        String networkPart = stripBrackets(rule.substring(0, slash).trim());
        byte[] network = parseIp(networkPart);
        if (network == null) {
            return false;
        }
        int prefix;
        try {
            prefix = Integer.parseInt(rule.substring(slash + 1).trim());
        } catch (NumberFormatException e) {
            return false;
        }
        // IPv4-mapped IPv6（::ffff:a.b.c.d）统一归一化为 4 字节再与 IPv4 网段比较，
        // 避免 16 字节 mapped 地址与 4 字节 IPv4 network 的 length 不一致导致永远不匹配。
        byte[] comparableAddress = toComparable(address);
        byte[] comparableNetwork = toComparable(network);
        // prefix 合法性按规则原文的 IPv6/IPv4 位数上限校验（规则可能写成 ::ffff:a.b.c.d/104 这种完整 128 位前缀）
        int ruleMaxBits = ruleRawBitLength(networkPart, network);
        if (prefix < 0 || prefix > ruleMaxBits) {
            return false;
        }
        if (networkPart.indexOf(':') >= 0 && comparableNetwork.length == 4) {
            // 规则形如 ::ffff:a.b.c.d/n（书写为 IPv6 冒号格式，JDK 解析为 4 字节）：
            // 前 96 位是映射前缀，换算为 IPv4 的 (n - 96) 位
            prefix = Math.max(0, prefix - 96);
        }
        if (comparableAddress.length != comparableNetwork.length
                || prefix > comparableNetwork.length * 8) {
            return false;
        }
        return prefixMatches(comparableAddress, comparableNetwork, prefix);
    }

    /** 规则网段的 IPv6 前缀位上限（含 mapped 写法按 128 位计，IPv4 按 32 位计）。 */
    private static int ruleRawBitLength(String networkPart, byte[] parsedNetwork) {
        if (parsedNetwork.length == 16) {
            return 128;
        }
        // mapped 地址在 JDK 中被解析为 Inet4Address（4 字节），但书写形式是 IPv6 冒号格式时按 128 位规则校验
        return networkPart.indexOf(':') >= 0 ? 128 : 32;
    }

    private static boolean prefixMatches(byte[] a, byte[] b, int prefixBits) {
        int fullBytes = prefixBits / 8;
        int remainingBits = prefixBits % 8;
        for (int i = 0; i < fullBytes; i++) {
            if (a[i] != b[i]) {
                return false;
            }
        }
        if (remainingBits == 0) {
            return true;
        }
        int mask = (0xFF << (8 - remainingBits)) & 0xFF;
        return (a[fullBytes] & mask) == (b[fullBytes] & mask);
    }

    private static boolean sameAddress(byte[] a, byte[] b) {
        byte[] left = toComparable(a);
        byte[] right = toComparable(b);
        if (left.length != right.length) {
            return false;
        }
        for (int i = 0; i < left.length; i++) {
            if (left[i] != right[i]) {
                return false;
            }
        }
        return true;
    }

    /** 把 IPv4-mapped IPv6（::ffff:a.b.c.d）归一化为 4 字节，保证与 IPv4 规则/地址可比较。 */
    private static byte[] toComparable(byte[] address) {
        if (address.length == 16) {
            boolean mapped = true;
            for (int i = 0; i < 10; i++) {
                if (address[i] != 0) {
                    mapped = false;
                    break;
                }
            }
            if (mapped && address[10] == (byte) 0xFF && address[11] == (byte) 0xFF) {
                byte[] v4 = new byte[4];
                System.arraycopy(address, 12, v4, 0, 4);
                return v4;
            }
        }
        return address;
    }

    private static String stripBrackets(String value) {
        if (value != null && value.startsWith("[") && value.endsWith("]") && value.length() > 2) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    /**
     * 把 IP 字面量解析为地址字节；非字面量或非法返回 null（不触发 DNS 解析）。
     */
    static byte[] parseIp(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > 64 || !IP_LITERAL_ALLOWED.matcher(trimmed).matches()) {
            return null;
        }
        // InetAddress.getByName 对 IP 字面量只做解析不做 DNS（含 IPv4 数字分段格式）
        try {
            InetAddress address = InetAddress.getByName(trimmed);
            return address.getAddress();
        } catch (UnknownHostException e) {
            return null;
        }
    }

    /** 供配置层规整：去掉空白项与非法项，保留原顺序。 */
    public static List<String> sanitizeTrustedProxies(Collection<String> trustedProxies) {
        List<String> result = new ArrayList<>();
        if (trustedProxies == null) {
            return result;
        }
        for (String entry : trustedProxies) {
            if (entry == null) {
                continue;
            }
            String trimmed = entry.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
