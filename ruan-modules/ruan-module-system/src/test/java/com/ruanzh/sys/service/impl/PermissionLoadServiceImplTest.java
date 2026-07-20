package com.ruanzh.sys.service.impl;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.SysAccountBusinessService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.biz.SysMenuBizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PermissionLoadServiceImpl - 权限加载服务")
class PermissionLoadServiceImplTest {

    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private SysAccountBizService sysAccountBizService;
    @Mock
    private SysRoleService sysRoleService;
    @Mock
    private SysMenuBizService sysMenuBizService;
    @Mock
    private SysPermissionService sysPermissionService;
    @Mock
    private SysDeptService sysDeptService;
    @Mock
    private SysPositionService sysPositionService;
    @Mock
    private SysAccountBusinessService sysAccountBusinessService;

    @InjectMocks
    private PermissionLoadServiceImpl permissionLoadService;

    private SysAccount normalAccount;

    @BeforeEach
    void setUp() {
        normalAccount = new SysAccount();
        normalAccount.setId(1L);
        normalAccount.setLoginName("testuser");
        normalAccount.setNickname("测试用户");
        normalAccount.setMobile("13800138000");
        normalAccount.setEmail("test@example.com");
        normalAccount.setAvatar("/avatar/test.png");
        normalAccount.setDeptId(10L);
        normalAccount.setPositionId(20L);
        normalAccount.setStatus(1);
    }

    @Test
    @DisplayName("buildLoginAccount - null 输入返回 null")
    void testBuildLoginAccount_withNullInput_shouldReturnNull() {
        LoginAccount result = permissionLoadService.buildLoginAccount(null);

        assertNull(result);
    }

