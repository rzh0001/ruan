package com.ruanzh.sys.controller;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.dto.SysMenuCreateDto;
import com.ruanzh.sys.entity.dto.SysMenuQueryDto;
import com.ruanzh.sys.entity.dto.SysMenuUpdateDto;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.sys.service.SysMenuService;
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
 * SysMenuController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysMenuController - 菜单控制器")
class SysMenuControllerTest {

    @Mock
    private SysMenuService sysMenuService;

    @InjectMocks
    private SysMenuController sysMenuController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysMenuCreateDto dto = mock(SysMenuCreateDto.class);
        SysMenu entity = new SysMenu();
        when(sysMenuService.createEntity(any())).thenReturn(entity);

        Result<SysMenu> result = sysMenuController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysMenuService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysMenuService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysMenuController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysMenuService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysMenuService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysMenuController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysMenuService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysMenuUpdateDto dto = mock(SysMenuUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysMenu existing = new SysMenu();
        existing.setId(1L);
        when(sysMenuService.getById(1L)).thenReturn(existing);
        when(sysMenuService.updateEntity(any())).thenReturn(existing);

        Result<SysMenu> result = sysMenuController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).getById(1L);
        verify(sysMenuService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistent_shouldReturnError() {
        SysMenuUpdateDto dto = mock(SysMenuUpdateDto.class);
        when(sysMenuService.getById(any())).thenReturn(null);

        Result<SysMenu> result = sysMenuController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysMenuQueryDto queryDto = mock(SysMenuQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysMenuController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysMenu entity = new SysMenu();
        entity.setId(1L);
        when(sysMenuService.getEntityById(1L)).thenReturn(entity);

        Result<SysMenu> result = sysMenuController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysMenuQueryDto queryDto = mock(SysMenuQueryDto.class);
        when(sysMenuService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysMenu>> result = sysMenuController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysMenuQueryDto queryDto = mock(SysMenuQueryDto.class);
        when(sysMenuService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysMenu>> result = sysMenuController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysMenuQueryDto queryDto = mock(SysMenuQueryDto.class);
        when(sysMenuService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysMenuController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
    }

    @Test
    @DisplayName("getTree - 应委托 service.getTree")
    void testGetTree_shouldCallService() {
        when(sysMenuService.getTree()).thenReturn(Collections.emptyList());

        Result<List<SysMenuTreeVO>> result = sysMenuController.getTree();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysMenuService).getTree();
    }

    @Test
    @DisplayName("getNavigationTree - 应委托 service.getNavigationTree")
    void testGetNavigationTree_shouldCallService() {
        when(sysMenuService.getNavigationTree()).thenReturn(Collections.emptyList());

        Result<List<SysMenuTreeVO>> result = sysMenuController.getNavigationTree();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).getNavigationTree();
    }

    @Test
    @DisplayName("getAllMenusForDebug - 应委托 service.list")
    void testGetAllMenusForDebug_shouldCallService() {
        when(sysMenuService.list()).thenReturn(Collections.emptyList());

        Result<List<SysMenu>> result = sysMenuController.getAllMenusForDebug();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).list();
    }

    @Test
    @DisplayName("getEnabledMenusForDebug - 应委托 service.list")
    void testGetEnabledMenusForDebug_shouldCallService() {
        when(sysMenuService.list(any(QueryWrapper.class))).thenReturn(Collections.emptyList());

        Result<List<SysMenu>> result = sysMenuController.getEnabledMenusForDebug();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysMenuService).list(any(QueryWrapper.class));
    }
}
