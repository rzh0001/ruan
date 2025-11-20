package com.ruanzh.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * IPUtil
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
public class IpUtil {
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
     * 获取IP地址详细实现
     */
    public String getIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        String[] headers = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP",
                "HTTP_X_FORWARDED_FOR"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // 处理多个IP的情况
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                if (!"127.0.0.1".equals(ip) && !"0:0:0:0:0:0:0:1".equals(ip)) {
                    return ip;
                }
            }
        }

        return request.getRemoteAddr();
    }
}
