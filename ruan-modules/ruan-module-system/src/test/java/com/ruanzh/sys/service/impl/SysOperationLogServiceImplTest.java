package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysOperationLogMapper;
import com.ruanzh.sys.entity.SysOperationLog;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** {@link SysOperationLogServiceImpl} 审计日志防篡改：禁止删除当前登录人自己的记录。 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysOperationLogServiceImplTest {

    @Mock
    private SysOperationLogMapper mapper;

    private SysOperationLogServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOperationLogServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysOperationLog log(UUID operatorId) {
        SysOperationLog log = new SysOperationLog();
        log.setId(UUID.randomUUID());
        log.setOperatorId(operatorId);
        log.setModule("测试模块");
        return log;
    }

    @Test
    void deleteCheck_rejectsOwnLog() {
        UUID me = UUID.randomUUID();
        SysOperationLog own = log(me);
        when(mapper.selectOneById(own.getId())).thenReturn(own);
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(me);
            BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteCheck(own.getId()));
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
            assertTrue(ex.getMessage().contains("禁止删除当前登录人自己的操作日志"), ex.getMessage());
            verify(mapper, never()).deleteById(any());
        }
    }

    @Test
    void deleteCheck_allowsOtherLogAndUnauthenticatedContext() {
        UUID me = UUID.randomUUID();
        SysOperationLog other = log(UUID.randomUUID());
        when(mapper.selectOneById(other.getId())).thenReturn(other);
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(me);
            assertSame(other, service.deleteCheck(other.getId()));
        }

        // 未登录（getLoginIdAsUuid 返回 null）时不拦截，鉴权由 controller 的 @SaCheckRole("admin") 负责
        SysOperationLog anonymous = log(null);
        when(mapper.selectOneById(anonymous.getId())).thenReturn(anonymous);
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(null);
            assertSame(anonymous, service.deleteCheck(anonymous.getId()));
        }
    }

    @Test
    void batchDeleteCheck_rejectsBatchContainingOwnLog() {
        UUID me = UUID.randomUUID();
        SysOperationLog own = log(me);
        SysOperationLog other = log(UUID.randomUUID());
        when(mapper.selectListByIds(any())).thenReturn(List.of(own, other));
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(me);
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.batchDeleteCheck(List.of(own.getId(), other.getId())));
            assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
            assertTrue(ex.getMessage().contains("批量删除包含当前登录人自己的操作日志"), ex.getMessage());
        }
    }

    @Test
    void batchDeleteCheck_allowsBatchWithoutOwnLog() {
        UUID me = UUID.randomUUID();
        SysOperationLog other = log(UUID.randomUUID());
        List<SysOperationLog> logs = List.of(other);
        when(mapper.selectListByIds(any())).thenReturn(logs);
        try (MockedStatic<SaTokenUtils> sa = mockStatic(SaTokenUtils.class)) {
            sa.when(SaTokenUtils::getLoginIdAsUuid).thenReturn(me);
            assertSame(logs, service.batchDeleteCheck(List.of(other.getId())));
        }
    }
}
