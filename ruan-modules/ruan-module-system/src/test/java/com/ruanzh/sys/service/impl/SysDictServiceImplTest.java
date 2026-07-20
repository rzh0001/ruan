package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysDictMapper;
import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.web.exception.BusinessException;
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
@DisplayName("SysDictServiceImpl - 字典服务")
class SysDictServiceImplTest {

    @Mock
    private SysDictMapper sysDictMapper;

    private SysDictServiceImpl sysDictService;

    @BeforeEach
    void setUp() throws Exception {
        sysDictService = new SysDictServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysDictService, sysDictMapper);
    }

    @Test
    @DisplayName("createCheck - 返回原实体")
    void testCreateCheck_shouldReturnEntity() {
        SysDict entity = new SysDict();
        entity.setDictName("test");

        SysDict result = sysDictService.createCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("updateCheck - 返回原实体")
    void testUpdateCheck_shouldReturnEntity() {
        SysDict entity = new SysDict();
        entity.setDictName("test");

        SysDict result = sysDictService.updateCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("deleteCheck - 实体存在返回实体")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysDict entity = new SysDict();
        entity.setId(1L);
        when(sysDictMapper.selectOneById(1L)).thenReturn(entity);

        SysDict result = sysDictService.deleteCheck(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    @DisplayName("deleteCheck - 实体不存在抛异常")
    void testDeleteCheck_withNonExistentEntity_shouldThrow() {
        when(sysDictMapper.selectOneById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysDictService.deleteCheck(99L));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("save - CRUD 委托")
    void testSave_shouldDelegate() {
        SysDict entity = new SysDict();
        when(sysDictMapper.insert(entity)).thenReturn(1);

        boolean result = sysDictService.save(entity);

        assertTrue(result);
    }

    @Test
    @DisplayName("getById - 查询实体")
    void testGetById_shouldReturnEntity() {
        SysDict entity = new SysDict();
        entity.setId(1L);
        when(sysDictMapper.selectOneById(1L)).thenReturn(entity);

        SysDict result = sysDictService.getById(1L);

        assertNotNull(result);
    }
}
