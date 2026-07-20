package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.LoginLogMapper;
import com.ruanzh.sys.entity.SysLoginLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SysLoginLogServiceImpl - 登录日志服务")
class SysLoginLogServiceImplTest {

    @Mock
    private LoginLogMapper loginLogMapper;

    private SysLoginLogServiceImpl sysLoginLogService;

    @BeforeEach
    void setUp() throws Exception {
        sysLoginLogService = new SysLoginLogServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysLoginLogService, loginLogMapper);
    }

    @Test
    @DisplayName("listByAccountId - 返回指定账户的登录记录")
    void testListByAccountId_shouldReturnLogs() {
        SysLoginLog log1 = new SysLoginLog();
        log1.setId(1L);
        log1.setAccountId(1L);
        SysLoginLog log2 = new SysLoginLog();
        log2.setId(2L);
        log2.setAccountId(1L);

        when(loginLogMapper.selectListByQuery(any())).thenReturn(Arrays.asList(log1, log2));

        List<SysLoginLog> result = sysLoginLogService.listByAccountId(1L, 10);

        assertEquals(2, result.size());
    }

    @Test
    @DisplayName("listByAccountId - 无记录返回空列表")
    void testListByAccountId_withNoLogs_shouldReturnEmpty() {
        when(loginLogMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysLoginLog> result = sysLoginLogService.listByAccountId(99L, 10);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("save - 保存登录日志")
    void testSave_shouldInsert() {
        SysLoginLog log = new SysLoginLog();
        log.setAccountId(1L);
        when(loginLogMapper.insert(log)).thenReturn(1);

        boolean result = sysLoginLogService.save(log);

        assertTrue(result);
        verify(loginLogMapper).insert(log);
    }

    @Test
    @DisplayName("removeById - 删除登录日志")
    void testRemoveById_shouldDelete() {
        when(loginLogMapper.deleteById(1L)).thenReturn(1);

        boolean result = sysLoginLogService.removeById(1L);

        assertTrue(result);
        verify(loginLogMapper).deleteById(1L);
    }
}
