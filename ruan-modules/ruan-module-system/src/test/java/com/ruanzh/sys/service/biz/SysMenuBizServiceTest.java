package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@link SysMenuBizService} 权限码提取、菜单查询与树形结构构造。
 */
@ExtendWith(MockitoExtension.class)
class SysMenuBizServiceTest {

    @Mock
    private SysMenuMapper sysMenuMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    private SysMenuBizService service;

    @BeforeEach
    void setUp() {
        service = new SysMenuBizService(sysMenuMapper, sysRoleMapper);
    }

    private SysMenu menu(String name, UUID id, UUID parentId, String permission) {
        SysMenu menu = new SysMenu();
        menu.setId(id);
        menu.setMenuName(name);
        menu.setMenuCode(name + "-code");
        menu.setParentId(parentId);
        menu.setMenuType(1);
        menu.setPath("/" + name);
        menu.setComponent(name + "/index");
        menu.setRedirect("/" + name + "/home");
        menu.setIcon("icon-" + name);
        menu.setTitle(name + "标题");
        menu.setIsHidden(0);
        menu.setIsCache(1);
        menu.setIsAffix(0);
        menu.setPermissionCode(permission);
        menu.setSortOrder(1);
        return menu;
    }

    @Test
    void getUserPermissions_filtersNullEmptyAndDuplicates() {
        UUID userId = UUID.randomUUID();
        when(sysRoleMapper.selectAccountMenus(userId)).thenReturn(Arrays.asList(
                menu("a", UUID.randomUUID(), null, "sys:a:list"),
                menu("b", UUID.randomUUID(), null, "sys:a:list"),
                menu("c", UUID.randomUUID(), null, null),
                menu("d", UUID.randomUUID(), null, "")));

        List<String> permissions = service.getUserPermissions(userId);
        assertEquals(List.of("sys:a:list"), permissions);
        verify(sysRoleMapper).selectAccountMenus(userId);
    }

    @Test
    void getUserPermissions_emptyMenusReturnsEmptyList() {
        UUID userId = UUID.randomUUID();
        when(sysRoleMapper.selectAccountMenus(userId)).thenReturn(List.of());
        assertTrue(service.getUserPermissions(userId).isEmpty());
    }

    @Test
    void getUserMenuTree_delegatesToRoleMapper() {
        UUID userId = UUID.randomUUID();
        List<SysMenu> menus = List.of(menu("a", UUID.randomUUID(), null, "sys:a"));
        when(sysRoleMapper.selectAccountMenus(userId)).thenReturn(menus);
        assertSame(menus, service.getUserMenuTree(userId));
    }

    @Test
    void refreshUserMenuCache_doesNotThrow() {
        assertDoesNotThrow(() -> service.refreshUserMenuCache(UUID.randomUUID()));
        verifyNoInteractions(sysMenuMapper, sysRoleMapper);
    }

    @Test
    void getMenuTree_buildsParentChildHierarchy() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        UUID grandChildId = UUID.randomUUID();
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(Arrays.asList(
                menu("grand", grandChildId, childId, "sys:grand"),
                menu("root", rootId, null, "sys:root"),
                menu("child", childId, rootId, "sys:child")));

        List<SysMenuTreeVO> tree = service.getMenuTree();
        assertEquals(1, tree.size());
        SysMenuTreeVO root = tree.get(0);
        assertEquals(rootId, root.getId());
        assertEquals("sys:root", root.getPermissionCode());
        assertEquals(1, root.getChildren().size());
        SysMenuTreeVO child = root.getChildren().get(0);
        assertEquals(childId, child.getId());
        assertEquals(1, child.getChildren().size());
        assertEquals(grandChildId, child.getChildren().get(0).getId());

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(sysMenuMapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("sort_order"), sql);
        assertTrue(sql.contains("id"), sql);
    }

    @Test
    void getMenuTree_mapsAllFieldsFromEntity() {
        SysMenu source = menu("root", UUID.randomUUID(), null, "sys:root:list");
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(source));

        SysMenuTreeVO vo = service.getMenuTree().get(0);
        assertEquals(source.getId(), vo.getId());
        assertEquals(source.getMenuName(), vo.getMenuName());
        assertEquals(source.getMenuCode(), vo.getMenuCode());
        assertEquals(source.getParentId(), vo.getParentId());
        assertEquals(source.getMenuType(), vo.getMenuType());
        assertEquals(source.getPath(), vo.getPath());
        assertEquals(source.getComponent(), vo.getComponent());
        assertEquals(source.getRedirect(), vo.getRedirect());
        assertEquals(source.getIcon(), vo.getIcon());
        assertEquals(source.getTitle(), vo.getTitle());
        assertEquals(source.getIsHidden(), vo.getIsHidden());
        assertEquals(source.getIsCache(), vo.getIsCache());
        assertEquals(source.getIsAffix(), vo.getIsAffix());
        assertEquals(source.getPermissionCode(), vo.getPermissionCode());
        assertEquals(source.getSortOrder(), vo.getSortOrder());
    }

    @Test
    void getMenuTree_orphanMenuIsNotReturnedAsRoot() {
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu("orphan", UUID.randomUUID(), UUID.randomUUID(), "sys:orphan")));
        assertTrue(service.getMenuTree().isEmpty());
    }

    @Test
    void getMenuTree_returnsEmptyListWhenMapperThrows() {
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class)))
                .thenThrow(new RuntimeException("db down"));
        List<SysMenuTreeVO> result = service.getMenuTree();
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getMenuTree_parentNameResolvedInMemoryFromSingleQuery() {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        when(sysMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of(
                menu("root", rootId, null, "sys:root"),
                menu("child", childId, rootId, "sys:child")));

        List<SysMenuTreeVO> tree = service.getMenuTree();

        assertEquals(1, tree.size());
        SysMenuTreeVO child = tree.get(0).getChildren().get(0);
        assertEquals("root", child.getParentName(), "父菜单名称必须来自本次全量查询的内存 Map");
        // 只查询一次全量菜单，不逐行点查父菜单（N+1 消除）
        verify(sysMenuMapper, times(1)).selectListByQuery(any(QueryWrapper.class));
        verifyNoMoreInteractions(sysMenuMapper, sysRoleMapper);
    }
}
