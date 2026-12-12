package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysDeptMapper;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.vo.SysDeptTreeVO;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link SysDeptServiceImpl} 部门编码/层级/路径生成、校验、树构造与缓存清理。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysDeptServiceImplTest {

    @Mock
    private SysDeptMapper mapper;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache cache;

    @Mock
    private ObjectProvider<SysAccountBizService> sysAccountBizServiceProvider;

    private SysDeptServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysDeptServiceImpl(cacheManager, sysAccountBizServiceProvider);
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysDept dept(String name, UUID id, UUID parentId, String code) {
        SysDept dept = new SysDept();
        dept.setId(id);
        dept.setDeptName(name);
        dept.setParentId(parentId);
        dept.setDeptCode(code);
        dept.setDeptLevel(1);
        dept.setDeptPath("");
        dept.setStatus(1);
        dept.setSortOrder(0);
        return dept;
    }

    @Test
    void createCheck_topLevelGeneratesCodeLevelAndDefaults() {
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());

        SysDept entity = dept("总部", UUID.randomUUID(), null, null);
        entity.setStatus(null);
        entity.setSortOrder(null);
        SysDept result = service.createCheck(entity);

        assertEquals("DEPT001", result.getDeptCode());
        assertEquals(1, result.getDeptLevel());
        assertEquals("", result.getDeptPath());
        assertEquals(1, result.getStatus());
        assertEquals(0, result.getSortOrder());
        assertNull(result.getParentId());
    }

    @Test
    void createCheck_childUsesParentCodePrefixAndComputesLevelAndPath() {
        UUID parentId = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        SysDept parent = dept("研发部", parentId, null, "DEPT001");
        parent.setDeptLevel(2);
        parent.setDeptPath("ROOT");
        when(mapper.selectOneById(parentId)).thenReturn(parent);
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());

        SysDept child = dept("后端组", id, parentId, "");
        SysDept result = service.createCheck(child);

        assertEquals("DEPT001001", result.getDeptCode());
        assertEquals(3, result.getDeptLevel());
        assertEquals("ROOT,", result.getDeptPath());
    }

    @Test
    void createCheck_providedCodeIsKeptAndDuplicateCodeRejected() {
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L, 1L);
        SysDept entity = dept("总部", UUID.randomUUID(), null, "CUSTOM01");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.createCheck(entity));
        assertEquals("部门编码已存在: CUSTOM01", ex.getMessage());

        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        SysDept entity2 = dept("总部", UUID.randomUUID(), null, "CUSTOM02");
        assertEquals("CUSTOM02", service.createCheck(entity2).getDeptCode());
    }

    @Test
    void createCheck_rejectsDuplicateNameMissingParentAndStoppedParent() {
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        BusinessException dup = assertThrows(BusinessException.class,
                () -> service.createCheck(dept("总部", UUID.randomUUID(), null, null)));
        assertEquals("同级部门名称不能重复: 总部", dup.getMessage());

        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        UUID missingParent = UUID.randomUUID();
        BusinessException missing = assertThrows(BusinessException.class,
                () -> service.createCheck(dept("子", UUID.randomUUID(), missingParent, "X001")));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), missing.getCode());
        assertTrue(missing.getMessage().contains("父部门不存在"));

        SysDept stoppedParent = dept("停用父", missingParent, null, "P001");
        stoppedParent.setStatus(0);
        when(mapper.selectOneById(missingParent)).thenReturn(stoppedParent);
        BusinessException stopped = assertThrows(BusinessException.class,
                () -> service.createCheck(dept("子2", UUID.randomUUID(), missingParent, "X002")));
        assertEquals("父部门已停用，无法添加子部门", stopped.getMessage());
    }

    @Test
    void createCheck_parentCodeGenerationUsesConfiguredMaxSequence() {
        UUID parentId = UUID.randomUUID();
        SysDept parent = dept("父", parentId, null, "IT");
        parent.setDeptLevel(1);
        parent.setDeptPath("ROOT");
        when(mapper.selectOneById(parentId)).thenReturn(parent);
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        SysDept seq = new SysDept();
        seq.setDeptCode("IT012");
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(seq));

        SysDept child = dept("子", UUID.randomUUID(), parentId, null);
        assertEquals("IT013", service.createCheck(child).getDeptCode());
    }

    @Test
    void getMaxSequenceByParentId_parsesSuffixAndFallsBack() {
        SysDept seq = new SysDept();
        seq.setDeptCode("DEPT009");
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(seq));
        assertEquals(10, service.getMaxSequenceByParentId(null, "DEPT"));

        seq.setDeptCode("DEPTabc");
        assertEquals(1, service.getMaxSequenceByParentId(null, "DEPT"));

        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        assertEquals(1, service.getMaxSequenceByParentId(UUID.randomUUID(), "DEPT"));
    }

    @Test
    void updateCheck_missingEntityThrowsDataNotFound() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.updateCheck(dept("x", id, UUID.randomUUID(), "D1")));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("部门不存在，无法更新"));
    }

    @Test
    void updateCheck_parentUnchangedDoesNotMarkChildrenPathUpdate() {
        UUID id = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        SysDept existing = dept("研发", id, parentId, "D1");
        existing.setDeptPath("ROOT," + parentId);
        when(mapper.selectOneById(id)).thenReturn(existing);
        when(mapper.selectOneById(parentId)).thenReturn(dept("父", parentId, null, "P1"));

        SysDept update = dept("研发", id, parentId, "D1");
        SysDept result = service.updateCheck(update);
        assertFalse(result.isChildrenPathNeedUpdate());
    }

    @Test
    void updateCheck_parentChangedRegeneratesPathAndMarksChildren() {
        UUID id = UUID.randomUUID();
        UUID oldParent = UUID.randomUUID();
        UUID newParent = UUID.randomUUID();
        SysDept existing = dept("研发", id, oldParent, "D1");
        existing.setDeptPath("OLD,PATH");
        SysDept parent = dept("新父", newParent, null, "NP");
        parent.setDeptLevel(3);
        parent.setDeptPath("NPATH");
        when(mapper.selectOneById(id)).thenReturn(existing);
        when(mapper.selectOneById(newParent)).thenReturn(parent);

        SysDept update = dept("研发", id, newParent, "D1");
        SysDept result = service.updateCheck(update);
        assertTrue(result.isChildrenPathNeedUpdate());
        assertEquals(4, result.getDeptLevel());
        assertEquals("NPATH,", result.getDeptPath());
    }

    @Test
    void updateCheck_rejectsSelfParentAndMovingUnderDescendant() {
        UUID id = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        SysDept existing = dept("研发", id, parentId, "D1");
        existing.setDeptPath("ROOT," + id);
        when(mapper.selectOneById(id)).thenReturn(existing);

        SysDept selfParent = dept("研发", id, id, "D1");
        assertEquals("不能将部门设置为自己的父部门",
                assertThrows(BusinessException.class, () -> service.updateCheck(selfParent)).getMessage());

        UUID descendantId = UUID.randomUUID();
        SysDept descendant = dept("子", descendantId, id, "D2");
        descendant.setDeptPath("ROOT," + id + "," + descendantId);
        when(mapper.selectOneById(descendantId)).thenReturn(descendant);
        SysDept moved = dept("研发", id, descendantId, "D1");
        assertEquals("不能将部门移动到自己的子部门下",
                assertThrows(BusinessException.class, () -> service.updateCheck(moved)).getMessage());
    }

    @Test
    void updateCheck_rejectsDuplicateNameAmongSiblings() {
        UUID id = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        SysDept existing = dept("研发", id, parentId, "D1");
        existing.setDeptPath("ROOT");
        when(mapper.selectOneById(id)).thenReturn(existing);
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        SysDept update = dept("市场", id, parentId, "D1");
        assertEquals("同级部门名称不能重复: 市场",
                assertThrows(BusinessException.class, () -> service.updateCheck(update)).getMessage());
    }

    @Test
    void deleteCheck_validatesExistence() {
        UUID id = UUID.randomUUID();
        when(mapper.selectOneById(id)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.deleteCheck(id));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());

        SysDept entity = dept("x", id, null, "D1");
        when(mapper.selectOneById(id)).thenReturn(entity);
        assertSame(entity, service.deleteCheck(id));
    }

    @Test
    void createSuccess_completesTopLevelAndChildPaths() {
        UUID id = UUID.randomUUID();
        SysDept top = dept("总部", id, null, "D1");
        top.setDeptPath("");
        service.createSuccess(top);
        assertEquals(id.toString(), top.getDeptPath());
        verify(mapper).update(top);

        UUID childId = UUID.randomUUID();
        SysDept child = dept("子", childId, UUID.randomUUID(), "D2");
        child.setDeptPath("ROOT,");
        service.createSuccess(child);
        assertEquals("ROOT," + childId, child.getDeptPath());
        verify(mapper).update(child);

        SysDept unchanged = dept("子2", UUID.randomUUID(), UUID.randomUUID(), "D3");
        String path = "ROOT";
        unchanged.setDeptPath(path);
        service.createSuccess(unchanged);
        assertEquals(path, unchanged.getDeptPath());
    }

    @Test
    void updateSuccess_recursivelyUpdatesChildrenPaths() {
        UUID parentId = UUID.randomUUID();
        SysDept parent = dept("父", parentId, null, "P1");
        parent.setDeptLevel(2);
        parent.setDeptPath("ROOT," + parentId);
        parent.setChildrenPathNeedUpdate(true);

        SysDept child = dept("子", UUID.randomUUID(), parentId, "C1");
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(child), List.of());

        service.updateSuccess(parent);

        ArgumentCaptor<SysDept> captor = ArgumentCaptor.forClass(SysDept.class);
        verify(mapper).update(captor.capture());
        assertEquals("ROOT," + parentId + "," + child.getId(), captor.getValue().getDeptPath());
        assertEquals(3, child.getDeptLevel());
    }

    @Test
    void updateSuccess_skipsWhenFlagFalse() {
        SysDept dept = dept("x", UUID.randomUUID(), null, "D1");
        service.updateSuccess(dept);
        verify(mapper, never()).update(any());
    }

    @Test
    void queryHelpers_buildWrappersAndReturnBooleans() {
        UUID parentId = UUID.randomUUID();
        List<SysDept> rows = List.of(dept("子", UUID.randomUUID(), parentId, "C1"));
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(rows);
        assertSame(rows, service.listByParentId(parentId));
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        assertTrue(service.listByParentId(null).isEmpty());

        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        assertTrue(service.existsByNameAndParentId("研发", parentId));
        assertTrue(service.existsByNameAndParentIdExcludeId("研发", parentId, UUID.randomUUID()));
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertFalse(service.existsByNameAndParentId("研发", null));
    }

    @Test
    void existsByDeptCode_ignoresBlankCodes() {
        assertFalse(service.existsByDeptCode(null));
        assertFalse(service.existsByDeptCode("   "));
        verify(mapper, never()).selectCountByQuery(any());

        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        assertTrue(service.existsByDeptCode("DEPT001"));
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertFalse(service.existsByDeptCode("DEPT001"));
    }

    @Test
    void getTree_buildsHierarchyAndMapsFields() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        SysDept root = dept("总部", rootId, null, "D1");
        root.setLeaderAccountId(UUID.randomUUID());
        root.setPhone("13800000000");
        root.setEmail("a@b.com");
        root.setDeptLevel(1);
        root.setDeptPath("P");
        root.setSortOrder(2);
        SysDept child = dept("研发", childId, rootId, "D2");
        child.setDeptLevel(2);
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(Arrays.asList(child, root));

        List<SysDeptTreeVO> tree = service.getTree();
        assertEquals(1, tree.size());
        SysDeptTreeVO vo = tree.get(0);
        assertEquals(rootId, vo.getId());
        assertEquals("总部", vo.getDeptName());
        assertEquals("D1", vo.getDeptCode());
        assertEquals(root.getLeaderAccountId(), vo.getLeaderAccountId());
        assertEquals("13800000000", vo.getPhone());
        assertEquals("a@b.com", vo.getEmail());
        assertEquals(root.getStatus(), vo.getStatus());
        assertEquals(root.getSortOrder(), vo.getSortOrder());
        assertEquals(1, vo.getChildren().size());
        assertEquals(childId, vo.getChildren().get(0).getId());
    }

    @Test
    void getTree_emptyResultReturnsEmptyList() {
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        assertTrue(service.getTree().isEmpty());
    }

    @Test
    void createSuccess_updatesPathForTopLevelAndChild() {
        UUID id = UUID.randomUUID();
        SysDept top = dept("总部", id, null, "D1");
        top.setDeptPath("");
        service.createSuccess(top);
        assertEquals(id.toString(), top.getDeptPath());
        verify(mapper).update(top);

        UUID parentId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        SysDept child = dept("子", childId, parentId, "D2");
        child.setDeptPath("ROOT,");
        service.createSuccess(child);
        assertEquals("ROOT," + childId, child.getDeptPath());
        verify(mapper).update(child);
    }

    @Test
    void createSuccess_doesNotUpdateWhenChildPathAlreadyComplete() {
        SysDept child = dept("子", UUID.randomUUID(), UUID.randomUUID(), "D2");
        child.setDeptPath("ROOT,CHILD");
        service.createSuccess(child);
        assertEquals("ROOT,CHILD", child.getDeptPath());
        verify(mapper, never()).update(any());
    }

    @Test
    void updateSuccess_withoutFlagDoesNothing() {
        SysDept entity = dept("x", UUID.randomUUID(), null, "D1");
        service.updateSuccess(entity);
        verifyNoInteractions(mapper);
    }

    @Test
    void updateSuccess_withFlagRecursivelyUpdatesChildrenPaths() {
        UUID parentId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        UUID grandChildId = UUID.randomUUID();

        SysDept parent = dept("父", parentId, null, "P1");
        parent.setDeptLevel(2);
        parent.setDeptPath("ROOT");
        parent.setChildrenPathNeedUpdate(true);

        SysDept child = dept("子", childId, parentId, "C1");
        SysDept grandChild = dept("孙", grandChildId, childId, "G1");
        when(mapper.selectListByQuery(any(QueryWrapper.class)))
                .thenReturn(List.of(child), List.of(grandChild), List.of());

        service.updateSuccess(parent);

        assertEquals("ROOT," + childId, child.getDeptPath());
        assertEquals(3, child.getDeptLevel());
        assertEquals("ROOT," + childId + "," + grandChildId, grandChild.getDeptPath());
        assertEquals(4, grandChild.getDeptLevel());
        verify(mapper, times(2)).update(any(SysDept.class));
    }

    @Test
    void listByParentId_buildsNullAndNonNullConditions() {
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        service.listByParentId(null);
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        assertTrue(captor.getValue().toSQL().toLowerCase().contains("is null"),
                captor.getValue().toSQL());

        reset(mapper);
        UUID parentId = UUID.randomUUID();
        service.listByParentId(parentId);
        ArgumentCaptor<QueryWrapper> captor2 = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor2.capture());
        assertTrue(captor2.getValue().toSQL().contains(parentId.toString()),
                captor2.getValue().toSQL());
    }

    @Test
    void existsByDeptCode_shortCircuitsOnBlank() {
        assertFalse(service.existsByDeptCode(null));
        assertFalse(service.existsByDeptCode("   "));
        verify(mapper, never()).selectCountByQuery(any());

        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L);
        assertTrue(service.existsByDeptCode("DEPT001"));
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(0L);
        assertFalse(service.existsByDeptCode("DEPT002"));
    }

    @Test
    void existsByNameAndParentId_andExcludeId_delegateToCount() {
        UUID parentId = UUID.randomUUID();
        UUID excludeId = UUID.randomUUID();
        when(mapper.selectCountByQuery(any(QueryWrapper.class))).thenReturn(1L, 0L);
        assertTrue(service.existsByNameAndParentId("研发", parentId));
        assertFalse(service.existsByNameAndParentIdExcludeId("研发", null, excludeId));
    }

    @Test
    void clearCache_clearsCacheWhenPresent() {
        when(cacheManager.getCache("sys:dept:tree")).thenReturn(cache);
        service.clearCache();
        verify(cache).clear();

        when(cacheManager.getCache("sys:dept:tree")).thenReturn(null);
        assertDoesNotThrow(() -> service.clearCache());
    }
}
