package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysDictDataMapper;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.vo.SysDictDataTreeVO;
import com.ruanzh.web.exception.BusinessException;
import com.mybatisflex.core.query.QueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SysDictDataServiceImpl - 字典数据服务关键逻辑")
class SysDictDataServiceImplTest {

    @Mock
    private SysDictDataMapper sysDictDataMapper;

    private SysDictDataServiceImpl sysDictDataService;

    private SysDictData parentDict;
    private SysDictData childDict;

    @BeforeEach
    void setUp() throws Exception {
        sysDictDataService = new SysDictDataServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysDictDataService, sysDictDataMapper);

        parentDict = new SysDictData();
        parentDict.setId(1L);
        parentDict.setDictCode("gender");
        parentDict.setDictLabel("性别");
        parentDict.setDictValue("0");
        parentDict.setParentId(0L);
        parentDict.setSortOrder(1);

        childDict = new SysDictData();
        childDict.setId(2L);
        childDict.setDictCode("male");
        childDict.setDictLabel("男");
        childDict.setDictValue("1");
        childDict.setParentId(1L);
        childDict.setSortOrder(1);
    }

    @Test
    @DisplayName("getTree - 空数据返回空列表")
    void testGetTree_withEmptyData_shouldReturnEmptyList() {
        when(sysDictDataMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysDictDataTreeVO> tree = sysDictDataService.getTree();

        assertNotNull(tree);
        assertTrue(tree.isEmpty());
    }

    @Test
    @DisplayName("getTree - 父子字典数据构建正确树形结构")
    void testGetTree_withParentAndChild_shouldBuildCorrectTree() {
        when(sysDictDataMapper.selectListByQuery(any()))
                .thenReturn(Arrays.asList(parentDict, childDict));

        List<SysDictDataTreeVO> tree = sysDictDataService.getTree();

        assertEquals(1, tree.size());
        assertEquals("性别", tree.getFirst().getDictLabel());
        assertNotNull(tree.getFirst().getChildren());
        assertEquals(1, tree.getFirst().getChildren().size());
        assertEquals("男", tree.getFirst().getChildren().get(0).getDictLabel());
    }

    @Test
    @DisplayName("getTree - 单层数据（无父子关系）返回平铺列表")
    void testGetTree_withFlatData_shouldReturnFlatList() {
        SysDictData item1 = new SysDictData();
        item1.setId(1L);
        item1.setDictLabel("A");
        item1.setParentId(0L);
        SysDictData item2 = new SysDictData();
        item2.setId(2L);
        item2.setDictLabel("B");
        item2.setParentId(0L);

        when(sysDictDataMapper.selectListByQuery(any()))
                .thenReturn(Arrays.asList(item1, item2));

        List<SysDictDataTreeVO> tree = sysDictDataService.getTree();

        assertEquals(2, tree.size());
    }

    @Test
    @DisplayName("getTree - null parentId 视为顶级节点")
    void testGetTree_withNullParentId_shouldTreatAsRoot() {
        SysDictData item = new SysDictData();
        item.setId(1L);
        item.setDictLabel("测试");
        item.setParentId(null);

        when(sysDictDataMapper.selectListByQuery(any()))
                .thenReturn(Collections.singletonList(item));

        List<SysDictDataTreeVO> tree = sysDictDataService.getTree();

        assertEquals(1, tree.size());
    }

    @Test
    @DisplayName("createCheck - 通过实体不变")
    void testCreateCheck_shouldReturnEntity() {
        SysDictData result = sysDictDataService.createCheck(parentDict);

        assertSame(parentDict, result);
    }

    @Test
    @DisplayName("updateCheck - 通过实体不变")
    void testUpdateCheck_shouldReturnEntity() {
        SysDictData result = sysDictDataService.updateCheck(parentDict);

        assertSame(parentDict, result);
    }

    @Test
    @DisplayName("deleteCheck - 实体存在返回实体")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysDictDataServiceImpl spyService = spy(sysDictDataService);
        doReturn(parentDict).when(spyService).getById(1L);

        SysDictData result = spyService.deleteCheck(1L);

        assertNotNull(result);
        assertEquals("gender", result.getDictCode());
    }

    @Test
    @DisplayName("deleteCheck - 实体不存在抛 BusinessException")
    void testDeleteCheck_withNonExistentId_shouldThrowBusinessException() {
        SysDictDataServiceImpl spyService = spy(sysDictDataService);
        doReturn(null).when(spyService).getById(any());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spyService.deleteCheck(999L));

        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("字典数据表不存在"));
    }
}
