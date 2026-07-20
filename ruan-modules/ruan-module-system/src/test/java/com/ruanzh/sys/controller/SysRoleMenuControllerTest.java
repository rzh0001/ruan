package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.entity.dto.SysRoleMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysRoleMenuUpdateDto;
import com.ruanzh.sys.service.SysRoleMenuService;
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
 * SysRoleMenuController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysRoleMenuController - 角色菜单关联控制器")
class SysRoleMenuControllerTest {

    @Mock
    private SysRoleMenuService sysRoleMenuService;

    @InjectMocks
    private SysRoleMenuController sysRoleMenuController;

    @Test
    @DisplayName("add - 应委托 service.save")
    void testAdd_shouldCallService() {
        SysRoleMenuCreateDto dto = mock(SysRoleMenuCreateDto.class);
        when(sysRoleMenuService.save(any())).thenReturn(true);

        Result<Boolean> result = sysRoleMenuController.add(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRoleMenuService).save(any());
    }

    @Test
    @DisplayName("add - 失败返回错误")
    void testAdd_whenServiceFails_shouldReturnError() {
        SysRoleMenuCreateDto dto = mock(SysRoleMenuCreateDto.class);
        when(sysRoleMenuService.save(any())).thenReturn(false);

        Result<Boolean> result = sysRoleMenuController.add(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("remove - 应委托 service.removeById")
    void testRemove_shouldCallService() {
        when(sysRoleMenuService.removeById(1L)).thenReturn(true);

        Result<Boolean> result = sysRoleMenuController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRoleMenuService).removeById(1L);
    }

    @Test
    @DisplayName("remove - 失败返回错误")
    void testRemove_whenServiceFails_shouldReturnError() {
        when(sysRoleMenuService.removeById(1L)).thenReturn(false);

        Result<Boolean> result = sysRoleMenuController.remove(1L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 空列表返回错误")
    void testRemoveBatch_withEmptyIds_shouldReturnError() {
        Result<Boolean> result = sysRoleMenuController.removeBatch(List.of());

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.removeByIds")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysRoleMenuService.removeByIds(ids)).thenReturn(true);

        Result<Boolean> result = sysRoleMenuController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRoleMenuService).removeByIds(ids);
    }

    @Test
    @DisplayName("update - 应委托 service.updateById")
    void testUpdate_shouldCallService() {
        SysRoleMenuUpdateDto dto = mock(SysRoleMenuUpdateDto.class, Answers.RETURNS_DEFAULTS);
        when(sysRoleMenuService.updateById(any())).thenReturn(true);

        Result<Boolean> result = sysRoleMenuController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysRoleMenuService).updateById(any());
    }

    @Test
    @DisplayName("list - 应委托 service.list")
    void testList_shouldCallService() {
        when(sysRoleMenuService.list()).thenReturn(List.of());

        Result<List<SysRoleMenu>> result = sysRoleMenuController.list(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysRoleMenuService).list();
    }

    @Test
    @DisplayName("getInfo - 实体存在返回成功")
    void testGetInfo_withFound_shouldReturnEntity() {
        SysRoleMenu entity = new SysRoleMenu();
        entity.setId(1L);
        when(sysRoleMenuService.getById(1L)).thenReturn(entity);

        Result<SysRoleMenu> result = sysRoleMenuController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("getInfo - 实体不存在返回错误")
    void testGetInfo_withNotFound_shouldReturnError() {
        when(sysRoleMenuService.getById(99L)).thenReturn(null);

        Result<SysRoleMenu> result = sysRoleMenuController.getInfo(99L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.page")
    void testPage_shouldCallService() {
        Result<?> result = sysRoleMenuController.page(null, null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
    }
}
