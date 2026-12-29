package com.ruanzh.pm.provider;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.ruanzh.auth.apikey.ApiKeyAuth;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.orm.ScopeSqlLiterals;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.permission.PmProjectScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link PmProjectScopeProvider} 条件构造单元测试（纯 provider 输出断言，不连库）：
 * 11 张 pm_ 表逐表语义、superAdmin / pm:project:manage 放行（返回非空 1=1，绝不以 null 放行）、
 * 缺失账户失败关闭 1=0、表/别名非法失败关闭 1=0；单条主键路径要求渲染结果不含 {@code ?}。
 */
class PmProjectScopeProviderTest {

    private final PmProjectScopeProvider provider = new PmProjectScopeProvider();

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static void bindApiKey(UUID accountId, LoginAccount loginAccount, Set<String> allowedCodes) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
        request.setAttribute(ApiKeyAuth.ATTR_API_KEY_IDENTITY,
                new ApiKeyIdentity(UUID.randomUUID(), "pk_scope_check", accountId, loginAccount, allowedCodes));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private static LoginAccount accountWith(UUID id, boolean superAdmin, String... permissions) {
        LoginAccount account = new LoginAccount();
        account.setId(id);
        account.setSuperAdmin(superAdmin);
        if (permissions != null && permissions.length > 0) {
            account.setPermissions(new HashSet<>(Set.of(permissions)));
        } else {
            account.setPermissions(new HashSet<>());
        }
        return account;
    }

    private String render(String tableName, LoginAccount account) {
        QueryTable table = new QueryTable(tableName);
        QueryCondition condition = provider.buildCondition(table, account);
        assertNotNull(condition, "provider 绝不返回 null（FALLBACK_GLOBAL 下 null 会回落 legacy）");
        return condition.toSql(java.util.Collections.singletonList(table), new com.ruanzh.orm.RuanDataPermissionDialect());
    }

    // ==================== 放行（非空 1 = 1，绝不以 null 放行） ====================

