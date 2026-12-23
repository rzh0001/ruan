package com.ruanzh.user.provider;

import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.IDialect;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link UserScopeProvider} 强制隔离测试：个人域表 {@code sys_api_key} 的 {@code account_id = 当前账户}
 * 条件对普通用户 / superAdmin / dataScope=ALL 一律注入；永不返回 null（缺失账户 → 1=0）。
 */
class UserScopeProviderTest {

    private final UserScopeProvider provider = new UserScopeProvider();
    private final ScopeRule rule = ScopeRule.strict("exact:sys_api_key", provider);
    private RuanDataPermissionDialect dialect;

    @BeforeEach
    void setUp() {
        dialect = new RuanDataPermissionDialect();
        RuanDataPermissionDialect.registerScopeCondition(rule);
    }

    @AfterEach
    void tearDown() {
        RuanDataPermissionDialect.unregisterScopeCondition(rule);
        if (originalDialect != null) {
            DialectFactory.registerDialect(DbType.MYSQL, originalDialect);
            originalDialect = null;
        }
    }

    private IDialect originalDialect;

    private void installGlobalDialect() {
        originalDialect = DialectFactory.getDialect();
        DialectFactory.registerDialect(DbType.MYSQL, dialect);
    }

    private static LoginAccount account(UUID id, boolean superAdmin, Integer dataScope) {
        LoginAccount account = new LoginAccount();
        account.setId(id);
        account.setSuperAdmin(superAdmin);
        account.setDataScope(dataScope);
        return account;
    }

    private static String literal(UUID id) {
        return "UNHEX(REPLACE('" + id + "','-',''))";
    }

    @Test
    void rule_isStrictExactForSysApiKey_soSuperAdminAndAllAreStillFiltered() {
        // 个人域只能注册 STRICT（REPLACE + DENY）；表模式 exact sys_api_key
        assertEquals(com.ruanzh.orm.ScopeMode.REPLACE, rule.mode(), "个人域必须 REPLACE（接管 legacy）");
        assertEquals(com.ruanzh.orm.ScopeNullPolicy.DENY, rule.nullPolicy(), "个人域必须 DENY（null/异常 → 1=0）");
        assertEquals(com.ruanzh.orm.ScopeTablePattern.Kind.EXACT, rule.pattern().kind());
        assertEquals("sys_api_key", rule.pattern().text());
    }

