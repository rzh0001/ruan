package com.ruanzh.orm;
import java.util.UUID;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.dialect.impl.CommonsDialectImpl;
import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.query.CPI;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.constant.DataScopeConstants;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据权限方言
 *
 * <p>通过覆写 MyBatis-Flex 预留的数据权限钩子 {@link #prepareAuth}，在生成 SQL 前自动注入
 * 数据权限条件，实现「全量、隐式、业务零感知」的数据隔离：</p>
 *
 * <ul>
 *     <li>未登录（含 @Async 异步线程 / 定时任务等无会话上下文场景）→ 不注入，保持原行为</li>
 *     <li>超级管理员 / dataScope=ALL → 不注入，保持原行为</li>
 *     <li>dataScope=DEPT_AND_CHILD / DEPT_ONLY → 对已注册的部门维度表自动追加 {@code dept_id IN (managedDeptIds)}</li>
 *     <li>dataScope=SELF_ONLY → 对已注册的「本人」维度表自动追加 {@code created_by = 当前用户}，仅本人数据</li>
 * </ul>
 *
 * <p>表注册：各业务模块在启动时调用 {@link #registerDeptScopedTable(String, String)}
 * 声明「哪张表 + 哪个字段」参与部门过滤；调用 {@link #registerOwnerScopedTable(String, String)}
 * 声明参与「仅本人数据」过滤的表。未注册的表完全不参与对应维度的过滤。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class RuanDataPermissionDialect extends CommonsDialectImpl {

    /**
     * 参与部门数据权限过滤的表映射：表名 -> 部门字段名
     */
    private static final Map<String, String> DEPT_SCOPED_TABLES = new ConcurrentHashMap<>();

    /**
     * 参与「仅本人数据」过滤的表映射：表名 -> 所属者字段名（通常为 created_by）
     */
    private static final Map<String, String> OWNER_SCOPED_TABLES = new ConcurrentHashMap<>();

    /**
     * 注册参与部门数据权限过滤的表
     *
     * @param tableName  表名（与 QueryTable.getName() 比对）
     * @param deptColumn 该表上代表所属部门的字段名
     */
    public static void registerDeptScopedTable(String tableName, String deptColumn) {
        if (tableName == null || tableName.trim().isEmpty() || deptColumn == null || deptColumn.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 与 deptColumn 均不能为空");
        }
        DEPT_SCOPED_TABLES.put(tableName.trim().toLowerCase(), deptColumn.trim().toLowerCase());
        log.info("[数据权限] 注册部门维度表: table={}, deptColumn={}", tableName, deptColumn);
    }

    /**
     * 注册参与「仅本人数据」过滤的表
     *
     * @param tableName    表名（与 QueryTable.getName() 比对）
     * @param ownerColumn  该表上代表数据所属者的字段名（通常为 created_by）
     */
    public static void registerOwnerScopedTable(String tableName, String ownerColumn) {
        if (tableName == null || tableName.trim().isEmpty() || ownerColumn == null || ownerColumn.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 与 ownerColumn 均不能为空");
        }
        OWNER_SCOPED_TABLES.put(tableName.trim().toLowerCase(), ownerColumn.trim().toLowerCase());
        log.info("[数据权限] 注册本人维度表: table={}, ownerColumn={}", tableName, ownerColumn);
    }

    /**
     * 查询是否为部门维度表并返回其部门字段
     */
    private String deptColumnOf(String tableName) {
        if (tableName == null) {
            return null;
        }
        return DEPT_SCOPED_TABLES.get(tableName.toLowerCase());
    }

    /**
     * 查询是否为「本人」维度表并返回其所属者字段
     */
    private String ownerColumnOf(String tableName) {
        if (tableName == null) {
            return null;
        }
        return OWNER_SCOPED_TABLES.get(tableName.toLowerCase());
    }

    public RuanDataPermissionDialect() {
        super(com.mybatisflex.core.dialect.KeywordWrap.BACK_QUOTE,
              com.mybatisflex.core.dialect.LimitOffsetProcessor.MYSQL);
    }

    @Override
    public void prepareAuth(QueryWrapper queryWrapper, OperateType operateType) {
        // 仅对查询类操作注入；写入/删除按单条主键操作（prepareAuth 的 StringBuilder 变体）不在此处理
        if (operateType != OperateType.SELECT) {
            return;
        }

        LoginAccount loginAccount = currentLoginAccount();
        if (loginAccount == null) {
            return;
        }
        // 超管与全量数据权限：放行，不注入
        if (loginAccount.isSuperAdmin() || Integer.valueOf(DataScopeConstants.ALL).equals(loginAccount.getDataScope())) {
            return;
        }

        List<QueryTable> tables = CPI.getQueryTables(queryWrapper);
        if (tables == null || tables.isEmpty()) {
            return;
        }

        Integer dataScope = loginAccount.getDataScope();
        if (dataScope == null) {
            // 数据权限未配置：保持原行为（不注入，等同放行），由上层决定
            return;
        }
        // 仅本人数据权限：对注册了所属者维度的表注入 ownerColumn = 当前用户
        if (dataScope == DataScopeConstants.SELF_ONLY) {
            UUID userId = loginAccount.getId();
            if (userId == null) {
                return;
            }
            for (QueryTable table : tables) {
                String ownerColumn = ownerColumnOf(table.getName());
                if (ownerColumn == null) {
                    continue;
                }
                queryWrapper.and(new QueryColumn(table, ownerColumn).eq(userId));
                if (log.isDebugEnabled()) {
                    log.debug("[数据权限] 注入本人过滤: table={}, column={}, userId={}",
                            table.getName(), ownerColumn, userId);
                }
            }
            return;
        }
        // 自定义数据权限：语义为「按 sys_data_permission 分配表/业务授权逐条校验」，
        // 与部门维度无关，方言不做通用注入，交由业务层处理；此处仅提示避免静默放行。
        if (dataScope == DataScopeConstants.CUSTOM) {
            log.warn("[数据权限] 自定义数据权限(CUSTOM)未接入方言维度注入，由业务层按 sys_data_permission 处理");
            return;
        }

        // 部门维度（DEPT_AND_CHILD / DEPT_ONLY）：注入部门过滤
        List<UUID> managedDeptIds = loginAccount.getManagedDeptIds();
        if (managedDeptIds == null || managedDeptIds.isEmpty()) {
            return;
        }
        for (QueryTable table : tables) {
            String deptColumn = deptColumnOf(table.getName());
            if (deptColumn == null) {
                continue;
            }
            queryWrapper.and(new QueryColumn(table, deptColumn).in(managedDeptIds));
            if (log.isDebugEnabled()) {
                log.debug("[数据权限] 注入部门过滤: table={}, column={}, deptIds={}",
                        table.getName(), deptColumn, managedDeptIds);
            }
        }
    }

    /**
     * 获取当前登录用户上下文。容错设计：任何异常（未登录、无会话、@Async 无上下文等）一律返回 null，
     * 调用方据此跳过注入，绝不让数据权限逻辑影响正常查询。
     */
    private LoginAccount currentLoginAccount() {
        try {
            if (!StpUtil.isLogin()) {
                return null;
            }
            return StpUtil.getSession().getModel(Constants.LOGIN_USER_KEY, LoginAccount.class);
        } catch (Exception e) {
            // @Async / 定时任务 / 无 SaToken 上下文等场景：静默跳过，保持原行为
            log.debug("[数据权限] 获取当前用户失败，跳过注入: {}", e.getMessage());
            return null;
        }
    }

    // ---- 单条主键操作（getById/updateById/deleteById）的 StringBuilder 变体：保持父类默认行为 ----

    @Override
    public void prepareAuth(String schema, String tableName, StringBuilder whereSql, OperateType operateType) {
        // 父类为空实现；如需覆盖单条主键操作，可在此追加条件
        super.prepareAuth(schema, tableName, whereSql, operateType);
    }

    @Override
    public void prepareAuth(TableInfo tableInfo, StringBuilder whereSql, OperateType operateType) {
        // 父类为空实现；如需覆盖单条主键操作，可在此追加条件
        super.prepareAuth(tableInfo, whereSql, operateType);
    }
}