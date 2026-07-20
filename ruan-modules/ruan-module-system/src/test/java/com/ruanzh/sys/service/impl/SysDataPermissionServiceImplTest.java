package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.SysDataPermissionMapper;
import com.ruanzh.sys.entity.SysDataPermission;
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
@DisplayName("SysDataPermissionServiceImpl - 数据权限服务")
class SysDataPermissionServiceImplTest {

    @Mock
    private SysDataPermissionMapper sysDataPermissionMapper;

    private SysDataPermissionServiceImpl sysDataPermissionService;

    @BeforeEach
    void setUp() throws Exception {
        sysDataPermissionService = new SysDataPermissionServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysDataPermissionService, sysDataPermissionMapper);
    }

    @Test
    @DisplayName("assignDataPermission - 已存在权限则更新")
    void testAssignDataPermission_withExisting_shouldUpdate() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        SysDataPermission existing = new SysDataPermission();
        existing.setId(1L);
        existing.setPermissionType(1);
        doReturn(existing).when(spyService).getOne(any(QueryWrapper.class));
        doReturn(true).when(spyService).updateById(any(SysDataPermission.class));

        spyService.assignDataPermission(1L, "dept", 10L, 2);

        verify(spyService).updateById(any(SysDataPermission.class));
        assertEquals(2, existing.getPermissionType());
    }

    @Test
    @DisplayName("assignDataPermission - 不存在则创建新权限")
    void testAssignDataPermission_withoutExisting_shouldCreate() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        doReturn(null).when(spyService).getOne(any(QueryWrapper.class));
        doReturn(true).when(spyService).save(any(SysDataPermission.class));

        spyService.assignDataPermission(1L, "dept", 10L, 2);

        verify(spyService).save(any(SysDataPermission.class));
    }

    @Test
    @DisplayName("revokeDataPermission - 存在则标记 status=0")
    void testRevokeDataPermission_withExisting_shouldSetStatusZero() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        SysDataPermission existing = new SysDataPermission();
        existing.setId(1L);
        existing.setStatus(1);
        doReturn(existing).when(spyService).getOne(any(QueryWrapper.class));
        doReturn(true).when(spyService).updateById(any(SysDataPermission.class));

        spyService.revokeDataPermission(1L, "dept", 10L);

        assertEquals(0, existing.getStatus());
        verify(spyService).updateById(existing);
    }

    @Test
    @DisplayName("revokeDataPermission - 不存在则不操作")
    void testRevokeDataPermission_withoutExisting_shouldDoNothing() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        doReturn(null).when(spyService).getOne(any(QueryWrapper.class));

        spyService.revokeDataPermission(1L, "dept", 10L);

        verify(spyService, never()).updateById(any());
    }

    @Test
    @DisplayName("getAccountDataPermissions - 返回指定账户和类型的权限列表")
    void testGetAccountDataPermissions_shouldReturnPermissionsList() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        SysDataPermission p1 = new SysDataPermission();
        p1.setId(1L);
        List<SysDataPermission> expected = Collections.singletonList(p1);
        doReturn(expected).when(spyService).list(any(QueryWrapper.class));

        List<SysDataPermission> result = spyService.getAccountDataPermissions(1L, "dept");

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("batchAssignPermission - 批量分配权限")
    void testBatchAssignPermission_shouldAssignToAllAccounts() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        doReturn(true).when(spyService).saveBatch(any());

        spyService.batchAssignPermission(Arrays.asList(1L, 2L, 3L), "dept", 10L, 2);

        verify(spyService).saveBatch(any());
    }

    @Test
    @DisplayName("batchAssignPermission - 空账户列表不操作")
    void testBatchAssignPermission_withEmptyList_shouldDoNothing() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);

        spyService.batchAssignPermission(Collections.emptyList(), "dept", 10L, 2);

        verify(spyService, never()).saveBatch(any());
    }

    @Test
    @DisplayName("hasDataPermission - 存在返回 true")
    void testHasDataPermission_withExisting_shouldReturnTrue() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        doReturn(1L).when(spyService).count(any(QueryWrapper.class));

        assertTrue(spyService.hasDataPermission(1L, "dept", 10L));
    }

    @Test
    @DisplayName("hasDataPermission - 不存在返回 false")
    void testHasDataPermission_withoutExisting_shouldReturnFalse() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        doReturn(0L).when(spyService).count(any(QueryWrapper.class));

        assertFalse(spyService.hasDataPermission(1L, "dept", 10L));
    }

    @Test
    @DisplayName("getAccessibleDataIds - 委托 mapper 查询")
    void testGetAccessibleDataIds_shouldDelegateToMapper() {
        List<Long> expected = Arrays.asList(1L, 2L, 3L);
        when(sysDataPermissionMapper.selectAccessibleDataIds(1L, "dept")).thenReturn(expected);

        List<Long> result = sysDataPermissionService.getAccessibleDataIds(1L, "dept");

        assertEquals(expected, result);
        verify(sysDataPermissionMapper).selectAccessibleDataIds(1L, "dept");
    }

    @Test
    @DisplayName("getPermissionHistory - 返回历史记录")
    void testGetPermissionHistory_shouldReturnHistory() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        SysDataPermission p = new SysDataPermission();
        p.setId(1L);
        List<SysDataPermission> expected = Collections.singletonList(p);
        doReturn(expected).when(spyService).list(any(QueryWrapper.class));

        List<SysDataPermission> result = spyService.getPermissionHistory("dept", 10L);

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("clearAccountDataPermissions - 清理账户所有权限")
    void testClearAccountDataPermissions_shouldClearAllPermissions() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        SysDataPermission p1 = new SysDataPermission();
        p1.setId(1L);
        SysDataPermission p2 = new SysDataPermission();
        p2.setId(2L);
        doReturn(Arrays.asList(p1, p2)).when(spyService).list(any(QueryWrapper.class));
        doReturn(true).when(spyService).updateBatch(any());

        spyService.clearAccountDataPermissions(1L);

        assertEquals(0, p1.getStatus());
        assertEquals(0, p2.getStatus());
        verify(spyService).updateBatch(any());
    }

    @Test
    @DisplayName("clearAccountDataPermissions - 无权限不操作")
    void testClearAccountDataPermissions_withNoPermissions_shouldDoNothing() {
        SysDataPermissionServiceImpl spyService = spy(sysDataPermissionService);
        doReturn(Collections.emptyList()).when(spyService).list(any(QueryWrapper.class));

        spyService.clearAccountDataPermissions(1L);

        verify(spyService, never()).updateBatch(any());
    }
}
