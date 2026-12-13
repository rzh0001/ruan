package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.dao.SysDataPermissionMapper;
import com.ruanzh.sys.entity.SysDataPermission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * {@link SysDataPermissionServiceImpl} 授权分配/回收、批量处理与查询委托行为。
 */
@ExtendWith(MockitoExtension.class)
class SysDataPermissionServiceImplTest {

    @Mock
    private SysDataPermissionMapper mapper;

    private SysDataPermissionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysDataPermissionServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
    }

    private SysDataPermission permission(UUID accountId, String dataType, UUID dataId) {
        SysDataPermission permission = new SysDataPermission();
        permission.setAccountId(accountId);
        permission.setDataType(dataType);
        permission.setDataId(dataId);
        permission.setPermissionType(1);
        permission.setStatus(1);
        return permission;
    }

    @Test
    void assignDataPermission_updatesExistingRecord() {
        UUID accountId = UUID.randomUUID();
        UUID dataId = UUID.randomUUID();
        SysDataPermission existing = permission(accountId, "dept", dataId);
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        when(mapper.update(existing)).thenReturn(1);

        service.assignDataPermission(accountId, "dept", dataId, 2);

        assertEquals(2, existing.getPermissionType());
        assertNotNull(existing.getUpdated());
        verify(mapper).update(existing);
        verify(mapper, never()).insert(any());
    }

    @Test
    void assignDataPermission_insertsNewRecord() {
        UUID accountId = UUID.randomUUID();
        UUID dataId = UUID.randomUUID();
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(mapper.insert(any(SysDataPermission.class))).thenReturn(1);

        service.assignDataPermission(accountId, "dept", dataId, 3);

        ArgumentCaptor<SysDataPermission> captor = ArgumentCaptor.forClass(SysDataPermission.class);
        verify(mapper).insert(captor.capture());
        SysDataPermission saved = captor.getValue();
        assertEquals(accountId, saved.getAccountId());
        assertEquals("dept", saved.getDataType());
        assertEquals(dataId, saved.getDataId());
        assertEquals(3, saved.getPermissionType());
        assertEquals(1, saved.getStatus());
        assertNotNull(saved.getCreated());
        assertNotNull(saved.getUpdated());
    }

    @Test
    void revokeDataPermission_updatesOnlyWhenPresent() {
        UUID accountId = UUID.randomUUID();
        UUID dataId = UUID.randomUUID();
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        service.revokeDataPermission(accountId, "dept", dataId);
        verify(mapper, never()).update(any());

        SysDataPermission existing = permission(accountId, "dept", dataId);
        when(mapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);
        service.revokeDataPermission(accountId, "dept", dataId);
        assertEquals(0, existing.getStatus());
        assertNotNull(existing.getUpdated());
        verify(mapper).update(existing);
    }

    @Test
    void getAccountDataPermissions_delegatesToList() {
        UUID accountId = UUID.randomUUID();
        List<SysDataPermission> rows = List.of(permission(accountId, "dept", UUID.randomUUID()));
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(rows);

        service.getAccountDataPermissions(accountId, "dept");

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("created"), sql);
        assertTrue(sql.contains("desc"), sql);
    }

    @Test
    void batchAssignPermission_handlesEmptyAndNonEmptyLists() {
        service.batchAssignPermission(null, "dept", UUID.randomUUID(), 1);
        service.batchAssignPermission(List.of(), "dept", UUID.randomUUID(), 1);
        verify(mapper, never()).insertBatch(anyList());

        List<UUID> accountIds = Arrays.asList(UUID.randomUUID(), UUID.randomUUID());
        when(mapper.insertBatch(anyList())).thenReturn(2);
        service.batchAssignPermission(accountIds, "dept", UUID.randomUUID(), 2);
        ArgumentCaptor<List<SysDataPermission>> captor = ArgumentCaptor.forClass(List.class);
        verify(mapper).insertBatch(captor.capture());
        assertEquals(2, captor.getValue().size());
        assertEquals(2, captor.getValue().get(0).getPermissionType());
        assertEquals(1, captor.getValue().get(1).getStatus());
    }

    @Test
    void hasDataPermission_delegatesToMapperCheck() {
        UUID accountId = UUID.randomUUID();
        UUID dataId = UUID.randomUUID();
        when(mapper.checkAccountDataPermission(accountId, "dept", dataId, 1)).thenReturn(1);
        assertTrue(service.hasDataPermission(accountId, "dept", dataId));
        when(mapper.checkAccountDataPermission(accountId, "dept", dataId, 1)).thenReturn(0);
        assertFalse(service.hasDataPermission(accountId, "dept", dataId));
    }

    @Test
    void getAccessibleDataIds_delegatesToMapperWithPermissionType() {
        UUID accountId = UUID.randomUUID();
        // 两参重载固定按 status=1 查询，三参重载原样透传 permissionType
        service.getAccessibleDataIds(accountId, "dept");
        service.getAccessibleDataIds(accountId, "dept", 1);
        service.getAccessibleDataIds(accountId, "dept", 2);
        verify(mapper, times(2)).selectAccessibleDataIds(accountId, "dept", 1);
        verify(mapper).selectAccessibleDataIds(accountId, "dept", 2);
    }

    @Test
    void getPermissionHistory_buildsQueryByTypeAndDataId() {
        UUID dataId = UUID.randomUUID();
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());

        service.getPermissionHistory("dept", dataId);

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).selectListByQuery(captor.capture());
        String sql = captor.getValue().toSQL().toLowerCase();
        assertTrue(sql.contains("data_type"), sql);
        assertTrue(sql.contains("data_id"), sql);
        assertTrue(sql.contains("created"), sql);
        assertTrue(sql.contains("desc"), sql);
    }

    @Test
    void clearAccountDataPermissions_skipsUpdateWhenNoPermissions() {
        UUID accountId = UUID.randomUUID();
        when(mapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(List.of());
        assertDoesNotThrow(() -> service.clearAccountDataPermissions(accountId));
        verify(mapper, never()).update(any(SysDataPermission.class));
        verify(mapper, never()).insert(any(SysDataPermission.class));
    }
}
