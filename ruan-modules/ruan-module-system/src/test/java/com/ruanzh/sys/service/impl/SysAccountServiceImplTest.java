package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysAccountServiceImpl 单元测试
 * <p>
 * 验证 RuntimeException → BusinessException 替换正确性
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysAccountServiceImpl - BusinessException 替换验证")
class SysAccountServiceImplTest {

    @InjectMocks
    private SysAccountServiceImpl sysAccountService;

    @Test
    @DisplayName("deleteCheck - 实体不存在时抛 BusinessException(DATA_NOT_FOUND)")
    void testDeleteCheck_withNonExistentId_shouldThrowBusinessException() {
        // 使用 Spy 来模拟 getById 返回 null
        SysAccountServiceImpl spyService = spy(sysAccountService);
        doReturn(null).when(spyService).getById(any());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spyService.deleteCheck(999L),
                "不存在的实体应抛 BusinessException");

        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode(),
                "错误码应为 DATA_NOT_FOUND");
        assertTrue(ex.getMessage().contains("账户不存在"),
                "错误消息应包含'账户不存在'");
    }

    @Test
    @DisplayName("deleteCheck - 实体存在时应返回实体不抛异常")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysAccountServiceImpl spyService = spy(sysAccountService);
        com.ruanzh.sys.entity.SysAccount mockAccount = new com.ruanzh.sys.entity.SysAccount();
        mockAccount.setId(1L);
        doReturn(mockAccount).when(spyService).getById(1L);

        assertDoesNotThrow(() -> {
            Object result = spyService.deleteCheck(1L);
            assertNotNull(result);
        });
    }

    @Test
    @DisplayName("createCheck 应返回实体不抛异常")
    void testCreateCheck_shouldReturnEntity() {
        com.ruanzh.sys.entity.SysAccount entity = new com.ruanzh.sys.entity.SysAccount();
        entity.setLoginName("test");

        assertDoesNotThrow(() -> {
            var result = sysAccountService.createCheck(entity);
            assertNotNull(result);
        });
    }

    @Test
    @DisplayName("updateCheck 应返回实体不抛异常")
    void testUpdateCheck_shouldReturnEntity() {
        com.ruanzh.sys.entity.SysAccount entity = new com.ruanzh.sys.entity.SysAccount();
        entity.setId(1L);

        assertDoesNotThrow(() -> {
            var result = sysAccountService.updateCheck(entity);
            assertNotNull(result);
        });
    }
}
