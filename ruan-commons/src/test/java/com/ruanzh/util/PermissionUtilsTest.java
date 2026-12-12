package com.ruanzh.util;

import com.ruanzh.common.LoginAccount;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link PermissionUtils} 纯逻辑测试：权限/角色判定、数据范围、编码格式校验与集合合并。
 */
class PermissionUtilsTest {

    private static LoginAccount account() {
        LoginAccount account = new LoginAccount();
        account.setPermissions(new HashSet<>());
        account.setRoles(new java.util.ArrayList<>());
        account.setManagedDeptIds(new java.util.ArrayList<>());
        return account;
    }

    @Test
    void hasPermission_nullAccountOrPermission_returnsFalse() {
        assertFalse(PermissionUtils.hasPermission(null, "user:create"));
        LoginAccount account = account();
        assertFalse(PermissionUtils.hasPermission(account, null));
        assertFalse(PermissionUtils.hasPermission(account, ""));
    }

    @Test
    void hasPermission_presentAndAbsent() {
        LoginAccount account = account();
        account.getPermissions().add("user:create");
        assertTrue(PermissionUtils.hasPermission(account, "user:create"));
        assertFalse(PermissionUtils.hasPermission(account, "user:delete"));
    }

    @Test
    void hasAnyPermission_nullAndEmptyArguments() {
        assertFalse(PermissionUtils.hasAnyPermission(null, "a:b"));
        LoginAccount account = account();
        assertFalse(PermissionUtils.hasAnyPermission(account));
        assertFalse(PermissionUtils.hasAnyPermission(account, (String[]) null));
    }

    @Test
    void hasAnyPermission_matchesAny() {
        LoginAccount account = account();
        account.getPermissions().addAll(Arrays.asList("a:b", "c:d"));
        assertTrue(PermissionUtils.hasAnyPermission(account, "x:y", "c:d"));
        assertFalse(PermissionUtils.hasAnyPermission(account, "x:y", "z:w"));
    }

    @Test
    void hasRole_nullAndEmptyArguments() {
        assertFalse(PermissionUtils.hasRole(null, "ROLE_ADMIN"));
        LoginAccount account = account();
        assertFalse(PermissionUtils.hasRole(account, null));
        assertFalse(PermissionUtils.hasAnyRole(null, "ROLE_ADMIN"));
        assertFalse(PermissionUtils.hasAnyRole(account));
        assertFalse(PermissionUtils.hasAnyRole(account, (String[]) null));
    }

    @Test
    void hasRole_presentAndAbsent() {
        LoginAccount account = account();
        account.getRoles().addAll(Arrays.asList("ROLE_USER", "ROLE_ADMIN"));
        assertTrue(PermissionUtils.hasRole(account, "ROLE_ADMIN"));
        assertFalse(PermissionUtils.hasRole(account, "ROLE_ROOT"));
        assertTrue(PermissionUtils.hasAnyRole(account, "ROLE_GUEST", "ROLE_USER"));
        assertFalse(PermissionUtils.hasAnyRole(account, "ROLE_GUEST", "ROLE_ROOT"));
    }

    @Test
    void canAccessData_nullArguments() {
        assertFalse(PermissionUtils.canAccessData(null, "dept", UUID.randomUUID()));
        LoginAccount account = account();
        assertFalse(PermissionUtils.canAccessData(account, null, UUID.randomUUID()));
        assertFalse(PermissionUtils.canAccessData(account, "dept", null));
        assertFalse(PermissionUtils.canAccessData(account, "dept", UUID.randomUUID())); // dataScope == null
    }

    @Test
    void canAccessData_byScope() {
        UUID dataId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();

        LoginAccount all = account();
        all.setDataScope(1);
        assertTrue(PermissionUtils.canAccessData(all, "dept", dataId));

        LoginAccount deptAndChild = account();
        deptAndChild.setDataScope(2);
        assertFalse(PermissionUtils.canAccessData(deptAndChild, "dept", dataId));
        deptAndChild.getManagedDeptIds().add(deptId);
        assertTrue(PermissionUtils.canAccessData(deptAndChild, "dept", dataId));

        LoginAccount deptOnly = account();
        deptOnly.setDataScope(3);
        deptOnly.getManagedDeptIds().add(deptId);
        assertTrue(PermissionUtils.canAccessData(deptOnly, "dept", dataId));

        LoginAccount selfOnly = account();
        selfOnly.setDataScope(4);
        assertFalse(PermissionUtils.canAccessData(selfOnly, "dept", dataId));

        LoginAccount custom = account();
        custom.setDataScope(5);
        assertFalse(PermissionUtils.canAccessData(custom, "dept", dataId));

        LoginAccount unknown = account();
        unknown.setDataScope(99);
        assertFalse(PermissionUtils.canAccessData(unknown, "dept", dataId));
    }

