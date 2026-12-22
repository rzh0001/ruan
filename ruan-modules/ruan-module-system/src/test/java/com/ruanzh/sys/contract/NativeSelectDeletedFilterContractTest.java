package com.ruanzh.sys.contract;

import com.ruanzh.sys.dao.SysDataPermissionMapper;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 原生 {@code @Select} 逻辑删除过滤契约（第二阶段 2.1）：
 * MyBatis-Flex 内建逻辑删除只对 QueryWrapper/BaseMapper 生成的 SQL 自动追加 {@code deleted = 0}，
 * 原生 {@code @Select} 不会，必须由 SQL 显式过滤，否则软删行仍会被权限加载/菜单/统计等查询读出。
 *
 * <p>本测试锁定 9 个在用原生查询方法：逐条解析其 {@code @Select} SQL 文本，断言
 * <strong>每个参与的表（主表 FROM + 每个 JOIN 表）都在正确的子句中带 {@code deleted = 0}</strong>：</p>
 * <ul>
 *     <li>JOIN 表：{@code deleted = 0} 必须写在 ON 子句（LEFT JOIN 时写 WHERE 会把外连接变成内连接，
 *     语义错误；统一要求 ON 也可以避免后续被改成 LEFT JOIN 时漏改）；</li>
 *     <li>FROM 主表：{@code deleted = 0} 必须写在 WHERE 子句；</li>
 *     <li>只认「表别名/表名.」限定或裸列，按表别名归属校验，避免整段 SQL 里随便出现一个
 *     {@code deleted = 0} 就蒙混过关（假绿）。</li>
 * </ul>
 *
 * <p>纯文本断言，不需要数据库、Spring 上下文或新增依赖。表是否带 {@code deleted} 列以
 * V23__add_logic_delete_column.sql 的 24 张表为准：本测试涉及的 sys_permission / sys_role /
 * sys_menu / sys_role_permission / sys_role_menu / sys_account_role / sys_data_permission
 * 均已加列，因此全部要求过滤。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class NativeSelectDeletedFilterContractTest {

    /** 一条原生 SQL 里参与的表：别名（或表名）-> 表名。 */
    private record TableRef(String alias, String table, boolean joined) {
    }

    /** 匹配 JOIN 子句：JOIN <table> [AS] <alias> ON ...（别名可选，缺省为表名）。 */
    private static final Pattern JOIN_PATTERN = Pattern.compile(
            "(?i)\\b(?:LEFT\\s+|RIGHT\\s+|INNER\\s+|OUTER\\s+|CROSS\\s+)?JOIN\\s+([a-z_][a-z0-9_]*)(?:\\s+(?:AS\\s+)?([a-z_][a-z0-9_]*))?\\s+ON\\b");

    /** 匹配 FROM 主表：FROM <table> [AS] <alias>（排除子查询 FROM ( ... ）。 */
    private static final Pattern FROM_PATTERN = Pattern.compile(
            "(?i)\\bFROM\\s+([a-z_][a-z0-9_]*)(?:\\s+(?:AS\\s+)?([a-z_][a-z0-9_]*))?\\b");

    /** JOIN 关键字（不能当别名吃掉）。 */
    private static final Set<String> JOIN_KEYWORDS = Set.of("on", "where", "order", "group", "having", "limit", "offset");

    /** SQL 保留字，不能作为别名解析结果。 */
    private static final Set<String> RESERVED = Set.of(
            "on", "where", "order", "group", "having", "limit", "offset", "join", "inner", "left", "right",
            "outer", "cross", "and", "or", "set", "as");

    /**
     * 9 个在用方法 -> 期望参与的表集合（别名/表名均允许）。这是契约核心：新增/改名须同步本清单。
     */
    @Test
    void nineInUseNativeSelects_filterDeletedOnEveryParticipatingTable() throws Exception {
        List<Executable> checks = new ArrayList<>();
        for (Target target : TARGETS) {
            checks.add(() -> assertDeletedFiltered(target));
        }
        assertAllTargets(checks);
    }

    /**
     * 逐个方法断言：JOIN 表的 deleted = 0 在 ON 子句、FROM 表的 deleted = 0 在 WHERE 子句，
     * 且参与的表数量与期望一致（防止 SQL 被改出多表 JOIN 而漏配过滤）。
     */
    private void assertDeletedFiltered(Target target) throws Exception {
        Method method = target.mapper().getMethod(target.methodName(), target.paramTypes());
        Select select = method.getAnnotation(Select.class);
        assertNotNull(select, target.mapper().getSimpleName() + "." + target.methodName() + " 必须带 @Select");
        String sql = String.join(" ", select.value());
        String normalized = normalize(sql);

        List<TableRef> tables = parseTables(normalized);
        Set<String> expected = new LinkedHashSet<>(target.expectedTables());
        Set<String> actual = new LinkedHashSet<>();
        for (TableRef ref : tables) {
            actual.add(ref.table());
        }
        assertEquals(expected, actual,
                target.methodName() + " 参与的表与契约清单不一致（新增/改名表必须同步校验 deleted = 0 过滤）: " + sql);

        String whereClause = whereClause(normalized);
        for (TableRef ref : tables) {
            if (ref.joined()) {
                String onClause = onClauseOf(normalized, ref);
                assertNotNull(onClause, target.methodName() + " 未找到 JOIN 表 " + ref.alias() + " 的 ON 子句: " + sql);
                assertTrue(hasDeletedFilter(onClause, ref),
                        target.methodName() + " 的 JOIN 表 " + ref.table() + "(" + ref.alias()
                                + ") 未在 ON 子句带 deleted = 0: " + sql);
            } else {
                assertTrue(hasDeletedFilter(whereClause, ref),
                        target.methodName() + " 的主表 " + ref.table() + "(" + ref.alias()
                                + ") 未在 WHERE 子句带 deleted = 0: " + sql);
            }
        }
    }

    /** 解析 FROM 主表与全部 JOIN 表（按出现顺序，别名缺省时取表名）。 */
    private static List<TableRef> parseTables(String normalized) {
        List<TableRef> tables = new ArrayList<>();
        Matcher from = FROM_PATTERN.matcher(normalized);
        if (from.find()) {
            tables.add(new TableRef(aliasOf(from.group(2), from.group(1)), from.group(1), false));
        }
        Matcher join = JOIN_PATTERN.matcher(normalized);
        while (join.find()) {
            tables.add(new TableRef(aliasOf(join.group(2), join.group(1)), join.group(1), true));
        }
        return tables;
    }

    private static String aliasOf(String alias, String table) {
        if (alias == null || alias.isBlank()) {
            return table;
        }
        String lower = alias.toLowerCase();
        return RESERVED.contains(lower) ? table : lower;
    }

    /**
     * 判断子句里是否有属于该表的 deleted = 0 过滤：优先认 {@code 别名.deleted = 0}
     * （或 {@code 表名.deleted = 0}），裸列（无别名限定）也接受（单表查询场景）。
     */
    private static boolean hasDeletedFilter(String clause, TableRef ref) {
        if (clause == null) {
            return false;
        }
        String lower = clause.toLowerCase();
        Pattern qualified = Pattern.compile(
                "(?<!\\w)(" + Pattern.quote(ref.alias()) + "|" + Pattern.quote(ref.table()) + ")\\s*\\.\\s*deleted\\s*=\\s*0\\b");
        if (qualified.matcher(lower).find()) {
            return true;
        }
        // 裸列（无别名限定）：仅单表查询（只有 FROM 主表、无 JOIN）时接受；
        // 多表 JOIN 场景裸列有歧义，必须用别名限定，否则视为未过滤（避免假绿）
        if (ref.joined()) {
            return false;
        }
        Pattern bare = Pattern.compile("(?<!\\w)(?<![\\.])(?<!\\w\\.)deleted\\s*=\\s*0\\b");
        return bare.matcher(lower).find();
    }

    /** 取 FROM ... 之后的 WHERE 子句（到 ORDER/GROUP/HAVING/结尾），并剔除 ON 片段。 */
    private static String whereClause(String normalized) {
        Matcher m = Pattern.compile("(?i)\\bWHERE\\b").matcher(normalized);
        if (!m.find()) {
            return "";
        }
        String tail = normalized.substring(m.end());
        String upper = tail.toUpperCase();
        int end = tail.length();
        for (String kw : new String[]{" ORDER BY ", " GROUP BY ", " HAVING ", " LIMIT "}) {
            int idx = upper.indexOf(kw);
            if (idx >= 0 && idx < end) {
                end = idx;
            }
        }
        return tail.substring(0, end);
    }

    /** 取指定 JOIN 表的 ON 子句内容（ON 之后到下一个 JOIN/WHERE/ORDER 等关键字）。 */
    private static String onClauseOf(String normalized, TableRef ref) {
        Matcher join = JOIN_PATTERN.matcher(normalized);
        while (join.find()) {
            String alias = aliasOf(join.group(2), join.group(1));
            if (!alias.equals(ref.alias()) || !join.group(1).equals(ref.table())) {
                continue;
            }
            String tail = normalized.substring(join.end());
            String upper = tail.toUpperCase();
            int end = tail.length();
            for (String kw : new String[]{" JOIN ", " INNER JOIN ", " LEFT JOIN ", " RIGHT JOIN ",
                    " WHERE ", " ORDER BY ", " GROUP BY ", " HAVING ", " LIMIT "}) {
                int idx = upper.indexOf(kw);
                if (idx >= 0 && idx < end) {
                    end = idx;
                }
            }
            return tail.substring(0, end);
        }
        return null;
    }

    private static String normalize(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }

    private static void assertAllTargets(List<Executable> checks) {
        List<Throwable> failures = new ArrayList<>();
        for (Executable check : checks) {
            try {
                check.execute();
            } catch (Throwable t) {
                failures.add(t);
            }
        }
        if (!failures.isEmpty()) {
            StringBuilder sb = new StringBuilder("原生 @Select deleted=0 过滤契约失败（" + failures.size() + " 项）:\n");
            for (Throwable f : failures) {
                sb.append(" - ").append(f.getMessage()).append('\n');
            }
            throw new AssertionError(sb.toString());
        }
    }

    @FunctionalInterface
    private interface Executable {
        void execute() throws Throwable;
    }

    private record Target(Class<?> mapper, String methodName, Class<?>[] paramTypes, List<String> expectedTables) {
    }

    private static Target t(Class<?> mapper, String methodName, Class<?>[] paramTypes, String... tables) {
        return new Target(mapper, methodName, paramTypes, List.of(tables));
    }

    private static final Class<?> UUID_TYPE = java.util.UUID.class;

    /** 9 个在用方法及其 SQL 中参与的全部表（V23 已加 deleted 列，必须全部过滤）。 */
    private static final List<Target> TARGETS = List.of(
            // SysPermissionMapper
            t(SysPermissionMapper.class, "selectPermissionCodesByAccountId", new Class<?>[]{UUID_TYPE},
                    "sys_permission", "sys_role_permission", "sys_role", "sys_account_role"),
            t(SysPermissionMapper.class, "selectPermissionsByAccountId", new Class<?>[]{UUID_TYPE},
                    "sys_permission", "sys_role_permission", "sys_role", "sys_account_role"),
            t(SysPermissionMapper.class, "selectPermissionsByRoleId", new Class<?>[]{UUID_TYPE},
                    "sys_permission", "sys_role_permission"),
            // SysRoleMapper
            t(SysRoleMapper.class, "selectAccountMenus", new Class<?>[]{UUID_TYPE},
                    "sys_menu", "sys_role_menu", "sys_role", "sys_account_role"),
            t(SysRoleMapper.class, "selectRolesByAccountId", new Class<?>[]{UUID_TYPE},
                    "sys_role", "sys_account_role"),
            t(SysRoleMapper.class, "selectAccountMaxDataScope", new Class<?>[]{UUID_TYPE},
                    "sys_role", "sys_account_role"),
            // SysRolePermissionMapper
            t(SysRolePermissionMapper.class, "countRolesByPermissionId", new Class<?>[]{UUID_TYPE},
                    "sys_role_permission"),
            // SysDataPermissionMapper
            t(SysDataPermissionMapper.class, "checkAccountDataPermission",
                    new Class<?>[]{UUID_TYPE, String.class, UUID_TYPE, Integer.class}, "sys_data_permission"),
            t(SysDataPermissionMapper.class, "selectAccessibleDataIds",
                    new Class<?>[]{UUID_TYPE, String.class, Integer.class}, "sys_data_permission")
    );
}
