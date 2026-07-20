package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.entity.SysAccountRole;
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
 * SysAccountRoleServiceImpl 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysAccountRoleServiceImpl - 用户角色关联表服务")
class SysAccountRoleServiceImplTest {

    @Mock
    private SysAccountRoleMapper sysAccountRoleMapper;

    private SysAccountRoleServiceImpl sysAccountRoleService;

    @BeforeEach
    void setUp() throws Exception {
        sysAccountRoleService = new SysAccountRoleServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysAccountRoleService, sysAccountRoleMapper);
    }

    @Test
    @DisplayName("save - 应委托 mapper 插入实体")
    void testSave_shouldInsert() {
        SysAccountRole entity = new SysAccountRole();
        when(sysAccountRoleMapper.insert(entity)).thenReturn(1);

        boolean result = sysAccountRoleService.save(entity);

        assertTrue(result);
        verify(sysAccountRoleMapper).insert(entity);
    }

    @Test
    @DisplayName("removeById - 应委托 mapper 删除")
    void testRemoveById_shouldDelete() {
        when(sysAccountRoleMapper.deleteById(1L)).thenReturn(1);

        boolean result = sysAccountRoleService.removeById(1L);

        assertTrue(result);
        verify(sysAccountRoleMapper).deleteById(1L);
    }

    @Test
    @DisplayName("removeByIds - 应委托 mapper 批量删除")
    void testRemoveByIds_shouldBatchDelete() {
        List<Long> ids = Arrays.asList(1L, 2L);
        when(sysAccountRoleMapper.deleteBatchByIds(ids)).thenReturn(1);

        boolean result = sysAccountRoleService.removeByIds(ids);

        assertTrue(result);
        verify(sysAccountRoleMapper).deleteBatchByIds(ids);
    }

    @Test
    @DisplayName("updateById - 应委托 mapper 更新")
    void testUpdateById_shouldUpdate() {
        SysAccountRole entity = new SysAccountRole();
        when(sysAccountRoleMapper.update(entity)).thenReturn(1);

        boolean result = sysAccountRoleService.updateById(entity);

        assertTrue(result);
        verify(sysAccountRoleMapper).update(entity);
    }

    @Test
    @DisplayName("getById - 应委托 mapper 查询")
    void testGetById_shouldReturnEntity() {
        SysAccountRole entity = new SysAccountRole();
        entity.setId(1L);
        when(sysAccountRoleMapper.selectOneById(1L)).thenReturn(entity);

        SysAccountRole result = sysAccountRoleService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(sysAccountRoleMapper).selectOneById(1L);
    }

    @Test
    @DisplayName("list - 应委托 mapper 查询列表")
    void testList_shouldReturnList() {
        when(sysAccountRoleMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(Arrays.asList(new SysAccountRole(), new SysAccountRole()));

        List<SysAccountRole> result = sysAccountRoleService.list();

        assertEquals(2, result.size());
        verify(sysAccountRoleMapper).selectListByQuery(any(QueryWrapper.class));
    }
}
