package com.ruanzh.orm;

import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.ruanzh.common.LoginAccount;

/**
 * 表级范围条件提供者（数据权限强制扩展点）。
 *
 * <p>用于描述「某张表只能看到哪些行」的业务规则，例如用户个人域
 * （{@code account_id = 当前登录账户}）或项目域（{@code project_id IN (我参与的项目)}）。
 * <strong>注册方式是按表模式注册</strong>（见 {@link RuanDataPermissionDialect#registerScopeCondition}），
 * 本接口本身不再有 {@code supports(String)}——「哪些表归它管」由注册规则声明，框架模式匹配命中后
 * 才调用 {@link #buildCondition(QueryTable, LoginAccount)}。</p>
 *
 * <p><b>模式与 null 语义：</b>每条注册规则带一个 {@link ScopeMode}（{@code REPLACE} 接管 或
 * {@code COMBINE} 在 legacy 之上 AND）与 {@link ScopeNullPolicy}（{@code FALLBACK_GLOBAL} 回落到全局
 * legacy 逻辑 / {@code DENY} 以 {@code 1 = 0} 失败关闭）。个人域的典型组合是
 * {@code REPLACE + DENY}：provider 永不返回 null，返回 null 也按 {@code 1 = 0} 处理（超管/ALL 也不放行）。</p>
 *
 * <p><b>覆盖范围：</b>只对 MyBatis-Flex 的 {@code QueryTable}/{@code QueryColumn} 结构化 SQL 生效
 * （含主表、JOIN 表、自连接别名）。裸 SQL（{@code QueryWrapper.where("EXISTS(SELECT ...)")}）、原生
 * {@code @Select}/XML/{@code JdbcTemplate}、以及 {@code SystemContext} 的 internal / authentication
 * 上下文均不在覆盖范围内（后者在 provider 之前早退）。个人域表 DAO 必须全部走 QueryWrapper/BaseMapper
 * 结构化查询。</p>
 *
 * <p><b>单条主键路径（{@code StringBuilder} 变体）：</b>无 SQL 参数收集器，provider 返回的条件必须能渲染成
 * <strong>不含 {@code ?}</strong> 的内联字面量（{@code RawQueryCondition}，UUID 用
 * {@code UNHEX(REPLACE('uuid','-',''))} 等，见 {@link ScopeSqlLiterals} 的 helper）；渲染含 {@code ?}、
 * 为空或抛异常 → 失败关闭注入 {@code 1 = 0} 并 warn。</p>
 *
 * <p><b>线程安全</b>：provider 会被多条 SQL 并发调用，实现必须无状态或线程安全；
 * {@code buildCondition} 抛出的异常由方言捕获并 fail-closed（{@code 1 = 0} + warn），不静默放行。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public interface ScopeConditionProvider {

    /**
     * 构造该表的行级范围条件。
     *
     * <p>入参 {@code table} 是 SQL 中出现的 {@code QueryTable}（含别名）：条件里的列请基于它构造
     * （{@code new QueryColumn(table, "col")} 会渲染成 {@code `alias`.`col`}）；单条主键路径传入的
     * {@code table} 无别名，同一写法渲染成 {@code `col`}。</p>
     *
     * @param table   SQL 中出现的表对象（含别名；非 null）
     * @param account 当前登录账户（可能为 null，provider 需自行失败关闭）
     * @return 行级条件；返回 {@code null} 时按注册规则的 {@link ScopeNullPolicy} 处理
     *         （{@code FALLBACK_GLOBAL} 回落 legacy，{@code DENY} 注入 {@code 1 = 0}）
     */
    QueryCondition buildCondition(QueryTable table, LoginAccount account);
}
