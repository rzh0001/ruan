package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.entity.dto.SysPositionCreateDto;
import com.ruanzh.sys.entity.dto.SysPositionQueryDto;
import com.ruanzh.sys.entity.dto.SysPositionUpdateDto;
import com.ruanzh.sys.service.SysPositionService;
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
 * SysPositionController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysPositionController - 职位控制器")
class SysPositionControllerTest {

    @Mock
    private SysPositionService sysPositionService;

    @InjectMocks
    private SysPositionController sysPositionController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysPositionCreateDto dto = mock(SysPositionCreateDto.class);
        SysPosition entity = new SysPosition();
        when(sysPositionService.createEntity(any())).thenReturn(entity);

        Result<SysPosition> result = sysPositionController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysPositionService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysPositionService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysPositionController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysPositionService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysPositionService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysPositionController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysPositionService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysPositionUpdateDto dto = mock(SysPositionUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysPosition existing = new SysPosition();
        existing.setId(1L);
        when(sysPositionService.getById(1L)).thenReturn(existing);
        when(sysPositionService.updateEntity(any())).thenReturn(existing);

        Result<SysPosition> result = sysPositionController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysPositionService).getById(1L);
        verify(sysPositionService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistent_shouldReturnError() {
        SysPositionUpdateDto dto = mock(SysPositionUpdateDto.class);
        when(sysPositionService.getById(any())).thenReturn(null);

        Result<SysPosition> result = sysPositionController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysPositionQueryDto queryDto = mock(SysPositionQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysPositionController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysPositionService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysPosition entity = new SysPosition();
        entity.setId(1L);
        when(sysPositionService.getEntityById(1L)).thenReturn(entity);

        Result<SysPosition> result = sysPositionController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysPositionQueryDto queryDto = mock(SysPositionQueryDto.class);
        when(sysPositionService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysPosition>> result = sysPositionController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysPositionService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysPositionQueryDto queryDto = mock(SysPositionQueryDto.class);
        when(sysPositionService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysPosition>> result = sysPositionController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysPositionService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysPositionQueryDto queryDto = mock(SysPositionQueryDto.class);
        when(sysPositionService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysPositionController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
    }
}
