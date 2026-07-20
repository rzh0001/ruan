package com.ruanzh.sys.controller;

import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.dto.SysDictDataCreateDto;
import com.ruanzh.sys.entity.dto.SysDictDataQueryDto;
import com.ruanzh.sys.entity.dto.SysDictDataUpdateDto;
import com.ruanzh.sys.entity.vo.SysDictDataSimpleVO;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.sys.service.biz.SysDictDataBizService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysDictDataController 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysDictDataController - 字典数据控制器")
class SysDictDataControllerTest {

    @Mock
    private SysDictDataService sysDictDataService;

    @Mock
    private SysDictDataBizService sysDictDataBizService;

    @InjectMocks
    private SysDictDataController sysDictDataController;

    @Test
    @DisplayName("create - 应委托 service.createEntity")
    void testCreate_shouldCallService() {
        SysDictDataCreateDto dto = mock(SysDictDataCreateDto.class);
        SysDictData entity = new SysDictData();
        when(sysDictDataService.createEntity(any())).thenReturn(entity);

        Result<SysDictData> result = sysDictDataController.create(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysDictDataService).createEntity(any());
    }

    @Test
    @DisplayName("remove - 应委托 service.deleteEntity")
    void testRemove_shouldCallService() {
        when(sysDictDataService.deleteEntity(1L)).thenReturn(true);

        Result<Boolean> result = sysDictDataController.remove(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDictDataService).deleteEntity(1L);
    }

