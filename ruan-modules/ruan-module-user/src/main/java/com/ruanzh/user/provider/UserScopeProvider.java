package com.ruanzh.user.provider;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.RawQueryCondition;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.orm.ScopeConditionProvider;
import com.ruanzh.orm.ScopeSqlLiterals;

/**
 * 用户个人域范围条件提供者：对个人域表强制注入 {@code account_id = 当前登录账户}。
 *
 * <p><b>隐私语义（owner 决策，不可偏离）：</b></p>
 * <ul>
 *     <li><b>永不返回 null</b>：个人域表没有任何「免过滤」账户——superAdmin / dataScope=ALL 也只看到
 *         自己的行。账户缺失或账户 ID 缺失时返回 {@code 1 = 0} 失败关闭。</li>
 *     <li>由 {@code UserDataPermissionConfig} 以 <b>STRICT</b> 语义（{@code REPLACE + DENY}）按
 *         {@code exact sys_api_key} 注册：provider 即便返回 null/抛异常，方言也按 1=0 失败关闭；
 *         超管/ALL 也必须注入。</li>
 *     <li>认证上下文（{@code SystemContext.isAuthentication}，API Key 验签查 key）与内部查询
 *         （{@code SystemContext.isInternalQuery}）在 provider 之前早退，因此不受过滤。</li>
 *     <li>条件对 QueryWrapper 路径（主表 + JOIN/自连接别名）与单条主键路径（getById/updateById/
 *         deleteById 的 StringBuilder 变体）<b>同时生效</b>：输出 {@code RawQueryCondition}
 *         内联字面量（不含 {@code ?}），列名按传入 {@link QueryTable} 的别名/表名限定。</li>
 * </ul>
 *
 * @author ruanzh
 * @since 1.0
 */
public class UserScopeProvider implements ScopeConditionProvider {

    /** 个人域表：API Key（表名保留历史前缀 sys_，迁移不改名）。 */
    public static final String SYS_API_KEY = "sys_api_key";

    /** STRICT：个人域禁用 null 回落，provider 永不返回 null；返回 null/异常 → 1=0。 */
    public static final String FAIL_CLOSED_CONDITION = "1 = 0";

    @Override
    public QueryCondition buildCondition(QueryTable table, LoginAccount account) {
        // 永不返回 null：账户缺失 → 失败关闭
        if (account == null || account.getId() == null) {
            return new RawQueryCondition(FAIL_CLOSED_CONDITION);
        }
        String qualifier = qualifierOf(table);
        if (qualifier == null) {
            // 表名/别名含非法字符（或表缺失）→ 无法安全拼装标识符，失败关闭
            return new RawQueryCondition(FAIL_CLOSED_CONDITION);
        }
        return new RawQueryCondition(qualifier + "`account_id` = " + ScopeSqlLiterals.uuidBinary(account.getId()));
    }

    /**
     * 列限定前缀：有别名用别名，否则用表名；末尾带 {@code .}（反引号包裹的标识符）。
     *
     * @return 限定前缀如 {@code `uap`.`}；表为空或标识符含非法字符返回 null（调用方 fail-closed）
     */
    private static String qualifierOf(QueryTable table) {
        if (table == null) {
            return null;
        }
        String alias = table.getAlias();
        String candidate = (alias != null && !alias.isBlank()) ? alias.trim() : table.getName();
        String safe = ScopeSqlLiterals.safeIdentifier(candidate);
        return safe == null ? null : "`" + safe + "`.";
    }
}
