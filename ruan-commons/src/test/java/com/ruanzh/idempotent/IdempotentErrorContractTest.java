package com.ruanzh.idempotent;

import com.ruanzh.ErrorCode;
import com.ruanzh.web.config.GlobalExceptionHandler;
import com.ruanzh.web.domain.Result;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 防重复提交异常经 {@link GlobalExceptionHandler} 的 HTTP 语义：
 * <ul>
 *     <li>重复请求：{@code ErrorCode.REPEAT_REQUEST(4009)} → 既有约定「HTTP 200 + body code 4009」，
 *         前端按 {@code Result.code} 提示「重复请求，请勿重复提交」；</li>
 *     <li>Redis 故障/序列化失败 fail-closed：{@code BusinessException(503)} → HTTP 503（与认证拦截器
 *         的 503 依赖不可用语义统一，见 GlobalExceptionHandler 对 code==503 的特判）。</li>
 * </ul>
 */
class IdempotentErrorContractTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void repeatRequest_mapsToHttp200WithBodyCode4009() {
        ResponseEntity<Result<Object>> response = handler.handleBusinessException(
                new BusinessException(ErrorCode.REPEAT_REQUEST), null);
        assertEquals(200, response.getStatusCode().value(),
                "非 503 业务码保持 HTTP 200 + body code 约定，不改变前端既有错误处理");
        assertEquals(4009, response.getBody().getCode());
        assertEquals("重复请求，请勿重复提交", response.getBody().getMessage());
    }

    @Test
    void repeatRequest_customMessage_isPreserved() {
        ResponseEntity<Result<Object>> response = handler.handleBusinessException(
                new BusinessException(ErrorCode.REPEAT_REQUEST, "请勿重复提交订单"), null);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(4009, response.getBody().getCode());
        assertEquals("请勿重复提交订单", response.getBody().getMessage());
    }

    @Test
    void failClosedServiceUnavailable_mapsToHttp503() {
        ResponseEntity<Result<Object>> response = handler.handleBusinessException(
                new BusinessException(503, IdempotentAspect.SERVICE_UNAVAILABLE_MESSAGE), null);
        assertEquals(503, response.getStatusCode().value(), "依赖不可用 fail-closed 必须 HTTP 503");
        assertEquals(503, response.getBody().getCode());
        assertEquals("防重复提交服务不可用", response.getBody().getMessage());
    }
}