    @Test
    void superAdmin_returnsNonNullAlwaysTrueCondition() {
        LoginAccount superAdmin = accountWith(UUID.randomUUID(), true);
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            QueryCondition condition = provider.buildCondition(new QueryTable(table), superAdmin);
            assertNotNull(condition, table + " superAdmin 必须返回非空条件（不能返回 null 放行）");
            String sql = render(table, superAdmin);
            assertTrue(sql.contains("1 = 1"), table + " superAdmin 必须 1=1: " + sql);
            assertFalse(sql.contains("project_id"), table + " superAdmin 不应再注入项目条件: " + sql);
        }
    }

    @Test
    void managePermissionHolder_returnsNonNullAlwaysTrueCondition() {
        LoginAccount manager = accountWith(UUID.randomUUID(), false, PmPermissionCodes.PROJECT_MANAGE);
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            QueryCondition condition = provider.buildCondition(new QueryTable(table), manager);
            assertNotNull(condition, table + " pm:project:manage 持有者必须返回非空条件");
            assertTrue(render(table, manager).contains("1 = 1"),
                    table + " pm:project:manage 持有者必须 1=1: " + render(table, manager));
        }
    }

    @Test
    void wildcardPermission_orSuperAdmin_allowAll() {
        LoginAccount wildcard = accountWith(UUID.randomUUID(), false, "*");
        assertTrue(render("pm_task", wildcard).contains("1 = 1"), "通配 * 视为系统管理员（与 @RequirePermission 口径一致）");
    }

    @Test
    void apiKey_superAdminWithoutProjectManageInAllowedCodes_fallsBackToMemberDimension() {
        UUID accountId = UUID.randomUUID();
        LoginAccount superAdmin = accountWith(accountId, true, "*");
        bindApiKey(accountId, superAdmin, Set.of(PmPermissionCodes.MODULE_ACCESS));
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            String sql = render(table, superAdmin);
            assertFalse(sql.contains("1 = 1"),
                    table + " 超管 key 未勾 pm:project:manage 不得 1=1: " + sql);
            assertTrue(sql.contains(ScopeSqlLiterals.uuidBinary(accountId)),
                    table + " 应回落成员项目维度过滤: " + sql);
        }
        // 显式允许 pm:project:manage 时才放行 1=1
        bindApiKey(accountId, superAdmin, Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.PROJECT_MANAGE));
        assertTrue(render("pm_task", superAdmin).contains("1 = 1"),
                "key 显式允许 pm:project:manage 时仍可 1=1");
        // API Key 请求但身份缺失 → fail-closed，不返回 1=1
        MockHttpServletRequest missingIdentity = new MockHttpServletRequest();
        missingIdentity.setAttribute(ApiKeyAuth.ATTR_AUTH_TYPE, ApiKeyAuth.AUTH_TYPE_APIKEY);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(missingIdentity));
        assertFalse(render("pm_task", superAdmin).contains("1 = 1"),
                "API Key 请求身份缺失时不得 1=1（fail-closed）");
    }

    @Test
    void apiKey_withV30ReadCodesOnly_stillFallsBackToMemberDimension_noManageBypass() {
        UUID accountId = UUID.randomUUID();
        LoginAccount superAdmin = accountWith(accountId, true, "*");
        bindApiKey(accountId, superAdmin, Set.of(PmPermissionCodes.MODULE_ACCESS,
                PmPermissionCodes.PLAN_READ, PmPermissionCodes.TASK_STATE_READ, PmPermissionCodes.PROJECT_READ));
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            String sql = render(table, superAdmin);
            assertFalse(sql.contains(PmProjectScopeProvider.ALLOW_ALL),
                    table + " 新读码不得触发数据权限 1=1 放行: " + sql);
            assertTrue(sql.contains(ScopeSqlLiterals.uuidBinary(accountId)),
                    table + " 仍按成员项目维度过滤: " + sql);
        }
    }

    // ==================== 失败关闭 ====================

    @Test
    void missingAccount_orMissingAccountId_denies() {
        for (String table : new String[]{"pm_project", "pm_task", "pm_task_state", "pm_project_member"}) {
            assertNotNull(provider.buildCondition(new QueryTable(table), null), table + " null 账户也必须返回非空");
            assertTrue(render(table, null).contains("1 = 0"), table + " null 账户 → 1=0: " + render(table, null));
            LoginAccount noId = accountWith(null, false);
            assertTrue(render(table, noId).contains("1 = 0"), table + " 缺 accountId → 1=0");
        }
    }

    @Test
    void unknownTable_nullTable_orIllegalIdentifier_denies() {
        LoginAccount member = accountWith(UUID.randomUUID(), false);
        QueryCondition nullTable = provider.buildCondition(null, member);
        assertNotNull(nullTable, "null 表也必须返回非空条件");
        assertTrue(nullTable.toSql(java.util.Collections.emptyList(),
                new com.ruanzh.orm.RuanDataPermissionDialect()).contains("1 = 0"), "null 表 → 1=0");
        assertTrue(render("pm_unknown_table", member).contains("1 = 0"),
                "未知 pm_ 表必须失败关闭 1=0: " + render("pm_unknown_table", member));
        assertTrue(render("sys_account", member).contains("1 = 0"),
                "非 pm_ 表（不应命中本规则）也按失败关闭兜底");
    }

    @Test
    void illegalAlias_denies() {
        LoginAccount member = accountWith(UUID.randomUUID(), false);
        QueryTable bad = new QueryTable("pm_task").as("t;drop");
        QueryCondition condition = provider.buildCondition(bad, member);
        assertNotNull(condition);
        assertTrue(condition.toSql(java.util.Collections.singletonList(bad),
                new com.ruanzh.orm.RuanDataPermissionDialect()).contains("1 = 0"),
                "别名含非法字符 → 1=0（不拼装非法 SQL）");
    }

    // ==================== 普通项目域 7 张表：project_id IN (成员项目) AND project_id IN (未删项目) ====================

    @Test
    void ordinaryProjectTables_filterByMemberProjectsAndLiveProjects_withInlineUuidLiteral() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        String literal = ScopeSqlLiterals.uuidBinary(accountId);
        String[] ordinary = {"pm_plan", "pm_task", "pm_task_standard", "pm_task_case", "pm_task_activity",
                "pm_task_attachment", "pm_bad_case"};
        for (String table : ordinary) {
            String sql = render(table, member);
            assertTrue(sql.contains("`project_id` IN (SELECT `project_id` FROM `pm_project_member`"),
                    table + " 必须按成员项目过滤: " + sql);
            assertTrue(sql.contains("`account_id` = " + literal), table + " 成员账户必须内联 UUID 字面量: " + sql);
            assertTrue(sql.contains("`deleted` = 0"), table + " 成员/项目必须过滤逻辑删: " + sql);
            assertTrue(sql.contains("`project_id` IN (SELECT `id` FROM `pm_project`"),
                    table + " 必须过滤项目未删: " + sql);
            assertFalse(sql.contains("?"), table + " 条件不得含参数占位符（单条主键路径无绑定通道）: " + sql);
            assertFalse(sql.contains("1 = 1") && sql.contains("1 = 0"), table + " 不得既放行又拒绝: " + sql);
        }
    }

    @Test
    void pm_project_usesIdSpecialCase() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        String sql = render("pm_project", member);
        assertTrue(sql.contains("`id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "pm_project 无 project_id 列，用 id 特例: " + sql);
        assertTrue(sql.contains("`deleted` = 0"), "未删项目过滤用同表列条件 deleted=0（避免 UPDATE 自引用 1093）: " + sql);
        assertFalse(sql.contains("`id` IN (SELECT `id` FROM `pm_project`"),
                "pm_project 条件不得再含自表子查询（MySQL 1093）: " + sql);
        assertTrue(sql.contains(ScopeSqlLiterals.uuidBinary(accountId)), "成员账户内联字面量: " + sql);
        assertFalse(sql.contains("?"), "不得含 ?: " + sql);
    }

    // ==================== pm_project_member / pm_project_member_manage 特例 ====================

    @Test
    void memberTables_allowOwnRowsOrMemberProjects() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        for (String table : new String[]{"pm_project_member", "pm_project_member_manage"}) {
            String sql = render(table, member);
            assertTrue(sql.contains("`account_id` = " + ScopeSqlLiterals.uuidBinary(accountId)),
                    table + " 本人行可读（bootstrap）: " + sql);
            assertTrue(sql.contains(" OR "), table + " 本人 OR 成员项目: " + sql);
            assertTrue(sql.contains("FROM (SELECT `project_id` FROM `pm_project_member` WHERE"),
                    table + " 同项目成员可读（成员项目子查询包派生表，避免 UPDATE 目标表自引用 1093）: " + sql);
            assertTrue(sql.contains("`pm_scope_member`"), table + " 派生表别名: " + sql);
            assertFalse(sql.contains("IN (SELECT `project_id` FROM `pm_project_member`"),
                    table + " 不得再直接子查询 pm_project_member（MySQL 1093 on UPDATE/DELETE）: " + sql);
            assertFalse(sql.contains("?"), table + " 不得含 ?: " + sql);
        }
    }

    @Test
    void memberTables_withAlias_qualifyColumnsWithAlias() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        QueryTable aliased = new QueryTable("pm_project_member").as("m");
        QueryCondition condition = provider.buildCondition(aliased, member);
        String sql = condition.toSql(java.util.Collections.singletonList(aliased),
                new com.ruanzh.orm.RuanDataPermissionDialect());
        assertTrue(sql.contains("`m`.`account_id` = "), "别名列限定 account_id: " + sql);
        assertTrue(sql.contains("`m`.`project_id` IN ("), "别名列限定 project_id: " + sql);
    }

    // ==================== pm_task_state 特例：全局模板行可读 ====================

    @Test
    void taskState_allowsGlobalTemplateRows_andFiltersProjectOverrides() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        String sql = render("pm_task_state", member);
        assertTrue(sql.contains("`project_id` IS NULL"), "全局模板行（project_id IS NULL）必须放行: " + sql);
        assertTrue(sql.contains(" OR "), "全局模板 OR 项目覆盖: " + sql);
        assertTrue(sql.contains("`project_id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "项目覆盖行按项目维度过滤: " + sql);
        assertTrue(sql.contains(ScopeSqlLiterals.uuidBinary(accountId)), "成员账户内联字面量: " + sql);
        assertFalse(sql.contains("?"), "不得含 ?: " + sql);
    }

    @Test
    void taskState_withAlias_qualifiesProjectId() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        QueryTable aliased = new QueryTable("pm_task_state").as("ts");
        QueryCondition condition = provider.buildCondition(aliased, member);
        String sql = condition.toSql(java.util.Collections.singletonList(aliased),
                new com.ruanzh.orm.RuanDataPermissionDialect());
        assertTrue(sql.contains("`ts`.`project_id` IS NULL"), "别名列限定 IS NULL: " + sql);
        assertTrue(sql.contains("`ts`.`project_id` IN ("), "别名列限定 IN: " + sql);
    }

    @Test
    void allElevenTables_areRecognised() {
        UUID accountId = UUID.randomUUID();
        LoginAccount member = accountWith(accountId, false);
        assertEquals(11, PmProjectScopeProvider.PM_TABLES.size(), "11 张 pm_ 表");
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            String sql = render(table, member);
            assertFalse(sql.contains("1 = 0"), table + " 普通成员不得直接被拒: " + sql);
            assertFalse(sql.contains("?"), table + " 不得含 ?: " + sql);
        }
    }
}
