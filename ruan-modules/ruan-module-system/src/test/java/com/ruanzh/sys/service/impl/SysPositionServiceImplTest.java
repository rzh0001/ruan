package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysPositionMapper;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SysPositionServiceImpl - 职位服务")
class SysPositionServiceImplTest {

    @Mock
    private SysPositionMapper sysPositionMapper;

    private SysPositionServiceImpl sysPositionService;

    @BeforeEach
    void setUp() throws Exception {
        sysPositionService = new SysPositionServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysPositionService, sysPositionMapper);
    }

    @Test
    @DisplayName("createCheck - 返回原实体")
    void testCreateCheck_shouldReturnEntity() {
        SysPosition entity = new SysPosition();
        entity.setPositionName("经理");

        SysPosition result = sysPositionService.createCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("updateCheck - 返回原实体")
    void testUpdateCheck_shouldReturnEntity() {
        SysPosition entity = new SysPosition();
        entity.setPositionName("经理");

        SysPosition result = sysPositionService.updateCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("deleteCheck - 实体存在返回实体")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysPosition entity = new SysPosition();
        entity.setId(1L);
        when(sysPositionMapper.selectOneById(1L)).thenReturn(entity);

        SysPosition result = sysPositionService.deleteCheck(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    @DisplayName("deleteCheck - 实体不存在抛异常")
    void testDeleteCheck_withNonExistentEntity_shouldThrow() {
        when(sysPositionMapper.selectOneById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysPositionService.deleteCheck(99L));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("save - CRUD 委托")
    void testSave_shouldDelegate() {
        SysPosition entity = new SysPosition();
        when(sysPositionMapper.insert(entity)).thenReturn(1);

        boolean result = sysPositionService.save(entity);

        assertTrue(result);
    }
}
