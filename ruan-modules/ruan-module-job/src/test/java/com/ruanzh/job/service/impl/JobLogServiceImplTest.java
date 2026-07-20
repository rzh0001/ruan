package com.ruanzh.job.service.impl;

import com.ruanzh.job.dao.JobLogMapper;
import com.ruanzh.job.entity.JobLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JobLogServiceImpl - 任务日志服务")
class JobLogServiceImplTest {

    @Mock
    private JobLogMapper jobLogMapper;

    private JobLogServiceImpl jobLogService;

    @BeforeEach
    void setUp() throws Exception {
        jobLogService = new JobLogServiceImpl();
        // Inject inherited mapper via reflection
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(jobLogService, jobLogMapper);
    }

    @Test
    @DisplayName("save - 保存日志")
    void testSave_shouldInsert() {
        JobLog log = new JobLog();
        log.setJobName("testJob");
        log.setJobGroup("DEFAULT");
        log.setInvokeTarget("com.Test.run");

        when(jobLogMapper.insert(log)).thenReturn(1);

        boolean result = jobLogService.save(log);

        assertTrue(result);
        verify(jobLogMapper).insert(log);
    }

    @Test
    @DisplayName("save - 插入失败返回false")
    void testSave_whenInsertFails_shouldReturnFalse() {
        JobLog log = new JobLog();
        when(jobLogMapper.insert(log)).thenReturn(0);

        boolean result = jobLogService.save(log);

        assertFalse(result);
    }

    @Test
    @DisplayName("removeById - 删除日志")
    void testRemoveById_shouldDelete() {
        when(jobLogMapper.delete(any())).thenReturn(1);

        boolean result = jobLogService.removeById(1L);

        assertTrue(result);
        verify(jobLogMapper).delete(any());
    }

    @Test
    @DisplayName("getById - 查询日志")
    void testGetById_shouldReturnLog() {
        JobLog log = new JobLog();
        log.setId(1L);
        when(jobLogMapper.selectOneById(1L)).thenReturn(log);

        JobLog result = jobLogService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    @DisplayName("list - 查询所有日志")
    void testList_shouldReturnAll() {
        when(jobLogMapper.selectListByQuery(any())).thenReturn(java.util.Collections.emptyList());

        var result = jobLogService.list();

        assertTrue(result.isEmpty());
    }
}
