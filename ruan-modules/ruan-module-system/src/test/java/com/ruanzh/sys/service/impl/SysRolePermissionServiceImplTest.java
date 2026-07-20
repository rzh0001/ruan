package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysRolePermission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import com.mybatisflex.core.query.QueryWrapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SysRolePermissionServiceImpl 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysRolePermissionServiceImpl - 角色权限关联表服务")
class SysRolePermissionServiceImplTest {

    @Mock
    private SysRolePermissionMapper sysRolePermissionMapper;

    private SysRolePermissionServiceImpl sysRolePermissionService;

    @BeforeEach
    void setUp() throws Exception {
        sysRolePermissionService = new SysRolePermissionServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysRolePermissionService, sysRolePermissionMapper);
    }

    @Test
    @DisplayName("save - 应委托 mapper 插入实体")
    void testSave_shouldInsert() {
        SysRolePermission entity = new SysRolePermission();
        when(sysRolePermissionMapper.insert(entity)).thenReturn(1);

        boolean result = sysRolePermissionService.save(entity);

        assertTrue(result);
        verify(sysRolePermissionMapper).insert(entity);
    }

    @Test
    @DisplayName("removeById - 应委托 mapper 删除")
    void testRemoveById_shouldDelete() {
        when(sysRolePermissionMapper.deleteById(1L)).thenReturn(1);

        boolean result = sysRolePermissionService.removeById(1L);

        assertTrue(result);
        verify(sysRolePermissionMapper).deleteById(1L);
    }

    @Test
    @DisplayName("removeByIds - 应委托 mapper 批量删除")
    void testRemoveByIds_shouldBatchDelete() {
        List<Long> ids = Arrays.asList(1L, 2L);
        when(sysRolePermissionMapper.deleteBatchByIds(ids)).thenReturn(1);

        boolean result = sysRolePermissionService.removeByIds(ids);

        assertTrue(result);
        verify(sysRolePermissionMapper).deleteBatchByIds(ids);
    }

    @Test
    @DisplayName("updateById - 应委托 mapper 更新")
    void testUpdateById_shouldUpdate() {
        SysRolePermission entity = new SysRolePermission();
        when(sysRolePermissionMapper.update(entity)).thenReturn(1);

        boolean result = sysRolePermissionService.updateById(entity);

        assertTrue(result);
        verify(sysRolePermissionMapper).update(entity);
    }

    @Test
    @DisplayName("getById - 应委托 mapper 查询")
    void testGetById_shouldReturnEntity() {
        SysRolePermission entity = new SysRolePermission();
        entity.setId(1L);
        when(sysRolePermissionMapper.selectOneById(1L)).thenReturn(entity);

        SysRolePermission result = sysRolePermissionService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(sysRolePermissionMapper).selectOneById(1L);
    }

    @Test
    @DisplayName("list - 应委托 mapper 查询列表")
    void testList_shouldReturnList() {
        when(sysRolePermissionMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(Arrays.asList(new SysRolePermission(), new SysRolePermission()));

        List<SysRolePermission> result = sysRolePermissionService.list();

        assertEquals(2, result.size());
        verify(sysRolePermissionMapper).selectListByQuery(any(QueryWrapper.class));
    }
}
