package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.dto.SysRoleCreateDto;
import com.ruanzh.sys.entity.dto.SysRoleQueryDto;
import com.ruanzh.sys.entity.dto.SysRoleUpdateDto;
import com.ruanzh.sys.service.SysRoleService;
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
 * SysRoleController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysRoleController - 角色控制器")
class SysRoleControllerTest {

    @Mock
    private SysRoleService sysRoleService;

    @InjectMocks
    private SysRoleController sysRoleController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysRoleCreateDto dto = mock(SysRoleCreateDto.class);
        SysRole entity = new SysRole();
        when(sysRoleService.createEntity(any())).thenReturn(entity);

        Result<SysRole> result = sysRoleController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysRoleService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysRoleService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysRoleController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRoleService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysRoleService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysRoleController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRoleService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysRoleUpdateDto dto = mock(SysRoleUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysRole existing = new SysRole();
        existing.setId(1L);
        when(sysRoleService.getById(1L)).thenReturn(existing);
        when(sysRoleService.updateEntity(any())).thenReturn(existing);

        Result<SysRole> result = sysRoleController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRoleService).getById(1L);
        verify(sysRoleService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistent_shouldReturnError() {
        SysRoleUpdateDto dto = mock(SysRoleUpdateDto.class);
        when(sysRoleService.getById(any())).thenReturn(null);

        Result<SysRole> result = sysRoleController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysRoleQueryDto queryDto = mock(SysRoleQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysRoleController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRoleService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysRole entity = new SysRole();
        entity.setId(1L);
        when(sysRoleService.getEntityById(1L)).thenReturn(entity);

        Result<SysRole> result = sysRoleController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysRoleQueryDto queryDto = mock(SysRoleQueryDto.class);
        when(sysRoleService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysRole>> result = sysRoleController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRoleService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysRoleQueryDto queryDto = mock(SysRoleQueryDto.class);
        when(sysRoleService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysRole>> result = sysRoleController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRoleService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysRoleQueryDto queryDto = mock(SysRoleQueryDto.class);
        when(sysRoleService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysRoleController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
    }
}
