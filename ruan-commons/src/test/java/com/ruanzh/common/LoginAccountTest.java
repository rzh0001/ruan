package com.ruanzh.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link LoginAccount} 的权限/角色/部门集合操作与状态判定行为。
 */
class LoginAccountTest {

    @Test
    void hasPermission_and_hasRole() {
        LoginAccount account = new LoginAccount();
        assertFalse(account.hasPermission("a:b"));
        account.setPermissions(Set.of("a:b", "c:d"));
        assertTrue(account.hasPermission("a:b"));
        assertFalse(account.hasPermission("x:y"));
        assertTrue(account.hasAnyPermission("x:y", "c:d"));
        assertFalse(account.hasAnyPermission("x:y", "z:w"));

        account.setRoles(Arrays.asList("ROLE_USER"));
        assertTrue(account.hasRole("ROLE_USER"));
        assertFalse(account.hasRole("ROLE_ADMIN"));
        assertTrue(account.hasAnyRole("ROLE_ADMIN", "ROLE_USER"));
    }

    @Test
    void addPermission_addsToExistingSet() {
        LoginAccount account = new LoginAccount();
        account.setPermissions(new HashSet<>());
        account.addPermission("user:create");
        account.addPermission("user:view");
        assertEquals(Set.of("user:create", "user:view"), account.getPermissions());
    }

    @Test
    void addRole_addsToExistingList() {
        LoginAccount account = new LoginAccount();
        account.setRoles(new java.util.ArrayList<>());
        account.addRole("ROLE_USER");
        account.addRole("ROLE_ADMIN");
        assertEquals(Arrays.asList("ROLE_USER", "ROLE_ADMIN"), account.getRoles());
    }

    @Test
    void canAccessDept_and_canAccessData_delegateToFields() {
        LoginAccount account = new LoginAccount();
        UUID deptId = UUID.randomUUID();
        UUID otherDept = UUID.randomUUID();
        assertFalse(account.canAccessDept(deptId));
        account.setManagedDeptIds(List.of(deptId));
        assertTrue(account.canAccessDept(deptId));
        assertFalse(account.canAccessDept(otherDept));
    }

    @Test
    void addManagedDeptId_addsToExistingList() {
        LoginAccount account = new LoginAccount();
        account.setManagedDeptIds(new java.util.ArrayList<>());
        UUID deptId = UUID.randomUUID();
        account.addManagedDeptId(deptId);
        assertEquals(List.of(deptId), account.getManagedDeptIds());
    }

    @Test
    void isSuperAdmin_and_flags() {
        LoginAccount account = new LoginAccount();
        assertFalse(account.isSuperAdmin());
        account.setSuperAdmin(true);
        assertTrue(account.isSuperAdmin());

        account.setIsDeptLeader(true);
        assertTrue(account.getIsDeptLeader());
        account.setEffectiveDataScope(2);
        assertEquals(2, account.getEffectiveDataScope());
    }

    @Test
    void dataClass_equalsHashCodeToString() {
        UUID id = UUID.randomUUID();
        LoginAccount a = new LoginAccount();
        a.setId(id);
        a.setLoginName("alice");
        a.setNickname("Alice");
        a.setAccountType(1);
        a.setEmail("alice@example.com");
        a.setMobile("13800000000");
        a.setStatus(1);
        a.setDataScope(2);
        a.setDeptId(id);
        a.setDeptName("研发部");
        a.setDeptPath(id.toString());
        a.setPositionName("开发");
        a.setPositionLevel(3);

        LoginAccount b = new LoginAccount();
        b.setId(id);
        b.setLoginName("alice");
        b.setNickname("Alice");
        b.setAccountType(1);
        b.setEmail("alice@example.com");
        b.setMobile("13800000000");
        b.setStatus(1);
        a.setDataScope(2);
        b.setDataScope(2);
        b.setDeptId(id);
        b.setDeptName("研发部");
        a.setDeptPath(id.toString());
        b.setDeptPath(id.toString());
        b.setPositionName("开发");
        b.setPositionLevel(3);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertTrue(a.toString().contains("alice"));

        b.setNickname("Bob");
        assertNotEquals(a, b);
    }
}
