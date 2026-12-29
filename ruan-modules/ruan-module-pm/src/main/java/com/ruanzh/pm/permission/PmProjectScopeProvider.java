package com.ruanzh.pm.permission;

import com.mybatisflex.core.query.Brackets;
import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.query.RawQueryCondition;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.orm.ScopeConditionProvider;
import com.ruanzh.orm.ScopeSqlLiterals;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.entity.table.PmProjectMemberTableDef;
import com.ruanzh.pm.entity.table.PmProjectTableDef;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * PM 模块（项目域）范围条件提供者：按 11 张 {@code pm_} 表注入项目维度的行级数据权限。
 *
 * <p><b>注册方式</b>：{@code PmDataPermissionConfig} 以 {@code ScopeRule.replaceFallback("pm_*", new
 * PmProjectScopeProvider())} 按表模式（prefix：{@code pm_*}）注册，由方言
 * {@code RuanDataPermissionDialect} 逐表（主表 + JOIN 表/自连接别名）调用。</p>
 *
 * <p><b>null 语义（关键，PRD §8.3.3(1)）</b>：provider <b>永不以返回 null 表示放行</b>——在
 * {@code FALLBACK_GLOBAL} 下 provider 返回 null 会回落 legacy 链路，未注册 dept/owner 的 {@code pm_*}
 * 表会被注入 {@code 1 = 0}。所有需放行情形必须返回非空恒真条件 {@link #ALLOW_ALL}（{@code 1 = 1}）：
 * </p>
 * <ul>
 *     <li>superAdmin，或 {@code LoginAccount.permissions} 含系统域 {@code pm:project:manage}
 *         （或通配 {@code *}）→ {@code 1 = 1}；API Key 请求须叠加
 *         {@code pm:project:manage ∈ key.allowedPermissionCodes}，否则回落到成员项目维度过滤；</li>
 *     <li>{@code pm_project_member} / {@code pm_project_member_manage} →
 *         {@code account_id = 当前用户 OR project_id IN (成员项目)}（本人可读/申请邀请 bootstrap）；</li>
 *     <li>{@code pm_task_state} → {@code project_id IS NULL OR project_id IN (项目维度)}（全局模板行可读）；</li>
 *     <li>{@code pm_project} → {@code id IN (成员项目)} 特例（无 project_id 列）；</li>
 *     <li>其余 {@code pm_} 表 → {@code project_id IN (成员项目) AND project_id IN (未删项目)}。</li>
 * </ul>
 *
 * <p><b>成员项目</b> = {@code SELECT project_id FROM pm_project_member WHERE account_id = 当前用户 AND deleted = 0}；
 * <b>未删项目</b> = {@code SELECT id FROM pm_project WHERE deleted = 0}。无成员记录 / 项目已逻辑删 →
 * 条件不命中 → 空集（fail-closed）。</p>
 *
 * <p><b>单条主键路径（getById/updateById/deleteById 的 StringBuilder 变体）</b>：无参数绑定通道，所有值
 * 以 {@link ScopeSqlLiterals#uuidBinary(UUID)} 内联字面量渲染（不含 {@code ?}），子查询同样用内联字面量
 * 构造（{@link RawQueryCondition} + {@code QueryWrapper} + TableDef），确保两条路径渲染结果都不含占位符。
 * 表名/别名经 {@link ScopeSqlLiterals#safeIdentifier(String)} 校验，非法即失败关闭 {@code 1 = 0}。</p>
 *
 * <p><b>账号缺失</b>（未登录/快照无账户）→ {@code 1 = 0}，绝不放行。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class PmProjectScopeProvider implements ScopeConditionProvider {

    /** 放行条件（恒真，非空；绝不以 null 表示放行）。 */
    public static final String ALLOW_ALL = "1 = 1";

    /** 失败关闭条件（恒假）。 */
    public static final String DENY_ALL = "1 = 0";

    /** 表名：项目。 */
    public static final String PM_PROJECT = "pm_project";
    /** 表名：计划。 */
    public static final String PM_PLAN = "pm_plan";
    /** 表名：任务。 */
    public static final String PM_TASK = "pm_task";
    /** 表名：验收标准。 */
    public static final String PM_TASK_STANDARD = "pm_task_standard";
    /** 表名：测试案例。 */
    public static final String PM_TASK_CASE = "pm_task_case";
    /** 表名：活动流。 */
    public static final String PM_TASK_ACTIVITY = "pm_task_activity";
    /** 表名：任务附件。 */
    public static final String PM_TASK_ATTACHMENT = "pm_task_attachment";
    /** 表名：项目成员。 */
    public static final String PM_PROJECT_MEMBER = "pm_project_member";
    /** 表名：加入申请/邀请。 */
    public static final String PM_PROJECT_MEMBER_MANAGE = "pm_project_member_manage";
    /** 表名：Bad Case。 */
    public static final String PM_BAD_CASE = "pm_bad_case";
    /** 表名：任务状态字典。 */
    public static final String PM_TASK_STATE = "pm_task_state";

    /** 11 张 pm_ 表名集合（精确枚举；prefix 规则命中其它 pm_ 表一律失败关闭）。 */
    public static final Set<String> PM_TABLES = Set.of(
            PM_PROJECT, PM_PLAN, PM_TASK, PM_TASK_STANDARD, PM_TASK_CASE, PM_TASK_ACTIVITY,
            PM_TASK_ATTACHMENT, PM_PROJECT_MEMBER, PM_PROJECT_MEMBER_MANAGE, PM_BAD_CASE, PM_TASK_STATE);

    /** 成员表/申请邀请表：本人可读（account_id = 当前用户）或项目成员可见。 */
    private static final Set<String> MEMBER_SELF_TABLES = Set.of(PM_PROJECT_MEMBER, PM_PROJECT_MEMBER_MANAGE);

    @Override
    public QueryCondition buildCondition(QueryTable table, LoginAccount account) {
        // 永不返回 null：账户缺失 → 失败关闭
        if (account == null || account.getId() == null) {
            return new RawQueryCondition(DENY_ALL);
        }
        String baseName = baseNameOf(table);
        if (baseName == null || !PM_TABLES.contains(baseName)) {
            // 非 11 张 pm_ 表（含表缺失）：失败关闭，避免 pm_* 前缀内未知表裸奔
            return new RawQueryCondition(DENY_ALL);
        }
        // 超管 或 持有系统域 pm:project:manage（含通配 *）→ 非空恒真放行；
        // API Key 请求须叠加 key 允许集合含 pm:project:manage（超管 "*" 不穿透），否则回落成员项目维度过滤
        if ((isSuperAdmin(account) || hasPermission(account, PmPermissionCodes.PROJECT_MANAGE))
                && apiKeyAllowsProjectManage()) {
            return new RawQueryCondition(ALLOW_ALL);
        }
        UUID accountId = account.getId();
        if (qualifierOf(table) == null) {
            // 表名/别名含非法字符 → 无法安全拼装标识符，失败关闭
            return new RawQueryCondition(DENY_ALL);
        }

        if (MEMBER_SELF_TABLES.contains(baseName)) {
            // 本人可读自己的成员/申请邀请行 OR 项目成员可读同项目行。
            // 成员项目子查询需派生表包一层：UPDATE/DELETE pm_project_member（改角色/移出/owner 转让）
            // 时 provider 条件里的「项目成员子查询」直接引用目标表 pm_project_member 会撞 MySQL 1093
            // （You can't specify target table 'pm_project_member' for update in FROM clause；真库冒烟发现）。
            QueryCondition selfRow = new RawQueryCondition(columnRef(table, "account_id") + " = "
                    + ScopeSqlLiterals.uuidBinary(accountId));
            return new Brackets(selfRow).or(memberProjectDimension(table, accountId, true));
        }
        if (PM_TASK_STATE.equals(baseName)) {
            // 全局模板行（project_id IS NULL）可读 OR 项目覆盖行走项目维度过滤
            QueryCondition globalTemplate = new RawQueryCondition(
                    columnRef(table, "project_id") + " IS NULL");
            return new Brackets(globalTemplate).or(
                    new QueryColumn(table, "project_id").in(subQueryProjectIds(accountId))
                            .and(new QueryColumn(table, "project_id").in(subQueryLiveProjectIds())));
        }
        if (PM_PROJECT.equals(baseName)) {
            // pm_project 无 project_id 列：以 id 特例（id IN (成员项目)）。
            // 「项目未逻辑删」直接用同表列条件 deleted = 0（替代原 id IN (SELECT id FROM pm_project WHERE deleted=0)）：
            // 语义完全等价（id 是主键，自身行存在 ⇔ deleted=0），且避免 UPDATE/DELETE pm_project 时
            // 权限条件里的子查询引用目标表本身 → MySQL 1093「You can't specify target table 'pm_project'
            // for update in FROM clause」（真库冒烟发现：PmTaskNoAllocator/pm_project UpdateChain 全部受影响）。
            return new QueryColumn(table, "id").in(subQueryProjectIds(accountId))
                    .and(new RawQueryCondition(columnRef(table, "deleted") + " = 0"));
        }
        // 其余 pm_ 表：成员项目 AND 未删项目
        return new QueryColumn(table, "project_id").in(subQueryProjectIds(accountId))
                .and(new QueryColumn(table, "project_id").in(subQueryLiveProjectIds()));
    }

    // ---------------- 条件片段构造（QueryWrapper + TableDef；UUID 用 ScopeSqlLiterals 内联字面量） ----------------

    /** 成员/申请邀请表的「项目维度」：project_id IN (成员项目) AND project_id IN (未删项目)。 */
    private QueryCondition memberProjectDimension(QueryTable table, UUID accountId) {
        return memberProjectDimension(table, accountId, false);
    }

    /**
     * 成员/申请邀请表的「项目维度」。
     *
     * @param wrapMemberSubQuery true 时把成员项目子查询包成派生表（{@code SELECT project_id FROM (SELECT ...) t}）：
     *                           UPDATE/DELETE pm_project_member 时条件里直接子查询目标表会撞 MySQL 1093，
     *                           派生表物化后可执行（MySQL 8）
     */
    private QueryCondition memberProjectDimension(QueryTable table, UUID accountId, boolean wrapMemberSubQuery) {
        QueryCondition memberCondition;
        if (wrapMemberSubQuery) {
            // 派生表包一层（MySQL 8 物化派生表，绕开 UPDATE/DELETE 目标表自引用 1093）
            memberCondition = new RawQueryCondition(columnRef(table, "project_id")
                    + " IN (SELECT `project_id` FROM (SELECT `project_id` FROM `pm_project_member` WHERE "
                    + "`account_id` = " + ScopeSqlLiterals.uuidBinary(accountId)
                    + " AND `deleted` = 0) `pm_scope_member`)");
        } else {
            memberCondition = new QueryColumn(table, "project_id").in(subQueryProjectIds(accountId));
        }
        return memberCondition.and(new QueryColumn(table, "project_id").in(subQueryLiveProjectIds()));
    }

    /** 成员项目子查询：SELECT project_id FROM pm_project_member WHERE account_id = <当前用户> AND deleted = 0。 */
    private static QueryWrapper subQueryProjectIds(UUID accountId) {
        return QueryWrapper.create()
                .select(PmProjectMemberTableDef.PM_PROJECT_MEMBER.PROJECT_ID)
                .from(PmProjectMemberTableDef.PM_PROJECT_MEMBER)
                .where(new RawQueryCondition("`account_id` = " + ScopeSqlLiterals.uuidBinary(accountId)
                        + " AND `deleted` = 0"));
    }

    /** 未删项目子查询：SELECT id FROM pm_project WHERE deleted = 0。 */
    private static QueryWrapper subQueryLiveProjectIds() {
        return QueryWrapper.create()
                .select(PmProjectTableDef.PM_PROJECT.ID)
                .from(PmProjectTableDef.PM_PROJECT)
                .where(new RawQueryCondition("`deleted` = 0"));
    }

    // ---------------- 表名/列限定工具 ----------------

    /**
     * 取的归一化 base 表名（去 schema/反引号 + 小写）；null/非法返回 null。
     */
    static String baseNameOf(QueryTable table) {
        if (table == null || table.getName() == null) {
            return null;
        }
        String base = com.ruanzh.orm.ScopeTablePattern.stripSchemaAndQuotes(table.getName())
                .toLowerCase(Locale.ROOT);
        return base.isEmpty() ? null : base;
    }

    /**
     * 列限定前缀：有别名用别名，否则用表名（反引号包裹）；表缺失或标识符非法返回 null（调用方 fail-closed）。
     */
    static String qualifierOf(QueryTable table) {
        if (table == null) {
            return null;
        }
        String alias = table.getAlias();
        String candidate = (alias != null && !alias.isBlank()) ? alias.trim() : table.getName();
        String safe = ScopeSqlLiterals.safeIdentifier(candidate);
        return safe == null ? null : "`" + safe + "`.";
    }

    /** 列引用：{@code `alias`.`col`}；表名/别名非法返回 null（调用方已先校验 qualifierOf，此处仅兜底）。 */
    private static String columnRef(QueryTable table, String column) {
        String qualifier = qualifierOf(table);
        return qualifier == null ? null : qualifier + "`" + column + "`";
    }

    /** 是否 superAdmin 或权限集合含通配 {@code *}。 */
    private static boolean isSuperAdmin(LoginAccount account) {
        if (account == null) {
            return false;
        }
        if (Boolean.TRUE.equals(account.getSuperAdmin())) {
            return true;
        }
        Set<String> permissions = account.getPermissions();
        return permissions != null && permissions.contains("*");
    }

    /** 权限码判定：权限集合含该码（或通配 {@code *}）。 */
    private static boolean hasPermission(LoginAccount account, String code) {
        if (account == null || code == null) {
            return false;
        }
        Set<String> permissions = account.getPermissions();
        return permissions != null && (permissions.contains(code) || permissions.contains("*"));
    }

    /**
     * API Key 请求是否显式允许系统域 {@code pm:project:manage}；web 请求返回 true。
     *
     * <p>经 {@link ApiKeyIdentity#current()} 从 {@code RequestContextHolder} 读取，身份缺失视为不满足（fail-closed），
     * 使超管 key 的可见范围回落成员项目维度，不受账号通配 {@code "*"} 穿透。</p>
     */
    private static boolean apiKeyAllowsProjectManage() {
        if (!ApiKeyIdentity.isApiKeyRequest()) {
            return true;
        }
        ApiKeyIdentity identity = ApiKeyIdentity.current();
        return identity != null && identity.allows(PmPermissionCodes.PROJECT_MANAGE);
    }
}
