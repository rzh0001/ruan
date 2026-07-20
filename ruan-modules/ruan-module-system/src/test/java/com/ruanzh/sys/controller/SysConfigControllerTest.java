package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.entity.dto.SysConfigCreateDto;
import com.ruanzh.sys.entity.dto.SysConfigQueryDto;
import com.ruanzh.sys.entity.dto.SysConfigUpdateDto;
import com.ruanzh.sys.service.SysConfigService;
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
 * SysConfigController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysConfigController - 系统配置控制器")
class SysConfigControllerTest {

    @Mock
    private SysConfigService sysConfigService;

    @InjectMocks
    private SysConfigController sysConfigController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysConfigCreateDto dto = mock(SysConfigCreateDto.class);
        SysConfig entity = new SysConfig();
        when(sysConfigService.createEntity(any())).thenReturn(entity);

        Result<SysConfig> result = sysConfigController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysConfigService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysConfigService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysConfigController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysConfigService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysConfigService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysConfigController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysConfigService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysConfigUpdateDto dto = mock(SysConfigUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysConfig existing = new SysConfig();
        existing.setId(1L);
        when(sysConfigService.getById(1L)).thenReturn(existing);
        when(sysConfigService.updateEntity(any())).thenReturn(existing);

        Result<SysConfig> result = sysConfigController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysConfigService).getById(1L);
        verify(sysConfigService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistent_shouldReturnError() {
        SysConfigUpdateDto dto = mock(SysConfigUpdateDto.class);
        when(sysConfigService.getById(any())).thenReturn(null);

        Result<SysConfig> result = sysConfigController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysConfigQueryDto queryDto = mock(SysConfigQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysConfigController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysConfigService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysConfig entity = new SysConfig();
        entity.setId(1L);
        when(sysConfigService.getEntityById(1L)).thenReturn(entity);

        Result<SysConfig> result = sysConfigController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysConfigQueryDto queryDto = mock(SysConfigQueryDto.class);
        when(sysConfigService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysConfig>> result = sysConfigController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysConfigService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysConfigQueryDto queryDto = mock(SysConfigQueryDto.class);
        when(sysConfigService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysConfig>> result = sysConfigController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysConfigService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysConfigQueryDto queryDto = mock(SysConfigQueryDto.class);
        when(sysConfigService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysConfigController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
    }
}