    @Test
    void getAccessibleDeptIds_nullAndValues() {
        assertEquals(List.of(), PermissionUtils.getAccessibleDeptIds(null));
        LoginAccount account = account();
        account.setManagedDeptIds(null);
        assertEquals(List.of(), PermissionUtils.getAccessibleDeptIds(account));
        UUID deptId = UUID.randomUUID();
        account.setManagedDeptIds(List.of(deptId));
        assertEquals(List.of(deptId), PermissionUtils.getAccessibleDeptIds(account));
    }

    @Test
    void isDeptLeader_nullFalseTrue() {
        assertFalse(PermissionUtils.isDeptLeader(null));
        LoginAccount account = account();
        assertFalse(PermissionUtils.isDeptLeader(account));
        account.setIsDeptLeader(true);
        assertTrue(PermissionUtils.isDeptLeader(account));
        account.setIsDeptLeader(false);
        assertFalse(PermissionUtils.isDeptLeader(account));
    }

    @Test
    void canAccessDept_byScope() {
        UUID deptId = UUID.randomUUID();
        assertFalse(PermissionUtils.canAccessDept(null, deptId));
        LoginAccount account = account();
        assertFalse(PermissionUtils.canAccessDept(account, null));
        assertFalse(PermissionUtils.canAccessDept(account, deptId)); // scope null

        account.setDataScope(1);
        assertTrue(PermissionUtils.canAccessDept(account, deptId));

        account.setDataScope(2);
        assertFalse(PermissionUtils.canAccessDept(account, deptId));
        account.getManagedDeptIds().add(deptId);
        assertTrue(PermissionUtils.canAccessDept(account, deptId));

        account.setDataScope(3);
        assertTrue(PermissionUtils.canAccessDept(account, deptId));

        account.setDataScope(4);
        assertFalse(PermissionUtils.canAccessDept(account, deptId));
        account.setDeptId(deptId);
        assertTrue(PermissionUtils.canAccessDept(account, deptId));

        account.setDataScope(5);
        assertFalse(PermissionUtils.canAccessDept(account, deptId));
    }

    @Test
    void isSuperAdmin_nullFalseTrue() {
        assertFalse(PermissionUtils.isSuperAdmin(null));
        LoginAccount account = account();
        assertFalse(PermissionUtils.isSuperAdmin(account));
        account.setSuperAdmin(true);
        assertTrue(PermissionUtils.isSuperAdmin(account));
    }

    @Test
    void isValidPermission_format() {
        assertFalse(PermissionUtils.isValidPermission(null));
        assertFalse(PermissionUtils.isValidPermission("  "));
        assertTrue(PermissionUtils.isValidPermission("user:create"));
        assertTrue(PermissionUtils.isValidPermission("sys_user:view_1"));
        assertFalse(PermissionUtils.isValidPermission("user-create"));
        assertFalse(PermissionUtils.isValidPermission("a:b:c"));
        assertFalse(PermissionUtils.isValidPermission("用户:创建"));
    }

    @Test
    void isValidRoleCode_format() {
        assertFalse(PermissionUtils.isValidRoleCode(null));
        assertFalse(PermissionUtils.isValidRoleCode(""));
        assertTrue(PermissionUtils.isValidRoleCode("ROLE_ADMIN"));
        assertTrue(PermissionUtils.isValidRoleCode("ROLE_A1_B2"));
        assertFalse(PermissionUtils.isValidRoleCode("role_admin"));
        assertFalse(PermissionUtils.isValidRoleCode("ROLE_"));
        assertFalse(PermissionUtils.isValidRoleCode("ADMIN"));
    }

    @Test
    void mergePermissions_dedupesAndSkipsNullSets() {
        assertEquals(Set.of(), PermissionUtils.mergePermissions());
        Set<String> merged = PermissionUtils.mergePermissions(
                Set.of("a", "b"), null, Set.of("b", "c"));
        assertEquals(Set.of("a", "b", "c"), merged);
    }

    @Test
    void mergeRoles_dedupesAndSkipsNullLists() {
        assertEquals(List.of(), PermissionUtils.mergeRoles());
        List<String> merged = PermissionUtils.mergeRoles(
                Arrays.asList("ROLE_A", "ROLE_B"), null, Arrays.asList("ROLE_B", "ROLE_C"));
        assertEquals(3, merged.size());
        assertTrue(merged.containsAll(Arrays.asList("ROLE_A", "ROLE_B", "ROLE_C")));
    }
}
