package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.paginate.Page;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysDictData;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.entity.vo.SysAccountVO;
import com.ruanzh.sys.entity.vo.SysDeptVO;
import com.ruanzh.sys.entity.vo.SysDictDataVO;
import com.ruanzh.sys.entity.vo.SysMenuVO;
import com.ruanzh.sys.entity.vo.SysPositionVO;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.sys.service.SysDictDataService;
import com.ruanzh.sys.service.SysMenuService;
import com.ruanzh.sys.service.SysPositionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link SysVoConverter} 批量转换：整页外键一次 listByIds 建 Map，逐行不再 getById（N+1 消除）。
 */
@ExtendWith(MockitoExtension.class)
class SysVoConverterBatchTest {

    @Mock
    private SysDeptService sysDeptService;
    @Mock
    private SysPositionService sysPositionService;
    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private SysMenuService sysMenuService;
    @Mock
    private SysDictDataService sysDictDataService;

    @InjectMocks
    private SysVoConverter converter;

    @Test
    void accountList_batchesDeptAndPositionLookups() {
        UUID d1 = UUID.randomUUID();
        UUID d2 = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        List<SysAccount> accounts = List.of(
                account("a1", d1, p1),
                account("a2", d2, p1),
                account("a3", d1, null)); // 共享 d1、p1，3 行 4 个外键

        when(sysDeptService.listByIds(anyCollection())).thenReturn(List.of(
                dept(d1, "研发部"), dept(d2, "测试部")));
        when(sysPositionService.listByIds(anyCollection())).thenReturn(List.of(
                position(p1, "工程师")));

        List<SysAccountVO> result = converter.toAccountVOList(accounts);

        assertEquals(3, result.size());
        assertEquals("研发部", result.get(0).deptName());
        assertEquals("工程师", result.get(0).positionName());
        assertEquals("测试部", result.get(1).deptName());
        assertEquals("工程师", result.get(1).positionName());
        assertEquals("研发部", result.get(2).deptName());
        assertNull(result.get(2).positionName());

        // 关键断言：每类依赖只批量查一次，且逐行 getById 为零
        verify(sysDeptService, times(1)).listByIds(anyCollection());
        verify(sysPositionService, times(1)).listByIds(anyCollection());
        verify(sysDeptService, never()).getById(any());
        verify(sysPositionService, never()).getById(any());

        ArgumentCaptor<Collection<UUID>> deptIdsCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(sysDeptService).listByIds(deptIdsCaptor.capture());
        assertEquals(new HashSet<>(List.of(d1, d2)), new HashSet<>(deptIdsCaptor.getValue()),
                "应一次批量查询去重后的全部 deptId");
    }

    @Test
    void deptList_batchesParentAndLeaderLookups() {
        UUID root = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        SysDept child = dept(deptId, "子部门");
        child.setParentId(root);
        child.setLeaderAccountId(leaderId);

        SysDept parent = dept(root, "总部");
        when(sysDeptService.listByIds(anyCollection())).thenReturn(List.of(parent));
        SysAccount leader = new SysAccount();
        leader.setId(leaderId);
        leader.setNickname("张主管");
        when(sysAccountService.listByIds(anyCollection())).thenReturn(List.of(leader));

        List<SysDeptVO> result = converter.toDeptVOList(List.of(child));

        assertEquals(1, result.size());
        assertEquals("总部", result.get(0).parentName());
        assertEquals("张主管", result.get(0).leaderName());

        verify(sysDeptService, times(1)).listByIds(anyCollection());
        verify(sysAccountService, times(1)).listByIds(anyCollection());
        verify(sysDeptService, never()).getById(any());
        verify(sysAccountService, never()).getById(any());
    }

    @Test
    void positionList_batchesDeptLookup() {
        UUID deptId = UUID.randomUUID();
        when(sysDeptService.listByIds(anyCollection())).thenReturn(List.of(dept(deptId, "研发部")));
        SysPosition p1 = position(UUID.randomUUID(), "工程师");
        p1.setDeptId(deptId);
        SysPosition p2 = position(UUID.randomUUID(), "测试");
        p2.setDeptId(deptId);

        List<SysPositionVO> result = converter.toPositionVOList(List.of(p1, p2));

        assertEquals(2, result.size());
        assertEquals("研发部", result.get(0).deptName());
        assertEquals("研发部", result.get(1).deptName());
        verify(sysDeptService, times(1)).listByIds(anyCollection());
        verify(sysDeptService, never()).getById(any());
    }

