package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.SysAccountCreateDto;
import com.ruanzh.sys.entity.dto.SysAccountQueryDto;
import com.ruanzh.sys.entity.dto.SysAccountUpdateDto;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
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
 * SysAccountController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysAccountController - 账户控制器")
class SysAccountControllerTest {

    @Mock
    private SysAccountService sysAccountService;

    @Mock
    private SysAccountBizService sysAccountBizService;

    @InjectMocks
    private SysAccountController sysAccountController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysAccountCreateDto dto = mock(SysAccountCreateDto.class);
        SysAccount entity = new SysAccount();
        when(sysAccountService.createEntity(any())).thenReturn(entity);

        Result<SysAccount> result = sysAccountController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysAccountService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysAccountService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysAccountController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysAccountService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysAccountController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysAccountUpdateDto dto = mock(SysAccountUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysAccount existing = new SysAccount();
        existing.setId(1L);
        when(sysAccountService.getById(1L)).thenReturn(existing);
        when(sysAccountService.updateEntity(any())).thenReturn(existing);

        Result<SysAccount> result = sysAccountController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysAccountService).getById(1L);
        verify(sysAccountService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistentEntity_shouldReturnError() {
        SysAccountUpdateDto dto = mock(SysAccountUpdateDto.class);
        when(sysAccountService.getById(any())).thenReturn(null);

        Result<SysAccount> result = sysAccountController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
        verify(sysAccountService, never()).updateEntity(any());
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysAccountQueryDto queryDto = mock(SysAccountQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysAccountController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysAccountService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysAccount entity = new SysAccount();
        entity.setId(1L);
        when(sysAccountService.getEntityById(1L)).thenReturn(entity);

        Result<SysAccount> result = sysAccountController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
        verify(sysAccountService).getEntityById(1L);
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysAccountQueryDto queryDto = mock(SysAccountQueryDto.class);
        when(sysAccountService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysAccount>> result = sysAccountController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysAccountService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysAccountQueryDto queryDto = mock(SysAccountQueryDto.class);
        when(sysAccountService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysAccount>> result = sysAccountController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysAccountService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysAccountQueryDto queryDto = mock(SysAccountQueryDto.class);
        when(sysAccountService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysAccountController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
        verify(sysAccountService).countWithQuery(queryDto);
    }

    @Test
    @DisplayName("checkLoginName - 可用时返回 true")
    void testCheckLoginName_whenAvailable_shouldReturnTrue() {
        when(sysAccountBizService.existsByLoginName("newuser")).thenReturn(false);

        Result<Boolean> result = sysAccountController.checkLoginName("newuser");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountBizService).existsByLoginName("newuser");
    }

    @Test
    @DisplayName("checkLoginName - 不可用时返回 false")
    void testCheckLoginName_whenTaken_shouldReturnFalse() {
        when(sysAccountBizService.existsByLoginName("existing")).thenReturn(true);

        Result<Boolean> result = sysAccountController.checkLoginName("existing");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertFalse(result.getData());
    }

    @Test
    @DisplayName("checkEmail - 可用时返回 true")
    void testCheckEmail_whenAvailable_shouldReturnTrue() {
        when(sysAccountBizService.existsByEmail("new@test.com")).thenReturn(false);

        Result<Boolean> result = sysAccountController.checkEmail("new@test.com");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysAccountBizService).existsByEmail("new@test.com");
    }
}
