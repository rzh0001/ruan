package com.ruanzh.web.exception;

import com.ruanzh.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link BusinessException} 各构造方法的错误码与消息行为。
 */
class BusinessExceptionTest {

    @Test
    void fromErrorCode_usesEnumMessageAndCode() {
        BusinessException ex = new BusinessException(ErrorCode.DATA_NOT_FOUND);
        assertEquals(2001, ex.getCode());
        assertEquals("数据不存在", ex.getMessage());
    }

    @Test
    void fromErrorCodeAndCustomMessage_overridesMessage() {
        BusinessException ex = new BusinessException(ErrorCode.DATA_NOT_FOUND, "部门ID=42 不存在");
        assertEquals(2001, ex.getCode());
        assertEquals("部门ID=42 不存在", ex.getMessage());
    }

    @Test
    void fromCodeAndMessage() {
        BusinessException ex = new BusinessException(422, "语义错误");
        assertEquals(422, ex.getCode());
        assertEquals("语义错误", ex.getMessage());
    }

    @Test
    void fromFormatString_formatsPlaceholdersAndDefaultsToBadRequest() {
        BusinessException ex = new BusinessException("用户 {} 无权限操作 {}", "alice", "订单");
        assertEquals(400, ex.getCode());
        assertEquals("用户 alice 无权限操作 订单", ex.getMessage());

        BusinessException noArgs = new BusinessException("参数错误");
        assertEquals("参数错误", noArgs.getMessage());
    }
}
