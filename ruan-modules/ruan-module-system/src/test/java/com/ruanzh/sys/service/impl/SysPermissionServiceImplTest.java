package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.util.RedisUtil;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SysPermissionServiceImpl - 权限服务")
class SysPermissionServiceImplTest {

    @Mock
    private SysPermissionMapper sysPermissionMapper;
    @Mock
    private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock
    private RedisUtil redisUtil;

    private SysPermissionServiceImpl sysPermissionService;

    @BeforeEach
    void setUp() throws Exception {
        sysPermissionService = new SysPermissionServiceImpl(sysRolePermissionMapper, redisUtil);
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysPermissionService, sysPermissionMapper);
    }

    @Test
    @DisplayName("getPermissionsByUserId - 返回权限列表")
    void testGetPermissionsByUserId_shouldReturnList() {
        SysPermission perm = new SysPermission();
        perm.setId(1L);
        perm.setPermissionCode("system:view");
        when(sysPermissionMapper.selectPermissionsByAccountId(1L))
                .thenReturn(Collections.singletonList(perm));

        List<SysPermission> result = sysPermissionService.getPermissionsByUserId(1L);

        assertEquals(1, result.size());
        assertEquals("system:view", result.get(0).getPermissionCode());
    }

    @Test
    @DisplayName("getPermissionsByRoleId - 返回权限列表")
    void testGetPermissionsByRoleId_shouldReturnList() {
        SysPermission perm = new SysPermission();
        perm.setId(1L);
        perm.setPermissionCode("role:view");
        when(sysPermissionMapper.selectPermissionsByRoleId(1L))
                .thenReturn(Collections.singletonList(perm));

        List<SysPermission> result = sysPermissionService.getPermissionsByRoleId(1L);

        assertEquals(1, result.size());
        assertEquals("role:view", result.get(0).getPermissionCode());
    }

    @Test
    @DisplayName("hasPermission - 用户拥有权限返回 true")
    void testHasPermission_withMatchingPermission_shouldReturnTrue() {
        when(sysPermissionMapper.selectPermissionCodesByAccountId(1L))
                .thenReturn(Arrays.asList("system:view", "system:edit"));
        when(redisUtil.get("permission:codes:1")).thenReturn(null);

        boolean result = sysPermissionService.hasPermission(1L, "system:view");

        assertTrue(result);
    }

    @Test
    @DisplayName("hasPermission - 用户没有权限返回 false")
    void testHasPermission_withoutPermission_shouldReturnFalse() {
        when(sysPermissionMapper.selectPermissionCodesByAccountId(1L))
                .thenReturn(Arrays.asList("system:view"));
        when(redisUtil.get("permission:codes:1")).thenReturn(null);

        boolean result = sysPermissionService.hasPermission(1L, "system:admin");

        assertFalse(result);
    }

    @Test
    @DisplayName("hasAnyPermission - 用户拥有至少一个权限返回 true")
    void testHasAnyPermission_withAnyMatch_shouldReturnTrue() {
        when(sysPermissionMapper.selectPermissionCodesByAccountId(1L))
                .thenReturn(Arrays.asList("system:view", "system:edit"));
        when(redisUtil.get("permission:codes:1")).thenReturn(null);

        boolean result = sysPermissionService.hasAnyPermission(1L,
                Arrays.asList("system:admin", "system:edit"));

        assertTrue(result);
    }

    @Test
    @DisplayName("hasAnyPermission - 用户没有任何权限返回 false")
    void testHasAnyPermission_withNoMatch_shouldReturnFalse() {
        when(sysPermissionMapper.selectPermissionCodesByAccountId(1L))
                .thenReturn(Arrays.asList("system:view"));
        when(redisUtil.get("permission:codes:1")).thenReturn(null);

        boolean result = sysPermissionService.hasAnyPermission(1L,
                Arrays.asList("system:admin", "system:delete"));

        assertFalse(result);
    }

    @Test
    @DisplayName("hasAnyPermission - 空权限列表返回 false")
    void testHasAnyPermission_withEmptyList_shouldReturnFalse() {
        boolean result = sysPermissionService.hasAnyPermission(1L, Collections.emptyList());

        assertFalse(result);
    }

    @Test
    @DisplayName("hasAnyPermission - null 权限列表返回 false")
    void testHasAnyPermission_withNullList_shouldReturnFalse() {
        boolean result = sysPermissionService.hasAnyPermission(1L, null);

        assertFalse(result);
    }

    @Test
    @DisplayName("getUserPermissionCodes - 缓存命中返回缓存数据")
    void testGetUserPermissionCodes_withCacheHit_shouldReturnCached() {
        List<String> cachedPermissions = Arrays.asList("system:view", "system:edit");
        when(redisUtil.get("permission:codes:1")).thenReturn((Object) cachedPermissions);

        List<String> result = sysPermissionService.getUserPermissionCodes(1L);

        assertEquals(2, result.size());
        assertTrue(result.contains("system:view"));
        verify(sysPermissionMapper, never()).selectPermissionCodesByAccountId(anyLong());
    }

    @Test
    @DisplayName("getUserPermissionCodes - 缓存未命中查询数据库并写入缓存")
    void testGetUserPermissionCodes_withCacheMiss_shouldQueryDbAndCache() {
        when(redisUtil.get("permission:codes:1")).thenReturn(null);
        when(sysPermissionMapper.selectPermissionCodesByAccountId(1L))
                .thenReturn(Arrays.asList("system:view", "system:edit"));

        List<String> result = sysPermissionService.getUserPermissionCodes(1L);

        assertEquals(2, result.size());
        verify(redisUtil).set(eq("permission:codes:1"), anyList(), eq(600L));
    }

    @Test
    @DisplayName("getUserPermissionCodes - 数据库返回 null 转为空列表")
    void testGetUserPermissionCodes_withNullFromDb_shouldReturnEmpty() {
        when(redisUtil.get("permission:codes:1")).thenReturn(null);
        when(sysPermissionMapper.selectPermissionCodesByAccountId(1L)).thenReturn(null);

        List<String> result = sysPermissionService.getUserPermissionCodes(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getPermissionsByType - 按类型查询")
    void testGetPermissionsByType_shouldQueryByType() {
        SysPermission perm = new SysPermission();
        perm.setId(1L);
        perm.setPermissionType(1);
        perm.setPermissionCode("api:test");
        perm.setStatus(1);
        when(sysPermissionMapper.selectListByQuery(any())).thenReturn(Collections.singletonList(perm));

        List<SysPermission> result = sysPermissionService.getPermissionsByType(1);

        assertEquals(1, result.size());
        assertEquals("api:test", result.get(0).getPermissionCode());
    }

    @Test
    @DisplayName("canDelete - 没有角色使用返回 true")
    void testCanDelete_withNoRoleUsage_shouldReturnTrue() {
        when(sysRolePermissionMapper.countRolesByPermissionId(1L)).thenReturn(0);

        boolean result = sysPermissionService.canDelete(1L);

        assertTrue(result);
    }

    @Test
    @DisplayName("canDelete - 有角色使用返回 false")
    void testCanDelete_withRoleUsage_shouldReturnFalse() {
        when(sysRolePermissionMapper.countRolesByPermissionId(1L)).thenReturn(2);

        boolean result = sysPermissionService.canDelete(1L);

        assertFalse(result);
    }

    @Test
    @DisplayName("refreshUserPermissionCache - 清除缓存")
    void testRefreshUserPermissionCache_shouldClearCache() {
        sysPermissionService.refreshUserPermissionCache(1L);

        verify(redisUtil).delete("permission:codes:1");
    }
}
