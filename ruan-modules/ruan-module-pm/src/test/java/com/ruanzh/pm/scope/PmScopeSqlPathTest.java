package com.ruanzh.pm.scope;

import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.IDialect;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.row.Row;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.orm.ScopeSqlLiterals;
import com.ruanzh.pm.config.PmDataPermissionConfig;
import com.ruanzh.pm.entity.PmBadCase;
import com.ruanzh.pm.entity.PmPlan;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.pm.entity.PmProjectMemberManage;
import com.ruanzh.pm.entity.PmTask;
import com.ruanzh.pm.entity.PmTaskActivity;
import com.ruanzh.pm.entity.PmTaskAttachment;
import com.ruanzh.pm.entity.PmTaskCase;
import com.ruanzh.pm.entity.PmTaskStandard;
import com.ruanzh.pm.entity.PmTaskState;
import com.ruanzh.pm.entity.table.PmProjectTableDef;
import com.ruanzh.pm.entity.table.PmTaskTableDef;
import com.ruanzh.pm.permission.PmProjectScopeProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PM 项目域范围条件真实 SQL 生成链路断言（不连 DB；真 {@link RuanDataPermissionDialect} +
 * {@code TableInfoFactory} + QueryWrapper / 单条主键路径）。
 *
 * <p>覆盖 PM 技术设计 §2.5 单测五项与 §2.2 规则要点：</p>
 * <ul>
 *     <li>① 普通成员只返回自己参与的项目（11 表条件均限定成员项目子查询 + 项目未删）；</li>
 *     <li>② 非成员 0 行（无成员记录 → 子查询空 → 空集；条件不含 1=1 放行）；</li>
 *     <li>③ pm:project:manage 持有者可查/改任意项目设置（provider 返回 1=1），但不可删项目
 *         （仅 owner 可删 → 由 ProjectPermissionService.requireProjectOwner 校验 role_code=project_owner）、
 *         项目内任务写按项目角色（不在成员 → 404；成员无码 → 403）；</li>
 *     <li>⑤ 认证上下文（{@code runAsAuthentication}）与内部查询在 provider 之前早退，认证元数据白名单
 *         不受影响、pm_ 业务表仍 1=0，项目维度不冲突。</li>
 * </ul>
 *
 * <p>同时断言：JOIN 别名/自连接两别名按别名注入；单条主键路径（{@code prepareAuth(String,
 * String, StringBuilder)} 与 {@code forSelectOneById}/{@code forUpdateById}/{@code forDeleteEntityById}）
 * 注入内联字面量（不含 {@code ?}）。</p>
 */
class PmScopeSqlPathTest {

    private static final String PM_RULE_PATTERN = PmDataPermissionConfig.PM_TABLE_PATTERN;
    private static final ScopeRule PM_RULE = ScopeRule.replaceFallback(PM_RULE_PATTERN, new PmProjectScopeProvider());

