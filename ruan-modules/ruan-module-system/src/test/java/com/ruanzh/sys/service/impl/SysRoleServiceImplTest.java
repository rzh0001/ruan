package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysRoleServiceImpl 单元测试
 * <p>
 * 验证 RuntimeException → BusinessException 替换正确性
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysRoleServiceImpl - BusinessException 替换验证")
class SysRoleServiceImplTest {

    @InjectMocks
    private SysRoleServiceImpl sysRoleService;

    @Test
    @DisplayName("deleteCheck - 实体不存在时抛 BusinessException(DATA_NOT_FOUND)")
    void testDeleteCheck_withNonExistentId_shouldThrowBusinessException() {
        SysRoleServiceImpl spyService = spy(sysRoleService);
        doReturn(null).when(spyService).getById(any());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spyService.deleteCheck(999L),
                "不存在的实体应抛 BusinessException");

        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode(),
                "错误码应为 DATA_NOT_FOUND");
        assertTrue(ex.getMessage().contains("角色表不存在"),
                "错误消息应包含'角色表不存在'");
    }

    @Test
    @DisplayName("deleteCheck - 实体存在时应返回实体不抛异常")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysRoleServiceImpl spyService = spy(sysRoleService);
        SysRole mockRole = new SysRole();
        mockRole.setId(1L);
        mockRole.setRoleName("admin");
        doReturn(mockRole).when(spyService).getById(1L);

        assertDoesNotThrow(() -> {
            Object result = spyService.deleteCheck(1L);
            assertNotNull(result);
        });
    }

    @Test
    @DisplayName("createCheck 应返回实体不抛异常")
    void testCreateCheck_shouldReturnEntity() {
        SysRole entity = new SysRole();
        entity.setRoleName("test-role");

        assertDoesNotThrow(() -> {
            var result = sysRoleService.createCheck(entity);
            assertNotNull(result);
        });
    }

    @Test
    @DisplayName("updateCheck 应返回实体不抛异常")
    void testUpdateCheck_shouldReturnEntity() {
        SysRole entity = new SysRole();
        entity.setId(1L);

        assertDoesNotThrow(() -> {
            var result = sysRoleService.updateCheck(entity);
            assertNotNull(result);
        });
    }
}
