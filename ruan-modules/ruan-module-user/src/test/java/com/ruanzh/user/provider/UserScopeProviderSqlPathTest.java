package com.ruanzh.user.provider;

import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.IDialect;
import com.mybatisflex.core.row.Row;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.config.ScopeRuleTestIsolation;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.user.entity.table.UserApiKeyTableDef;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实 SQL 生成链路断言（不连 DB）：{@code UserApiKey} + {@code UserScopeProvider}(STRICT, exact:sys_api_key)
 * 下，{@code getById/updateById/deleteById/deleteByIds/updateByQuery/deleteByQuery/pageQuery(count)} 的
 * 最终 SQL 都带 {@code account_id = 当前登录账户}（超管也不例外）。
 *
 * <p>用 {@code TableInfoFactory}（真实实体 TableInfo）+ {@code DialectFactory}/{@code RuanDataPermissionDialect}
 * 生成 SQL（不依赖真实 MySQL/H2；环境无嵌入式 DB 依赖，按复审「做不到至少 SQL 生成断言」执行）。</p>
 */
class UserScopeProviderSqlPathTest {

    private final UserScopeProvider provider = new UserScopeProvider();
    private final ScopeRule rule = ScopeRule.strict("exact:sys_api_key", provider);
    private final ScopeRuleTestIsolation scopeRules = new ScopeRuleTestIsolation();
    private final RuanDataPermissionDialect dialect = new RuanDataPermissionDialect();
    private IDialect originalDialect;
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        scopeRules.captureExistingAndUnfreeze("exact:" + UserScopeProvider.SYS_API_KEY);
        scopeRules.register(rule);
        originalDialect = DialectFactory.getDialect();
        DialectFactory.registerDialect(DbType.MYSQL, dialect);
        loginAs();
    }

    @AfterEach
    void tearDown() {
        scopeRules.cleanup();
        if (originalDialect != null) {
            DialectFactory.registerDialect(DbType.MYSQL, originalDialect);
            originalDialect = null;
        }
        LoginAccountContext.clear();
    }

    private void loginAs() {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(true); // 超管也不得绕过
        account.setDataScope(DataScopeConstants.ALL);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    private static String literal(UUID id) {
        return "UNHEX(REPLACE('" + id + "','-',''))";
    }

    @Test
    void getById_selectOneById_containsAccountId() {
        String sql = dialect.forSelectOneById("public", "sys_api_key",
                new String[]{"id"}, new Object[]{UUID.randomUUID()});
        assertTrue(sql.contains("`account_id` = " + literal(accountId)), "getById 必须带 account_id: " + sql);
    }

    @Test
    void updateById_forUpdateById_containsAccountId() {
        Row row = Row.ofKey("id", UUID.randomUUID());
        row.set("name", "x");
        String sql = dialect.forUpdateById("public", "sys_api_key", row);
        assertTrue(sql.contains("`account_id` = " + literal(accountId)), "updateById 必须带 account_id: " + sql);
    }

    @Test
    void deleteById_TableInfoVariant_containsAccountId() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(UserApiKey.class);
        String sql = dialect.forDeleteEntityById(tableInfo);
        assertTrue(sql.contains("`account_id` = " + literal(accountId)), "deleteById 必须带 account_id: " + sql);
    }

    @Test
    void deleteByIds_selectListByIds_containsAccountId() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(UserApiKey.class);
        String sql = dialect.forSelectEntityListByIds(tableInfo, new Object[]{UUID.randomUUID()});
        assertTrue(sql.contains("`account_id` = " + literal(accountId)), "selectListByIds 必须带 account_id: " + sql);
    }

    @Test
    void updateByQuery_containsAccountId() {
        QueryWrapper wrapper = QueryWrapper.create()
                .from(UserApiKeyTableDef.USER_API_KEY)
                .where(UserApiKeyTableDef.USER_API_KEY.REVOKED.eq(0));
        Row row = new Row();
        row.set("name", "x");
        String sql = dialect.forUpdateByQuery(wrapper, row);
        assertTrue(sql.contains("`account_id` = " + literal(accountId)), "updateByQuery 必须带 account_id: " + sql);
        assertTrue(sql.contains("`revoked` ="), "原有 WHERE 必须保留: " + sql);
    }

    @Test
    void deleteByQuery_containsAccountId() {
        QueryWrapper wrapper = QueryWrapper.create()
                .from(UserApiKeyTableDef.USER_API_KEY)
                .where(UserApiKeyTableDef.USER_API_KEY.REVOKED.eq(1));
        String sql = dialect.forDeleteByQuery(wrapper);
        assertTrue(sql.contains("`account_id` = " + literal(accountId)), "deleteByQuery 必须带 account_id: " + sql);
    }

    @Test
    void pageQuery_count_sqlContainsAccountId() {
        // 分页 count 走同一 QueryWrapper 的 buildSelectSql/count 查询：prepareAuth 注入 account_id
        QueryWrapper wrapper = QueryWrapper.create()
                .from(UserApiKeyTableDef.USER_API_KEY)
                .where(UserApiKeyTableDef.USER_API_KEY.NAME.like("%k%"));
        dialect.prepareAuth(wrapper, com.mybatisflex.core.dialect.OperateType.SELECT);
        String selectSql = dialect.forSelectByQuery(wrapper);
        assertTrue(selectSql.contains("`account_id` = " + literal(accountId)), "pageQuery select 必须带 account_id: " + selectSql);
        assertTrue(selectSql.toLowerCase().contains("`name` like"), "原有条件必须保留: " + selectSql);
    }

    @Test
    void countQuery_buildNoSelectSql_containsAccountId() {
        QueryWrapper wrapper = QueryWrapper.create()
                .from("sys_api_key")
                .where("revoked = 0");
        dialect.prepareAuth(wrapper, com.mybatisflex.core.dialect.OperateType.SELECT);
        String countSql = dialect.forSelectByQuery(wrapper);
        assertTrue(countSql.contains("`account_id` = " + literal(accountId)), "count 查询必须带 account_id: " + countSql);
        assertTrue(countSql.contains("revoked = 0"), countSql);
    }

    @Test
    void tableInfo_hasAccountIdColumn_mappingToAccountId() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(UserApiKey.class);
        assertNotNull(tableInfo);
        java.util.Map<String, String> mapping = tableInfo.getPropertyColumnMapping();
        assertEquals("account_id", mapping.get("accountId"),
                "UserApiKey.accountId 必须映射到 account_id 列（继承自 UserOwnedEntity）");
        assertFalse(mapping.containsValue("accountId"), "列名不是 accountId（必须是 account_id）");
    }
}