    @Test
    void dictDataList_batchesParentLookup() {
        UUID parentId = UUID.randomUUID();
        SysDictData parent = new SysDictData();
        parent.setId(parentId);
        parent.setDictLabel("父标签");
        SysDictData c1 = new SysDictData();
        c1.setId(UUID.randomUUID());
        c1.setParentId(parentId);
        c1.setDictLabel("子标签");
        SysDictData c2 = new SysDictData();
        c2.setId(UUID.randomUUID());
        c2.setDictLabel("顶级");

        when(sysDictDataService.listByIds(anyCollection())).thenReturn(List.of(parent));

        List<SysDictDataVO> result = converter.toDictDataVOList(List.of(c1, c2));

        assertEquals("父标签", result.get(0).parentLabel());
        assertEquals("顶级", result.get(1).parentLabel(), "顶级节点回退为自身标签");
        verify(sysDictDataService, times(1)).listByIds(anyCollection());
        verify(sysDictDataService, never()).getById(any());
    }

    @Test
    void menuList_batchesParentLookup() {
        UUID rootId = UUID.randomUUID();
        SysMenu root = new SysMenu();
        root.setId(rootId);
        root.setMenuName("系统管理");
        SysMenu child = new SysMenu();
        child.setId(UUID.randomUUID());
        child.setMenuName("用户管理");
        child.setParentId(rootId);

        when(sysMenuService.listByIds(anyCollection())).thenReturn(List.of(root));

        List<SysMenuVO> result = converter.toMenuVOList(List.of(child));

        assertEquals("系统管理", result.get(0).parentName());
        verify(sysMenuService, times(1)).listByIds(anyCollection());
        verify(sysMenuService, never()).getById(any());
    }

    @Test
    void emptyOrNullList_noLookups() {
        assertNull(converter.toAccountVOList(null));
        assertTrue(converter.toAccountVOList(List.of()).isEmpty());
        verifyNoInteractions(sysDeptService, sysPositionService, sysAccountService,
                sysMenuService, sysDictDataService);
    }

    @Test
    void nullForeignKeys_skipLookups() {
        SysAccount a = account("a", null, null);
        assertEquals(1, converter.toAccountVOList(List.of(a)).size());
        verifyNoInteractions(sysDeptService, sysPositionService);
    }

    @Test
    void pageConversion_usesBatchAndKeepsMetadata() {
        UUID d1 = UUID.randomUUID();
        UUID d2 = UUID.randomUUID();
        List<SysAccount> records = Arrays.asList(account("a1", d1, null), account("a2", d2, null));
        Page<SysAccount> page = new Page<>(records, 3, 20, 57);
        when(sysDeptService.listByIds(anyCollection())).thenReturn(List.of(dept(d1, "研发部"), dept(d2, "测试部")));

        Page<SysAccountVO> result = converter.toAccountVOPage(page);

        assertEquals(3, result.getPageNumber());
        assertEquals(20, result.getPageSize());
        assertEquals(57, result.getTotalRow());
        assertEquals(2, result.getRecords().size());
        assertEquals("研发部", result.getRecords().get(0).deptName());
        assertEquals("测试部", result.getRecords().get(1).deptName());
        verify(sysDeptService, times(1)).listByIds(anyCollection());
        verify(sysDeptService, never()).getById(any());
    }

    @Test
    void singleEntityConversion_stillResolvesByBatchQuery() {
        UUID d1 = UUID.randomUUID();
        when(sysDeptService.listByIds(anyCollection())).thenReturn(List.of(dept(d1, "研发部")));

        SysAccountVO vo = converter.toAccountVO(account("a", d1, null));

        assertEquals("研发部", vo.deptName());
        verify(sysDeptService, times(1)).listByIds(anyCollection());
        verify(sysDeptService, never()).getById(any());
    }

    private static SysAccount account(String loginName, UUID deptId, UUID positionId) {
        SysAccount a = new SysAccount();
        a.setId(UUID.randomUUID());
        a.setLoginName(loginName);
        a.setDeptId(deptId);
        a.setPositionId(positionId);
        return a;
    }

    private static SysDept dept(UUID id, String name) {
        SysDept d = new SysDept();
        d.setId(id);
        d.setDeptName(name);
        return d;
    }

    private static SysPosition position(UUID id, String name) {
        SysPosition p = new SysPosition();
        p.setId(id);
        p.setPositionName(name);
        return p;
    }
}
