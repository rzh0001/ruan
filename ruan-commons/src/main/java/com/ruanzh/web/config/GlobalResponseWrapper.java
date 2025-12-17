package com.ruanzh.web.config;

import com.ruanzh.web.domain.Result;
import lombok.extern.slf4j.Slf4j;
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
 * 已禁用 - 改为在Controller中直接返回Result<T>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
// @RestControllerAdvice  // 禁用全局响应包装器
public class GlobalResponseWrapper implements ResponseBodyAdvice<Object> {
    @Override
    public boolean supports(MethodParameter returnType,
                            @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        //  只对我自己的包下的生效, 避免对如OpenApi等框架造成影响
        String packageName = returnType.getContainingClass().getPackage().getName();
        if (!packageName.startsWith("com.ruanzh")) {
            log.debug("类[{}]不在com.ruanzh包下，跳过包装", packageName);
            return false;
        }

        // 2. 排除已经是 Result 类型的返回
        return !returnType.getParameterType().equals(Result.class);
    }

    @Override
    public Object beforeBodyWrite(@Nullable Object body,
                                  @NonNull MethodParameter returnType,
                                  @NonNull MediaType selectedContentType,
                                  @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @NonNull ServerHttpRequest request,
                                  @NonNull ServerHttpResponse response) {
        if (body == null) {
            return Result.success();
        }
        if (body instanceof Result) {
            return body;
        }
        return Result.success(body);
    }
}
