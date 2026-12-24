package com.ruanzh;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link ErrorCode} 错误码枚举：编码/消息映射及枚举常量完整性。
 */
class ErrorCodeTest {

    @Test
    void commonCodes_haveExpectedValues() {
        assertEquals(200, ErrorCode.SUCCESS.getCode());
        assertEquals("操作成功", ErrorCode.SUCCESS.getMessage());
        assertEquals(400, ErrorCode.BAD_REQUEST.getCode());
        assertEquals(401, ErrorCode.UNAUTHORIZED.getCode());
        assertEquals(403, ErrorCode.FORBIDDEN.getCode());
        assertEquals(404, ErrorCode.NOT_FOUND.getCode());
        assertEquals(409, ErrorCode.CONFLICT.getCode());
        assertEquals(500, ErrorCode.INTERNAL_SERVER_ERROR.getCode());
    }

    @Test
    void businessAndDataCodes_haveExpectedValues() {
        assertEquals(1001, ErrorCode.USER_NOT_EXIST.getCode());
        assertEquals(1002, ErrorCode.USER_EXISTS.getCode());
        assertEquals(1003, ErrorCode.INVALID_PASSWORD.getCode());
        assertEquals(1004, ErrorCode.TOKEN_EXPIRED.getCode());
        assertEquals(1005, ErrorCode.PERMISSION_DENIED.getCode());
        assertEquals(1006, ErrorCode.USER_BLOCKED.getCode());
        assertEquals(2001, ErrorCode.DATA_NOT_FOUND.getCode());
        assertEquals(2002, ErrorCode.DATA_EXISTS.getCode());
        assertEquals(2003, ErrorCode.DATA_INVALID.getCode());
        assertEquals(4009, ErrorCode.REPEAT_REQUEST.getCode());
        assertEquals("重复请求，请勿重复提交", ErrorCode.REPEAT_REQUEST.getMessage());
    }

    @Test
    void allConstants_haveNonNullCodeAndMessage() {
        for (ErrorCode code : ErrorCode.values()) {
            assertNotNull(code.getCode(), code.name());
            assertNotNull(code.getMessage(), code.name());
            assertFalse(code.getMessage().isBlank(), code.name());
            assertEquals(code, ErrorCode.valueOf(code.name()));
        }
        assertEquals(17, ErrorCode.values().length);
    }
}
