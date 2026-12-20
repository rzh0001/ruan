package com.ruanzh.util;

import com.ruanzh.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/**
 * IPUtil
 *
 * <p>客户端 IP 解析规则见 {@link ClientIpResolver}：只有 {@code remoteAddr} 命中配置的
 * 可信代理（{@code app.security.trusted-proxies}）时才解析 {@code X-Forwarded-For}/{@code X-Real-IP}，
 * 否则一律返回 {@code request.getRemoteAddr()}，避免伪造转发头绕过 IP 限流或污染日志。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class IpUtil {

    /** 可信代理列表（精确 IP 或 CIDR）。为空表示不信任任何转发头。 */
    private final List<String> trustedProxies;

    /** 兼容无参构造（单元测试/无配置场景）：不信任任何转发头，仅用 remoteAddr。 */
    public IpUtil() {
        this.trustedProxies = List.of();
    }

    @Autowired
    public IpUtil(AppProperties appProperties) {
        this.trustedProxies = appProperties == null || appProperties.getSecurity() == null
                ? List.of()
                : ClientIpResolver.sanitizeTrustedProxies(appProperties.getSecurity().getTrustedProxies());
    }

    /** 供测试显式指定可信代理。 */
    public IpUtil(List<String> trustedProxies) {
        this.trustedProxies = trustedProxies == null ? List.of() : List.copyOf(trustedProxies);
    }

    /**
     * 获取请求IP地址
     */
    public String getIp() {
        HttpServletRequest request = getRequest();
        return getIpAddress(request);
    }

    /**
     * 获取HttpServletRequest
     */
    public HttpServletRequest getRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        return attributes.getRequest();
    }

    /**
     * 获取IP地址详细实现（仅可信代理才解析转发头，详见 {@link ClientIpResolver}）。
     */
    public String getIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        return ClientIpResolver.resolve(request, trustedProxies);
    }
}
