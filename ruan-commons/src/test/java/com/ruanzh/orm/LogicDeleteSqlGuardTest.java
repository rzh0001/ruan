package com.ruanzh.orm;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.Column;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.mybatisflex.core.logicdelete.LogicDeleteProcessor;
import com.mybatisflex.core.query.CPI;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.orm.probe.LogicProbe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 双字段逻辑删除（{@code deleted} + {@code delete_time}）SQL 生成回归：
 * 验证 MyBatis-Flex 内建逻辑删除在 {@link BaseEntity#deleted}（唯一逻辑删除列）上的行为、
 * {@link DeleteTimeLogicDeleteProcessor} 删除时同时写 delete_time，以及与数据权限方言的 AND 叠加。
 *
 * <p>纯单元测试，不连库、不启动 Spring：通过 {@link TableInfoFactory#ofEntityClass(Class)}
 * 取到探针实体（继承 {@link BaseEntity}）的 TableInfo，再用 {@link DialectFactory#getDialect()}
 * 直接渲染 SQL 文本断言。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class LogicDeleteSqlGuardTest {

    /** 探针实体主键参数（BINARY(16) 列以 UUID 传入）。 */
    private static final Serializable PROBE_ID = UUID.randomUUID();

    /** 探针表名（数据权限测试临时注册，测试结束必须注销）。 */
    private static final String PROBE_TABLE = "t_logic_probe";

    /** 捕获测试前的全局 processor（@BeforeEach 安装），@AfterEach 精确还原，避免污染后续测试。 */
    private LogicDeleteProcessor originalProcessor;

    @BeforeEach
    void installDeleteTimeProcessor() {
        originalProcessor = LogicDeleteManager.getProcessor();
        LogicDeleteManager.setProcessor(new DeleteTimeLogicDeleteProcessor());
    }

    @AfterEach
    void restoreAndClear() {
        // 还原捕获到的原 processor（不是写死 DefaultLogicDeleteProcessor）
        LogicDeleteManager.setProcessor(originalProcessor);
        LoginAccountContext.clear();
        // 注销本测试临时注册到全局数据权限方言的探针表
        RuanDataPermissionDialect.unregisterDeptScopedTable(PROBE_TABLE);
    }

    @Test
    void baseEntity_deletedIsLogicDeleteColumn_deleteTimeIsPlainColumn() throws Exception {
        // BaseEntity.deleted 必须标注 @Column(isLogicDelete = true)
        Field deletedField = BaseEntity.class.getDeclaredField("deleted");
        Column deletedColumn = deletedField.getAnnotation(Column.class);
        assertTrue(deletedColumn != null && deletedColumn.isLogicDelete(),
                "BaseEntity.deleted 应标注 @Column(isLogicDelete = true)");

        // BaseEntity.deleteTime 是普通列：不得带 isLogicDelete
        Field deleteTimeField = BaseEntity.class.getDeclaredField("deleteTime");
        Column deleteTimeColumn = deleteTimeField.getAnnotation(Column.class);
        assertFalse(deleteTimeColumn != null && deleteTimeColumn.isLogicDelete(),
                "BaseEntity.deleteTime 不应是逻辑删除列（每实体只允许 1 个逻辑删除列）");

        // 继承 BaseEntity 的实体，其 TableInfo 应把 deleted 识别为逻辑删除列（不是 delete_time）
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        assertEquals("deleted", tableInfo.getLogicDeleteColumn(),
                "逻辑删除列应为 deleted，实际=" + tableInfo.getLogicDeleteColumn());
    }

    @Test
    void insertDefaults_deletedAutoFilledZero_deleteTimeFieldInitZero() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        LogicProbe entity = new LogicProbe();
        // deleteTime 字段初始值 0L（非 null）：非 selective insert 不会写 NULL
        assertEquals(0L, entity.getDeleteTime(), "BaseEntity.deleteTime 新建实体初始值应为 0L");
        // deleted 为 null 时由 MyBatis-Flex 自动回填正常值 0
        tableInfo.initLogicDeleteValueIfNecessary(entity);
        assertEquals(0, entity.getDeleted(), "insert 时 deleted 空应自动填正常值 0");
        assertEquals(0L, entity.getDeleteTime(), "initLogicDeleteValueIfNecessary 不改变 deleteTime");
        assertNull(entity.getId());

        // 非 selective 插入参数：deleted 应已被回填 0（不是 null）
        tableInfo.initLogicDeleteValueIfNecessary(entity);
        Object[] args = tableInfo.buildInsertSqlArgs(entity, false);
        assertTrue(Arrays.asList(args).contains(0), "insert 参数应含 deleted=0 回填值: " + Arrays.toString(args));
    }

    @Test
    void deleteById_generatesUpdateSetDeleted1AndDeleteTime_whereDeleted0() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String sql = DialectFactory.getDialect().forDeleteEntityById(tableInfo);

        assertTrue(sql.startsWith("UPDATE"), "逻辑删除应按 UPDATE 生成: " + sql);
        assertTrue(sql.contains("`deleted` = 1, `delete_time` = " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION),
                "应同时写 deleted = 1 与 delete_time = 毫秒时间戳: " + sql);
        assertTrue(sql.contains("`deleted` = 0"), "应只命中正常行（AND deleted = 0）: " + sql);
        assertFalse(sql.toUpperCase().contains("DELETE "), "不应生成物理 DELETE: " + sql);
        assertFalse(sql.contains("`delete_time` = 0"), "WHERE 不应以 delete_time 作为逻辑删除过滤: " + sql);
        String setClause = sql.substring(0, sql.indexOf(" WHERE "));
        assertFalse(setClause.contains("?"), "SET 子句应为内联（无参数占位符）: " + sql);
    }

    @Test
    void deleteBatchByIds_generatesUpdate_notDelete() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String sql = DialectFactory.getDialect()
                .forDeleteEntityBatchByIds(tableInfo, new Object[]{PROBE_ID, PROBE_ID});

        assertTrue(sql.startsWith("UPDATE"), "批量逻辑删除应按 UPDATE 生成: " + sql);
        assertTrue(sql.contains("`deleted` = 1, `delete_time` = " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION), sql);
        assertTrue(sql.contains("`deleted` = 0"), sql);
        assertFalse(sql.toUpperCase().contains("DELETE "), "不应生成物理 DELETE: " + sql);
    }

    @Test
    void selectOneEntityById_filtersDeleted0() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String sql = DialectFactory.getDialect().forSelectOneEntityById(tableInfo);

        assertTrue(sql.contains("`deleted` = 0"), "按主键查询应自动过滤 deleted = 0: " + sql);
        assertFalse(sql.contains("`delete_time`"), "查询不应按 delete_time 过滤: " + sql);
    }

    @Test
    void selectByQuery_filtersDeleted0() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        QueryWrapper wrapper = QueryWrapper.create().from("t_logic_probe").where("name = 'x'");
        tableInfo.appendConditions(null, wrapper);
        String sql = DialectFactory.getDialect().forSelectByQuery(wrapper);

        assertTrue(sql.contains("`deleted` = ?"), "QueryWrapper 查询应自动追加 deleted 条件: " + sql);
        assertFalse(sql.contains("`delete_time`"), "查询不应按 delete_time 过滤: " + sql);
        assertArrayEquals(new Object[]{0}, CPI.getValueArray(wrapper),
                "deleted 条件参数应为正常值 0: " + Arrays.toString(CPI.getValueArray(wrapper)));
    }

    @Test
    void deleteByQuery_generatesUpdateWithDeleted_andKeepsQueryWhere() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        QueryWrapper wrapper = QueryWrapper.create().where("name = 'x'");
        tableInfo.appendConditions(null, wrapper);
        String sql = DialectFactory.getDialect().forDeleteEntityBatchByQuery(tableInfo, wrapper);

        assertTrue(sql.startsWith("UPDATE"), "deleteByQuery 应生成 UPDATE: " + sql);
        assertTrue(sql.contains("`deleted` = 1, `delete_time` = " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION), sql);
        assertTrue(sql.contains("`deleted` = ?"), "应只命中正常行（deleted = 0 参数）: " + sql);
        assertTrue(sql.contains("name = 'x'"), "应保留业务条件: " + sql);
        assertArrayEquals(new Object[]{0}, CPI.getValueArray(wrapper),
                "deleted 条件参数应为正常值 0: " + Arrays.toString(CPI.getValueArray(wrapper)));
    }

    @Test
    void updateEntity_whereContainsDeleted0() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        LogicProbe entity = new LogicProbe();
        entity.setId((UUID) PROBE_ID);
        entity.setVersion(0L);
        String sql = DialectFactory.getDialect().forUpdateEntity(tableInfo, entity, false);

        assertTrue(sql.contains("`deleted` = 0"), "updateById 的 WHERE 也应带 deleted = 0: " + sql);
    }

    @Test
    void logicDelete_ANDsWithDataPermissionConditions() {
        // 数据权限方言：部门维度表在 DEPT_ONLY 档位注入 dept_id IN (managedDeptIds)
        RuanDataPermissionDialect dialect = new RuanDataPermissionDialect();
        dialect.registerDeptScopedTable(PROBE_TABLE, "dept_id");
        try {
            LoginAccount account = new LoginAccount();
            account.setDataScope(DataScopeConstants.DEPT_ONLY);
            UUID managedDeptId1 = UUID.randomUUID();
            UUID managedDeptId2 = UUID.randomUUID();
            account.setManagedDeptIds(Arrays.asList(managedDeptId1, managedDeptId2));

            try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
                // 命中请求级快照，跳过 Sa-Token 实时读取
                LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));

                QueryWrapper wrapper = QueryWrapper.create()
                        .from("t_logic_probe")
                        .where("name = 'x' OR name = 'y'");

                // 先由 MyBatis-Flex 注入 deleted=0（appendConditions），再由数据权限注入部门条件
                // （prepareAuth 在 forSelectByQuery 内部最先调用），最终两者以 AND 叠加。
                TableInfoFactory.ofEntityClass(LogicProbe.class).appendConditions(null, wrapper);
                String sql = dialect.forSelectByQuery(wrapper);

                assertTrue(sql.contains("`deleted` = ?"), "应含逻辑删除条件: " + sql);
                assertTrue(sql.contains("`dept_id` IN (?, ?)"), "应注入部门数据权限条件: " + sql);
                // 两个条件必须 AND 叠加：业务 OR 被括号包住，避免 OR 绕过
                assertTrue(sql.contains(") AND ("), "deleted 与数据权限应为括号包裹的 AND 叠加: " + sql);
                boolean orConditionBracketed = sql.contains("( name = 'x' OR name = 'y' )")
                        || sql.contains("(`name` = 'x' OR `name` = 'y')")
                        || sql.contains("(`t_logic_probe`.`name` = 'x' OR `t_logic_probe`.`name` = 'y')");
                assertTrue(orConditionBracketed, "业务 OR 条件应被括号保护: " + sql);
                // 参数顺序：先 deleted 正常值 0，再部门数据权限的受管部门 ID
                assertArrayEquals(new Object[]{0, managedDeptId1, managedDeptId2}, CPI.getValueArray(wrapper),
                        "参数应依次为 deleted=0 与受管部门 ID: " + Arrays.toString(CPI.getValueArray(wrapper)));
                stp.verify(StpUtil::getSession, Mockito.never());
            }
        } finally {
            // 即使断言失败也注销临时探针表注册，避免污染全局数据权限表清单
            RuanDataPermissionDialect.unregisterDeptScopedTable(PROBE_TABLE);
        }
    }
}
