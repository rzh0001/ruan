package com.ruanzh.orm;

import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.SystemContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 单条主键操作（getById/updateById/deleteById）数据权限注入回归测试 —— byId 越权 + BINARY(16) 修复。
 *
 * <p>纯单元测试，不依赖 Spring / 数据库；直接校验注入条件片段。</p>
 *
 * <p>全库 UUID 列为 BINARY(16)，写入由 UuidBinaryTypeHandler 完成（MSB/LSB 大端，
 * 与 MySQL UUID_TO_BIN(uuid) 同字节序）。StringBuilder/byId 路径无参数收集器，必须内联
 * 二进制安全的 {@code UNHEX(REPLACE(uuid,'-',''))} 字面量；裸 36 字符 ASCII 字面量与
 * BINARY(16) 列恒不匹配。QueryWrapper 路径走参数绑定，UUID 由全局注册的
 * UuidBinaryTypeHandler 转成同样的 16 字节，天然二进制安全。</p>
 */
class RuanDataPermissionDialectTest {

    private RuanDataPermissionDialect dialect;

    @BeforeEach
    void setUp() {
        dialect = new RuanDataPermissionDialect();
        dialect.registerDeptScopedTable("sys_account", "dept_id");
        // 与生产 MyBatisFlexConfiguration.java:38 对齐：sys_account 的 owner 列是 id，不是 created_by
        dialect.registerOwnerScopedTable("sys_account", "id");
    }

    /** 期望的二进制安全 UUID 字面量，与被测代码 RuanDataPermissionDialect#uuidBinaryLiteral 一致。 */
    private static String binaryLiteral(UUID uuid) {
        return "UNHEX(REPLACE('" + uuid + "','-',''))";
    }

    /** 断言条件中没有 UNHEX(REPLACE(...)) 之外的裸 UUID 字符串字面量，防止回退到恒不匹配的 ASCII 字面量。 */
    private static void assertNoBareUuidLiteral(String cond, UUID uuid) {
        String stripped = cond.replace(binaryLiteral(uuid), "");
        assertFalse(stripped.contains(uuid.toString()), "不应存在 UNHEX 之外的裸 UUID 字面量: " + cond);
    }

    @Test
    void superAdmin_noInjection() {
        LoginAccount superAdmin = new LoginAccount();
        superAdmin.setSuperAdmin(true);
        superAdmin.setDataScope(DataScopeConstants.DEPT_AND_CHILD);
        superAdmin.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        assertNull(dialect.buildSingleRowAuthCondition(superAdmin, "sys_account"));
    }

    @Test
    void allScope_noInjection() {
        LoginAccount all = new LoginAccount();
        all.setDataScope(DataScopeConstants.ALL);
        all.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        assertNull(dialect.buildSingleRowAuthCondition(all, "sys_account"));
    }

    @Test
    void nullScope_failClosed() {
        String cond = dialect.buildSingleRowAuthCondition(new LoginAccount(), "sys_account");
        assertNotNull(cond);
        // dataScope=null 降级 SELF_ONLY；会话无 ID 注入哨兵用户，且必须是二进制字面量
        assertEquals(" AND `id` = " + binaryLiteral(UUID.fromString("00000000-0000-0000-0000-000000000006")), cond);
    }

    @Test
    void selfOnly_ownerInjection() {
        UUID userId = UUID.randomUUID();
        LoginAccount self = new LoginAccount();
        self.setDataScope(DataScopeConstants.SELF_ONLY);
        self.setId(userId);
        String cond = dialect.buildSingleRowAuthCondition(self, "sys_account");
        assertNotNull(cond);
        // owner 列对齐生产为 id；值必须是 UNHEX(REPLACE(...))，不能是裸 UUID 字符串
        assertEquals(" AND `id` = " + binaryLiteral(userId), cond);
        assertTrue(cond.contains("UNHEX(REPLACE('" + userId + "','-',''))"), cond);
        assertNoBareUuidLiteral(cond, userId);
    }

    @Test
    void selfOnlyNoId_failClosed() {
        LoginAccount selfNoId = new LoginAccount();
        selfNoId.setDataScope(DataScopeConstants.SELF_ONLY);
        String cond = dialect.buildSingleRowAuthCondition(selfNoId, "sys_account");
        assertNotNull(cond);
        assertEquals(" AND `id` = " + binaryLiteral(UUID.fromString("00000000-0000-0000-0000-000000000006")), cond);
    }

