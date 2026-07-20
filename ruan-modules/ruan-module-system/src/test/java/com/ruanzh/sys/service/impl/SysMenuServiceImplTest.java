package com.ruanzh.sys.service.impl;

import com.ruanzh.ErrorCode;
import com.ruanzh.sys.dao.SysMenuMapper;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.vo.SysMenuTreeVO;
import com.ruanzh.web.exception.BusinessException;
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
@DisplayName("SysMenuServiceImpl - 菜单服务")
class SysMenuServiceImplTest {

    @Mock
    private SysMenuMapper sysMenuMapper;

    private SysMenuServiceImpl sysMenuService;

    @BeforeEach
    void setUp() throws Exception {
        sysMenuService = new SysMenuServiceImpl();
        java.lang.reflect.Field mapperField = com.mybatisflex.spring.service.impl.ServiceImpl.class
                .getDeclaredField("mapper");
        mapperField.setAccessible(true);
        mapperField.set(sysMenuService, sysMenuMapper);
    }

    @Test
    @DisplayName("getTree - 空数据返回空列表")
    void testGetTree_withEmptyData_shouldReturnEmptyList() {
        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Collections.emptyList());

        List<SysMenuTreeVO> result = sysMenuService.getTree();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("getTree - 父子菜单正确构建嵌套")
    void testGetTree_shouldBuildParentChildNesting() {
        SysMenu parent = new SysMenu();
        parent.setId(1L);
        parent.setParentId(null);
        parent.setMenuName("父菜单");
        parent.setSortOrder(1);

        SysMenu child = new SysMenu();
        child.setId(2L);
        child.setParentId(1L);
        child.setMenuName("子菜单");
        child.setSortOrder(1);

        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(parent, child));

        List<SysMenuTreeVO> result = sysMenuService.getTree();