    @Test
    @DisplayName("removeBatch - 应委托 service.batchDeleteEntity")
    void testRemoveBatch_shouldCallService() {
        List<Long> ids = List.of(1L, 2L);
        when(sysDictDataService.batchDeleteEntity(ids)).thenReturn(true);

        Result<Boolean> result = sysDictDataController.removeBatch(ids);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDictDataService).batchDeleteEntity(ids);
    }

    @Test
    @DisplayName("update - 实体存在返回更新结果")
    void testUpdate_withExistingEntity_shouldReturnUpdated() {
        SysDictDataUpdateDto dto = mock(SysDictDataUpdateDto.class);
        when(dto.id()).thenReturn(1L);
        SysDictData existing = new SysDictData();
        existing.setId(1L);
        when(sysDictDataService.getById(1L)).thenReturn(existing);
        when(sysDictDataService.updateEntity(any())).thenReturn(existing);

        Result<SysDictData> result = sysDictDataController.update(dto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataService).getById(1L);
        verify(sysDictDataService).updateEntity(any());
    }

    @Test
    @DisplayName("update - 实体不存在返回错误")
    void testUpdate_withNonExistent_shouldReturnError() {
        SysDictDataUpdateDto dto = mock(SysDictDataUpdateDto.class);
        when(sysDictDataService.getById(any())).thenReturn(null);

        Result<SysDictData> result = sysDictDataController.update(dto);

        assertFalse(result.getCode() == 200 || result.getCode() == 0);
    }

    @Test
    @DisplayName("page - 应委托 service.pageWithQuery")
    void testPage_shouldCallService() {
        SysDictDataQueryDto queryDto = mock(SysDictDataQueryDto.class);
        when(queryDto.pageNum()).thenReturn(1);
        when(queryDto.pageSize()).thenReturn(10);

        Result<?> result = sysDictDataController.page(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataService).pageWithQuery(any(), eq(queryDto));
    }

    @Test
    @DisplayName("getInfo - 返回实体")
    void testGetInfo_shouldReturnEntity() {
        SysDictData entity = new SysDictData();
        entity.setId(1L);
        when(sysDictDataService.getEntityById(1L)).thenReturn(entity);

        Result<SysDictData> result = sysDictDataController.getInfo(1L);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(1L, result.getData().getId());
    }

    @Test
    @DisplayName("list - 应委托 service.listWithQuery")
    void testList_shouldCallService() {
        SysDictDataQueryDto queryDto = mock(SysDictDataQueryDto.class);
        when(sysDictDataService.listWithQuery(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysDictData>> result = sysDictDataController.list(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataService).listWithQuery(queryDto);
    }

    @Test
    @DisplayName("export - 应委托 service.exportData")
    void testExport_shouldCallService() {
        SysDictDataQueryDto queryDto = mock(SysDictDataQueryDto.class);
        when(sysDictDataService.exportData(queryDto)).thenReturn(Collections.emptyList());

        Result<List<SysDictData>> result = sysDictDataController.export(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataService).exportData(queryDto);
    }

    @Test
    @DisplayName("count - 应委托 service.countWithQuery")
    void testCount_shouldCallService() {
        SysDictDataQueryDto queryDto = mock(SysDictDataQueryDto.class);
        when(sysDictDataService.countWithQuery(queryDto)).thenReturn(42L);

        Result<Long> result = sysDictDataController.count(queryDto);

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals(42L, result.getData());
    }

    @Test
    @DisplayName("getTree - 应委托 service.getTree")
    void testGetTree_shouldCallService() {
        when(sysDictDataService.getTree()).thenReturn(Collections.emptyList());

        Result<List<SysDictDataTreeVO>> result = sysDictDataController.getTree();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertNotNull(result.getData());
        verify(sysDictDataService).getTree();
    }

    @Test
    @DisplayName("getTreeByDictCode - 应委托 bizService")
    void testGetTreeByDictCode_shouldCallBizService() {
        when(sysDictDataBizService.getTreeByDictCode("gender")).thenReturn(Collections.emptyList());

        Result<List<SysDictDataTreeVO>> result = sysDictDataController.getTreeByDictCode("gender");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataBizService).getTreeByDictCode("gender");
    }

    @Test
    @DisplayName("getListByDictCode - 应委托 bizService")
    void testGetListByDictCode_shouldCallBizService() {
        when(sysDictDataBizService.getListByDictCode("gender")).thenReturn(Collections.emptyList());

        Result<List<SysDictData>> result = sysDictDataController.getListByDictCode("gender");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataBizService).getListByDictCode("gender");
    }

    @Test
    @DisplayName("getAllGroupedByDictCode - 应委托 bizService")
    void testGetAllGroupedByDictCode_shouldCallBizService() {
        when(sysDictDataBizService.getAllGroupedByDictCode()).thenReturn(Collections.emptyMap());

        Result<Map<String, List<SysDictData>>> result = sysDictDataController.getAllGroupedByDictCode();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataBizService).getAllGroupedByDictCode();
    }

    @Test
    @DisplayName("getAllGroupedSimple - 应委托 bizService")
    void testGetAllGroupedSimple_shouldCallBizService() {
        when(sysDictDataBizService.getAllGroupedSimple()).thenReturn(Collections.emptyMap());

        Result<Map<String, List<SysDictDataSimpleVO>>> result = sysDictDataController.getAllGroupedSimple();

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataBizService).getAllGroupedSimple();
    }

    @Test
    @DisplayName("getDictLabel - 应委托 bizService")
    void testGetDictLabel_shouldCallBizService() {
        when(sysDictDataBizService.getDictLabel("gender", "0")).thenReturn("男");

        Result<String> result = sysDictDataController.getDictLabel("gender", "0");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals("男", result.getData());
        verify(sysDictDataBizService).getDictLabel("gender", "0");
    }

    @Test
    @DisplayName("getDictValue - 应委托 bizService")
    void testGetDictValue_shouldCallBizService() {
        when(sysDictDataBizService.getDictValue("gender", "男")).thenReturn("0");

        Result<String> result = sysDictDataController.getDictValue("gender", "男");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertEquals("0", result.getData());
        verify(sysDictDataBizService).getDictValue("gender", "男");
    }

    @Test
    @DisplayName("existsDictValue - 应委托 bizService")
    void testExistsDictValue_shouldCallBizService() {
        when(sysDictDataBizService.existsDictValue("gender", "0")).thenReturn(true);

        Result<Boolean> result = sysDictDataController.existsDictValue("gender", "0");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        assertTrue(result.getData());
        verify(sysDictDataBizService).existsDictValue("gender", "0");
    }

    @Test
    @DisplayName("refreshCache - 应委托 bizService")
    void testRefreshCache_shouldCallBizService() {
        Result<Void> result = sysDictDataController.refreshCache("gender");

        assertTrue(result.getCode() == 200 || result.getCode() == 0);
        verify(sysDictDataBizService).refreshCache("gender");
    }
}