    @Test
    void deptScopes_injectDeptCondition() {
        UUID d1 = UUID.randomUUID();
        UUID d2 = UUID.randomUUID();
        String expected = " AND `dept_id` IN (" + binaryLiteral(d1) + "," + binaryLiteral(d2) + ")";
        int[] deptScopes = {
                DataScopeConstants.DEPT_AND_CHILD,
                DataScopeConstants.DEPT_ONLY,
                DataScopeConstants.CUSTOM
        };
        for (int scope : deptScopes) {
            LoginAccount account = new LoginAccount();
            account.setDataScope(scope);
            account.setManagedDeptIds(Arrays.asList(d1, d2));
            assertEquals(expected, dialect.buildSingleRowAuthCondition(account, "sys_account"));
        }
    }

    @Test
    void deptOnly_generatesBinaryLiteral_notBareUuid() {
        // DEPT_ONLY 的 IN 列表必须逐项生成二进制字面量，且不含裸 UUID 字符串
        UUID deptId = UUID.randomUUID();
        LoginAccount account = new LoginAccount();
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        account.setManagedDeptIds(Collections.singletonList(deptId));
        String cond = dialect.buildSingleRowAuthCondition(account, "sys_account");
        assertNotNull(cond);
        assertEquals(" AND `dept_id` IN (" + binaryLiteral(deptId) + ")", cond);
        assertTrue(cond.contains("UNHEX(REPLACE('" + deptId + "','-',''))"), cond);
        assertNoBareUuidLiteral(cond, deptId);
    }

    @Test
    void queryWrapperPath_bindsUuidParams_noBareUuidLiteral() throws Exception {
        // QueryWrapper 路径（buildQueryAuthCondition）不内联 UUID，走 ? 参数绑定，
        // 由全局注册的 UuidBinaryTypeHandler 转成 BINARY(16) 字节，天然二进制安全。
        UUID deptId = UUID.randomUUID();
        Method m = RuanDataPermissionDialect.class.getDeclaredMethod("buildQueryAuthCondition",
                QueryTable.class, int.class, UUID.class, List.class, UUID.class);
        m.setAccessible(true);
        QueryTable table = new QueryTable("sys_account");
        QueryCondition condition = (QueryCondition) m.invoke(dialect, table,
                DataScopeConstants.DEPT_ONLY, null, Collections.singletonList(deptId), null);
        assertNotNull(condition);
        assertFalse(condition instanceof com.mybatisflex.core.query.RawQueryCondition,
                "部门维度条件不应是内联字面量条件");
        // 用被测方言生成的条件渲染原始 SQL（未做参数内联）
        QueryWrapper qw = QueryWrapper.create().where(condition);
        String rawSql = DialectFactory.getDialect().forSelectByQuery(qw);
        assertFalse(rawSql.contains(deptId.toString()), "QueryWrapper 路径不应内联裸 UUID: " + rawSql);
        assertTrue(rawSql.contains("?"), rawSql);
    }

    @Test
    void unregisteredTable_failClosed() {
        LoginAccount account = new LoginAccount();
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        account.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        // 未注册且非豁免的业务表必须失败关闭，绝不放行全表
        assertEquals(" AND 1 = 0", dialect.buildSingleRowAuthCondition(account, "other_table"));
    }

    @Test
    void nullTableName_failClosed() {
        LoginAccount account = new LoginAccount();
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        account.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        // 表名为 null 时 isUnregisteredTable 返回 true（fail-closed），不得 fail-open 裸奔
        assertEquals(" AND 1 = 0", dialect.buildSingleRowAuthCondition(account, null));
    }

    @Test
    void exemptMetadataTable_noInjection() {
        // 元数据/配置表不是行级业务数据，非超管查询也不过滤
        // 注意：sys_api_key 已从 EXEMPT_TABLES 移除（U2a 个人域：STRICT provider 强制 account_id；
        // 规则缺失时非超管 fail-closed 1=0，不再全员放行）
        String[] exemptTables = {"sys_app", "sys_menu", "sys_permission", "sys_role", "sys_role_menu",
                "sys_role_permission", "sys_account_role", "sys_dept", "sys_dict",
                "sys_dict_data", "sys_config", "sys_file_config"};
        for (String table : exemptTables) {
            LoginAccount deptAccount = new LoginAccount();
            deptAccount.setDataScope(DataScopeConstants.DEPT_ONLY);
            deptAccount.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
            assertNull(dialect.buildSingleRowAuthCondition(deptAccount, table), table);

            LoginAccount selfAccount = new LoginAccount();
            selfAccount.setDataScope(DataScopeConstants.SELF_ONLY);
            selfAccount.setId(UUID.randomUUID());
            assertNull(dialect.buildSingleRowAuthCondition(selfAccount, table), table);
        }
    }

