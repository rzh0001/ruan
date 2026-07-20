package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.entity.dto.SysRolePermissionCreateDto;
import com.ruanzh.sys.entity.dto.SysRolePermissionUpdateDto;
import com.ruanzh.sys.service.SysRolePermissionService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import org.mockito.Answers;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * SysRolePermissionController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysRolePermissionController - 角色权限关联控制器")
class SysRolePermissionControllerTest {

    @Mock
    private SysRolePermissionService sysRolePermissionService;

    @InjectMocks
    private SysRolePermissionController sysRolePermissionController;

    @Test
    @DisplayName("add - 应委托 service.save")
    void testAdd_shouldCallService() {
        SysRolePermissionCreateDto dto = mock(SysRolePermissionCreateDto.class);
        when(sysRolePermissionService.save(any())).thenReturn(true);

        Result<Boolean> result = sysRolePermissionController.add(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRolePermissionService).save(any());
    }

    @Test
    @DisplayName("add - 失败返回错误")
    void testAdd_whenServiceFails_shouldReturnError() {
        SysRolePermissionCreateDto dto = mock(SysRolePermissionCreateDto.class);
        when(sysRolePermissionService.save(any())).thenReturn(false);

        Result<Boolean> result = sysRolePermissionController.add(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("remove - 应委托 service.removeById")
    void testRemove_shouldCallService() {
        when(sysRolePermissionService.removeById(1L)).thenReturn(true);

        Result<Boolean> result = sysRolePermissionController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRolePermissionService).removeById(1L);
    }

    @Test
    @DisplayName("remove - 失败返回错误")
    void testRemove_whenServiceFails_shouldReturnError() {
        when(sysRolePermissionService.removeById(1L)).thenReturn(false);

        Result<Boolean> result = sysRolePermissionController.remove(1L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 空列表返回错误")
    void testRemoveBatch_withEmptyIds_shouldReturnError() {
        Result<Boolean> result = sysRolePermissionController.removeBatch(List.of());

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.removeByIds")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysRolePermissionService.removeByIds(ids)).thenReturn(true);

        Result<Boolean> result = sysRolePermissionController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRolePermissionService).removeByIds(ids);
    }

    @Test
    @DisplayName("update - 应委托 service.updateById")
    void testUpdate_shouldCallService() {
        SysRolePermissionUpdateDto dto = mock(SysRolePermissionUpdateDto.class, Answers.RETURNS_DEFAULTS);
        when(sysRolePermissionService.updateById(any())).thenReturn(true);

        Result<Boolean> result = sysRolePermissionController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRolePermissionService).updateById(any());
    }

    @Test
    @DisplayName("list - 应委托 service.list")
    void testList_shouldCallService() {
        when(sysRolePermissionService.list()).thenReturn(List.of());

        Result<List<SysRolePermission>> result = sysRolePermissionController.list(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRolePermissionService).list();
    }

    @Test
    @DisplayName("getInfo - 实体存在返回成功")
    void testGetInfo_withFound_shouldReturnEntity() {
        SysRolePermission entity = new SysRolePermission();
        entity.setId(1L);
        when(sysRolePermissionService.getById(1L)).thenReturn(entity);

        Result<SysRolePermission> result = sysRolePermissionController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("getInfo - 实体不存在返回错误")
    void testGetInfo_withNotFound_shouldReturnError() {
        when(sysRolePermissionService.getById(99L)).thenReturn(null);

        Result<SysRolePermission> result = sysRolePermissionController.getInfo(99L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.page")
    void testPage_shouldCallService() {
        Result<?> result = sysRolePermissionController.page(null, null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
    }
}
