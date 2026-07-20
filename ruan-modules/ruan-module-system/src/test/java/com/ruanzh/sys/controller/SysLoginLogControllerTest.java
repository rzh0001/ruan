package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysLoginLog;
import com.ruanzh.sys.entity.dto.SysLoginLogCreateDto;
import com.ruanzh.sys.entity.dto.SysLoginLogUpdateDto;
import com.ruanzh.sys.service.SysLoginLogService;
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
 * SysLoginLogController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysLoginLogController - 登录日志控制器")
class SysLoginLogControllerTest {

    @Mock
    private SysLoginLogService sysLoginLogService;

    @InjectMocks
    private SysLoginLogController sysLoginLogController;

    @Test
    @DisplayName("add - 应委托 service.save")
    void testAdd_shouldCallService() {
        SysLoginLogCreateDto dto = mock(SysLoginLogCreateDto.class);
        when(sysLoginLogService.save(any())).thenReturn(true);

        Result<Boolean> result = sysLoginLogController.add(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysLoginLogService).save(any());
    }

    @Test
    @DisplayName("add - 失败返回错误")
    void testAdd_whenServiceFails_shouldReturnError() {
        SysLoginLogCreateDto dto = mock(SysLoginLogCreateDto.class);
        when(sysLoginLogService.save(any())).thenReturn(false);

        Result<Boolean> result = sysLoginLogController.add(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("remove - 应委托 service.removeById")
    void testRemove_shouldCallService() {
        when(sysLoginLogService.removeById(1L)).thenReturn(true);

        Result<Boolean> result = sysLoginLogController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysLoginLogService).removeById(1L);
    }

    @Test
    @DisplayName("removeBatch - 空列表返回错误")
    void testRemoveBatch_withEmptyIds_shouldReturnError() {
        Result<Boolean> result = sysLoginLogController.removeBatch(List.of());

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.removeByIds")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysLoginLogService.removeByIds(ids)).thenReturn(true);

        Result<Boolean> result = sysLoginLogController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysLoginLogService).removeByIds(ids);
    }

    @Test
    @DisplayName("update - 应委托 service.updateById")
    void testUpdate_shouldCallService() {
        SysLoginLogUpdateDto dto = mock(SysLoginLogUpdateDto.class);
        when(sysLoginLogService.updateById(any())).thenReturn(true);

        Result<Boolean> result = sysLoginLogController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysLoginLogService).updateById(any());
    }

    @Test
    @DisplayName("list - 应委托 service.list")
    void testList_shouldCallService() {
        when(sysLoginLogService.list()).thenReturn(List.of());

        Result<List<SysLoginLog>> result = sysLoginLogController.list(null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysLoginLogService).list();
    }

    @Test
    @DisplayName("getInfo - 实体存在返回成功")
    void testGetInfo_withFound_shouldReturnEntity() {
        SysLoginLog entity = new SysLoginLog();
        entity.setId(1L);
        when(sysLoginLogService.getById(1L)).thenReturn(entity);

        Result<SysLoginLog> result = sysLoginLogController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("getInfo - 实体不存在返回错误")
    void testGetInfo_withNotFound_shouldReturnError() {
        when(sysLoginLogService.getById(99L)).thenReturn(null);

        Result<SysLoginLog> result = sysLoginLogController.getInfo(99L);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.page")
    void testPage_shouldCallService() {
        Result<?> result = sysLoginLogController.page(null, null);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
    }
}