    /**
     * U2a 个人域：sys_api_key 已从 EXEMPT_TABLES 移除；没有 provider 规则时 legacy 对
     * 非超管（SELF_ONLY/DEPT）fail-closed 1=0（绝不全员放行）。正常运行时由 UserScopeProvider
     *（STRICT）接管并注入 account_id = 当前账户（见 ScopeConditionProviderTest / user 模块测试）。
     */
    @Test
    void nonSuperAdmin_queryingSysApiKey_withoutProvider_failClosedDenyAll() {
        LoginAccount self = new LoginAccount();
        self.setId(UUID.randomUUID());
        self.setSuperAdmin(false);
        self.setDataScope(DataScopeConstants.SELF_ONLY);
        self.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(true, self));
        try {
            QueryWrapper page = QueryWrapper.create().from("sys_api_key").where("name like ?", "%k%");
            dialect.prepareAuth(page, OperateType.SELECT);
            assertTrue(page.toSQL().contains("1 = 0"),
                    "规则缺失时非超管查 sys_api_key 必须 fail-closed 1=0（不豁免）: " + page.toSQL());

            LoginAccount deptAdmin = new LoginAccount();
            deptAdmin.setId(UUID.randomUUID());
            deptAdmin.setSuperAdmin(false);
            deptAdmin.setDataScope(DataScopeConstants.DEPT_ONLY);
            deptAdmin.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
            com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(true, deptAdmin));
            QueryWrapper dept = QueryWrapper.create().from("sys_api_key");
            dialect.prepareAuth(dept, OperateType.SELECT);
            assertTrue(dept.toSQL().contains("1 = 0"), "DEPT 非超管查 sys_api_key 必须 fail-closed 1=0: " + dept.toSQL());

