package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.entity.SysRoleMenu;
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
 * SysRoleMenuServiceImpl 单元测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SysRoleMenuServiceImpl - 角色菜单关联表服务")
class SysRoleMenuServiceImplTest {

    @Mock
    private SysRoleMenuMapper sysRoleMenuMapper;

    private SysRoleMenuServiceImpl sysRoleMenuService;

    @BeforeEach
    void setUp() throws Exception {
        sysRoleMenuService = new SysRoleMenuServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysRoleMenuService, sysRoleMenuMapper);
    }

    @Test
    @DisplayName("save - 应委托 mapper 插入实体")
    void testSave_shouldInsert() {
        SysRoleMenu entity = new SysRoleMenu();
        when(sysRoleMenuMapper.insert(entity)).thenReturn(1);

        boolean result = sysRoleMenuService.save(entity);

        assertTrue(result);
        verify(sysRoleMenuMapper).insert(entity);
    }

    @Test
    @DisplayName("removeById - 应委托 mapper 删除")
    void testRemoveById_shouldDelete() {
        when(sysRoleMenuMapper.deleteById(1L)).thenReturn(1);

        boolean result = sysRoleMenuService.removeById(1L);

        assertTrue(result);
        verify(sysRoleMenuMapper).deleteById(1L);
    }

    @Test
    @DisplayName("removeByIds - 应委托 mapper 批量删除")
    void testRemoveByIds_shouldBatchDelete() {
        List<Long> ids = Arrays.asList(1L, 2L);
        when(sysRoleMenuMapper.deleteBatchByIds(ids)).thenReturn(1);

        boolean result = sysRoleMenuService.removeByIds(ids);

        assertTrue(result);
        verify(sysRoleMenuMapper).deleteBatchByIds(ids);
    }

    @Test
    @DisplayName("updateById - 应委托 mapper 更新")
    void testUpdateById_shouldUpdate() {
        SysRoleMenu entity = new SysRoleMenu();
        when(sysRoleMenuMapper.update(entity)).thenReturn(1);

        boolean result = sysRoleMenuService.updateById(entity);

        assertTrue(result);
        verify(sysRoleMenuMapper).update(entity);
    }

    @Test
    @DisplayName("getById - 应委托 mapper 查询")
    void testGetById_shouldReturnEntity() {
        SysRoleMenu entity = new SysRoleMenu();
        entity.setId(1L);
        when(sysRoleMenuMapper.selectOneById(1L)).thenReturn(entity);

        SysRoleMenu result = sysRoleMenuService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(sysRoleMenuMapper).selectOneById(1L);
    }

    @Test
    @DisplayName("list - 应委托 mapper 查询列表")
    void testList_shouldReturnList() {
        when(sysRoleMenuMapper.selectListByQuery(any(QueryWrapper.class))).thenReturn(Arrays.asList(new SysRoleMenu(), new SysRoleMenu()));

        List<SysRoleMenu> result = sysRoleMenuService.list();

        assertEquals(2, result.size());
        verify(sysRoleMenuMapper).selectListByQuery(any(QueryWrapper.class));
    }
}