    @Test
    void strictProviderReturningNull_isDenied_evenForSuperAdmin() {
        // STRICT 语义：即便 provider 返回 null（不符合约定），框架也 fail-closed 1=0（超管/ALL 不放行）
        // 通过替换规则为 null 返回的探针验证 STRICT 的 nullPolicy=DENY 生效
        RuanDataPermissionDialect.unregisterScopeCondition(rule);
        ScopeRule nullProviding = ScopeRule.strict("exact:sys_api_key", (table, account) -> null);
        RuanDataPermissionDialect.registerScopeCondition(nullProviding);
        try {
            com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(
                    true, account(UUID.randomUUID(), true, DataScopeConstants.ALL)));
            try {
                QueryWrapper query = QueryWrapper.create().from("sys_api_key");
                dialect.prepareAuth(query, OperateType.SELECT);
                String sql = query.toSQL();
                assertTrue(sql.contains("1 = 0"), "STRICT provider 返回 null 必须 1=0（超管/ALL 也不放行）: " + sql);
            } finally {
                com.ruanzh.context.LoginAccountContext.clear();
            }
        } finally {
            RuanDataPermissionDialect.unregisterScopeCondition(nullProviding);
            RuanDataPermissionDialect.registerScopeCondition(rule);
        }
    }

    @Test
    void strictProviderThrowing_isDenied_evenForSuperAdmin() {
        // STRICT 语义：provider 抛异常 → fail-closed 1=0（不向上抛、不静默放行）
        RuanDataPermissionDialect.unregisterScopeCondition(rule);
        ScopeRule throwing = ScopeRule.strict("exact:sys_api_key", (table, account) -> {
            throw new IllegalStateException("boom");
        });
        RuanDataPermissionDialect.registerScopeCondition(throwing);
        try {
            com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(
                    true, account(UUID.randomUUID(), true, DataScopeConstants.ALL)));
            try {
                QueryWrapper query = QueryWrapper.create().from("sys_api_key");
                dialect.prepareAuth(query, OperateType.SELECT);
                assertTrue(query.toSQL().contains("1 = 0"), "provider 异常必须 1=0: " + query.toSQL());
            } finally {
                com.ruanzh.context.LoginAccountContext.clear();
            }
        } finally {
            RuanDataPermissionDialect.unregisterScopeCondition(throwing);
            RuanDataPermissionDialect.registerScopeCondition(rule);
        }
    }

    @Test
    void buildCondition_neverReturnsNull_andFailsClosedWhenAccountMissing() {
        QueryTable table = new QueryTable("sys_api_key");
        QueryCondition nullAccount = provider.buildCondition(table, null);
        assertNotNull(nullAccount, "account=null 也必须返回非空条件（1=0）");
        assertTrue(nullAccount.toSql(java.util.List.of(table), dialect).trim().contains("1 = 0"),
                "account=null 必须 1=0 失败关闭: " + nullAccount.toSql(java.util.List.of(table), dialect));

        LoginAccount noId = new LoginAccount();
        noId.setSuperAdmin(true);
        noId.setDataScope(DataScopeConstants.ALL);
        QueryCondition noIdCond = provider.buildCondition(table, noId);
        assertNotNull(noIdCond);
        assertTrue(noIdCond.toSql(java.util.List.of(table), dialect).trim().contains("1 = 0"),
                "account.getId()=null 也必须 1=0（即使超管）");

        // 永不返回 null 的公共断言
        for (LoginAccount a : new LoginAccount[]{null, new LoginAccount(),
                account(UUID.randomUUID(), true, DataScopeConstants.ALL)}) {
            assertNotNull(provider.buildCondition(table, a), "buildCondition 永不返回 null");
        }
    }

    @Test
    void buildCondition_qualifiesColumnWithAlias_orTableName() {
        UUID id = UUID.randomUUID();
        LoginAccount acc = account(id, false, DataScopeConstants.SELF_ONLY);

        String plain = provider.buildCondition(new QueryTable("sys_api_key"), acc)
                .toSql(java.util.List.of(new QueryTable("sys_api_key")), dialect);
        assertTrue(plain.contains("`sys_api_key`.`account_id` = " + literal(id)), "无别名用表名限定: " + plain);

        QueryTable aliased = new QueryTable("sys_api_key").as("k");
        String withAlias = provider.buildCondition(aliased, acc)
                .toSql(java.util.List.of(aliased), dialect);
        assertTrue(withAlias.contains("`k`.`account_id` = " + literal(id)), "有别名用别名限定: " + withAlias);
    }

    @Test
    void buildCondition_illegalIdentifier_failsClosed() {
        LoginAccount acc = account(UUID.randomUUID(), false, DataScopeConstants.SELF_ONLY);
        QueryTable weird = new QueryTable("sys_api_key");
        weird.setAlias("bad;drop");
        String sql = provider.buildCondition(weird, acc).toSql(java.util.List.of(weird), dialect);
        assertTrue(sql.trim().contains("1 = 0"), "非法标识符必须 1=0 失败关闭: " + sql);
    }

    @Test
    void queryWrapper_normalUser_superAdmin_allScope_allInjected() {
        UUID accountId = UUID.randomUUID();
        LoginAccount normal = account(accountId, false, DataScopeConstants.SELF_ONLY);
        LoginAccount superAdmin = account(accountId, true, DataScopeConstants.DEPT_AND_CHILD);
        LoginAccount all = account(accountId, false, DataScopeConstants.ALL);

        for (LoginAccount acc : new LoginAccount[]{normal, superAdmin, all}) {
            com.ruanzh.context.LoginAccountContext.bind(
                    new com.ruanzh.context.LoginAccountContext.Snapshot(true, acc));
            try {
                QueryWrapper query = QueryWrapper.create().from("sys_api_key");
                dialect.prepareAuth(query, OperateType.SELECT);
                String sql = query.toSQL();
                assertTrue(sql.contains("`sys_api_key`.`account_id` = " + literal(accountId)),
                        "个人域表必须注入 account_id 条件（超管/ALL 也注入）: " + sql);
                assertFalse(sql.contains("1 = 0"), "有账户时不应 1=0: " + sql);
            } finally {
                com.ruanzh.context.LoginAccountContext.clear();
            }
        }
    }

    @Test
    void queryWrapper_joinAndSelfJoin_aliasesBothInjected() {
        UUID accountId = UUID.randomUUID();
        com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(
                true, account(accountId, true, DataScopeConstants.ALL)));
        try {
            // 自连接：同一张个人域表两个别名 a/b 都注入
            QueryTable a = new QueryTable("sys_api_key").as("a");
            QueryTable b = new QueryTable("sys_api_key").as("b");
            QueryWrapper query = QueryWrapper.create().from(a).leftJoin(b).on("a.id = b.id");
            dialect.prepareAuth(query, OperateType.SELECT);
            String sql = query.toSQL();
            assertTrue(sql.contains("`a`.`account_id` = " + literal(accountId)), "别名 a 条件: " + sql);
            assertTrue(sql.contains("`b`.`account_id` = " + literal(accountId)), "别名 b 条件: " + sql);
        } finally {
            com.ruanzh.context.LoginAccountContext.clear();
        }
    }

    @Test
    void singleRowPaths_selectOneById_updateById_deleteById_injectConditionEvenForSuperAdmin() {
        UUID accountId = UUID.randomUUID();
        installGlobalDialect();
        com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(
                true, account(accountId, true, DataScopeConstants.ALL)));
        try {
            String selectOneById = dialect.forSelectOneById("public", "sys_api_key",
                    new String[]{"id"}, new Object[]{UUID.randomUUID()});
            assertTrue(selectOneById.contains("`account_id` = " + literal(accountId)),
                    "selectOneById 必须注入个人域条件: " + selectOneById);

            com.mybatisflex.core.row.Row row = com.mybatisflex.core.row.Row.ofKey("id", UUID.randomUUID());
            row.set("name", "x");
            String updateById = dialect.forUpdateById("public", "sys_api_key", row);
            assertTrue(updateById.contains("`account_id` = " + literal(accountId)),
                    "updateById 必须注入个人域条件: " + updateById);

            // deleteById 走 TableInfo 变体
            StringBuilder where = new StringBuilder("`id` = ?");
            dialect.prepareAuth("public", "sys_api_key", where, OperateType.DELETE);
            assertTrue(where.toString().contains("`account_id` = " + literal(accountId)),
                    "deleteById(单条) 必须注入个人域条件: " + where);
        } finally {
            com.ruanzh.context.LoginAccountContext.clear();
        }
    }

    @Test
    void authContext_andInternalContext_skipProvider() {
        UUID accountId = UUID.randomUUID();
        com.ruanzh.context.LoginAccountContext.bind(new com.ruanzh.context.LoginAccountContext.Snapshot(
                true, account(accountId, false, DataScopeConstants.SELF_ONLY)));
        try {
            // 认证上下文（API Key 验签查 key）：白名单表 sys_api_key 放行，provider 不参与
            QueryWrapper auth = QueryWrapper.create().from("sys_api_key");
            com.ruanzh.context.SystemContext.runAsAuthentication(() -> dialect.prepareAuth(auth, OperateType.SELECT));
            String authSql = auth.toSQL();
            assertFalse(authSql.contains("account_id"), "认证上下文不注入 provider 条件: " + authSql);
            assertFalse(authSql.contains("1 = 0"), "认证上下文白名单表放行: " + authSql);

            // 内部查询：全放行
            QueryWrapper internal = QueryWrapper.create().from("sys_api_key");
            com.ruanzh.context.SystemContext.runAsInternal(() -> dialect.prepareAuth(internal, OperateType.SELECT));
            String internalSql = internal.toSQL();
            assertFalse(internalSql.contains("account_id"), "内部查询不注入 provider 条件: " + internalSql);
            assertFalse(internalSql.contains("1 = 0"), internalSql);

            // 单条路径同理（认证上下文非白名单 1=0；sys_api_key 是白名单 → 放行）
            StringBuilder where = new StringBuilder("`id` = ?");
            com.ruanzh.context.SystemContext.runAsAuthentication(
                    () -> dialect.prepareAuth("public", "sys_api_key", where, OperateType.SELECT));
            assertEquals("`id` = ?", where.toString(), "认证上下文单条路径不注入 provider 条件");
        } finally {
            com.ruanzh.context.LoginAccountContext.clear();
        }
    }
}