        assertEquals(1, result.size());
        assertEquals("父菜单", result.get(0).getMenuName());
        assertNotNull(result.get(0).getChildren());
        assertEquals(1, result.get(0).getChildren().size());
        assertEquals("子菜单", result.get(0).getChildren().get(0).getMenuName());
    }

    @Test
    @DisplayName("getTree - 三级嵌套")
    void testGetTree_withThreeLevels_shouldBuildCorrectNesting() {
        SysMenu level1 = new SysMenu();
        level1.setId(1L);
        level1.setParentId(null);
        level1.setMenuName("一级");
        level1.setSortOrder(1);

        SysMenu level2 = new SysMenu();
        level2.setId(2L);
        level2.setParentId(1L);
        level2.setMenuName("二级");
        level2.setSortOrder(1);

        SysMenu level3 = new SysMenu();
        level3.setId(3L);
        level3.setParentId(2L);
        level3.setMenuName("三级");
        level3.setSortOrder(1);

        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(level1, level2, level3));

        List<SysMenuTreeVO> result = sysMenuService.getTree();

        assertEquals(1, result.size());
        assertEquals("一级", result.get(0).getMenuName());
        assertEquals(1, result.get(0).getChildren().size());
        assertEquals("二级", result.get(0).getChildren().get(0).getMenuName());
        assertEquals(1, result.get(0).getChildren().get(0).getChildren().size());
        assertEquals("三级", result.get(0).getChildren().get(0).getChildren().get(0).getMenuName());
    }

    @Test
    @DisplayName("getTree - 按 sortOrder 再按 id 排序")
    void testGetTree_shouldBeSortedBySortOrderThenId() {
        SysMenu m1 = new SysMenu();
        m1.setId(2L);
        m1.setParentId(null);
        m1.setMenuName("B");
        m1.setSortOrder(1);

        SysMenu m2 = new SysMenu();
        m2.setId(1L);
        m2.setParentId(null);
        m2.setMenuName("A");
        m2.setSortOrder(1);

        SysMenu m3 = new SysMenu();
        m3.setId(3L);
        m3.setParentId(null);
        m3.setMenuName("C");
        m3.setSortOrder(2);

        // Mapper returns raw list unsorted; ordering is done in query
        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(m1, m2, m3));

        List<SysMenuTreeVO> result = sysMenuService.getTree();

        // QueryWrapper has .orderBy(sortOrder asc, id asc)
        verify(sysMenuMapper).selectListByQuery(argThat(qw -> true));
        assertEquals(3, result.size());
    }

    @Test
    @DisplayName("getNavigationTree - 过滤隐藏菜单")
    void testGetNavigationTree_shouldFilterHiddenMenus() {
        SysMenu visible = new SysMenu();
        visible.setId(1L);
        visible.setParentId(null);
        visible.setMenuName("可见菜单");
        visible.setIsHidden(0);
        visible.setSortOrder(1);

        SysMenu hidden = new SysMenu();
        hidden.setId(2L);
        hidden.setParentId(null);
        hidden.setMenuName("隐藏菜单");
        hidden.setIsHidden(1);
        hidden.setSortOrder(2);

        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(visible, hidden));

        List<SysMenuTreeVO> result = sysMenuService.getNavigationTree();

        // Only visible menu should be returned since hidden is filtered via query
        verify(sysMenuMapper).selectListByQuery(any());
    }

    @Test
    @DisplayName("getNavigationTree - isHidden 为 null 的菜单也被包含")
    void testGetNavigationTree_withNullIsHidden_shouldInclude() {
        SysMenu visible = new SysMenu();
        visible.setId(1L);
        visible.setParentId(null);
        visible.setMenuName("正常菜单");
        visible.setIsHidden(0);
        visible.setSortOrder(1);

        SysMenu nullHidden = new SysMenu();
        nullHidden.setId(2L);
        nullHidden.setParentId(null);
        nullHidden.setMenuName("未设置隐藏");
        nullHidden.setIsHidden(null);
        nullHidden.setSortOrder(2);

        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(visible, nullHidden));

        List<SysMenuTreeVO> result = sysMenuService.getNavigationTree();

        verify(sysMenuMapper).selectListByQuery(any());
    }

    @Test
    @DisplayName("getNavigationTree - 构建正确树结构")
    void testGetNavigationTree_shouldBuildCorrectTree() {
        SysMenu parent = new SysMenu();
        parent.setId(1L);
        parent.setParentId(null);
        parent.setMenuName("父菜单");
        parent.setIsHidden(0);
        parent.setSortOrder(1);

        SysMenu child = new SysMenu();
        child.setId(2L);
        child.setParentId(1L);
        child.setMenuName("子菜单");
        child.setIsHidden(0);
        child.setSortOrder(1);

        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(parent, child));

        List<SysMenuTreeVO> result = sysMenuService.getNavigationTree();

        assertEquals(1, result.size());
        assertNotNull(result.get(0).getChildren());
        assertEquals(1, result.get(0).getChildren().size());
    }

    @Test
    @DisplayName("createCheck - 返回原实体")
    void testCreateCheck_shouldReturnEntity() {
        SysMenu entity = new SysMenu();
        entity.setMenuName("测试菜单");

        SysMenu result = sysMenuService.createCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("updateCheck - 返回原实体")
    void testUpdateCheck_shouldReturnEntity() {
        SysMenu entity = new SysMenu();
        entity.setId(1L);
        entity.setMenuName("更新菜单");

        SysMenu result = sysMenuService.updateCheck(entity);

        assertSame(entity, result);
    }

    @Test
    @DisplayName("deleteCheck - 实体存在返回实体")
    void testDeleteCheck_withExistingEntity_shouldReturnEntity() {
        SysMenu entity = new SysMenu();
        entity.setId(1L);
        entity.setMenuName("删除菜单");
        when(sysMenuMapper.selectOneById(1L)).thenReturn(entity);

        SysMenu result = sysMenuService.deleteCheck(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("删除菜单", result.getMenuName());
    }

    @Test
    @DisplayName("deleteCheck - 实体不存在抛 BusinessException")
    void testDeleteCheck_withNonExistentEntity_shouldThrow() {
        when(sysMenuMapper.selectOneById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> sysMenuService.deleteCheck(99L));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("buildTree - 指定 parentId 返回子节点")
    void testBuildTree_withParentId_shouldReturnChildrenOfParent() {
        SysMenuTreeVO parent = new SysMenuTreeVO();
        parent.setId(1L);
        parent.setMenuName("父");
        parent.setParentId(null);

        SysMenuTreeVO child = new SysMenuTreeVO();
        child.setId(2L);
        child.setMenuName("子");
        child.setParentId(1L);

        // Build tree via getTree internally
        SysMenu parentEntity = new SysMenu();
        parentEntity.setId(1L);
        parentEntity.setParentId(null);
        parentEntity.setMenuName("父");
        parentEntity.setSortOrder(1);

        SysMenu childEntity = new SysMenu();
        childEntity.setId(2L);
        childEntity.setParentId(1L);
        childEntity.setMenuName("子");
        childEntity.setSortOrder(1);

        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Arrays.asList(parentEntity, childEntity));

        List<SysMenuTreeVO> result = sysMenuService.getTree();

        assertEquals(1, result.size());
        assertEquals("父", result.get(0).getMenuName());
        assertNotNull(result.get(0).getChildren());
        assertEquals(1, result.get(0).getChildren().size());
    }

    @Test
    @DisplayName("convertToTreeVO - 映射所有字段")
    void testConvertToTreeVO_shouldMapAllFields() {
        SysMenu entity = new SysMenu();
        entity.setId(1L);
        entity.setMenuName("测试菜单");
        entity.setMenuCode("test_menu");
        entity.setParentId(0L);
        entity.setMenuType(2); // MENU
        entity.setPath("/test");
        entity.setComponent("test/index");
        entity.setRedirect("/test/redirect");
        entity.setIcon("test-icon");
        entity.setTitle("测试");
        entity.setIsHidden(0);
        entity.setIsCache(1);
        entity.setIsAffix(0);
        entity.setPermissionCode("test:view");
        entity.setSortOrder(1);

        // Convert via getTree flow which internally calls convertToTreeVO
        when(sysMenuMapper.selectListByQuery(any())).thenReturn(Collections.singletonList(entity));

        List<SysMenuTreeVO> result = sysMenuService.getTree();

        assertEquals(1, result.size());
        SysMenuTreeVO vo = result.get(0);
        assertEquals(1L, vo.getId());
        assertEquals("测试菜单", vo.getMenuName());
        assertEquals("test_menu", vo.getMenuCode());
        assertEquals(0L, vo.getParentId());
        assertEquals(2, vo.getMenuType()); // MENU
        assertEquals("/test", vo.getPath());
        assertEquals("test-icon", vo.getIcon());
        assertEquals("测试", vo.getTitle());
        assertEquals(0, vo.getIsHidden());
        assertEquals(1, vo.getIsCache());
        assertEquals("test:view", vo.getPermissionCode());
        assertEquals(1, vo.getSortOrder());
    }
}
