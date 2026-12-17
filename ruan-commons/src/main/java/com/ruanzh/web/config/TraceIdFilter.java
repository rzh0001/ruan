package com.ruanzh.web.config;
import java.util.UUID;

import com.ruanzh.web.domain.Result;
import java.util.regex.Pattern;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 请求链路追踪过滤器
 * <p>
 * 为每个 HTTP 请求生成一个全局唯一的 traceId，注入 SLF4J MDC，
 * 使得同一请求的所有日志自动携带 traceId，便于链路追踪和问题排查。
 * </p>
 * <p>
 * traceId 同时写入响应头 {@code X-Trace-Id}，前端在报错时可附带此 ID 供后端定位。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    /** 响应头名称 */
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    /** MDC 键名，统一复用 Result 中的契约常量。 */
    public static final String TRACE_ID_KEY = Result.TRACE_ID_KEY;

    private static final Pattern HEX_32 = Pattern.compile("[0-9a-fA-F]{32}");
    private static final Pattern SAFE_CHARACTERS = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            // 尝试复用请求头中上游传入的 traceId（网关透传场景）
            String traceId = request.getHeader(TRACE_ID_HEADER);
            if (!isValidUpstreamTraceId(traceId)) {
                traceId = UUID.randomUUID().toString().replace("-", "");
            }

            MDC.put(TRACE_ID_KEY, traceId);
            response.setHeader(TRACE_ID_HEADER, traceId);

            if (log.isDebugEnabled()) {
                log.debug("[TraceId] {} {} - traceId={}", request.getMethod(), request.getRequestURI(), traceId);
            }

            chain.doFilter(request, response);
        } finally {
            MDC.remove(TRACE_ID_KEY);
        }
    }

    /** 上游 traceId 只接受 32 位十六进制或有界白名单，防止控制字符/超长值污染日志。 */
    private boolean isValidUpstreamTraceId(String traceId) {
        if (traceId == null || traceId.isEmpty() || traceId.length() > 64) {
            return false;
        }
        if (HEX_32.matcher(traceId).matches()) {
            return true;
        }
        return SAFE_CHARACTERS.matcher(traceId).matches();
    }
}
