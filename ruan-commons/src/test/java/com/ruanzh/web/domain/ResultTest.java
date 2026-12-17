package com.ruanzh.web.domain;

import com.ruanzh.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Result} 统一返回封装的静态工厂与数据类行为测试。
 */
class ResultTest {

    @Test
    void traceIdKey_isStableContractConstant() {
        assertEquals("traceId", Result.TRACE_ID_KEY);
    }

    @Test
    void success_withoutData() {
        Result<String> result = Result.success();
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertNull(result.getData());
        assertNotNull(result.getTimestamp());
    }

    @Test
    void success_withData() {
        Result<String> result = Result.success("payload");
        assertEquals(ErrorCode.SUCCESS.getCode(), result.getCode());
        assertEquals("payload", result.getData());
    }

    @Test
    void success_withCustomMessage() {
        Result<Integer> result = Result.success("已保存", 42);
        assertEquals(200, result.getCode());
        assertEquals("已保存", result.getMessage());
        assertEquals(42, result.getData());
    }

    @Test
    void error_defaultAndCustomMessage() {
        Result<Object> defaultError = Result.error();
        assertEquals(500, defaultError.getCode());
        assertEquals(ErrorCode.INTERNAL_SERVER_ERROR.getMessage(), defaultError.getMessage());

        Result<Object> customError = Result.error("自定义错误");
        assertEquals(500, customError.getCode());
        assertEquals("自定义错误", customError.getMessage());
        assertNull(customError.getData());
    }

    @Test
    void error_withCodeAndMessage() {
        Result<Object> result = Result.error(1001, "用户不存在");
        assertEquals(1001, result.getCode());
        assertEquals("用户不存在", result.getMessage());
    }

    @Test
    void error_withErrorCode() {
        Result<Object> result = Result.error(ErrorCode.DATA_NOT_FOUND);
        assertEquals(2001, result.getCode());
        assertEquals("数据不存在", result.getMessage());
    }

    @Test
    void dataClass_gettersSettersEqualsHashCode() {
        LocalDateTime now = LocalDateTime.now();
        Result<String> a = new Result<>(200, "ok", "data", now, null);
        Result<String> b = new Result<>();
        b.setCode(200);
        b.setMessage("ok");
        b.setData("data");
        b.setTimestamp(now);
        b.setTraceId("trace-1");
        a.setTraceId("trace-1");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertTrue(a.toString().contains("ok"));

        Result<String> c = new Result<>(400, "bad", null, now, null);
        assertNotEquals(a, c);
    }
}
