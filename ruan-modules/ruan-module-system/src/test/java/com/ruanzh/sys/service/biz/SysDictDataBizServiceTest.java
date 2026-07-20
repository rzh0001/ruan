package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.dao.SysDictDataMapper;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataSimpleVO;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.sys.service.SysDictDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysDictDataBizService 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysDictDataBizService - 字典数据业务服务")
class SysDictDataBizServiceTest {

    @Mock
    private SysDictDataService sysDictDataService;

    @Mock
    private SysDictDataMapper sysDictDataMapper;

    @InjectMocks
    private SysDictDataBizService sysDictDataBizService;

    private SysDictData data1;
    private SysDictData data2;
    private SysDictData childData;

    @BeforeEach
    void setUp() {
        data1 = new SysDictData();
        data1.setId(1L);
        data1.setDictCode("gender");
        data1.setDictLabel("男");
        data1.setDictValue("0");
        data1.setParentId(0L);
        data1.setSortOrder(1);

        data2 = new SysDictData();
        data2.setId(2L);
        data2.setDictCode("gender");
        data2.setDictLabel("女");
        data2.setDictValue("1");
        data2.setParentId(0L);
        data2.setSortOrder(2);

        childData = new SysDictData();
        childData.setId(3L);
        childData.setDictCode("gender");
        childData.setDictLabel("未知");
        childData.setDictValue("2");
        childData.setParentId(1L);
        childData.setSortOrder(1);
    }

    private void mockMapper() {
        lenient().when(sysDictDataService.getMapper()).thenReturn(sysDictDataMapper);
    }

    // ========== getTreeByDictCode ==========

    @Test
    @DisplayName("getTreeByDictCode - 空数据返回空列表")
    void testGetTreeByDictCode_withEmptyData_shouldReturnEmptyList() {
        mockMapper();
        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysDictDataTreeVO> result = sysDictDataBizService.getTreeByDictCode("gender");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getTreeByDictCode - 父子数据构建树形结构")
    void testGetTreeByDictCode_withParentChild_shouldBuildTree() {
        mockMapper();
        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Arrays.asList(data1, childData));

        List<SysDictDataTreeVO> result = sysDictDataBizService.getTreeByDictCode("gender");

        assertEquals(1, result.size());
        assertEquals("男", result.get(0).getDictLabel());
        assertNotNull(result.get(0).getChildren());
        assertEquals(1, result.get(0).getChildren().size());
        assertEquals("未知", result.get(0).getChildren().get(0).getDictLabel());
    }

    // ========== getListByDictCode ==========

    @Test
    @DisplayName("getListByDictCode - 空数据返回空列表")
    void testGetListByDictCode_withEmptyData_shouldReturnEmptyList() {
        mockMapper();
        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysDictData> result = sysDictDataBizService.getListByDictCode("gender");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getListByDictCode - 返回字典数据列表")
    void testGetListByDictCode_withData_shouldReturnList() {
        mockMapper();
        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Arrays.asList(data1, data2));

        List<SysDictData> result = sysDictDataBizService.getListByDictCode("gender");

        assertEquals(2, result.size());
        assertEquals("男", result.get(0).getDictLabel());
        assertEquals("女", result.get(1).getDictLabel());
    }

    // ========== getAllGroupedByDictCode ==========

    @Test
    @DisplayName("getAllGroupedByDictCode - 按字典编码分组")
    void testGetAllGroupedByDictCode_shouldGroupByDictCode() {
        mockMapper();
        SysDictData statusData = new SysDictData();
        statusData.setId(4L);
        statusData.setDictCode("status");
        statusData.setDictLabel("启用");
        statusData.setDictValue("1");

        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Arrays.asList(data1, data2, statusData));

        Map<String, List<SysDictData>> result = sysDictDataBizService.getAllGroupedByDictCode();