    private final RuanDataPermissionDialect dialect = new RuanDataPermissionDialect();
    private IDialect originalDialect;
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        // 规则可能已被 PmDataPermissionConfig 注册（Spring 环境）；按文本查找避免重复注册报错
        if (RuanDataPermissionDialect.findScopeRule(PM_RULE_PATTERN) == null) {
            RuanDataPermissionDialect.registerScopeCondition(PM_RULE);
        }
        RuanDataPermissionDialect.unfreezeScopeConditionRules();
        originalDialect = DialectFactory.getDialect();
        DialectFactory.registerDialect(DbType.MYSQL, dialect);
    }

    @AfterEach
    void tearDown() {
        ScopeRule existing = RuanDataPermissionDialect.findScopeRule(PM_RULE_PATTERN);
        if (existing != null) {
            RuanDataPermissionDialect.unregisterScopeCondition(existing);
        }
        if (originalDialect != null) {
            DialectFactory.registerDialect(DbType.MYSQL, originalDialect);
            originalDialect = null;
        }
        LoginAccountContext.clear();
    }

    private static String literal(UUID id) {
        return ScopeSqlLiterals.uuidBinary(id);
    }

    private LoginAccount memberAccount() {
        return bind(account(accountId, false, Set.of()));
    }

    private LoginAccount manageAccount() {
        return bind(account(UUID.randomUUID(), false, Set.of("pm:project:manage")));
    }

    private LoginAccount superAdminAccount() {
        return bind(account(UUID.randomUUID(), true, Set.of()));
    }

    private static LoginAccount account(UUID id, boolean superAdmin, Set<String> permissions) {
        LoginAccount account = new LoginAccount();
        account.setId(id);
        account.setSuperAdmin(superAdmin);
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        account.setPermissions(new HashSet<>(permissions));
        return account;
    }

    private static LoginAccount bind(LoginAccount account) {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        return account;
    }

    /**
     * 生成最终 SELECT SQL：直接走 {@code QueryWrapper.toSQL()} → {@code DialectFactory.getDialect()
     * .forSelectByQuery}（内部调用一次 {@code prepareAuth}，即真实执行路径，避免手工 prepareAuth 叠加两次）。
     */
    private String selectSql(QueryWrapper query) {
        return query.toSQL();
    }

    private String singleRowWhere(String tableName, String initial) {
        StringBuilder where = new StringBuilder(initial);
        dialect.prepareAuth("public", tableName, where, OperateType.SELECT);
        return where.toString();
    }

    // ==================== ① 普通成员只返回自己参与的项目 ====================

    @Test
    void member_allElevenTables_filterByOwnMemberProjectsAndLiveProjects() {
        memberAccount();
        String[][] cases = {
                {"pm_plan", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_task", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_task_standard", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_task_case", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_task_activity", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_task_attachment", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_bad_case", "`project_id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_project", "`id` IN (SELECT `project_id` FROM `pm_project_member`"},
                {"pm_project_member", "`account_id` = " + literal(accountId)},
                {"pm_project_member_manage", "`account_id` = " + literal(accountId)},
                {"pm_task_state", "`project_id` IS NULL"},
        };
        for (String[] c : cases) {
            String sql = selectSql(QueryWrapper.create().from(c[0]));
            assertTrue(sql.contains(c[1]), c[0] + " 普通成员必须注入成员项目条件: " + sql);
            assertTrue(sql.contains(literal(accountId)), c[0] + " 必须带当前账户内联字面量: " + sql);
            assertFalse(sql.contains("?"), c[0] + " QueryWrapper 路径不得出现未绑定占位符: " + sql);
            assertFalse(sql.contains("1 = 1"), c[0] + " 普通成员不得被 1=1 放行: " + sql);
        }
    }

    @Test
    void member_projectQuery_injectsBothMemberSubqueryAndLiveProjectSubquery() {
        memberAccount();
        String sql = selectSql(QueryWrapper.create().from("pm_task"));
        String compact = sql.replaceAll("\\s+", " ");
        assertTrue(compact.contains("WHERE `account_id` = " + literal(accountId) + " AND `deleted` = 0"),
                "成员项目子查询（account_id + deleted=0）: " + sql);
        assertTrue(compact.contains("`project_id` IN (SELECT `id` FROM `pm_project` WHERE `deleted` = 0 )"),
                "项目未删子查询: " + sql);
        // 既有 WHERE 含 OR 时：既有条件与注入条件都必须整体加括号，避免被 OR 优先级绕过
        QueryWrapper withOr = QueryWrapper.create().from("pm_task")
                .where(new com.mybatisflex.core.query.RawQueryCondition("`status` = 'todo' OR `priority` = 1"));
        String withOrSql = selectSql(withOr);
        assertTrue(withOrSql.contains("( `status` = 'todo' OR `priority` = 1 ) AND (`project_id` IN ("),
                "既有 OR 条件与注入条件都必须整体加括号（OR 优先级不被绕过）: " + withOrSql);
    }

    @Test
    void member_myProjectsQuery_injectsMemberProjectScope() {
        memberAccount();
        // 与 PmProjectBizService.listMyProjects 同形状的查询（按 updated/created/id 倒序，无 projectId 条件）
        String sql = selectSql(QueryWrapper.create().from("pm_project")
                .orderBy(PmProjectTableDef.PM_PROJECT.UPDATED.desc(),
                        PmProjectTableDef.PM_PROJECT.CREATED.desc(),
                        PmProjectTableDef.PM_PROJECT.ID.desc()));
        assertTrue(sql.contains("`id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "my-projects 必须经 pm_project 范围条件过滤到成员项目: " + sql);
        assertTrue(sql.contains(literal(accountId)), "my-projects 注入当前账户字面量: " + sql);
        assertFalse(sql.contains("1 = 1"), "普通成员不得因 my-projects 无 projectId 而放行全量: " + sql);
    }

    @Test
    void member_conditionsDoNotUseNullFallback() {
        memberAccount();
        // provider 永不为 null：FALLBACK_GLOBAL 的 legacy 兜底（未注册表 1=0）不得出现
        String sql = selectSql(QueryWrapper.create().from("pm_task"));
        assertFalse(sql.contains("1 = 0"), "members 不得命中 legacy 1=0: " + sql);
    }

    // ==================== ② 非成员 0 行 ====================

    @Test
    void nonMember_conditionNeverAllowsRows() {
        // 非成员（无成员记录）：条件仍限定 account_id = 自己 → 成员子查询空 → 空集（fail-closed）
        LoginAccount outsider = bind(account(UUID.randomUUID(), false, Set.of("some:other:code")));
        String uidLiteral = literal(outsider.getId());
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            String sql = selectSql(QueryWrapper.create().from(table));
            assertFalse(sql.contains("1 = 1"), table + " 非成员不得被 1=1 放行: " + sql);
            assertTrue(sql.contains(uidLiteral) || sql.contains("`project_id` IS NULL")
                    || sql.contains("`deleted` = 0"), table + " 非成员条件必须限定自身: " + sql);
        }
        // 非成员对普通项目表：必含成员子查询 account_id = 自己
        String taskSql = selectSql(QueryWrapper.create().from("pm_task"));
        assertTrue(taskSql.contains("`account_id` = " + uidLiteral),
                "非成员条件限定 account_id = 自己（子查询无行 → 0 行）: " + taskSql);
    }

    // ==================== ③ pm:project:manage 持有者 / 超管放行但不越 owner 专属 ====================

    @Test
    void manageHolder_orSuperAdmin_canReadAndUpdateAnyProjectSettings_viaAllowedScopeCondition() {
        manageAccount();
        String manageSql = selectSql(QueryWrapper.create().from("pm_project"));
        assertTrue(manageSql.contains("1 = 1"), "pm:project:manage 持有者可查/改任意项目设置: " + manageSql);
        assertFalse(manageSql.contains("pm_project_member"), "管理码持有者不再按成员过滤: " + manageSql);

        superAdminAccount();
        String superSql = selectSql(QueryWrapper.create().from("pm_task"));
        assertTrue(superSql.contains("1 = 1"), "superAdmin 放行: " + superSql);
    }

    // ==================== ⑤ 认证上下文 / 内部查询与项目维度不冲突 ====================

    @Test
    void authenticationContext_earlyReturnsBeforeProvider_pmBusinessTablesDenied_metadataWhitelistUntouched() {
        // 认证上下文（API Key 验签 / finishLogin 的身份查询）：方言走白名单逻辑，不调用 provider；
        // pm_ 业务表不在 AUTH_METADATA_TABLES → 1=0（不放行）；sys_role 等元数据白名单照旧
        final String[] authSqlHolder = new String[2];
        SystemContext.runAsAuthentication(() -> {
            authSqlHolder[0] = selectSql(QueryWrapper.create().from("pm_task"));
            authSqlHolder[1] = selectSql(QueryWrapper.create().from("sys_role"));
        });
        assertTrue(authSqlHolder[0].contains("1 = 0"),
                "认证上下文 pm_ 业务表不在白名单 → 1=0（项目维度不参与、不冲突）: " + authSqlHolder[0]);
        assertFalse(authSqlHolder[0].contains("pm_project_member"),
                "认证上下文不注入项目 provider 条件: " + authSqlHolder[0]);
        assertFalse(authSqlHolder[1].contains("1 = 0"),
                "认证元数据白名单 sys_role 照旧放行: " + authSqlHolder[1]);
        assertFalse(authSqlHolder[1].contains("scope"), "认证上下文不额外注入 scope 条件: " + authSqlHolder[1]);
    }

    @Test
    void internalContext_skipsProvider_onQueryWrapperAndSingleRow() {
        memberAccount();
        String[] holder = new String[2];
        SystemContext.runAsInternal(() -> {
            holder[0] = selectSql(QueryWrapper.create().from("pm_task"));
            holder[1] = singleRowWhere("pm_task", "`id` = ?");
        });
        assertFalse(holder[0].contains("pm_project_member"), "内部查询不注入 provider 条件: " + holder[0]);
        assertEquals("`id` = ?", holder[1], "内部查询单条路径不注入 provider 条件");
    }

    @Test
    void loggedOutQuery_failsClosedWithDenyAll() {
        // 未登录：方言在 provider 之前早退 → 1=0（绝不放行）
        String sql = selectSql(QueryWrapper.create().from("pm_task"));
        assertTrue(sql.contains("1 = 0"), "未登录查询失败关闭 1=0: " + sql);
    }

    // ==================== JOIN / 自连接别名 ====================

    @Test
    void joinTable_aliasedConditionIsInjectedWithAlias() {
        memberAccount();
        QueryTable task = new QueryTable("pm_task").as("t");
        QueryTable standard = new QueryTable("pm_task_standard").as("s");
        QueryWrapper query = QueryWrapper.create()
                .from(task)
                .leftJoin(standard).on("s.task_id = t.id")
                .where(task.getAlias() == null ? "1=1" : "`t`.`status` = 'todo'");
        String sql = selectSql(query);
        assertTrue(sql.contains("`t`.`project_id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "主表别名条件: " + sql);
        assertTrue(sql.contains("`s`.`project_id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "JOIN 别名条件: " + sql);
        assertTrue(sql.contains(literal(accountId)), "JOIN 条件也带成员账户内联字面量: " + sql);
    }

    @Test
    void selfJoin_samePmTable_bothAliasesInjected() {
        memberAccount();
        QueryTable a = new QueryTable("pm_task").as("a");
        QueryTable b = new QueryTable("pm_task").as("b");
        QueryWrapper query = QueryWrapper.create().from(a).leftJoin(b).on("b.parent_id = a.id");
        String sql = selectSql(query);
        assertTrue(sql.contains("`a`.`project_id` IN ("), "自连接主表别名条件: " + sql);
        assertTrue(sql.contains("`b`.`project_id` IN ("), "自连接 JOIN 别名条件: " + sql);
    }

    @Test
    void joinOnMemberTable_appliesMemberSelfSpecialCaseToJoinAlias() {
        memberAccount();
        QueryTable task = new QueryTable("pm_task").as("t");
        QueryTable member = new QueryTable("pm_project_member").as("m");
        QueryWrapper query = QueryWrapper.create().from(task).leftJoin(member).on("m.project_id = t.project_id");
        String sql = selectSql(query);
        assertTrue(sql.contains("`m`.`account_id` = " + literal(accountId)),
                "JOIN 别名按本项目成员表特例（account_id OR 成员项目）: " + sql);
        assertTrue(sql.contains("`t`.`project_id` IN ("), "主表照常项目过滤: " + sql);
    }

    // ==================== 单条主键路径（内联字面量，不含 ?） ====================

    @Test
    void singleRowPath_member_allElevenTables_inlineLiteralWithoutPlaceholder() {
        memberAccount();
        for (String table : PmProjectScopeProvider.PM_TABLES) {
            String where = singleRowWhere(table, "`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
            assertTrue(where.contains("AND ("), table + " 单条路径必须以 AND (...) 追加: " + where);
            assertTrue(where.contains(literal(accountId)), table + " 单条路径必须内联成员字面量: " + where);
            assertFalse(where.contains("?"), table + " 单条路径不得出现占位符: " + where);
            assertFalse(where.contains("1 = 0"), table + " 单条路径普通成员不得被拒: " + where);
        }
    }

    @Test
    void singleRowPath_manageHolder_injectsAllowAll() {
        manageAccount();
        String where = singleRowWhere("pm_task", "`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
        assertTrue(where.contains("1 = 1"), "管理码持有者单条路径 1=1: " + where);
    }

    @Test
    void singleRowPath_taskState_globalTemplateRowReadable() {
        memberAccount();
        String where = singleRowWhere("pm_task_state", "`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
        assertTrue(where.contains("`project_id` IS NULL"), "全局模板行单条路径可读: " + where);
        assertTrue(where.contains("`project_id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "项目覆盖行单条路径过滤: " + where);
    }

    @Test
    void singleRowPath_projectAndMemberSpecialCases() {
        memberAccount();
        String projectWhere = singleRowWhere("pm_project", "`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
        assertTrue(projectWhere.contains("`id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "pm_project 单条路径 id 特例: " + projectWhere);
        String memberWhere = singleRowWhere("pm_project_member", "`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
        assertTrue(memberWhere.contains("`account_id` = " + literal(accountId)),
                "成员表单条路径本人可读: " + memberWhere);
        assertFalse(memberWhere.contains("?"), "单条路径无占位符: " + memberWhere);
    }

    @Test
    void singleRowPath_allOperateTypes_selectUpdateDelete() {
        memberAccount();
        for (OperateType type : new OperateType[]{OperateType.SELECT, OperateType.UPDATE, OperateType.DELETE}) {
            StringBuilder where = new StringBuilder("`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
            dialect.prepareAuth("public", "pm_task", where, type);
            assertTrue(where.toString().contains(literal(accountId)),
                    type + " 单条路径必须注入项目条件: " + where);
            assertFalse(where.toString().contains("?"), type + " 单条路径不得含占位符: " + where);
        }
    }

    @Test
    void singleRowPath_tableInfoVariant_forAllElevenEntities() {
        memberAccount();
        Class<?>[] entities = {PmProject.class, PmPlan.class, PmTask.class, PmTaskStandard.class, PmTaskCase.class,
                PmTaskActivity.class, PmTaskAttachment.class, PmProjectMember.class, PmProjectMemberManage.class,
                PmBadCase.class, PmTaskState.class};
        for (Class<?> entity : entities) {
            TableInfo tableInfo = TableInfoFactory.ofEntityClass(entity);
            StringBuilder where = new StringBuilder("`id` = UNHEX(REPLACE('" + UUID.randomUUID() + "','-',''))");
            dialect.prepareAuth(tableInfo, where, OperateType.DELETE);
            assertTrue(where.toString().contains(literal(accountId)),
                    entity.getSimpleName() + " deleteById 单条路径必须注入: " + where);
            assertFalse(where.toString().contains("?"), entity.getSimpleName() + " 不得含占位符: " + where);
        }
    }

    @Test
    void getById_forSelectOneById_forUpdateById_includeProjectScopeCondition() {
        memberAccount();
        String selectOne = dialect.forSelectOneById("public", "pm_task",
                new String[]{"id"}, new Object[]{UUID.randomUUID()});
        assertTrue(selectOne.contains(literal(accountId)), "forSelectOneById 必须含项目范围条件: " + selectOne);
        // 仅主键 `id` = ? 是框架的参数占位符；注入的 provider 条件不得再引入未绑定 ?（字面量内联）
        assertEquals(1, countChar(selectOne, '?'), "getById 路径除主键外不得含占位符: " + selectOne);

        Row row = Row.ofKey("id", UUID.randomUUID());
        row.set("title", "x");
        String updateById = dialect.forUpdateById("public", "pm_task", row);
        assertTrue(updateById.contains(literal(accountId)), "forUpdateById 必须含项目范围条件: " + updateById);
        // 注入的 provider 条件片段（AND (...) 之后）不得含未绑定占位符
        String injectedUpdate = updateById.substring(updateById.indexOf("AND ("));
        assertEquals(0, countChar(injectedUpdate, '?'), "updateById 注入条件不得含占位符: " + updateById);

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(PmTask.class);
        String deleteById = dialect.forDeleteEntityById(tableInfo);
        assertTrue(deleteById.contains(literal(accountId)), "forDeleteEntityById 必须含项目范围条件: " + deleteById);
        assertTrue(deleteById.contains("`deleted` = 0"), "deleteById 仍带逻辑删除条件: " + deleteById);
        String injectedDelete = deleteById.substring(deleteById.indexOf("AND ("));
        assertEquals(0, countChar(injectedDelete, '?'), "deleteById 注入条件不得含占位符: " + deleteById);
    }

    private static long countChar(String text, char ch) {
        return text.chars().filter(c -> c == ch).count();
    }

    // ==================== TableDef 生成 SQL 形态（实体查询） ====================

    @Test
    void tableDefBasedQuery_producesQualifiedColumnCondition() {
        memberAccount();
        QueryWrapper query = QueryWrapper.create()
                .from(PmTaskTableDef.PM_TASK)
                .where(PmTaskTableDef.PM_TASK.STATUS.eq("todo"));
        String sql = selectSql(query);
        assertTrue(sql.contains("`project_id` IN (SELECT `project_id` FROM `pm_project_member`"),
                "TableDef 查询必须注入项目条件: " + sql);
        assertTrue(sql.contains("`status` = ?") || sql.contains("`status` = 'todo'"),
                "既有条件保留: " + sql);
        assertTrue(sql.contains(literal(accountId)), "含成员字面量: " + sql);
    }
}
