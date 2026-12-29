package com.ruanzh.user.service.impl;

import com.ruanzh.auth.apikey.ApiKeyAuthenticator;
import com.ruanzh.auth.apikey.ApiKeySigner;
import com.ruanzh.common.DeptScopeOption;
import com.ruanzh.common.LoginAccount;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 复审第 4 条：{@link ApiKeyAuthenticatorImpl.AccountCacheEntry} 与
 * {@link ApiKeyAuthenticatorImpl.MetaCacheEntry} 的真实 JDK 序列化往返测试。
 *
 * <p>两类缓存条目都经 {@code RedisUtil.set} 用默认 {@code JdkSerializationRedisSerializer} 写入
 * Redis；{@link LoginAccount} 的字段含复杂嵌套：{@code List<Map<String,Object>>} 的 menus（元素是
 * LinkedHashMap、嵌套 children）、{@code LocalDateTime}、{@code List<DeptScopeOption>}、{@code Set<String>}、
 * {@code List<UUID>}。本测试用真实 Java 对象流序列化+反序列化，断言字段完整、相等。任一字段不可序列化
 * 或反序列化失败会在生产写缓存时抛 {@code NotSerializableException} 被吞 → 缓存永不命中。</p>
 */
class ApiKeyCacheEntrySerializationTest {

