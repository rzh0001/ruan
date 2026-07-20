package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.dto.SysAccountRoleCreateDto;
import com.ruanzh.sys.entity.dto.SysAccountRoleUpdateDto;
import com.ruanzh.sys.service.SysAccountRoleService;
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
 * SysAccountRoleController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysAccountRoleController - 账户角色关联控制器")
class SysAccountRoleControllerTest {

    @Mock
    private SysAccountRoleService sysAccountRoleService;

    @InjectMocks
    private SysAccountRoleController sysAccountRoleController;

    @Test
    @DisplayName("add - 应委托 service.save")
    void testAdd_shouldCallService() {
        SysAccountRoleCreateDto dto = mock(SysAccountRoleCreateDto.class);
        when(sysAccountRoleService.save(any())).thenReturn(true);

        Result<Boolean> result = sysAccountRoleController.add(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountRoleService).save(any());
    }

    @Test
    @DisplayName("add - service 保存失败返回错误")
    void testAdd_whenServiceFails_shouldReturnError() {
        SysAccountRoleCreateDto dto = mock(SysAccountRoleCreateDto.class);
        when(sysAccountRoleService.save(any())).thenReturn(false);

        Result<Boolean> result = sysAccountRoleController.add(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("remove - 应委托 service.removeById")
    void testRemove_shouldCallService() {
        when(sysAccountRoleService.removeById(1L)).thenReturn(true);

        Result<Boolean> result = sysAccountRoleController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountRoleService).removeById(1L);
    }

    @Test
    @DisplayName("remove - service 删除失败返回错误")
    void testRemove_whenServiceFails_shouldReturnError() {
        when(sysAccountRoleService.removeById(1L)).thenReturn(false);

        Result<Boolean> result = sysAccountRoleController.remove(1L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 空列表返回错误")
    void testRemoveBatch_withEmptyIds_shouldReturnError() {
        Result<Boolean> result = sysAccountRoleController.removeBatch(List.of());

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
        verify(sysAccountRoleService, never()).removeByIds(any());
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.removeByIds")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysAccountRoleService.removeByIds(ids)).thenReturn(true);

        Result<Boolean> result = sysAccountRoleController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountRoleService).removeByIds(ids);
    }

    @Test
    @DisplayName("update - 应委托 service.updateById")
    void testUpdate_shouldCallService() {
        SysAccountRoleUpdateDto dto = mock(SysAccountRoleUpdateDto.class);
        when(sysAccountRoleService.updateById(any())).thenReturn(true);

        Result<Boolean> result = sysAccountRoleController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountRoleService).updateById(any());
    }

    @Test
    @DisplayName("list - 应委托 service.list")
    void testList_shouldCallService() {
        when(sysAccountRoleService.list()).thenReturn(List.of());

        Result<List<SysAccountRole>> result = sysAccountRoleController.list(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysAccountRoleService).list();
    }

    @Test
    @DisplayName("getInfo - 实体存在返回成功")
    void testGetInfo_withFound_shouldReturnEntity() {
        SysAccountRole entity = new SysAccountRole();
        entity.setId(1L);
        when(sysAccountRoleService.getById(1L)).thenReturn(entity);

        Result<SysAccountRole> result = sysAccountRoleController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("getInfo - 实体不存在返回错误")
    void testGetInfo_withNotFound_shouldReturnError() {
        when(sysAccountRoleService.getById(99L)).thenReturn(null);

        Result<SysAccountRole> result = sysAccountRoleController.getInfo(99L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.page")
    void testPage_shouldCallService() {
        Result<?> result = sysAccountRoleController.page(null, null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
    }
}
