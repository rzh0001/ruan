package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.dto.SysPermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysPermissionUpdateDto;
import com.ruanzh.sys.service.SysPermissionService;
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
 * SysPermissionController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysPermissionController - 权限控制器")
class SysPermissionControllerTest {

    @Mock
    private SysPermissionService sysPermissionService;

    @InjectMocks
    private SysPermissionController sysPermissionController;

    @Test
    @DisplayName("add - 应委托 service.save")
    void testAdd_shouldCallService() {
        SysPermissionCreateDto dto = mock(SysPermissionCreateDto.class);
        when(sysPermissionService.save(any())).thenReturn(true);

        Result<Boolean> result = sysPermissionController.add(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysPermissionService).save(any());
    }

    @Test
    @DisplayName("add - 失败返回错误")
    void testAdd_whenServiceFails_shouldReturnError() {
        SysPermissionCreateDto dto = mock(SysPermissionCreateDto.class);
        when(sysPermissionService.save(any())).thenReturn(false);

        Result<Boolean> result = sysPermissionController.add(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("remove - 应委托 service.removeById")
    void testRemove_shouldCallService() {
        when(sysPermissionService.removeById(1L)).thenReturn(true);

        Result<Boolean> result = sysPermissionController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysPermissionService).removeById(1L);
    }

    @Test
    @DisplayName("remove - 失败返回错误")
    void testRemove_whenServiceFails_shouldReturnError() {
        when(sysPermissionService.removeById(1L)).thenReturn(false);

        Result<Boolean> result = sysPermissionController.remove(1L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 空列表返回错误")
    void testRemoveBatch_withEmptyIds_shouldReturnError() {
        Result<Boolean> result = sysPermissionController.removeBatch(List.of());

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.removeByIds")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysPermissionService.removeByIds(ids)).thenReturn(true);

        Result<Boolean> result = sysPermissionController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysPermissionService).removeByIds(ids);
    }

    @Test
    @DisplayName("update - 应委托 service.updateById")
    void testUpdate_shouldCallService() {
        SysPermissionUpdateDto dto = mock(SysPermissionUpdateDto.class);
        when(sysPermissionService.updateById(any())).thenReturn(true);

        Result<Boolean> result = sysPermissionController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysPermissionService).updateById(any());
    }

    @Test
    @DisplayName("list - 应委托 service.list")
    void testList_shouldCallService() {
        when(sysPermissionService.list()).thenReturn(List.of());

        Result<List<SysPermission>> result = sysPermissionController.list(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysPermissionService).list();
    }

    @Test
    @DisplayName("getInfo - 实体存在返回成功")
    void testGetInfo_withFound_shouldReturnEntity() {
        SysPermission entity = new SysPermission();
        entity.setId(1L);
        when(sysPermissionService.getById(1L)).thenReturn(entity);

        Result<SysPermission> result = sysPermissionController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("getInfo - 实体不存在返回错误")
    void testGetInfo_withNotFound_shouldReturnError() {
        when(sysPermissionService.getById(99L)).thenReturn(null);

        Result<SysPermission> result = sysPermissionController.getInfo(99L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.page")
    void testPage_shouldCallService() {
        Result<?> result = sysPermissionController.page(null, null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
    }
}