    @Test
    @DisplayName("buildLoginAccount - 正常流程构建完整 LoginAccount")
    void testBuildLoginAccount_shouldBuildCompleteLoginAccount() {
        SysRole role = new SysRole();
        role.setRoleCode("admin");
        role.setStatus(1);

        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.singletonList(role));
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Arrays.asList("menu:view", "menu:edit"));
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Arrays.asList("api:view", "api:edit"));
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Arrays.asList(10L, 11L));
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(false);

        LoginAccount result = permissionLoadService.buildLoginAccount(normalAccount);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("testuser", result.getLoginName());
        assertEquals("测试用户", result.getNickname());
        assertEquals("13800138000", result.getMobile());
        assertEquals("test@example.com", result.getEmail());
        assertNotNull(result.getPermissionLoadTime());
    }

    @Test
    @DisplayName("buildLoginAccount - 加载部门信息")
    void testBuildLoginAccount_withDeptId_shouldLoadDept() {
        SysDept dept = new SysDept();
        dept.setDeptName("研发部");
        dept.setDeptPath("/研发部");
        when(sysDeptService.getById(10L)).thenReturn(dept);
        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Collections.emptyList());
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(false);

        LoginAccount result = permissionLoadService.buildLoginAccount(normalAccount);

        assertEquals("研发部", result.getDeptName());
        assertEquals("/研发部", result.getDeptPath());
        verify(sysDeptService).getById(10L);
    }

    @Test
    @DisplayName("buildLoginAccount - 部门为 null 时跳过加载")
    void testBuildLoginAccount_withNullDeptId_shouldSkipDeptLoad() {
        normalAccount.setDeptId(null);
        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Collections.emptyList());
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(false);

        permissionLoadService.buildLoginAccount(normalAccount);

        verify(sysDeptService, never()).getById(any());
    }

    @Test
    @DisplayName("buildLoginAccount - 加载职位信息")
    void testBuildLoginAccount_withPositionId_shouldLoadPosition() {
        SysPosition position = new SysPosition();
        position.setPositionName("高级工程师");
        position.setPositionLevel(7);
        when(sysPositionService.getById(20L)).thenReturn(position);
        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Collections.emptyList());
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(false);

        LoginAccount result = permissionLoadService.buildLoginAccount(normalAccount);

        assertEquals("高级工程师", result.getPositionName());
        assertEquals(7, result.getPositionLevel());
        verify(sysPositionService).getById(20L);
    }

    @Test
    @DisplayName("buildLoginAccount - 职位为 null 时跳过加载")
    void testBuildLoginAccount_withNullPositionId_shouldSkipPositionLoad() {
        normalAccount.setPositionId(null);
        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Collections.emptyList());
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(false);

        permissionLoadService.buildLoginAccount(normalAccount);

        verify(sysPositionService, never()).getById(any());
    }

    @Test
    @DisplayName("buildLoginAccount - isDeptLeader 标志设置正确")
    void testBuildLoginAccount_shouldSetDeptLeaderFlag() {
        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Collections.emptyList());
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(true);

        LoginAccount result = permissionLoadService.buildLoginAccount(normalAccount);

        assertTrue(result.getIsDeptLeader());
        verify(sysAccountBusinessService).isDeptLeader(normalAccount);
    }

    @Test
    @DisplayName("loadUserRoles - 返回启用的角色编码")
    void testLoadUserRoles_shouldReturnActiveRoles() {
        SysRole activeRole = new SysRole();
        activeRole.setRoleCode("admin");
        activeRole.setStatus(1);
        SysRole inactiveRole = new SysRole();
        inactiveRole.setRoleCode("guest");
        inactiveRole.setStatus(0);

        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Arrays.asList(activeRole, inactiveRole));

        List<String> result = permissionLoadService.loadUserRoles(1L);

        assertEquals(1, result.size());
        assertTrue(result.contains("admin"));
        assertFalse(result.contains("guest"));
    }

    @Test
    @DisplayName("loadUserRoles - 异常时返回空列表")
    void testLoadUserRoles_withException_shouldReturnEmptyList() {
        when(sysRoleService.getRolesByUserId(1L)).thenThrow(new RuntimeException("DB error"));

        List<String> result = permissionLoadService.loadUserRoles(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("loadUserPermissions - 合并菜单权限和接口权限")
    void testLoadUserPermissions_shouldMergePermissions() {
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Arrays.asList("menu:view", "menu:edit"));
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Arrays.asList("api:view", "api:edit"));

        Set<String> result = permissionLoadService.loadUserPermissions(1L);

        assertEquals(4, result.size());
        assertTrue(result.contains("menu:view"));
        assertTrue(result.contains("api:edit"));
    }

    @Test
    @DisplayName("loadUserPermissions - 异常时返回空 Set")
    void testLoadUserPermissions_withException_shouldReturnEmptySet() {
        when(sysMenuBizService.getUserPermissions(1L)).thenThrow(new RuntimeException("error"));

        Set<String> result = permissionLoadService.loadUserPermissions(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("loadUserMenus - 正常返回")
    void testLoadUserMenus_shouldReturnMenus() {
        SysMenu menu = new SysMenu();
        menu.setId(1L);
        menu.setMenuName("系统管理");
        menu.setPath("/system");
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.singletonList(menu));

        List<Object> result = permissionLoadService.loadUserMenus(1L);

        assertNotNull(result);
    }

    @Test
    @DisplayName("loadUserMenus - 异常时返回空列表")
    void testLoadUserMenus_withException_shouldReturnEmptyList() {
        when(sysMenuBizService.getUserMenuTree(1L)).thenThrow(new RuntimeException("error"));

        List<Object> result = permissionLoadService.loadUserMenus(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("clearUserPermissionCache - 清除三种缓存")
    void testClearUserPermissionCache_shouldClearThreeCaches() {
        permissionLoadService.clearUserPermissionCache(1L);

        verify(sysAccountBizService).clearUserPermissionCache(1L);
        verify(sysMenuBizService).refreshUserMenuCache(1L);
        verify(sysPermissionService).refreshUserPermissionCache(1L);
    }

    @Test
    @DisplayName("clearUserPermissionCache - 异常时静默处理")
    void testClearUserPermissionCache_withException_shouldHandleGracefully() {
        doThrow(new RuntimeException("error")).when(sysAccountBizService).clearUserPermissionCache(1L);

        assertDoesNotThrow(() -> permissionLoadService.clearUserPermissionCache(1L));
    }

    @Test
    @DisplayName("clearUsersPermissionCache - 批量清除")
    void testClearUsersPermissionCache_shouldClearMultiple() {
        permissionLoadService.clearUsersPermissionCache(Arrays.asList(1L, 2L, 3L));

        verify(sysAccountBizService).clearUserPermissionCache(1L);
        verify(sysAccountBizService).clearUserPermissionCache(2L);
        verify(sysAccountBizService).clearUserPermissionCache(3L);
    }

    @Test
    @DisplayName("clearUsersPermissionCache - 空列表不处理")
    void testClearUsersPermissionCache_withEmptyList_shouldDoNothing() {
        permissionLoadService.clearUsersPermissionCache(Collections.emptyList());

        verify(sysAccountBizService, never()).clearUserPermissionCache(any());
    }

    @Test
    @DisplayName("clearUsersPermissionCache - null 不处理")
    void testClearUsersPermissionCache_withNull_shouldDoNothing() {
        permissionLoadService.clearUsersPermissionCache(null);

        verify(sysAccountBizService, never()).clearUserPermissionCache(any());
    }

    @Test
    @DisplayName("reloadUserPermissions - 用户存在清除缓存并重建")
    void testReloadUserPermissions_withExistingUser_shouldClearAndRebuild() {
        when(sysAccountService.getById(1L)).thenReturn(normalAccount);
        when(sysRoleService.getRolesByUserId(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserPermissions(1L)).thenReturn(Collections.emptyList());
        when(sysPermissionService.getUserPermissionCodes(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBizService.getUserAccessibleDeptIds(1L)).thenReturn(Collections.emptyList());
        when(sysMenuBizService.getUserMenuTree(1L)).thenReturn(Collections.emptyList());
        when(sysAccountBusinessService.isDeptLeader(normalAccount)).thenReturn(false);

        LoginAccount result = permissionLoadService.reloadUserPermissions(1L);

        assertNotNull(result);
        assertEquals("testuser", result.getLoginName());
        verify(sysAccountBizService).clearUserPermissionCache(1L);
    }

    @Test
    @DisplayName("reloadUserPermissions - 用户不存在返回 null")
    void testReloadUserPermissions_withNonExistentUser_shouldReturnNull() {
        when(sysAccountService.getById(99L)).thenReturn(null);

        LoginAccount result = permissionLoadService.reloadUserPermissions(99L);

        assertNull(result);
    }
}
