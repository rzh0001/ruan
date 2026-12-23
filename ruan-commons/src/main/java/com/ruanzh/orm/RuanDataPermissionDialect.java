package com.ruanzh.orm;
import java.util.UUID;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.dialect.impl.CommonsDialectImpl;
import com.mybatisflex.core.query.Brackets;
import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.query.RawQueryCondition;
import com.mybatisflex.core.query.QueryTable;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.query.QueryCondition;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.query.CPI;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.constant.DataScopeConstants;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据权限方言
 *
 * <p>通过覆写 MyBatis-Flex 预留的数据权限钩子 {@link #prepareAuth}，在生成 SQL 前自动注入
 * 数据权限条件，实现「全量、隐式、业务零感知」的数据隔离：</p>
 *
 * <ul>
 *     <li>未登录查询默认注入 {@code 1 = 0} 失败关闭；显式标记的系统内部查询
 *     （定时任务 / 启动初始化 / 已授权的公开查询服务 / 认证注册流程 / 删除主表时的关联行清理，
 *     见 {@link SystemContext}）放行；该标记在已登录路径同样放行（不再注入行级条件）</li>
 *     <li>超级管理员 / dataScope=ALL → 不注入，保持原行为</li>
 *     <li>dataScope=null → 按 SELF_ONLY 失败关闭处理，不再当作 ALL 放行</li>
 *     <li>dataScope=DEPT_AND_CHILD / DEPT_ONLY → 对已注册的部门维度表自动追加 {@code dept_id IN (managedDeptIds)}</li>
 *     <li>dataScope=SELF_ONLY → 对已注册的「本人」维度表自动追加 {@code created_by = 当前用户}，仅本人数据</li>
 *     <li>非超管、非 ALL 查询命中既未注册也不在 {@link #EXEMPT_TABLES} 中的表 → 注入 {@code 1 = 0} 失败关闭</li>
 * </ul>
 *
 * <p>表注册：各业务模块在启动时调用 {@link #registerDeptScopedTable(String, String)}
 * 声明「哪张表 + 哪个字段」参与部门过滤；调用 {@link #registerOwnerScopedTable(String, String)}
 * 声明参与「仅本人数据」过滤的表。元数据/配置表通过 {@link #EXEMPT_TABLES} 显式豁免；
 * 其余未注册的表在非超管、非 ALL 查询中一律失败关闭。</p>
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
     * 元数据/配置表白名单：这些表不是行级业务数据，非超管查询也不参与数据权限过滤。
     * 新增此类表必须显式登记，否则会被当作「未注册表」失败关闭注入 1 = 0。
     */
    private static final Set<String> EXEMPT_TABLES = ConcurrentHashMap.newKeySet();

    static {
        EXEMPT_TABLES.addAll(Set.of(
                "sys_menu", "sys_permission", "sys_role", "sys_role_menu", "sys_role_permission",
                "sys_account_role", "sys_dept", "sys_dict", "sys_dict_data", "sys_config", "sys_file_config",
                // 重要-7（方案①）：sys_api_key 是全局认证基建表（无 dept_id/owner 列、非行级业务数据）。
                // 非超管的「系统管理员」（持有 sys:apikey:manage 但非 admin 角色）通过 @ApiKeyPermission 访问
                // Key 管理接口；未豁免时其 SELF_ONLY/DEPT 数据权限会对 sys_api_key 注入 1=0，列表/读取永远为空。
                // 豁免后：Key 管理端点只由权限码 sys:apikey:manage 把关（ApiKeyPermissionInterceptor），
                // 行级可见性不设；Service 内跨模块读 sys_account 时走受控内部身份（见 SysApiKeyServiceImpl）。
                "sys_api_key"));
    }

    /**
     * 认证上下文（{@link SystemContext#isAuthentication()}）可查询的表白名单。
     *
     * <p>认证入口（{@code ApiKeyInterceptor} 查 key/账号、{@code AuthServiceImpl.finishLogin} 加载登录账户）
     * 必须在尚未建立会话时读取这些元数据。认证上下文比内部查询标记<strong>更收窄</strong>：
     * 仅逐表放行白名单内的表，不在白名单的表仍注入 {@code 1 = 0}（JOIN 的业务表同样被拦）。
     * 白名单按 {@code buildLoginAccount}/{@code finishLogin} 的实际 QueryWrapper 链路逐表核对：</p>
     * <ul>
     *     <li>{@code sys_api_key}、{@code sys_account}：查 key、查账号；</li>
     *     <li>{@code sys_account_dept}（关键：{@code DataScopeMergeService} 走 QueryWrapper 查它，
     *         漏了会让普通部门用户 managedDeptIds 为空、数据范围回落 SELF_ONLY）、{@code sys_role}、
     *         {@code sys_role_permission}、{@code sys_permission}、{@code sys_dept}、{@code sys_position}：
     *         角色/权限/部门/职位加载链路；</li>
     *     <li>{@code sys_data_permission} 现走原生 {@code @Select} 旁路方言，暂不必列；</li>
     *     <li>{@code sys_config}、{@code sys_menu} 等由内部查询/豁免链路覆盖，不列。</li>
     * </ul>
     * <p><b>新增认证期 QueryWrapper 查询必须同步评审并更新本白名单。</b></p>
     */
    private static final Set<String> AUTH_METADATA_TABLES = ConcurrentHashMap.newKeySet();

    static {
        AUTH_METADATA_TABLES.addAll(Set.of(
                "sys_api_key", "sys_account", "sys_account_dept", "sys_role",
                "sys_role_permission", "sys_permission", "sys_dept", "sys_position"));
    }

    /**
     * 判断表是否在认证上下文元数据白名单内（大小写不敏感；null 视为不在白名单，fail-closed）。
     */
    public static boolean isAuthMetadataTable(String tableName) {
        return tableName != null && AUTH_METADATA_TABLES.contains(tableName.trim().toLowerCase());
    }

    /**
     * 登记不参与数据权限过滤的元数据/配置表。
     * 必须在应用启动阶段、任意业务查询发生前调用。
     */
    public static void registerExemptTable(String tableName) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 不能为空");
        }
        EXEMPT_TABLES.add(tableName.trim().toLowerCase());
    }

    /** 未注册业务表失败关闭时注入的恒假条件。 */
    private static final String DENY_ALL_CONDITION = "1 = 0";

    /**
     * 失败关闭哨兵：部门档位下 managedDeptIds 为空（会话数据异常）时注入一个永不存在的部门ID，
     * 使查询返回空集，避免「集合为空 = 不加过滤 = 看见全部」。
     */
    private static final UUID NO_ACCESS_DEPT_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000005");

    /** 哨兵：SELF_ONLY 但会话缺少用户ID时注入，等效拒绝访问。 */
    private static final UUID NO_ACCESS_USER_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000006");

    /**
     * 生成二进制安全的 UUID SQL 字面量。
     *
     * <p>全库 UUID 列为 BINARY(16)（V1__init_full.sql），写入由 UuidBinaryTypeHandler 完成：
     * ByteBuffer 先写 mostSigBits 再写 leastSigBits（大端），与 MySQL {@code UUID_TO_BIN(uuid)}
     * 默认字节序一致。36 字符 ASCII 字面量与 BINARY(16) 列恒不相等，因此必须用
     * {@code UNHEX(REPLACE('<uuid>','-',''))} 还原出同样的 16 字节。UUID.toString() 仅含
     * hex 与 hyphen，作为内联字面量无 SQL 注入风险。</p>
     */
    private static String uuidBinaryLiteral(UUID uuid) {
        return "UNHEX(REPLACE('" + uuid + "','-',''))";
    }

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
     * 注销部门维度表登记（对称于 {@link #registerDeptScopedTable(String, String)}）。
     *
     * <p>主要用于测试清理：测试中临时注册的探针表（如 t_logic_probe）用后必须注销，
     * 避免全局静态表清单被测试污染。生产启动阶段不调用。</p>
     *
     * @param tableName 表名
     */
    public static void unregisterDeptScopedTable(String tableName) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 不能为空");
        }
        DEPT_SCOPED_TABLES.remove(tableName.trim().toLowerCase());
    }

    /**
     * 注销「仅本人数据」维度表登记（对称于 {@link #registerOwnerScopedTable(String, String)}）。
     *
     * @param tableName 表名
     */
    public static void unregisterOwnerScopedTable(String tableName) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 不能为空");
        }
        OWNER_SCOPED_TABLES.remove(tableName.trim().toLowerCase());
    }

    /**
     * 注销元数据/配置表豁免登记（对称于 {@link #registerExemptTable(String)}）。
     *
     * @param tableName 表名
     */
    public static void unregisterExemptTable(String tableName) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("tableName 不能为空");
        }
        EXEMPT_TABLES.remove(tableName.trim().toLowerCase());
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

    /**
     * 判断表是否为「未注册」：既非部门维度、也非本人维度，且不在元数据/配置白名单中。
     * 非超管、非 ALL 的查询命中未注册表时必须失败关闭，避免未登记业务表裸奔。
     */
    private boolean isUnregisteredTable(String tableName) {
        if (tableName == null) {
            // 无法确定表名时按「未注册」处理，fail-closed，绝不裸奔放行
            return true;
        }
        String name = tableName.toLowerCase();
        return !DEPT_SCOPED_TABLES.containsKey(name)
                && !OWNER_SCOPED_TABLES.containsKey(name)
                && !EXEMPT_TABLES.contains(name);
    }

    public RuanDataPermissionDialect() {
        super(com.mybatisflex.core.dialect.KeywordWrap.BACK_QUOTE,
              com.mybatisflex.core.dialect.LimitOffsetProcessor.MYSQL);
    }

    @Override
    public void prepareAuth(QueryWrapper queryWrapper, OperateType operateType) {
        // INSERT 无需数据权限注入；SELECT/UPDATE/DELETE（含 updateByQuery/deleteByQuery）统一注入，
        // 避免按条件更新/删除绕过数据权限
        if (operateType == OperateType.INSERT) {
            return;
        }
        // 显式标记的系统内部查询（定时任务/启动初始化/已授权公开查询/主表删除时的关联清理）直接放行：
        // 未登录场景放行以避免 1=0；已登录场景同样放行，避免行级数据权限把「删除主表时清理关联行」
        // 限制在操作者可见范围内，导致关联行清理不全。
        if (SystemContext.isInternalQuery()) {
            return;
        }
        // 认证上下文（ApiKeyInterceptor / finishLogin 的身份查询）：必须逐表判定——
        // 白名单表（sys_api_key/sys_account/角色权限部门链路）跳过条件，非白名单表注入 1=0。
        // 不得在这里顶层 return（顶层放行会把 join 的业务表一起放过，是安全漏洞）。
        if (SystemContext.isAuthentication()) {
            injectAuthenticationConditions(queryWrapper);
            return;
        }
        // 未登录默认失败关闭；只放行显式标记的系统内部查询
        if (!isLoggedIn()) {
            log.debug("[数据权限] 未登录查询失败关闭，注入 1=0");
            injectAuthCondition(queryWrapper, new RawQueryCondition(DENY_ALL_CONDITION));
            return;
        }

        LoginAccount loginAccount = loadLoginAccount();
        if (loginAccount == null) {
            // 已登录但会话中缺少 LoginAccount：fail-closed，绝不能当作匿名放行全表
            log.warn("[数据权限] 已登录但会话缺少 LoginAccount，注入 1=0 失败关闭");
            injectAuthCondition(queryWrapper, new RawQueryCondition(DENY_ALL_CONDITION));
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
            // 会话数据权限缺失：降级为最窄的「仅本人」，绝不放行
            dataScope = DataScopeConstants.SELF_ONLY;
        }

        UUID userId = loginAccount.getId();
        UUID ownerId = userId != null ? userId : NO_ACCESS_USER_ID;
        List<UUID> managedDeptIds = loginAccount.getManagedDeptIds();
        if (managedDeptIds == null || managedDeptIds.isEmpty()) {
            managedDeptIds = Collections.singletonList(NO_ACCESS_DEPT_ID);
        }

        // 逐表构造权限条件，最后统一用 AND 合并并「整体加括号」，
        // 避免业务查询自带 OR 时因运算符优先级绕过注入条件（fail-open）。
        QueryCondition authCondition = null;
        for (QueryTable table : tables) {
            QueryCondition condition = buildQueryAuthCondition(table, dataScope, ownerId, managedDeptIds, userId);
            if (condition == null) {
                continue;
            }
            authCondition = (authCondition == null) ? condition : authCondition.and(condition);
        }
        injectAuthCondition(queryWrapper, authCondition);
    }

    /**
     * 认证上下文的逐表放行：白名单表跳过，非白名单表注入 {@code 1 = 0}。
     *
     * <p>与常规路径的差异：不读取登录账户（认证期尚无可用的 {@code LoginAccount}），只按表名判定。
     * 注意必须逐表构造条件再合并（整体加括号），不能因「有白名单表」就整查询放行 join 的业务表。
     * 无法取得表清单（null/空）时按无表处理、不注入（与常规路径一致：无表可判）。</p>
     */
    private void injectAuthenticationConditions(QueryWrapper queryWrapper) {
        List<QueryTable> tables = CPI.getQueryTables(queryWrapper);
        if (tables == null || tables.isEmpty()) {
            log.debug("[数据权限] 认证上下文查询无表可判，不注入");
            return;
        }
        // 主表 + 全部 JOIN 表（CPI.getQueryTables 只返回主表；JOIN 的业务表必须一并逐表判定，
        // 否则「sys_account JOIN sys_file」这类查询会因主表白名单而整查询放行，是安全漏洞）
        List<QueryTable> allTables = new ArrayList<>(tables);
        List<QueryTable> joinTables = CPI.getJoinTables(queryWrapper);
        if (joinTables != null) {
            allTables.addAll(joinTables);
        }
        QueryCondition authCondition = null;
        for (QueryTable table : allTables) {
            String tableName = table == null ? null : table.getName();
            if (isAuthMetadataTable(tableName)) {
                continue;
            }
            log.debug("[数据权限] 认证上下文非白名单表失败关闭: table={}", tableName);
            QueryCondition deny = new RawQueryCondition(DENY_ALL_CONDITION);
            authCondition = (authCondition == null) ? deny : authCondition.and(deny);
        }
        injectAuthCondition(queryWrapper, authCondition);
    }

    /**
     * 为单张表生成数据权限条件。返回 null 表示该表无需注入（豁免表或已注册但当前档位无需该维度）。
     */
    private QueryCondition buildQueryAuthCondition(QueryTable table, int dataScope, UUID ownerId,
                                                   List<UUID> managedDeptIds, UUID userId) {
        String tableName = table.getName();
        if (dataScope == DataScopeConstants.SELF_ONLY) {
            String ownerColumn = ownerColumnOf(tableName);
            if (ownerColumn != null) {
                return new QueryColumn(table, ownerColumn).eq(ownerId);
            }
            if (isUnregisteredTable(tableName)) {
                log.debug("[数据权限] 未注册表失败关闭: table={}, scope=SELF_ONLY", tableName);
                return new RawQueryCondition(DENY_ALL_CONDITION);
            }
            // 已注册部门维度但没有 owner 列：退化为部门过滤，至少不会裸奔
            String deptColumn = deptColumnOf(tableName);
            return deptColumn == null ? null : new QueryColumn(table, deptColumn).in(managedDeptIds);
        }

        // 部门维度（DEPT_AND_CHILD / DEPT_ONLY / CUSTOM 部门级授权）
        String deptColumn = deptColumnOf(tableName);
        if (deptColumn != null) {
            return new QueryColumn(table, deptColumn).in(managedDeptIds);
        }
        // owner-only 表在部门档位下退化为「仅本人」，避免整表裸奔
        String ownerColumn = ownerColumnOf(tableName);
        if (ownerColumn != null) {
            return new QueryColumn(table, ownerColumn).eq(ownerId);
        }
        if (isUnregisteredTable(tableName)) {
            log.debug("[数据权限] 未注册表失败关闭: table={}, scope=DEPT", tableName);
            return new RawQueryCondition(DENY_ALL_CONDITION);
        }
        return null;
    }

    /**
     * 将权限条件与既有 WHERE 用 AND 合并，并对两侧整体加括号。
     * MyBatis-Flex 的链式 and() 不会给「已存在的 WHERE」自动加括号，
     * 当既有条件含 OR 时会产生 {@code a=1 OR a=2 AND deny} 这种被优先级绕过的 SQL。
     */
    private void injectAuthCondition(QueryWrapper queryWrapper, QueryCondition authCondition) {
        if (authCondition == null) {
            return;
        }
        QueryCondition existing = CPI.getWhereQueryCondition(queryWrapper);
        QueryCondition finalCondition = existing == null
                ? new Brackets(authCondition)
                : QueryCondition.createEmpty()
                        .and(new Brackets(existing))
                        .and(new Brackets(authCondition));
        CPI.setWhereQueryCondition(queryWrapper, finalCondition);
    }

    /**
     * 判断是否已登录。未登录/无会话（含 @Async 无上下文、定时任务）返回 false，
     * 调用方按匿名处理（默认 1=0 失败关闭，只有 SystemContext 显式标记的内部查询放行）。
     * Redis/存储故障等异常必须抛出，绝不能静默降级为「未登录」而跳过数据权限。
     *
     * <p>请求级快照（{@link LoginAccountContext}）命中时直接读取，
     * 不再逐条 SQL 调 Sa-Token；无快照（定时任务/@Async/单测）回退原有实时查询逻辑。</p>
     */
    private boolean isLoggedIn() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null) {
            return snapshot.loggedIn();
        }
        try {
            return StpUtil.isLogin();
        } catch (NotLoginException e) {
            return false;
        } catch (cn.dev33.satoken.exception.SaTokenContextException e) {
            // 无 Web 请求上下文（@Async、启动 Runner、Quartz 作业）：Sa-Token 尚未初始化 Context。
            // 这里只返回「未登录」，由调用方默认注入 1=0；系统内部任务必须在入口显式调用
            // SystemContext.runAsInternal/callAsInternal 声明身份后才放行。
            return false;
        } catch (Exception e) {
            throw new IllegalStateException("failed to check login state for data permission", e);
        }
    }

    /**
     * 读取会话中的 LoginAccount。已登录却读不到（会话被清、登录流程异常中断等）返回 null，
     * 调用方必须 fail-closed（注入 1 = 0）；不能与「未登录」混为一谈而放行全表。
     *
     * <p>请求级快照命中时直接读取缓存中的 LoginAccount（可能为 null → 调用方仍 fail-closed），
     * 不再逐条 SQL 调 Sa-Token。</p>
     */
    private LoginAccount loadLoginAccount() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null) {
            return snapshot.loginAccount();
        }
        try {
            return StpUtil.getSession().getModel(Constants.LOGIN_USER_KEY, LoginAccount.class);
        } catch (NotLoginException e) {
            return null;
        } catch (Exception e) {
            throw new IllegalStateException("failed to load login account for data permission", e);
        }
    }

    // ---- 单条主键操作（getById/updateById/deleteById）的 StringBuilder 变体 ----

    /**
     * MyBatis-Flex 在生成 getById / deleteById / selectListByIds 等单条/主键批量操作的 SQL 前调用本钩子，
     * whereSql 此时已含主键 WHERE 条件，且在 append 后直接 toString() 生成最终 SQL。因此：
     * <ul>
     *     <li>只能向 whereSql 末尾追加 {@code AND <权限条件>}；</li>
     *     <li>该重载无 SQL 参数收集器，权限值必须以 SQL 字面量内联；UUID 经
     *         {@code UNHEX(REPLACE(...,'-',''))} 转为 BINARY(16) 兼容的二进制字面量，
     *         UUID.toString() 仅含 hex/hyphen，无注入风险。</li>
     * </ul>
     * 注入规则与 QueryWrapper 变体保持一致：未登录默认 1=0（仅显式内部标记放行）；
     * 超管/ALL/已注册或豁免表 → 不注入；dataScope 为 null 按 SELF_ONLY 处理；
     * SELF_ONLY → ownerColumn = 当前用户；其余 → deptColumn IN (managedDeptIds)；
     * 未注册且非豁免表 → 1 = 0。
     */
    @Override
    public void prepareAuth(String schema, String tableName, StringBuilder whereSql, OperateType operateType) {
        appendSingleRowAuth(tableName, whereSql, operateType);
    }

    @Override
    public void prepareAuth(TableInfo tableInfo, StringBuilder whereSql, OperateType operateType) {
        if (tableInfo == null) {
            return;
        }
        appendSingleRowAuth(tableInfo.getTableName(), whereSql, operateType);
    }

    private void appendSingleRowAuth(String tableName, StringBuilder whereSql, OperateType operateType) {
        if (whereSql == null || operateType == null || operateType == OperateType.INSERT) {
            return;
        }
        // 显式内部查询直接放行（与 QueryWrapper 路径一致：未登录避免 1=0，已登录避免被行级条件限制）
        if (SystemContext.isInternalQuery()) {
            return;
        }
        // 认证上下文：与 QueryWrapper 路径逐表判定一致——白名单表跳过，非白名单表 1=0
        if (SystemContext.isAuthentication()) {
            if (!isAuthMetadataTable(tableName)) {
                log.debug("[数据权限] 单条操作认证上下文非白名单表失败关闭，注入 1=0: table={}", tableName);
                whereSql.append(" AND (").append(DENY_ALL_CONDITION).append(")");
            }
            return;
        }
        if (!isLoggedIn()) {
            log.debug("[数据权限] 单条操作未登录失败关闭，注入 1=0: table={}", tableName);
            whereSql.append(" AND (").append(DENY_ALL_CONDITION).append(")");
            return;
        }
        LoginAccount loginAccount = loadLoginAccount();
        if (loginAccount == null) {
            // 已登录但会话缺少 LoginAccount：fail-closed（与下方条件一致整体加括号）
            log.warn("[数据权限] 单条操作：已登录但会话缺少 LoginAccount，注入 1=0");
            whereSql.append(" AND (").append(DENY_ALL_CONDITION).append(")");
            return;
        }
        String condition = buildSingleRowAuthCondition(loginAccount, tableName);
        if (condition != null) {
            // buildSingleRowAuthCondition 返回 " AND <expr>"；整体加括号，避免既有 WHERE 含 OR 时被优先级绕过
            whereSql.append(" AND (").append(condition.substring(5)).append(")");
        }
    }

    /**
     * 生成单条主键操作的数据权限条件片段（含前导 {@code AND }），不依赖 SaToken 会话上下文，便于单元测试。
     *
     * @return 需要追加的条件片段；无需注入时返回 null
     */
    String buildSingleRowAuthCondition(LoginAccount loginAccount, String tableName) {
        if (loginAccount == null) {
            return null;
        }
        // 超管与全量数据权限：放行，不注入
        if (loginAccount.isSuperAdmin() || Integer.valueOf(DataScopeConstants.ALL).equals(loginAccount.getDataScope())) {
            return null;
        }
        Integer dataScope = loginAccount.getDataScope();
        if (dataScope == null) {
            // 会话数据权限缺失：降级为最窄的「仅本人」，绝不放行
            dataScope = DataScopeConstants.SELF_ONLY;
        }

        if (dataScope == DataScopeConstants.SELF_ONLY) {
            UUID userId = loginAccount.getId();
            String ownerColumn = ownerColumnOf(tableName);
            if (ownerColumn == null) {
                return isUnregisteredTable(tableName) ? " AND " + DENY_ALL_CONDITION : null;
            }
            // 会话异常（无用户ID）时注入哨兵，避免「无 ID = 不过滤 = 看见全部」
            UUID ownerId = userId != null ? userId : NO_ACCESS_USER_ID;
            String condition = " AND " + wrap(ownerColumn) + " = " + uuidBinaryLiteral(ownerId);
            if (log.isDebugEnabled()) {
                log.debug("[数据权限] 单条操作注入本人过滤: table={}, column={}, userId={}", tableName, ownerColumn, userId);
            }
            return condition;
        }

        // 部门维度（DEPT_AND_CHILD / DEPT_ONLY / CUSTOM 部门级授权）：
        // CUSTOM 无授权时 managedDeptIds 含失败关闭哨兵，IN 不会命中任何真实部门，等效拒绝访问
        List<UUID> managedDeptIds = loginAccount.getManagedDeptIds();
        if (managedDeptIds == null || managedDeptIds.isEmpty()) {
            // 部门档位却拿不到部门集合：注入哨兵，绝不放行
            managedDeptIds = Collections.singletonList(NO_ACCESS_DEPT_ID);
        }
        String deptColumn = deptColumnOf(tableName);
        if (deptColumn == null) {
            // owner-only 表在部门档位下退化为「仅本人」，避免整表裸奔（与 QueryWrapper 路径一致）
            String ownerColumn = ownerColumnOf(tableName);
            if (ownerColumn != null) {
                UUID ownerId = loginAccount.getId() != null ? loginAccount.getId() : NO_ACCESS_USER_ID;
                return " AND " + wrap(ownerColumn) + " = " + uuidBinaryLiteral(ownerId);
            }
            return isUnregisteredTable(tableName) ? " AND " + DENY_ALL_CONDITION : null;
        }
        StringBuilder condition = new StringBuilder(" AND ").append(wrap(deptColumn)).append(" IN (");
        for (int i = 0; i < managedDeptIds.size(); i++) {
            if (i > 0) {
                condition.append(",");
            }
            condition.append(uuidBinaryLiteral(managedDeptIds.get(i)));
        }
        condition.append(")");
        if (log.isDebugEnabled()) {
            log.debug("[数据权限] 单条操作注入部门过滤: table={}, column={}, deptIds={}", tableName, deptColumn, managedDeptIds);
        }
        return condition.toString();
    }
}