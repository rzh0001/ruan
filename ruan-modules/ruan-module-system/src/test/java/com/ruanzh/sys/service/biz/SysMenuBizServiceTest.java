package com.ruanzh.sys.service.biz;

import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.util.RedisUtil;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("SysMenuBizService - 菜单业务服务")
class SysMenuBizServiceTest {

    @Mock
    private SysMenuMapper sysMenuMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private SysMenuBizService sysMenuBizService;

    private SysMenu parentMenu;
    private SysMenu childMenu;

    @BeforeEach
    void setUp() {
        parentMenu = new SysMenu();
        parentMenu.setId(1L);
        parentMenu.setMenuName("系统管理");
        parentMenu.setMenuCode("system");
        parentMenu.setParentId(0L);
        parentMenu.setPermissionCode("system:admin");
        parentMenu.setSortOrder(1);

        childMenu = new SysMenu();
        childMenu.setId(2L);
        childMenu.setMenuName("用户管理");
        childMenu.setMenuCode("user");
        childMenu.setParentId(1L);
        childMenu.setPermissionCode("system:user:list");
        childMenu.setSortOrder(1);
    }

    // ========== getUserPermissions ==========

    @Test
    @DisplayName("getUserPermissions - 缓存命中返回缓存")
    void testGetUserPermissions_withCacheHit_shouldReturnCached() {
        List<String> cached = Arrays.asList("system:admin", "system:user:list");
        when(redisUtil.get("menu:permissions:1")).thenReturn(cached);

        List<String> result = sysMenuBizService.getUserPermissions(1L);

        assertEquals(2, result.size());
        verify(sysRoleMapper, never()).selectAccountMenus(any());
    }

    @Test
    @DisplayName("getUserPermissions - 缓存未命中查DB并写入缓存")
    void testGetUserPermissions_withCacheMiss_shouldQueryDB() {
        when(redisUtil.get("menu:permissions:1")).thenReturn(null);
        when(sysRoleMapper.selectAccountMenus(1L)).thenReturn(Arrays.asList(parentMenu, childMenu));

        List<String> result = sysMenuBizService.getUserPermissions(1L);

        assertEquals(2, result.size());
        assertTrue(result.contains("system:admin"));
        assertTrue(result.contains("system:user:list"));
        verify(redisUtil).set(eq("menu:permissions:1"), anyList(), eq(600L));
    }

    @Test
    @DisplayName("getUserPermissions - 去重 permissionCode")
    void testGetUserPermissions_shouldDeduplicate() {
        SysMenu dup = new SysMenu();
        dup.setId(3L);
        dup.setPermissionCode("system:admin");

        when(redisUtil.get("menu:permissions:1")).thenReturn(null);
        when(sysRoleMapper.selectAccountMenus(1L)).thenReturn(Arrays.asList(parentMenu, dup));

        List<String> result = sysMenuBizService.getUserPermissions(1L);

        assertEquals(1, result.size());
        assertEquals("system:admin", result.get(0));
    }

    @Test
    @DisplayName("getUserPermissions - null permissionCode 过滤掉")
    void testGetUserPermissions_shouldFilterNullPermissions() {
        SysMenu noPerm = new SysMenu();
        noPerm.setId(3L);
        noPerm.setPermissionCode(null);

        when(redisUtil.get("menu:permissions:1")).thenReturn(null);
        when(sysRoleMapper.selectAccountMenus(1L)).thenReturn(Arrays.asList(noPerm));

        List<String> result = sysMenuBizService.getUserPermissions(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getUserPermissions - 异常返回空列表")
    void testGetUserPermissions_withException_shouldReturnEmpty() {
        when(redisUtil.get("menu:permissions:1")).thenThrow(new RuntimeException("Redis error"));

        List<String> result = sysMenuBizService.getUserPermissions(1L);

        assertTrue(result.isEmpty());
    }

    // ========== getUserMenuTree ==========

    @Test
    @DisplayName("getUserMenuTree - 缓存命中返回缓存")
    void testGetUserMenuTree_withCacheHit_shouldReturnCached() {
        List<SysMenu> cached = Collections.singletonList(parentMenu);
        when(redisUtil.get("menu:tree:1")).thenReturn(cached);

        List<SysMenu> result = sysMenuBizService.getUserMenuTree(1L);

        assertEquals(1, result.size());
        verify(sysRoleMapper, never()).selectAccountMenus(any());
    }

    @Test
    @DisplayName("getUserMenuTree - 缓存未命中查DB")
    void testGetUserMenuTree_withCacheMiss_shouldQueryDB() {
        when(redisUtil.get("menu:tree:1")).thenReturn(null);
        when(sysRoleMapper.selectAccountMenus(1L)).thenReturn(Arrays.asList(parentMenu, childMenu));

        List<SysMenu> result = sysMenuBizService.getUserMenuTree(1L);

        assertEquals(2, result.size());
        verify(redisUtil).set(eq("menu:tree:1"), anyList(), eq(600L));
    }

    @Test
    @DisplayName("getUserMenuTree - 异常返回空列表")
    void testGetUserMenuTree_withException_shouldReturnEmpty() {
        when(redisUtil.get("menu:tree:1")).thenThrow(new RuntimeException("Redis error"));

        List<SysMenu> result = sysMenuBizService.getUserMenuTree(1L);

        assertTrue(result.isEmpty());
    }

    // ========== refreshUserMenuCache ==========

    @Test
    @DisplayName("refreshUserMenuCache - 清除两个缓存键")
    void testRefreshUserMenuCache_shouldDeleteBothCacheKeys() {
        sysMenuBizService.refreshUserMenuCache(1L);

        verify(redisUtil).delete("menu:permissions:1");
        verify(redisUtil).delete("menu:tree:1");
    }

    @Test
    @DisplayName("refreshUserMenuCache - 异常不抛出")
    void testRefreshUserMenuCache_withException_shouldNotThrow() {
        doThrow(new RuntimeException("Redis error")).when(redisUtil).delete(anyString());

        assertDoesNotThrow(() -> sysMenuBizService.refreshUserMenuCache(1L));
    }

    // ========== getMenuTree ==========

    @Test
    @DisplayName("getMenuTree - 空数据返回空列表")
    void testGetMenuTree_withEmptyData_shouldReturnEmptyList() {
        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysMenuTreeVO> tree = sysMenuBizService.getMenuTree();

        assertTrue(tree.isEmpty());
    }

    @Test
    @DisplayName("getMenuTree - 父子菜单构建树形结构")
    void testGetMenuTree_withParentAndChild_shouldBuildTree() {
        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(parentMenu, childMenu));

        List<SysMenuTreeVO> tree = sysMenuBizService.getMenuTree();

        assertEquals(1, tree.size());
        assertEquals("系统管理", tree.get(0).getMenuName());
        assertNotNull(tree.get(0).getChildren());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("用户管理", tree.get(0).getChildren().get(0).getMenuName());
    }

    @Test
    @DisplayName("getMenuTree - 异常返回空列表")
    void testGetMenuTree_withException_shouldReturnEmpty() {
        when(sysMenuMapper.selectListByQuery(any())).thenThrow(new RuntimeException("DB error"));

        List<SysMenuTreeVO> result = sysMenuBizService.getMenuTree();

        assertTrue(result.isEmpty());
    }
}