            assertEquals(" AND 1 = 0", dialect.buildSingleRowAuthCondition(self, "sys_api_key"),
                    "单条主键路径同样 fail-closed 1=0");
        } finally {
            com.ruanzh.context.LoginAccountContext.clear();
        }
    }

    @Test
    void accountTypeAlone_noSuperAdminBypass() {
        // accountType==1 不能授予数据级超管：非超管会话仍必须注入部门过滤（二进制字面量）
        LoginAccount account = new LoginAccount();
        account.setAccountType(1);
        account.setSuperAdmin(false);
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        UUID deptId = UUID.randomUUID();
        account.setManagedDeptIds(Collections.singletonList(deptId));
        assertEquals(" AND `dept_id` IN (" + binaryLiteral(deptId) + ")",
                dialect.buildSingleRowAuthCondition(account, "sys_account"));
    }

    @Test
    void emptyDeptIds_failClosed() {
        LoginAccount account = new LoginAccount();
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        account.setManagedDeptIds(Collections.emptyList());
        String cond = dialect.buildSingleRowAuthCondition(account, "sys_account");
        assertNotNull(cond);
        assertEquals(" AND `dept_id` IN (" + binaryLiteral(UUID.fromString("00000000-0000-0000-0000-000000000005")) + ")", cond);
    }

    @Test
    void anonymousNoContext_failClosed() {
        // 无 Web 请求上下文且未显式标记内部任务：默认失败关闭，绝不裸查全表
        QueryWrapper query = QueryWrapper.create().where("a = 1");
        assertDoesNotThrow(() -> dialect.prepareAuth(query, OperateType.SELECT));
        assertTrue(query.toSQL().contains("1 = 0"), query.toSQL());
    }

    @Test
    void internalMarkedQuery_noInjection() {
        // 显式标记的系统内部查询（定时任务/启动初始化/已授权公开查询）才放行
        QueryWrapper query = QueryWrapper.create().where("a = 1");
        String before = query.toSQL();
        SystemContext.runAsInternal(() -> dialect.prepareAuth(query, OperateType.SELECT));
        assertEquals(before, query.toSQL());
        assertFalse(SystemContext.isInternalQuery());
    }

    @Test
    void anonymousSingleRow_failClosedButInternalPasses() {
        StringBuilder denied = new StringBuilder("id = ?");
        dialect.prepareAuth("public", "sys_account", denied, OperateType.SELECT);
        assertEquals("id = ? AND (1 = 0)", denied.toString());

        StringBuilder allowed = new StringBuilder("id = ?");
        SystemContext.runAsInternal(
                () -> dialect.prepareAuth("public", "sys_account", allowed, OperateType.SELECT));
        assertEquals("id = ?", allowed.toString());
    }

    @Test
    void loggedInButMissingLoginAccount_failClosed() {
        QueryWrapper query = QueryWrapper.create().where("a = 1");
        cn.dev33.satoken.session.SaSession session =
                org.mockito.Mockito.mock(cn.dev33.satoken.session.SaSession.class);
        try (org.mockito.MockedStatic<cn.dev33.satoken.stp.StpUtil> stp =
                     org.mockito.Mockito.mockStatic(cn.dev33.satoken.stp.StpUtil.class)) {
            stp.when(cn.dev33.satoken.stp.StpUtil::isLogin).thenReturn(true);
            stp.when(cn.dev33.satoken.stp.StpUtil::getSession).thenReturn(session);
            dialect.prepareAuth(query, OperateType.SELECT);
        }
        assertTrue(query.toSQL().contains("1 = 0"), query.toSQL());
    }

    @Test
    void insert_shortCircuitsWithoutInjection() {
        String sql = "INSERT INTO sys_account (id) VALUES (?)";
        StringBuilder sb = new StringBuilder(sql);
        dialect.prepareAuth("public", "sys_account", sb, OperateType.INSERT);
        assertEquals(sql, sb.toString());
    }

    // ==================== 第二阶段 2.3：已登录 + 内部查询身份 = 不注入数据权限 ====================

    /**
     * 删除主表时清理关联行的场景：操作者可能是已登录的非超管（如部门经理），
     * 此时关联清理的 deleteByQuery 必须不被行级数据权限限制（否则只能清掉操作者
     * 权限范围内的关联行）。SystemContext 内部查询标记对「已登录」路径同样放行。
     */
    @Test
    void loggedInNonSuperAdmin_internalQueryMarker_skipsDataPermissionInjection() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        com.ruanzh.context.LoginAccountContext.bind(
                new com.ruanzh.context.LoginAccountContext.Snapshot(true, account));
        try {
            UUID accountId = UUID.randomUUID();
            // 未标记的内部清理：非超管 SELF_ONLY 对 sys_account 注入 ownerColumn(id)=当前用户 → 清理被限制
            QueryWrapper restricted = QueryWrapper.create()
                    .from("sys_account").where("account_id = ?", accountId);
            dialect.prepareAuth(restricted, OperateType.DELETE);
            int restrictedParams = com.mybatisflex.core.query.CPI.getValueArray(restricted).length;
            assertTrue(restricted.toSQL().contains("`id` ="),
                    "非内部查询必须注入 owner 过滤（限制清理范围）: " + restricted.toSQL());
            assertEquals(2, restrictedParams, "应注入 owner 参数: " + restricted.toSQL());

            // 标记内部查询：不注入任何数据权限条件（关联清理完整执行，不受操作者可见范围限制）
            QueryWrapper internal = QueryWrapper.create()
                    .from("sys_account").where("account_id = ?", accountId);
            SystemContext.runAsInternal(() -> dialect.prepareAuth(internal, OperateType.DELETE));
            assertEquals(1, com.mybatisflex.core.query.CPI.getValueArray(internal).length,
                    "内部查询身份（已登录）不得追加数据权限参数: " + internal.toSQL());
            assertArrayEquals(new Object[]{accountId},
                    com.mybatisflex.core.query.CPI.getValueArray(internal),
                    "内部查询仅保留业务条件参数: " + internal.toSQL());
            assertFalse(SystemContext.isInternalQuery(), "标记必须在内部查询结束后恢复");
        } finally {
            com.ruanzh.context.LoginAccountContext.clear();
        }
    }

    @Test
    void loggedInNonSuperAdmin_singleRowInternalQueryMarker_skipsDataPermissionInjection() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        com.ruanzh.context.LoginAccountContext.bind(
                new com.ruanzh.context.LoginAccountContext.Snapshot(true, account));
        try {
            // 单条 SQL（StringBuilder 路径）同样遵循内部查询标记放行
            StringBuilder sb = new StringBuilder("account_id = ?");
            SystemContext.runAsInternal(
                    () -> dialect.prepareAuth("public", "sys_account", sb, OperateType.DELETE));
            assertEquals("account_id = ?", sb.toString(), "内部查询身份（已登录单条路径）不得注入数据权限条件");
        } finally {
            com.ruanzh.context.LoginAccountContext.clear();
        }
    }
}
