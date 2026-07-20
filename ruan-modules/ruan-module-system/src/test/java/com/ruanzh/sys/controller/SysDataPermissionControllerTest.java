package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysDataPermission;
import com.ruanzh.sys.entity.dto.SysDataPermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysDataPermissionUpdateDto;
import com.ruanzh.sys.service.SysDataPermissionService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * SysDataPermissionController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysDataPermissionController - 数据权限控制器")
class SysDataPermissionControllerTest {

    @Mock
    private SysDataPermissionService sysDataPermissionService;

    @InjectMocks
    private SysDataPermissionController sysDataPermissionController;

    @Test
    @DisplayName("add - 应委托 service.save")
    void testAdd_shouldCallService() {
        SysDataPermissionCreateDto dto = mock(SysDataPermissionCreateDto.class);
        when(sysDataPermissionService.save(any())).thenReturn(true);

        Result<Boolean> result = sysDataPermissionController.add(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDataPermissionService).save(any());
    }

    @Test
    @DisplayName("add - 失败返回错误")
    void testAdd_whenServiceFails_shouldReturnError() {
        SysDataPermissionCreateDto dto = mock(SysDataPermissionCreateDto.class);
        when(sysDataPermissionService.save(any())).thenReturn(false);

        Result<Boolean> result = sysDataPermissionController.add(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("remove - 应委托 service.removeById")
    void testRemove_shouldCallService() {
        when(sysDataPermissionService.removeById(1L)).thenReturn(true);

        Result<Boolean> result = sysDataPermissionController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDataPermissionService).removeById(1L);
    }

    @Test
    @DisplayName("removeBatch - 空列表返回错误")
    void testRemoveBatch_withEmptyIds_shouldReturnError() {
        Result<Boolean> result = sysDataPermissionController.removeBatch(List.of());

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.removeByIds")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysDataPermissionService.removeByIds(ids)).thenReturn(true);

        Result<Boolean> result = sysDataPermissionController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDataPermissionService).removeByIds(ids);
    }

    @Test
    @DisplayName("update - 应委托 service.updateById")
    void testUpdate_shouldCallService() {
        SysDataPermissionUpdateDto dto = mock(SysDataPermissionUpdateDto.class);
        when(sysDataPermissionService.updateById(any())).thenReturn(true);

        Result<Boolean> result = sysDataPermissionController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDataPermissionService).updateById(any());
    }

    @Test
    @DisplayName("list - 应委托 service.list")
    void testList_shouldCallService() {
        when(sysDataPermissionService.list()).thenReturn(List.of());

        Result<List<SysDataPermission>> result = sysDataPermissionController.list(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDataPermissionService).list();
    }

    @Test
    @DisplayName("getInfo - 实体存在返回成功")
    void testGetInfo_withFound_shouldReturnEntity() {
        SysDataPermission entity = new SysDataPermission();
        entity.setId(1L);
        when(sysDataPermissionService.getById(1L)).thenReturn(entity);

        Result<SysDataPermission> result = sysDataPermissionController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("getInfo - 实体不存在返回错误")
    void testGetInfo_withNotFound_shouldReturnError() {
        when(sysDataPermissionService.getById(99L)).thenReturn(null);

        Result<SysDataPermission> result = sysDataPermissionController.getInfo(99L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.page")
    void testPage_shouldCallService() {
        Result<?> result = sysDataPermissionController.page(null, null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
    }
}
