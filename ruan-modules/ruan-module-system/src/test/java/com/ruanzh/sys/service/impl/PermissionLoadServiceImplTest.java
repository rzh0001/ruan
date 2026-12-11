package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysMenu;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 菜单树转换回归测试。
 *
 * 修复的缺陷：旧实现在父节点循环中为子节点创建临时对象，随后子节点又被外层循环
 * 新建对象并覆盖 map 条目，导致父节点 children 中的对象丢失 grandchildren
 * （三级及以上菜单在前端导航中消失）。此测试锁定任意层级的嵌套都被保留。
 */
class PermissionLoadServiceImplTest {

    @SuppressWarnings("unchecked")
    private List<Object> convert(List<SysMenu> menus) throws Exception {
        // 被测方法只做纯数据转换，不依赖任何注入的协作者，故构造参数传 null 即可
        PermissionLoadServiceImpl service = new PermissionLoadServiceImpl(
                null, null, null, null, null, null, null, null);
        Method method = PermissionLoadServiceImpl.class
                .getDeclaredMethod("convertMenusToObjects", List.class);
        method.setAccessible(true);
        return (List<Object>) method.invoke(service, menus);
    }

    @Test
    void convertMenusToObjects_preservesGrandchildren() throws Exception {
        UUID rootId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();
        UUID grandChildId = UUID.randomUUID();

        SysMenu root = SysMenu.builder().id(rootId).menuName("root").parentId(null).build();
        SysMenu child = SysMenu.builder().id(childId).menuName("child").parentId(rootId).build();
        SysMenu grandChild = SysMenu.builder().id(grandChildId).menuName("grandchild").parentId(childId).build();

        List<Object> tree = convert(Arrays.asList(grandChild, child, root)); // 故意乱序

        assertEquals(1, tree.size());
        Map<String, Object> rootObj = (Map<String, Object>) tree.get(0);
        assertEquals("root", rootObj.get("menuName"));

        List<Map<String, Object>> children = (List<Map<String, Object>>) rootObj.get("children");
        assertNotNull(children, "根节点必须有子节点");
        assertEquals(1, children.size());
        assertEquals("child", children.get(0).get("menuName"));

        List<Map<String, Object>> grandChildren = (List<Map<String, Object>>) children.get(0).get("children");
        assertNotNull(grandChildren, "子节点必须保留孙节点（回归缺陷：三级菜单丢失）");
        assertEquals(1, grandChildren.size());
        assertEquals("grandchild", grandChildren.get(0).get("menuName"));
        assertEquals(grandChildId, grandChildren.get(0).get("id"));
    }

    @Test
    void convertMenusToObjects_returnsEmptyListForNullInput() throws Exception {
        assertTrue(convert(null).isEmpty());
    }
}