    private static byte[] jdkSerialize(Object value) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(value);
        }
        return bos.toByteArray();
    }

    private static Object jdkDeserialize(byte[] bytes) throws Exception {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return ois.readObject();
        }
    }

    /** 构造一个字段尽量全的 LoginAccount（含 menus List<Map>、LocalDateTime、DeptScopeOption 等复杂嵌套）。 */
    private static LoginAccount fullLoginAccount(UUID accountId) {
        LoginAccount a = new LoginAccount();
        a.setId(accountId);
        a.setLoginName("agent");
        a.setAccountType(1);
        a.setNickname("Agent");
        a.setRealName("代理人");
        a.setMobile("13800000000");
        a.setEmail("agent@example.com");
        a.setAvatar("/avatar/a.png");
        a.setDataScope(4);
        a.setSuperAdmin(false);
        a.setStatus(1);
        a.setRemark("remark");
        UUID deptId = UUID.randomUUID();
        a.setDeptId(deptId);
        a.setDeptName("研发部");
        a.setDeptPath(deptId.toString());
        UUID positionId = UUID.randomUUID();
        a.setPositionId(positionId);
        a.setPositionName("工程师");
        a.setPositionLevel(2);
        a.setIsDeptLeader(false);
        a.setRoles(new ArrayList<>(List.of("user", "ops")));
        a.setPermissions(new java.util.HashSet<>(Set.of("sys:apikey:manage", "pm:module:access")));
        a.setManagedDeptIds(new ArrayList<>(List.of(deptId)));
        a.setCurrentDeptId(deptId);
        DeptScopeOption opt = new DeptScopeOption();
        opt.setDeptId(deptId);
        opt.setDeptName("研发部");
        opt.setPositionId(positionId);
        opt.setPositionName("工程师");
        opt.setDataScope(4);
        opt.setPrimary(true);
        opt.setCurrent(true);
        a.setAvailableDepts(new ArrayList<>(List.of(opt)));
        a.setEffectiveDataScope(4);
        a.setRoleDataScope(4);

        // menus: List<Object>，实际是 LinkedHashMap（含嵌套 children 的 List<Map>）
        Map<String, Object> child = new LinkedHashMap<>();
        child.put("id", UUID.randomUUID());
        child.put("menuName", "API Key");
        child.put("menuCode", "sys:apikey");
        child.put("menuType", 1);
        child.put("path", "/sys/apikey");
        child.put("component", "sys/apikey/index");
        child.put("redirect", null);
        child.put("icon", "key");
        child.put("sortOrder", 1);
        child.put("isHidden", false);
        child.put("isCache", true);
        child.put("permissionCode", "sys:apikey:manage");
        child.put("children", new ArrayList<>());

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", UUID.randomUUID());
        root.put("menuName", "系统管理");
        root.put("menuCode", "sys");
        root.put("children", new ArrayList<>(List.of(child)));
        a.setMenus(new ArrayList<>(List.of(root)));

        a.setLastLoginTime(LocalDateTime.of(2026, 12, 1, 8, 30, 0, 123_000_000));
        a.setLastLoginIp("10.0.0.1");
        a.setPermissionLoadTime(LocalDateTime.of(2026, 12, 23, 10, 0, 0, 456_000_000));
        return a;
    }

    @Test
    void accountCacheEntry_implementsSerializable_withExplicitSerialVersionUID() {
        assertTrue(Serializable.class.isAssignableFrom(ApiKeyAuthenticatorImpl.AccountCacheEntry.class));
        long uid = java.io.ObjectStreamClass.lookup(ApiKeyAuthenticatorImpl.AccountCacheEntry.class)
                .getSerialVersionUID();
        assertNotEquals(0L, uid);
        assertEquals(1L, uid, "serialVersionUID 固定为 1L");
        assertTrue(Serializable.class.isAssignableFrom(ApiKeyAuthenticatorImpl.MetaCacheEntry.class));
    }

    @Test
    void accountCacheEntry_jdkRoundTrip_preservesLoginAccountMenusAndLocalDateTime() throws Exception {
        UUID accountId = UUID.randomUUID();
        LoginAccount account = fullLoginAccount(accountId);
        ApiKeyAuthenticatorImpl.AccountCacheEntry original =
                new ApiKeyAuthenticatorImpl.AccountCacheEntry(account, 7L, 3L);

        Object restored = jdkDeserialize(jdkSerialize(original));

        ApiKeyAuthenticatorImpl.AccountCacheEntry entry =
                assertInstanceOf(ApiKeyAuthenticatorImpl.AccountCacheEntry.class, restored);
        assertEquals(original, entry, "JDK 往返后条目相等（全部代际 + 账号快照字段一致）");
        assertEquals(7L, entry.globalGeneration());
        assertEquals(3L, entry.accountGeneration());

        LoginAccount acc = entry.account();
        assertEquals(accountId, acc.getId());
        assertEquals("agent", acc.getLoginName());
        assertEquals(Set.of("sys:apikey:manage", "pm:module:access"), acc.getPermissions());
        assertEquals(List.of("user", "ops"), acc.getRoles());
        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 30, 0, 123_000_000), acc.getLastLoginTime());
        assertEquals(LocalDateTime.of(2026, 12, 23, 10, 0, 0, 456_000_000), acc.getPermissionLoadTime());

        // menus：List<Map> 嵌套 children 完整保留
        assertEquals(1, acc.getMenus().size());
        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) acc.getMenus().get(0);
        assertEquals("系统管理", root.get("menuName"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> children = (List<Map<String, Object>>) root.get("children");
        assertEquals(1, children.size());
        assertEquals("API Key", children.get(0).get("menuName"));
        assertEquals("sys:apikey:manage", children.get(0).get("permissionCode"));
        assertTrue(children.get(0).get("children") instanceof List);

        // DeptScopeOption 列表往返完整
        assertEquals(1, acc.getAvailableDepts().size());
        assertEquals("研发部", acc.getAvailableDepts().get(0).getDeptName());
        assertEquals(Boolean.TRUE, acc.getAvailableDepts().get(0).getPrimary());
        assertEquals(4, acc.getEffectiveDataScope());
    }

    @Test
    void metaCacheEntry_jdkRoundTrip_preservesCredentialAndGeneration() throws Exception {
        UUID keyId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        ApiKeyAuthenticator.ApiKeyCredential credential = new ApiKeyAuthenticator.ApiKeyCredential(
                keyId, "pk_8f3a1b2c9d0e1f2a", accountId,
                ApiKeySigner.secretHash("sk_0123456789abcdef0123456789abcdef"),
                Set.of("pm:module:access", "pm:task:read"), false, false,
                LocalDateTime.of(2027, 1, 2, 3, 4, 5, 123_456_789), 1);
        ApiKeyAuthenticatorImpl.MetaCacheEntry original =
                new ApiKeyAuthenticatorImpl.MetaCacheEntry(credential, 5L);

        Object restored = jdkDeserialize(jdkSerialize(original));

        ApiKeyAuthenticatorImpl.MetaCacheEntry entry =
                assertInstanceOf(ApiKeyAuthenticatorImpl.MetaCacheEntry.class, restored);
        assertEquals(original, entry);
        assertEquals(5L, entry.metaGeneration());
        assertEquals(credential, entry.credential());
        assertEquals(Set.of("pm:module:access", "pm:task:read"), entry.credential().allowedPermissionCodes());
    }

    @Test
    void accountCacheEntry_withEmptyMenusAndNullFields_roundTrips() throws Exception {
        UUID accountId = UUID.randomUUID();
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setMenus(null);
        account.setAvailableDepts(null);
        account.setLastLoginTime(null);
        account.setPermissions(null);
        ApiKeyAuthenticatorImpl.AccountCacheEntry original =
                new ApiKeyAuthenticatorImpl.AccountCacheEntry(account, 0L, 0L);

        ApiKeyAuthenticatorImpl.AccountCacheEntry entry = assertInstanceOf(
                ApiKeyAuthenticatorImpl.AccountCacheEntry.class, jdkDeserialize(jdkSerialize(original)));
        assertEquals(original, entry);
        assertEquals(accountId, entry.account().getId());
    }
}
