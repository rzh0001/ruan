package com.ruanzh.web.config;

import com.ruanzh.web.domain.Result;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * GlobalResponseWrapper 全局返回结果包装器
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@RestControllerAdvice
public class GlobalResponseWrapper implements ResponseBodyAdvice<Object> {

    // 使用 Spring Boot 配置的 ObjectMapper（已注册 JavaTimeModule 等），不要用 new ObjectMapper()，
    // 否则 Result.timestamp(LocalDateTime) 无法序列化。
    private final ObjectMapper objectMapper;

    public GlobalResponseWrapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(MethodParameter returnType,
                            @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        // 1. 只对自己包下的生效 避免对如OpenApi等框架造成影响
        String packageName = returnType.getContainingClass().getPackage().getName();
        if (!packageName.startsWith("com.ruanzh")) {
            log.debug("类[{}]不在com.ruanzh包下，跳过包装", packageName);
            return false;
        }

        // 2. Result 也必须进入 beforeBodyWrite，才能把当前 MDC 的 traceId 写进响应体；
        //    beforeBodyWrite 中对已是 Result 的返回值只补 traceId，不再二次包装。
        return true;
    }

    @Override
    public Object beforeBodyWrite(@Nullable Object body,
                                  @NonNull MethodParameter returnType,
                                  @NonNull MediaType selectedContentType,
                                  @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @NonNull ServerHttpRequest request,
                                  @NonNull ServerHttpResponse response) {
        if (body == null) {
            return applyTraceId(Result.success());
        }
        if (body instanceof Result<?> result) {
            return applyTraceId(result);
        }
        // StringHttpMessageConverter 会把返回值强转为 String；直接返回 Result 会触发
        // ClassCastException（health 等返回纯字符串的接口 500）。改为自己序列化成 JSON 字符串，
        // 并把响应 Content-Type 修正为 application/json。
        if (body instanceof String text) {
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            try {
                return objectMapper.writeValueAsString(applyTraceId(Result.success(text)));
            } catch (JacksonException e) {
                log.error("序列化字符串响应失败", e);
                return applyTraceId(Result.success(text));
            }
        }
        return applyTraceId(Result.success(body));
    }

    /** 从当前 MDC 读取 traceId 并写入 Result；非 HTTP 线程没有 traceId 时保持字段为空。 */
    private Result<?> applyTraceId(Result<?> result) {
        String traceId = MDC.get(Result.TRACE_ID_KEY);
        if (traceId != null && !traceId.isBlank()) {
            result.setTraceId(traceId);
        }
        return result;
    }
}