package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysDict;
import com.ruanzh.sys.entity.dto.SysDictCreateDto;
import com.ruanzh.sys.entity.dto.SysDictQueryDto;
import com.ruanzh.sys.entity.dto.SysDictUpdateDto;
import com.ruanzh.sys.service.SysDictService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysDictController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysDictController - 字典控制器")
class SysDictControllerTest {

    @Mock
    private SysDictService sysDictService;

    @InjectMocks
    private SysDictController sysDictController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysDictCreateDto dto = mock(SysDictCreateDto.class);
        SysDict entity = new SysDict();
        when(sysDictService.createEntity(any())).thenReturn(entity);

        Result<SysDict> result = sysDictController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysDictService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysDictService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysDictController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDictService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysDictService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysDictController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDictService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysDictUpdateDto dto = mock(SysDictUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysDict existing = new SysDict();
        existing.setId(1L);
        when(sysDictService.getById(1L)).thenReturn(existing);
        when(sysDictService.updateEntity(any())).thenReturn(existing);

        Result<SysDict> result = sysDictController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictService).getById(1L);
        verify(sysDictService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistent_shouldReturnError() {
        SysDictUpdateDto dto = mock(SysDictUpdateDto.class);
        when(sysDictService.getById(any())).thenReturn(null);

        Result<SysDict> result = sysDictController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysDictQueryDto queryDto = mock(SysDictQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysDictController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysDict entity = new SysDict();
        entity.setId(1L);
        when(sysDictService.getEntityById(1L)).thenReturn(entity);

        Result<SysDict> result = sysDictController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysDictQueryDto queryDto = mock(SysDictQueryDto.class);
        when(sysDictService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysDict>> result = sysDictController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysDictQueryDto queryDto = mock(SysDictQueryDto.class);
        when(sysDictService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysDict>> result = sysDictController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysDictQueryDto queryDto = mock(SysDictQueryDto.class);
        when(sysDictService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysDictController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
    }
}
