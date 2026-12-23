package com.ruanzh.orm;

import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.IDialect;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.query.RawQueryCondition;
import com.mybatisflex.core.row.Row;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.orm.probe.LogicProbe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ScopeConditionProvider} 范围条件规则测试（U1 修订：按表模式注册 + 模式 + nullPolicy）。
 *
 * <p>覆盖：exact/prefix 模式与优先级、同优先级冲突 fail-fast、exclude 回落、REPLACE/COMBINE、
 * STRICT（DENY）null/异常/超管与 ALL 仍注入、JOIN/自连接别名、单条主键路径、插入回填边界。</p>
 */
class ScopeConditionProviderTest {

    /** 被 provider 接管的探针表（个人域表）。 */
    private static final String ACCOUNT_OWNED_TABLE = "t_user_account_probe";
    /** 普通业务表（沿用 dept/owner 逻辑）。 */
    private static final String LEGACY_TABLE = "sys_account";

    private RuanDataPermissionDialect dialect;
    private final List<ScopeRule> registeredRules = new ArrayList<>();
    private final List<String> registeredExcludes = new ArrayList<>();

    @BeforeEach
    void setUp() {
        dialect = new RuanDataPermissionDialect();
        RuanDataPermissionDialect.registerDeptScopedTable("sys_account", "dept_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_account", "id");
        LoginAccountContext.clear();
    }

    @AfterEach
    void tearDown() {
        for (ScopeRule rule : registeredRules) {
            RuanDataPermissionDialect.unregisterScopeCondition(rule);
        }
        registeredRules.clear();
        for (String exclude : registeredExcludes) {
            RuanDataPermissionDialect.unregisterScopeConditionExclude(exclude);
        }
        registeredExcludes.clear();
        RuanDataPermissionDialect.unregisterDeptScopedTable("sys_account");
        RuanDataPermissionDialect.unregisterOwnerScopedTable("sys_account");
        restoreGlobalDialect();
        LoginAccountContext.clear();
    }

    /** 真实 SQL 测试会临时把方言注册到 DialectFactory（全局静态），用后必须还原，避免污染其它测试。 */
    private IDialect originalDialect;

    private void installGlobalDialect() {
        originalDialect = DialectFactory.getDialect();
        DialectFactory.registerDialect(DbType.MYSQL, dialect);
    }

    private void restoreGlobalDialect() {
        if (originalDialect != null) {
            DialectFactory.registerDialect(DbType.MYSQL, originalDialect);
            originalDialect = null;
        }
    }

    private void register(ScopeRule rule) {
        registeredRules.add(rule);
        RuanDataPermissionDialect.registerScopeCondition(rule);
    }

    private void exclude(String table) {
        registeredExcludes.add(table);
        RuanDataPermissionDialect.registerScopeConditionExclude(table);
    }

    /** 探针 provider：返回 account_id = 当前用户（内联字面量）。 */
    private static ScopeConditionProvider accountOwnedProvider(UUID accountId) {
        return (table, account) -> new RawQueryCondition("`account_id` = " + binaryLiteral(accountId));
    }

    /** 探针 provider：用量列限定（跟随别名）的条件。 */
    private static ScopeConditionProvider accountQualifiedProvider(UUID accountId) {
        return (table, account) -> new QueryColumn(table, "account_id").eq(accountId);
    }

    private static String binaryLiteral(UUID uuid) {
        return "UNHEX(REPLACE('" + uuid + "','-',''))";
    }

