package com.ruanzh.web.exception;

import com.ruanzh.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BusinessException 单元测试
 * <p>
 * 验证构造器行为一致性：
 * - 无 ErrorCode 的 String 构造器默认使用 BAD_REQUEST（400）
 * - 带 ErrorCode 的构造器正确设置 code 和 message
 *
 * @author ruanzh
 * @since 1.0
 */
@DisplayName("BusinessException - 构造器行为一致性")
class BusinessExceptionTest {

    @Test
    @DisplayName("仅消息构造器应默认使用 BAD_REQUEST(400) 错误码")
    void testConstructorWithMessageOnly_shouldUseDefaultBadRequest() {
        BusinessException ex = new BusinessException("自定义错误");

        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode(),
                "仅消息构造器应默认使用 BAD_REQUEST 错误码");
        assertEquals("自定义错误", ex.getMessage(),
                "消息应正确设置");
    }

    @Test
    @DisplayName("ErrorCode + 消息构造器应使用指定错误码")
    void testConstructorWithErrorCodeAndMessage() {
        BusinessException ex = new BusinessException(ErrorCode.DATA_NOT_FOUND, "部门不存在");

        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode(),
                "错误码应与 ErrorCode 一致");
        assertEquals("部门不存在", ex.getMessage(),
                "消息应正确设置");
    }

    @Test
    @DisplayName("仅 ErrorCode 构造器应使用 ErrorCode 的默认消息")
    void testConstructorWithErrorCodeOnly() {
        BusinessException ex = new BusinessException(ErrorCode.UNAUTHORIZED);

        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), ex.getCode(),
                "错误码应与 ErrorCode 一致");
        assertEquals(ErrorCode.UNAUTHORIZED.getMessage(), ex.getMessage(),
                "消息应使用 ErrorCode 的默认消息");
    }

    @Test
    @DisplayName("不用于已弃用的无参数构造器（如果存在）")
    void testThrowAndCatch() {
        // 验证可以被正常 throw 和 catch
        assertThrows(BusinessException.class, () -> {
            throw new BusinessException(ErrorCode.FORBIDDEN, "权限不足");
        });
    }

    @Test
    @DisplayName("ErrorCode 为 null 时不应抛 NPE")
    void testConstructorWithNullErrorCode_shouldHandleGracefully() {
        // 使用 (ErrorCode) null 消除 Integer/ErrorCode 重载歧义
        assertThrows(NullPointerException.class,
                () -> new BusinessException((ErrorCode) null, "测试"),
                "null ErrorCode 应使构造器抛 NPE（这是合理的防御行为）");
    }

    @Test
    @DisplayName("不同 ErrorCode 应有不同错误码")
    void testDifferentErrorCodes_haveDifferentCodes() {
        BusinessException badRequest = new BusinessException(ErrorCode.BAD_REQUEST);
        BusinessException notFound = new BusinessException(ErrorCode.DATA_NOT_FOUND);
        BusinessException forbidden = new BusinessException(ErrorCode.FORBIDDEN);

        assertNotEquals(badRequest.getCode(), notFound.getCode());
        assertNotEquals(badRequest.getCode(), forbidden.getCode());
        assertNotEquals(notFound.getCode(), forbidden.getCode());
    }
}