        assertEquals(2, result.size());
        assertEquals(2, result.get("gender").size());
        assertEquals(1, result.get("status").size());
    }

    // ========== getAllGroupedSimple ==========

    @Test
    @DisplayName("getAllGroupedSimple - 返回精简 VO 分组")
    void testGetAllGroupedSimple_shouldReturnSimpleVO() {
        mockMapper();
        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Arrays.asList(data1, data2));

        Map<String, List<SysDictDataSimpleVO>> result = sysDictDataBizService.getAllGroupedSimple();

        assertEquals(1, result.size());
        assertEquals(2, result.get("gender").size());
        assertEquals("男", result.get("gender").get(0).dictLabel());
    }

    // ========== getDictLabel ==========

    @Test
    @DisplayName("getDictLabel - 找到返回标签")
    void testGetDictLabel_withFound_shouldReturnLabel() {
        mockMapper();
        when(sysDictDataMapper.selectOneByQuery(any())).thenReturn(data1);

        String label = sysDictDataBizService.getDictLabel("gender", "0");

        assertEquals("男", label);
    }

    @Test
    @DisplayName("getDictLabel - 未找到返回字典值")
    void testGetDictLabel_withNotFound_shouldReturnValue() {
        mockMapper();
        when(sysDictDataMapper.selectOneByQuery(any())).thenReturn(null);

        String label = sysDictDataBizService.getDictLabel("gender", "99");

        assertEquals("99", label);
    }

    @Test
    @DisplayName("getDictLabel - null 参数返回 dictValue")
    void testGetDictLabel_withNullParam_shouldReturnValue() {
        assertEquals("val", sysDictDataBizService.getDictLabel(null, "val"));
        assertNull(sysDictDataBizService.getDictLabel("code", null));
    }

    // ========== getDictValue ==========

    @Test
    @DisplayName("getDictValue - 找到返回值")
    void testGetDictValue_withFound_shouldReturnValue() {
        mockMapper();
        when(sysDictDataMapper.selectOneByQuery(any())).thenReturn(data1);

        String value = sysDictDataBizService.getDictValue("gender", "男");

        assertEquals("0", value);
    }

    @Test
    @DisplayName("getDictValue - 未找到返回标签")
    void testGetDictValue_withNotFound_shouldReturnLabel() {
        mockMapper();
        when(sysDictDataMapper.selectOneByQuery(any())).thenReturn(null);

        String value = sysDictDataBizService.getDictValue("gender", "未知标签");

        assertEquals("未知标签", value);
    }

    @Test
    @DisplayName("getDictValue - null 参数返回 dictLabel")
    void testGetDictValue_withNullParam_shouldReturnLabel() {
        assertEquals("val", sysDictDataBizService.getDictValue(null, "val"));
        assertNull(sysDictDataBizService.getDictValue("code", null));
    }

    // ========== existsDictValue ==========

    @Test
    @DisplayName("existsDictValue - 存在返回 true")
    void testExistsDictValue_withExists_shouldReturnTrue() {
        mockMapper();
        when(sysDictDataMapper.selectCountByQuery(any())).thenReturn(1L);

        boolean result = sysDictDataBizService.existsDictValue("gender", "0");

        assertTrue(result);
    }

    @Test
    @DisplayName("existsDictValue - 不存在返回 false")
    void testExistsDictValue_withNotExists_shouldReturnFalse() {
        mockMapper();
        when(sysDictDataMapper.selectCountByQuery(any())).thenReturn(0L);

        boolean result = sysDictDataBizService.existsDictValue("gender", "99");

        assertFalse(result);
    }

    @Test
    @DisplayName("existsDictValue - null 参数返回 false")
    void testExistsDictValue_withNullParam_shouldReturnFalse() {
        assertFalse(sysDictDataBizService.existsDictValue(null, "val"));
        assertFalse(sysDictDataBizService.existsDictValue("code", null));
    }

    // ========== refreshCache ==========

    @Test
    @DisplayName("refreshCache - 不抛异常")
    void testRefreshCache_shouldNotThrow() {
        assertDoesNotThrow(() -> sysDictDataBizService.refreshCache("gender"));
        assertDoesNotThrow(() -> sysDictDataBizService.refreshCache(null));
    }
}
