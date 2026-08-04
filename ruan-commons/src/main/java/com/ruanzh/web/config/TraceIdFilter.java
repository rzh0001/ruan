package com.ruanzh.web.config;
import java.util.UUID;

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

    /** MDC 键名，与 Result.TRACE_ID_KEY 保持一致 */
    public static final String TRACE_ID_KEY = "traceId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            // 尝试复用请求头中上游传入的 traceId（网关透传场景）
            String traceId = request.getHeader(TRACE_ID_HEADER);
            if (traceId == null || traceId.isBlank()) {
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
}