    private static LoginAccount superAdmin() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setSuperAdmin(true);
        account.setDataScope(DataScopeConstants.DEPT_AND_CHILD);
        account.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        return account;
    }

    private static LoginAccount allScope() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setDataScope(DataScopeConstants.ALL);
        account.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        return account;
    }

    private static LoginAccount selfOnly() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        return account;
    }

    private static LoginAccount deptOnly() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        account.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        return account;
    }

    private static void bind(LoginAccount account) {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    /** 单条主键路径的 where 片段（模拟 selectOneById/updateById/deleteById 的 WHERE 主体）。 */
    private String singleRowWhere(String tableName, String initial) {
        StringBuilder where = new StringBuilder(initial);
        dialect.prepareAuth("public", tableName, where, OperateType.SELECT);
        return where.toString();
    }

    // ==================== 1) 模式匹配 / 优先级 / exclude / 冲突 ====================

    @Test
    void pattern_exact_priorityHigherThanPrefix() {
        UUID exactId = UUID.randomUUID();
        UUID prefixId = UUID.randomUUID();
        // 同表：exact 优先于 prefix（只取优先级最高一条，不叠加）
        register(ScopeRule.strict("exact:t_prefix_probe", accountOwnedProvider(exactId)));
        register(ScopeRule.strict("prefix:t_prefix_*", accountOwnedProvider(prefixId)));
        bind(selfOnly());

        QueryWrapper query = QueryWrapper.create().from("t_prefix_probe");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertTrue(sql.contains(binaryLiteral(exactId)), "exact 规则必须胜出: " + sql);
        assertFalse(sql.contains(binaryLiteral(prefixId)), "prefix 规则不应叠加: " + sql);
    }

    @Test
    void pattern_prefix_matchesSinglePrefix_andOverlappingPrefixIsNotSupported() {
        // 非重叠 prefix 命中；重叠 prefix 的「最长 prefix 胜出」语义**不支持**（freeze fail-fast）
        UUID id = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_a_*", accountOwnedProvider(id)));
        bind(selfOnly());

        QueryWrapper query = QueryWrapper.create().from("t_a_child");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertTrue(sql.contains(binaryLiteral(id)), "唯一命中的 prefix 必须生效: " + sql);

        // 不重叠的两个 prefix 可以共存（不同表）
        UUID other = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_b_*", accountOwnedProvider(other)));
        QueryWrapper q2 = QueryWrapper.create().from("t_b_child");
        dialect.prepareAuth(q2, OperateType.SELECT);
        assertTrue(q2.toSQL().contains(binaryLiteral(other)), "不重叠 prefix 正常匹配: " + q2.toSQL());
        // 不重叠的规则可以合法 freeze
        RuanDataPermissionDialect.freezeScopeConditionRules();
        try {
            assertTrue(true);
        } finally {
            RuanDataPermissionDialect.unfreezeScopeConditionRulesForTest();
        }
    }

    @Test
    void pattern_prefix_caseInsensitiveAndSchemaQuotesStripped() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_user_p*", accountOwnedProvider(accountId)));
        bind(selfOnly());

        QueryWrapper query = QueryWrapper.create().from("`db`.`T_USER_PROBE`");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertTrue(sql.contains(binaryLiteral(accountId)), "大小写/反引号/schema 归一后匹配: " + sql);
    }

    @Test
    void exclude_suppressesPrefix_butNotExact() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_user_*", accountOwnedProvider(accountId)));
        exclude("t_user_exempt_probe");
        bind(selfOnly());

        // 被 exclude 的表：不匹配 prefix → 回落 legacy → 未注册表 fail-closed 1=0
        QueryWrapper excluded = QueryWrapper.create().from("t_user_exempt_probe");
        dialect.prepareAuth(excluded, OperateType.SELECT);
        String excludedSql = excluded.toSQL();
        assertTrue(excludedSql.contains("1 = 0"), "exclude 表回落到未注册表 fail-closed: " + excludedSql);
        assertFalse(excludedSql.contains(binaryLiteral(accountId)), "exclude 表不匹配 prefix: " + excludedSql);

        // 同 prefix 内其它表仍由规则接管
        QueryWrapper normal = QueryWrapper.create().from("t_user_other_probe");
        dialect.prepareAuth(normal, OperateType.SELECT);
        assertTrue(normal.toSQL().contains(binaryLiteral(accountId)), normal.toSQL());
    }

    @Test
    void exclude_onSuperAdmin_fallsBackToLegacyPassThrough() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_user_*", accountOwnedProvider(accountId)));
        exclude("t_user_exempt_probe");
        bind(superAdmin());

        QueryWrapper excluded = QueryWrapper.create().from("t_user_exempt_probe");
        dialect.prepareAuth(excluded, OperateType.SELECT);
        String sql = excluded.toSQL();
        // exclude 不等于公开/豁免——只是回落全局链；超管在 legacy 链仍放行
        assertFalse(sql.contains("1 = 0"), "超管回落 legacy 放行: " + sql);
        assertFalse(sql.contains(binaryLiteral(accountId)), "exclude 表不匹配 prefix: " + sql);
    }

    @Test
    void exactAndExcludeConflict_failsFast() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:t_conflict_probe", accountOwnedProvider(accountId)));
        assertThrows(IllegalArgumentException.class,
                () -> RuanDataPermissionDialect.registerScopeConditionExclude("t_conflict_probe"),
                "exact 与 exclude 同名冲突必须报错");
    }

    @Test
    void duplicatePatternRegistration_failsFast() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:t_dup_probe", accountOwnedProvider(accountId)));
        assertThrows(IllegalArgumentException.class,
                () -> RuanDataPermissionDialect.registerScopeCondition(
                        ScopeRule.strict("exact:t_dup_probe", accountOwnedProvider(UUID.randomUUID()))),
                "重复注册相同 exact 模式必须报错");

        register(ScopeRule.strict("prefix:t_dup_*", accountOwnedProvider(accountId)));
        assertThrows(IllegalArgumentException.class,
                () -> RuanDataPermissionDialect.registerScopeCondition(
                        ScopeRule.strict("prefix:t_dup_*", accountOwnedProvider(UUID.randomUUID()))),
                "重复注册相同 prefix 模式同样报错");
    }

    @Test
    void overlappingPrefixes_failFastOnFreeze() {
        register(ScopeRule.strict("prefix:t_over_*", accountOwnedProvider(UUID.randomUUID())));
        register(ScopeRule.strict("prefix:t_over_a*", accountOwnedProvider(UUID.randomUUID())));
        assertThrows(IllegalStateException.class, RuanDataPermissionDialect::freezeScopeConditionRules,
                "互为前缀的 prefix 规则同表多命中 → 启动 fail-fast");
    }

    @Test
    void globPatterns_rejected() {
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("*"),
                "拒绝全表通配 *");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("prefix:*"),
                "拒绝全表通配 prefix:*");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("user_**"),
                "拒绝 ** 通配（不静默归一）");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("user_*x"),
                "prefix 必须以单个 * 结尾");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("exact:foo*"),
                "exact 模式不能含 *");
    }

    @Test
    void pattern_normalizesBackticksSchemaUppercase_andRejectsIllegalChars() {
        // 反引号 + schema + 大写 → 归一为 base 表名（不会成为「静默死规则」）
        ScopeTablePattern quoted = ScopeTablePattern.parse("exact:`db`.`SYS_API_KEY`");
        assertEquals(ScopeTablePattern.Kind.EXACT, quoted.kind());
        assertEquals("sys_api_key", quoted.text(), "parsed text should be base table name");
        assertTrue(quoted.matches("sys_api_key"), "带反引号/schema 的模式必须能命中");
        assertTrue(quoted.matches("`db`.`sys_api_key`"), "matches 侧同样去 schema/反引号");

        ScopeTablePattern schemaOnly = ScopeTablePattern.parse("exact:db.sys_api_key");
        assertEquals("sys_api_key", schemaOnly.text());
        assertTrue(schemaOnly.matches("sys_api_key"), "schema.table 必须能命中");

        ScopeTablePattern upper = ScopeTablePattern.parse("exact:SYS_API_KEY");
        assertEquals("sys_api_key", upper.text(), "大写归一为小写");
        assertTrue(upper.matches("SYS_API_KEY".toLowerCase()));

        ScopeTablePattern prefixQuoted = ScopeTablePattern.parse("prefix:`db`.t_user_*");
        assertEquals("t_user_", prefixQuoted.text());
        assertTrue(prefixQuoted.matches("t_user_x"), "prefix 带 schema/反引号也必须能命中");

        // 非法字符（空白/分号/连字符）→ 明确报错（不静默）
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("exact:bad table"),
                "exact 含空白必须报错");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("exact:bad;drop"),
                "exact 含分号必须报错");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("exact:bad-name"),
                "exact 含连字符必须报错");
        assertThrows(IllegalArgumentException.class, () -> ScopeTablePattern.parse("prefix:bad-dash*"),
                "prefix 含连字符必须报错");
    }

    @Test
    void exclude_normalizesBackticksAndSchema_andRejectsWildcards() {
        // exclude 带反引号/schema 归一后仍只抑制 prefix
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_user_*", accountOwnedProvider(accountId)));
        exclude("`db`.`t_user_excl_probe`");
        bind(selfOnly());

        QueryWrapper excluded = QueryWrapper.create().from("t_user_excl_probe");
        dialect.prepareAuth(excluded, OperateType.SELECT);
        assertTrue(excluded.toSQL().contains("1 = 0"), "带反引号/schema 的 exclude 归一后仍生效: " + excluded.toSQL());

        assertThrows(IllegalArgumentException.class,
                () -> RuanDataPermissionDialect.registerScopeConditionExclude("t_user_*"),
                "exclude 不支持通配");
        assertThrows(IllegalArgumentException.class,
                () -> RuanDataPermissionDialect.registerScopeConditionExclude("bad table"),
                "exclude 非法字符报错");
    }

    @Test
    void exactRule_withSchemaQuotedPattern_matchesNormalizedTable() {
        UUID accountId = UUID.randomUUID();
        // 注册 exact:`db`.`t_norm_probe`（应归一为 t_norm_probe 并命中）
        ScopeRule rule = ScopeRule.strict("exact:`db`.`T_NORM_PROBE`", accountOwnedProvider(accountId));
        register(rule);
        bind(selfOnly());
        QueryWrapper query = QueryWrapper.create().from("t_norm_probe");
        dialect.prepareAuth(query, OperateType.SELECT);
        assertTrue(query.toSQL().contains(binaryLiteral(accountId)), "归一化的 exact 规则必须命中: " + query.toSQL());
    }

    @Test
    void freeze_makesRegistryImmutable_andLogsRuleList() {
        RuanDataPermissionDialect.freezeScopeConditionRules();
        try {
            assertThrows(IllegalStateException.class,
                    () -> RuanDataPermissionDialect.registerScopeCondition(
                            ScopeRule.strict("exact:t_after_freeze", accountOwnedProvider(UUID.randomUUID()))),
                    "冻结后禁止注册");
            assertThrows(IllegalStateException.class,
                    () -> RuanDataPermissionDialect.registerScopeConditionExclude("t_after_freeze"),
                    "冻结后禁止登记 exclude");
        } finally {
            RuanDataPermissionDialect.unfreezeScopeConditionRulesForTest();
        }
    }

    // ==================== 2) 强制语义：普通 / 超管 / ALL ====================

    @Test
    void normalUser_providerTable_injectsConditionAndDoesNotStackDeptOrOwner() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        QueryWrapper query = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();

        assertTrue(sql.contains(binaryLiteral(accountId)), "provider 条件必须注入: " + sql);
        assertFalse(sql.contains("1 = 0"), "provider 表不应被 1=0 拦截: " + sql);
        assertFalse(sql.contains("dept_id"), "provider REPLACE 表不应叠加 dept: " + sql);
    }

    @Test
    void superAdmin_andAllScope_stillInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));

        for (LoginAccount acc : new LoginAccount[]{superAdmin(), allScope()}) {
            bind(acc);
            QueryWrapper query = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
            dialect.prepareAuth(query, OperateType.SELECT);
            String sql = query.toSQL();
            assertTrue(sql.contains(binaryLiteral(accountId)),
                    "超管/ALL 在 STRICT provider 表上也必须注入: " + sql);
            assertFalse(sql.contains("1 = 0"), sql);
        }
    }

    @Test
    void strict_nullOrException_providerProducesDenyAll() {
        // STRICT(DENY)：provider 返回 null → 1=0；provider 抛异常 → 1=0（超管也不放行）
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, (table, account) -> null));
        bind(superAdmin());
        QueryWrapper nullResult = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(nullResult, OperateType.SELECT);
        assertTrue(nullResult.toSQL().contains("1 = 0"), "STRICT null → 1=0: " + nullResult.toSQL());

        // 抛异常的 provider
        RuanDataPermissionDialect.unregisterScopeCondition(registeredRules.get(0));
        registeredRules.clear();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, (table, account) -> {
            throw new IllegalStateException("provider boom");
        }));
        QueryWrapper throwsResult = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(throwsResult, OperateType.SELECT);
        assertTrue(throwsResult.toSQL().contains("1 = 0"), "provider 异常 fail-closed 1=0: " + throwsResult.toSQL());
    }

    @Test
    void replaceFallback_nullFallsBackToLegacy() {
        // REPLACE + FALLBACK_GLOBAL（PM 场景）：provider 对超管返回 null → 回落 legacy → 超管放行
        register(ScopeRule.replaceFallback("exact:" + ACCOUNT_OWNED_TABLE, (table, account) -> {
            if (account != null && account.isSuperAdmin()) {
                return null;
            }
            return new RawQueryCondition("`account_id` = " + binaryLiteral(account.getId()));
        }));

        bind(superAdmin());
        QueryWrapper bySuperAdmin = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(bySuperAdmin, OperateType.SELECT);
        String superSql = bySuperAdmin.toSQL();
        assertFalse(superSql.contains("account_id"), "FALLBACK_GLOBAL null → 超管放行: " + superSql);
        assertFalse(superSql.contains("1 = 0"), superSql);

        // 非超管：provider 返回条件 → 注入
        LoginAccount user = selfOnly();
        bind(user);
        QueryWrapper byUser = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(byUser, OperateType.SELECT);
        assertTrue(byUser.toSQL().contains(binaryLiteral(user.getId())), byUser.toSQL());
    }

    @Test
    void combine_andsLegacyWithProvider_exceptSuperAdminStillConstrained() {
        UUID accountId = UUID.randomUUID();
        // COMBINE：legacy 条件（已注册 sys_account → owner id = 当前用户）之上 AND provider 条件
        register(ScopeRule.combine("exact:sys_account", (table, account) ->
                new QueryColumn(table, "account_id").eq(accountId)));
        bind(selfOnly());
        QueryWrapper userQuery = QueryWrapper.create().from("sys_account");
        dialect.prepareAuth(userQuery, OperateType.SELECT);
        String userSql = userQuery.toSQL();
        assertTrue(userSql.contains("account_id"), "COMBINE 必须含 provider 条件: " + userSql);
        assertTrue(userSql.contains("`id` = "), "COMBINE 必须叠加 legacy owner 条件: " + userSql);

        // COMBINE + 未注册表：legacy 是 1=0，provider 条件 AND 1=0（仍失败关闭）
        register(ScopeRule.combine("exact:t_user_probe", (table, account) ->
                new QueryColumn(table, "account_id").eq(accountId)));
        QueryWrapper unregistered = QueryWrapper.create().from("t_user_probe");
        dialect.prepareAuth(unregistered, OperateType.SELECT);
        assertTrue(unregistered.toSQL().contains("1 = 0"), "COMBINE 未注册表 legacy=1=0 保留: " + unregistered.toSQL());
    }

    @Test
    void combine_superAdmin_stillConstrainedByProviderCondition() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.combine("exact:" + ACCOUNT_OWNED_TABLE, (table, account) ->
                new RawQueryCondition("`account_id` = " + binaryLiteral(accountId))));
        bind(superAdmin());

        QueryWrapper query = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertTrue(sql.contains(binaryLiteral(accountId)), "COMBINE 下超管仍受 provider 条件约束: " + sql);
    }

    // ==================== 3) JOIN / 自连接别名 ====================

    @Test
    void join_legacyMain_privateJoinTable_joinConditionInjectedEvenForSuperAdmin() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountQualifiedProvider(accountId)));
        QueryTable probe = new QueryTable(ACCOUNT_OWNED_TABLE).as("uap");
        QueryWrapper query = QueryWrapper.create().from("sys_account")
                .leftJoin(probe).on("sys_account.id = uap.account_id");

        // 普通用户：主表 legacy + JOIN provider 条件
        bind(selfOnly());
        dialect.prepareAuth(query, OperateType.SELECT);
        String userSql = query.toSQL();
        assertTrue(userSql.contains("`uap`.`account_id`"), "JOIN 别名条件: " + userSql);
        assertTrue(userSql.contains(accountId.toString()), "JOIN 条件值: " + userSql);
        assertTrue(userSql.contains("`id` = "), "主表 legacy 条件仍在: " + userSql);

        // 超管：只注入 JOIN provider 条件（主表放行）
        QueryWrapper superQuery = QueryWrapper.create().from("sys_account")
                .leftJoin(probe).on("sys_account.id = uap.account_id");
        bind(superAdmin());
        dialect.prepareAuth(superQuery, OperateType.SELECT);
        String superSql = superQuery.toSQL();
        assertTrue(superSql.contains("`uap`.`account_id`"), "超管也必须注入 JOIN provider 条件: " + superSql);
        assertFalse(superSql.contains("`dept_id`"), "超管主表普通表放行: " + superSql);
    }

    @Test
    void join_privateMain_privateJoinTable_bothAliasConditionsInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("prefix:t_user_*", accountQualifiedProvider(accountId)));
        bind(selfOnly());

        QueryTable a = new QueryTable("t_user_a").as("a");
        QueryTable b = new QueryTable("t_user_b").as("b");
        QueryWrapper query = QueryWrapper.create().from(a).leftJoin(b).on("a.id = b.id");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertTrue(sql.contains("`a`.`account_id`"), "主表别名条件: " + sql);
        assertTrue(sql.contains("`b`.`account_id`"), "JOIN 别名条件: " + sql);
    }

    @Test
    void selfJoin_samePersonalTable_bothAliasesInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountQualifiedProvider(accountId)));
        bind(selfOnly());

        QueryTable a = new QueryTable(ACCOUNT_OWNED_TABLE).as("a");
        QueryTable b = new QueryTable(ACCOUNT_OWNED_TABLE).as("b");
        QueryWrapper query = QueryWrapper.create().from(a).leftJoin(b).on("a.id = b.account_id");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertEquals(2, countOccurrences(sql, "`account_id` ="), "自连接两别名各注入一次: " + sql);
        assertTrue(sql.contains("`a`.`account_id`"), sql);
        assertTrue(sql.contains("`b`.`account_id`"), sql);
    }

    @Test
    void join_unregisteredJoinTable_doesNotIntroduceLegacyDenyAll() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        QueryWrapper query = QueryWrapper.create()
                .from(ACCOUNT_OWNED_TABLE)
                .leftJoin("t_unknown_join_table").on("t_unknown_join_table.id = " + ACCOUNT_OWNED_TABLE + ".id");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertFalse(sql.contains("1 = 0"), "JOIN 未注册表不得新增 legacy 1=0: " + sql);
    }

    // ==================== 4) 单条主键路径 ====================

    @Test
    void singleRowPath_normalUser_providerConditionInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        String where = singleRowWhere(ACCOUNT_OWNED_TABLE,
                "`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
        assertTrue(where.contains("account_id"), "单条路径必须注入 provider 条件: " + where);
        assertTrue(where.contains(binaryLiteral(accountId)), "单条路径 provider 条件值: " + where);
        assertTrue(where.contains("AND ("), "单条路径片段应以 AND (...) 追加: " + where);
    }

    @Test
    void singleRowPath_superAdminAndAll_stillInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));

        for (LoginAccount acc : new LoginAccount[]{superAdmin(), allScope()}) {
            bind(acc);
            String where = singleRowWhere(ACCOUNT_OWNED_TABLE, "`id` = ?");
            assertTrue(where.contains(binaryLiteral(accountId)),
                    "STRICT provider 单条路径超管/ALL 也必须注入: " + where);
        }
    }

    @Test
    void singleRowPath_conditionWithPlaceholder_failClosed() {
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, (table, account) ->
                new QueryColumn(table, "account_id").eq(UUID.randomUUID())));
        bind(selfOnly());

        String where = singleRowWhere(ACCOUNT_OWNED_TABLE, "`id` = ?");
        assertTrue(where.contains("1 = 0"), "含 ? 条件单条路径失败关闭 1=0: " + where);
        assertFalse(where.contains("account_id"), "不得把带 ? 的条件拼进单条路径: " + where);
        assertEquals(1, where.split("\\?", -1).length - 1, "不应新增未绑定占位符: " + where);
    }

    @Test
    void singleRowPath_conditionRenderedEmpty_failClosed() {
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, (table, account) ->
                new QueryColumn(table, "account_id").eq(UUID.randomUUID()).when(false)));
        bind(selfOnly());

        String where = singleRowWhere(ACCOUNT_OWNED_TABLE, "`id` = ?");
        assertTrue(where.contains("1 = 0"), "空渲染必须失败关闭 1=0: " + where);
    }

    @Test
    void singleRowPath_providerThrows_failClosed() {
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, (table, account) -> {
            throw new IllegalStateException("boom");
        }));
        bind(selfOnly());
        String where = singleRowWhere(ACCOUNT_OWNED_TABLE, "`id` = ?");
        assertTrue(where.contains("1 = 0"), "provider 异常 → 1=0: " + where);
    }

    @Test
    void singleRowPath_updateAndDelete_operateTypesInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        for (OperateType type : new OperateType[]{OperateType.SELECT, OperateType.UPDATE, OperateType.DELETE}) {
            StringBuilder where = new StringBuilder("`id` = ?");
            dialect.prepareAuth("public", ACCOUNT_OWNED_TABLE, where, type);
            assertTrue(where.toString().contains(binaryLiteral(accountId)),
                    type + " 单条路径必须注入: " + where);
        }
    }

    @Test
    void singleRowPath_tableInfoVariant_injectsCondition() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:t_logic_probe", accountOwnedProvider(accountId)));
        bind(selfOnly());

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        StringBuilder where = new StringBuilder("`id` = ?");
        dialect.prepareAuth(tableInfo, where, OperateType.DELETE);
        assertTrue(where.toString().contains(binaryLiteral(accountId)),
                "TableInfo 变体单条路径也必须注入: " + where);
    }

    // ==================== 5) 真实 SQL 形态（TableInfoFactory + DialectFactory） ====================

    @Test
    void tableInfoFactoryAndDialect_basedByIdActions_includeProviderConditionEvenForSuperAdmin() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:t_logic_probe", accountOwnedProvider(accountId)));
        installGlobalDialect();
        bind(superAdmin());

        String selectOneById = dialect.forSelectOneById("public", "t_logic_probe",
                new String[]{"id"}, new Object[]{UUID.randomUUID()});
        assertTrue(selectOneById.contains(binaryLiteral(accountId)),
                "selectOneById SQL 必须含 provider 条件（超管也不例外）: " + selectOneById);

        Row row = Row.ofKey("id", UUID.randomUUID());
        row.set("name", "x");
        String updateById = dialect.forUpdateById("public", "t_logic_probe", row);
        assertTrue(updateById.contains(binaryLiteral(accountId)),
                "updateById SQL 必须含 provider 条件: " + updateById);

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String deleteById = dialect.forDeleteEntityById(tableInfo);
        assertTrue(deleteById.contains(binaryLiteral(accountId)),
                "deleteById SQL 必须含 provider 条件: " + deleteById);
        assertTrue(deleteById.contains("`deleted` = 0"), deleteById);
    }

    // ==================== 6) 执行期边界：internal / 认证上下文 早退 ====================

    @Test
    void internalContext_providerNotInjected_onQueryWrapperAndSingleRow() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        SystemContext.runAsInternal(() -> {
            QueryWrapper query = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
            dialect.prepareAuth(query, OperateType.SELECT);
            assertFalse(query.toSQL().contains("account_id"), "内部查询不注入 provider 条件: " + query.toSQL());

            StringBuilder where = new StringBuilder("`id` = ?");
            dialect.prepareAuth("public", ACCOUNT_OWNED_TABLE, where, OperateType.SELECT);
            assertEquals("`id` = ?", where.toString(), "内部查询单条路径不注入 provider 条件");
        });
    }

    @Test
    void authContext_whitelistLogicPreserved_providerNotInjected() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        SystemContext.runAsAuthentication(() -> {
            QueryWrapper whitelisted = QueryWrapper.create().from("sys_api_key");
            dialect.prepareAuth(whitelisted, OperateType.SELECT);
            assertFalse(whitelisted.toSQL().contains("1 = 0"), "认证上下文白名单表放行: " + whitelisted.toSQL());
            assertFalse(whitelisted.toSQL().contains("account_id"), "认证上下文不注入 provider: " + whitelisted.toSQL());

            QueryWrapper business = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
            dialect.prepareAuth(business, OperateType.SELECT);
            assertTrue(business.toSQL().contains("1 = 0"), "认证上下文非白名单表必须 1=0: " + business.toSQL());
            assertFalse(business.toSQL().contains("account_id"), "认证上下文不注入 provider: " + business.toSQL());
        });
    }

    // ==================== 7) 单条路径安全字面量 helper ====================

    @Test
    void scopeSqlLiterals_uuidStringDateTimeNumber_helpers() {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        assertEquals("UNHEX(REPLACE('11111111-1111-1111-1111-111111111111','-',''))",
                ScopeSqlLiterals.uuidBinary(id));
        assertEquals("'a''b'", ScopeSqlLiterals.string("a'b"));
        assertEquals("'a\\\\b'", ScopeSqlLiterals.string("a\\b"));
        assertEquals("'a\\nb'", ScopeSqlLiterals.string("a\nb"));
        assertEquals("2026-01-02 03:04:05",
                ScopeSqlLiterals.dateTime(java.time.LocalDateTime.of(2026, 1, 2, 3, 4, 5))
                        .replace("'", ""));
        assertEquals("'2026-01-02'", ScopeSqlLiterals.date(java.time.LocalDate.of(2026, 1, 2)));
        assertEquals("'a\\tb'", ScopeSqlLiterals.string("a\tb"));
        assertEquals("'a\\bb'", ScopeSqlLiterals.string("a\bb"));
        assertEquals("'a\\Zb'", ScopeSqlLiterals.string("a\u001ab"));
        assertEquals("'a\\rb'", ScopeSqlLiterals.string("a\rb"));
        assertEquals("'a\\0b'", ScopeSqlLiterals.string("a\u0000b"));
        assertEquals("42", ScopeSqlLiterals.number(42));
        assertThrows(IllegalArgumentException.class, () -> ScopeSqlLiterals.number(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> ScopeSqlLiterals.uuidBinary(null));
        assertEquals("abc_1", ScopeSqlLiterals.safeIdentifier(" abc_1 "));
        assertEquals(null, ScopeSqlLiterals.safeIdentifier("bad;drop"));
    }

    // ==================== 8) 组合表 / 未注册回落 ====================

    @Test
    void mixedTables_nonSuperAdmin_providerAndLegacyCombinedWithAnd() {
        UUID accountId = UUID.randomUUID();
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId)));
        bind(selfOnly());

        QueryWrapper query = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE).from("sys_account");
        dialect.prepareAuth(query, OperateType.SELECT);
        String sql = query.toSQL();
        assertTrue(sql.contains("account_id"), "provider 表条件: " + sql);
        assertTrue(sql.contains(binaryLiteral(accountId)), "provider 条件值: " + sql);
        assertTrue(sql.contains("`id` = "), "普通表 legacy 条件: " + sql);
        assertTrue(sql.contains("AND"), sql);
    }

    // ==================== 9) 线程安全注册表 / 注销 ====================

    @Test
    void unregister_restoresDefaultBehaviour() {
        UUID accountId = UUID.randomUUID();
        ScopeRule rule = ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(accountId));
        register(rule);
        bind(selfOnly());

        QueryWrapper before = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(before, OperateType.SELECT);
        assertTrue(before.toSQL().contains(binaryLiteral(accountId)), before.toSQL());

        RuanDataPermissionDialect.unregisterScopeCondition(rule);
        registeredRules.remove(rule);

        QueryWrapper after = QueryWrapper.create().from(ACCOUNT_OWNED_TABLE);
        dialect.prepareAuth(after, OperateType.SELECT);
        assertTrue(after.toSQL().contains("1 = 0"), "注销后回落未注册表 fail-closed: " + after.toSQL());
    }

    @Test
    void providerNotSupportingTable_leavesExistingLegacyBehaviourUntouched() {
        register(ScopeRule.strict("exact:" + ACCOUNT_OWNED_TABLE, accountOwnedProvider(UUID.randomUUID())));
        bind(deptOnly());
        QueryWrapper query = QueryWrapper.create().from(LEGACY_TABLE);
        dialect.prepareAuth(query, OperateType.SELECT);
        assertTrue(query.toSQL().contains("dept_id"), "普通表仍走既有 dept 逻辑: " + query.toSQL());

        bind(superAdmin());
        QueryWrapper superQuery = QueryWrapper.create().from(LEGACY_TABLE);
        dialect.prepareAuth(superQuery, OperateType.SELECT);
        assertFalse(superQuery.toSQL().contains("dept_id"), "超管对普通表照旧放行: " + superQuery.toSQL());
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}
