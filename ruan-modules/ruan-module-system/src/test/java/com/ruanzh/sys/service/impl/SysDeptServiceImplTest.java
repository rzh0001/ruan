package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * SysDeptServiceImpl 单元测试
 * <p>
 * 测试 updateSuccess 钩子、getTree 树构建、部门编码生成等关键逻辑
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysDeptServiceImpl - 部门服务关键逻辑")
class SysDeptServiceImplTest {

    @Mock
    private SysDeptMapper sysDeptMapper;

    private SysDeptServiceImpl sysDeptService;

    private SysDept parentDept;
    private SysDept childDept;

    @BeforeEach
    void setUp() throws Exception {
        // 手动创建实例并注入 mapper（继承自 ServiceImpl 的 protected 字段，Mockito @InjectMocks
        // 对父类泛型字段注入存在兼容性问题，因此手动反射注入）
        sysDeptService = new SysDeptServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysDeptService, sysDeptMapper);
        parentDept = new SysDept();
        parentDept.setId(1L);
        parentDept.setDeptName("总部");
        parentDept.setParentId(0L);
        parentDept.setDeptLevel(1);
        parentDept.setDeptPath("1");
        parentDept.setDeptCode("DEPT001");
        parentDept.setSortOrder(1);
        parentDept.setStatus(1);

        childDept = new SysDept();
        childDept.setId(2L);
        childDept.setDeptName("技术部");
        childDept.setParentId(1L);
        childDept.setDeptLevel(2);
        childDept.setDeptPath("1,2");
        childDept.setDeptCode("DEPT001001");
        childDept.setSortOrder(1);
        childDept.setStatus(1);
    }

    @Test
    @DisplayName("getTree - 空数据应返回空树")
    void testGetTree_withEmptyData_shouldReturnEmptyTree() {
        when(sysDeptMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysDeptTreeVO> tree = sysDeptService.getTree();

        assertNotNull(tree);
        assertTrue(tree.isEmpty(), "空数据应返回空树");
    }

    @Test
    @DisplayName("getTree - 父子部门应正确构建树形结构")
    void testGetTree_withParentAndChild_shouldBuildCorrectTree() {
        when(sysDeptMapper.selectListByQuery(any()))
                .thenReturn(Arrays.asList(parentDept, childDept));

        List<SysDeptTreeVO> tree = sysDeptService.getTree();

        assertNotNull(tree);
        assertEquals(1, tree.size(), "应有一个顶级部门");
        assertEquals("总部", tree.getFirst().getDeptName());

        List<SysDeptTreeVO> children = tree.getFirst().getChildren();
        assertNotNull(children);
        assertEquals(1, children.size(), "总部应有一个子部门");
        assertEquals("技术部", children.getFirst().getDeptName());
    }

    @Test
    @DisplayName("listByParentId - 应返回正确的子部门列表")
    void testListByParentId_shouldReturnChildren() {
        when(sysDeptMapper.selectListByQuery(any()))
                .thenReturn(Collections.singletonList(childDept));

        List<SysDept> children = sysDeptService.listByParentId(1L);

        assertEquals(1, children.size());
        assertEquals("技术部", children.getFirst().getDeptName());
        assertEquals(1L, children.getFirst().getParentId());
    }

    @Test
    @DisplayName("updateSuccess - childrenPathNeedUpdate=true 时调用 updateChildrenPaths")
    void testUpdateSuccess_withNeedUpdate_shouldTriggerUpdate() {
        parentDept.setChildrenPathNeedUpdate(true);
        // 避免递归调用，直接测钩子入口
        // 注意：updateSuccess 内部调用 updateChildrenPaths 会进一步调用 listByParentId
        // 这里只验证方法不会抛异常，且记录日志
        when(sysDeptMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        assertDoesNotThrow(() -> sysDeptService.updateSuccess(parentDept),
                "updateSuccess 不应抛异常");
        verify(sysDeptMapper, atLeastOnce()).selectListByQuery(any());
    }

    @Test
    @DisplayName("updateSuccess - childrenPathNeedUpdate=false 时不更新")
    void testUpdateSuccess_withoutNeedUpdate_shouldNotTriggerUpdate() {
        parentDept.setChildrenPathNeedUpdate(false);

        assertDoesNotThrow(() -> sysDeptService.updateSuccess(parentDept),
                "updateSuccess 不应抛异常");
        // 不应该调用任何数据库查询或更新
        verify(sysDeptMapper, never()).selectListByQuery(any());
    }

    @Test
    @DisplayName("existsByNameAndParentId - 应正确委托 Mapper 查询")
    void testExistsByNameAndParentId() {
        when(sysDeptMapper.selectCountByQuery(any())).thenReturn(1L);

        boolean exists = sysDeptService.existsByNameAndParentId("技术部", 1L);

        assertTrue(exists);
        verify(sysDeptMapper).selectCountByQuery(any());
    }

    @Test
    @DisplayName("existsByDeptCode - null/empty 应返回 false")
    void testExistsByDeptCode_withNullOrEmpty_shouldReturnFalse() {
        assertFalse(sysDeptService.existsByDeptCode(null));
        assertFalse(sysDeptService.existsByDeptCode(""));
        assertFalse(sysDeptService.existsByDeptCode("   "));
        verify(sysDeptMapper, never()).selectCountByQuery(any());
    }

    @Test
    @DisplayName("getMaxSequenceByParentId - 无同级时应返回1")
    void testGetMaxSequenceByParentId_withNoSiblings_shouldReturn1() {
        when(sysDeptMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        int maxSeq = sysDeptService.getMaxSequenceByParentId(1L, "DEPT");

        assertEquals(1, maxSeq, "无同级部门时序号应从 1 开始");
    }
}
