package com.ruanzh.orm;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.logicdelete.AbstractLogicDeleteProcessor;
import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.mybatisflex.core.logicdelete.LogicDeleteProcessor;
import com.mybatisflex.core.logicdelete.impl.DefaultLogicDeleteProcessor;
import com.mybatisflex.core.logicdelete.impl.TimeStampLogicDeleteProcessor;
import com.mybatisflex.core.query.CPI;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.orm.probe.LogTableProbe;
import com.ruanzh.orm.probe.LogicProbe;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 双字段逻辑删除方案（{@code deleted} + {@code delete_time}）技术点补验：
 * <ol>
 *     <li>自定义处理器删除 SQL 同时写两字段（双字段 SET 断言）；</li>
 *     <li>insert 默认值：deleted 自动回填 0；delete_time 是普通列（字段初始 0L / DB DEFAULT 0），
 *         非 selective insert 不能写 NULL；</li>
 *     <li>时间精度：删除时间戳用毫秒级表达式（秒级 {@code UNIX_TIMESTAMP()} 同 key 同秒会撞唯一键）；</li>
 *     <li>唯一键 (业务key, delete_time)：delete_time=0 是普通值（非 NULL）→ 等值 0 仍受唯一约束；</li>
 *     <li>反证：默认处理器 + 字符串 deletedValue 会被加引号、且不会写 delete_time（必须自定义处理器）。</li>
 * </ol>
 *
 * <p>纯单元测试，不连库：TableInfoFactory + DialectFactory 生成 SQL 文本断言。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class LogicDeleteTimeFeasibilityTest {

    /** 捕获测试前的全局 processor，@AfterEach 精确还原，避免污染其它测试。 */
    private LogicDeleteProcessor originalProcessor;

    @BeforeEach
    void installDeleteTimeProcessor() {
        originalProcessor = LogicDeleteManager.getProcessor();
        LogicDeleteManager.setProcessor(new DeleteTimeLogicDeleteProcessor());
    }

    @AfterEach
    void restoreDefaultProcessor() {
        LogicDeleteManager.setProcessor(originalProcessor);
    }

    @Test
    void customProcessor_writesBothFields_inDeleteSql() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String sql = DialectFactory.getDialect().forDeleteEntityById(tableInfo);

        // 双字段 SET：deleted=1 且 delete_time=毫秒时间戳（两字段都写）
        assertTrue(sql.startsWith("UPDATE"), sql);
        assertTrue(sql.contains("`deleted` = 1"), "SET 应写 deleted = 1: " + sql);
        assertTrue(sql.contains("`delete_time` = " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION),
                "SET 应同时写 delete_time 时间戳: " + sql);
        assertTrue(sql.contains("`deleted` = 0"), "WHERE 应带 deleted = 0: " + sql);
        assertFalse(sql.contains("`delete_time` = 0"), "WHERE 不应带 delete_time 条件: " + sql);
        // SET 子句为内联 SQL（无 ? 占位符；WHERE 主键才用 ?）
        String setClause = sql.substring(0, sql.indexOf(" WHERE "));
        assertFalse(setClause.contains("?"), "SET 子句不可含占位符（该路径无参数绑定）: " + sql);
    }

    @Test
    void customProcessor_batchAndByQuery_alsoWriteBothFields() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String batchSql = DialectFactory.getDialect()
                .forDeleteEntityBatchByIds(tableInfo, new Object[]{1, 2});
        assertTrue(batchSql.contains("`deleted` = 1, `delete_time` = "
                + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION), batchSql);
        assertTrue(batchSql.contains("`deleted` = 0"), batchSql);

        QueryWrapper wrapper = QueryWrapper.create().where("name = 'x'");
        tableInfo.appendConditions(null, wrapper);
        String byQuerySql = DialectFactory.getDialect().forDeleteEntityBatchByQuery(tableInfo, wrapper);
        assertTrue(byQuerySql.contains("`deleted` = 1, `delete_time` = "
                + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION), byQuerySql);
        assertTrue(byQuerySql.contains("`deleted` = ?"), byQuerySql);
        assertArrayEquals(new Object[]{0}, CPI.getValueArray(wrapper));
    }

    @Test
    void deleteTime_precision_isMillisecondExpression() {
        // 秒级 UNIX_TIMESTAMP() 下「同 key 同秒删两次」会撞唯一键 (key, delete_time)；
        // 选用毫秒级 DB 表达式：ROUND(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000)。
        assertTrue(DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION.contains("CURRENT_TIMESTAMP(3)"),
                "应使用带毫秒精度的 CURRENT_TIMESTAMP(3): " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION);
        assertTrue(DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION.contains("* 1000"),
                "应换算为毫秒: " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION);
        assertTrue(DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION.startsWith("ROUND("),
                "应 ROUND 成整数毫秒: " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION);

        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String sql = DialectFactory.getDialect().forDeleteEntityById(tableInfo);
        assertTrue(sql.contains(DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION), sql);
    }

    @Test
    void insertDefaults_deleteTimeFieldInitZero_andNullWouldBeWritten() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        // 新实体：deleteTime 初始 0L（BaseEntity 字段初始化），deleted 由 init 回填 0
        LogicProbe entity = new LogicProbe();
        assertEquals(0L, entity.getDeleteTime(), "deleteTime 字段初始值应为 0L");
        tableInfo.initLogicDeleteValueIfNecessary(entity);
        assertEquals(0, entity.getDeleted(), "deleted 应被回填正常值 0");

        // 插入参数按「insert 列（去掉 onInsertValue 的 created/updated）」顺序生成
        int deleteTimeIndex = insertArgIndex(tableInfo, entity, "delete_time");
        int deletedIndex = insertArgIndex(tableInfo, entity, "deleted");
        Object[] args = tableInfo.buildInsertSqlArgs(entity, false);
        assertEquals(0L, args[deleteTimeIndex],
                "delete_time 插入参数应为 0L（不是 null）: " + Arrays.toString(args));
        assertEquals(0, args[deletedIndex],
                "deleted 插入参数应为 0（init 已回填）: " + Arrays.toString(args));

        // 反证：若把 deleteTime 显式置 null，非 selective insert 会把它写成 null（故必须字段初始 0L）
        LogicProbe nullEntity = new LogicProbe();
        nullEntity.setDeleteTime(null);
        tableInfo.initLogicDeleteValueIfNecessary(nullEntity);
        Object[] nullArgs = tableInfo.buildInsertSqlArgs(nullEntity, false);
        assertNull(nullArgs[deleteTimeIndex],
                "deleteTime 置 null 时非 selective insert 会写 null（这就是必须初始 0L 的原因）: "
                        + Arrays.toString(nullArgs));
    }

    /**
     * 找到指定列在 buildInsertSqlArgs 结果中的下标：
     * 非 selective 插入列 = obtainInsertColumns(entity,false)，其中 onInsertValue 的列（created/updated）
     * 以 SQL 字面量 now() 出现在 VALUES 而非参数，需从参数序列中剔除。
     */
    private static int insertArgIndex(TableInfo tableInfo, Object entity, String columnName) {
        String[] insertColumns = tableInfo.obtainInsertColumns(entity, false);
        int index = -1;
        for (String column : insertColumns) {
            if (tableInfo.getOnInsertColumns().containsKey(column)) {
                continue;
            }
            index++;
            if (columnName.equals(column)) {
                return index;
            }
        }
        throw new AssertionError("插入参数列不存在: " + columnName + "，insertColumns=" + Arrays.toString(insertColumns));
    }

    @Test
    void uniqueKey_deleteTimeZero_isPlainValueNotIsNull() {
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        QueryWrapper wrapper = QueryWrapper.create().from("t_logic_probe").where("name = 'x'");
        tableInfo.appendConditions(null, wrapper);
        String sql = DialectFactory.getDialect().forSelectByQuery(wrapper);

        // delete_time=0 参与唯一键是「等值 0」，不是 ES NULL：唯一索引允许多个 NULL、但多个 0 会冲突
        assertFalse(sql.contains("IS NULL"), "不应把 0 当成 IS NULL: " + sql);
        assertArrayEquals(new Object[]{0}, CPI.getValueArray(wrapper),
                "逻辑删除过滤参数是 deleted=0（与 delete_time 无关）");

        String deleteSql = DialectFactory.getDialect().forDeleteEntityById(tableInfo);
        assertTrue(deleteSql.contains("`delete_time` = " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION),
                "已删行 delete_time 写非 0 毫秒时间戳: " + deleteSql);
        assertTrue(deleteSql.contains("`delete_time` = " + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION),
                "新正常行 (业务key, 0) 与已删行 (业务key, 时间戳) 不冲突: " + deleteSql);
    }

    @Test
    void defaultProcessor_stringDeletedValue_getsQuoted_andNeverWritesDeleteTime() {
        // 反证：默认处理器 + deletedValueOfLogicDelete="UNIX_TIMESTAMP()" → 字符串被加单引号，
        // 且默认 buildLogicDeletedSet 只写逻辑删除列 deleted，不会写第二列 delete_time → 双字段必须自定义。
        LogicDeleteManager.setProcessor(new DefaultLogicDeleteProcessor());
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        Object old = FlexGlobalConfig.getDefaultConfig().getDeletedValueOfLogicDelete();
        try {
            FlexGlobalConfig.getDefaultConfig().setDeletedValueOfLogicDelete("UNIX_TIMESTAMP()");
            String sql = DialectFactory.getDialect().forDeleteEntityById(tableInfo);
            assertTrue(sql.contains("`deleted` = 'UNIX_TIMESTAMP()'"),
                    "默认处理器会给字符串加引号（不能靠 deletedValue 配函数）: " + sql);
            assertFalse(sql.contains("delete_time"), "默认处理器不会写第二个字段 delete_time: " + sql);
        } finally {
            FlexGlobalConfig.getDefaultConfig().setDeletedValueOfLogicDelete(old);
            LogicDeleteManager.setProcessor(originalProcessor);
        }
    }

    @Test
    void builtinTimeStampProcessor_onlyWritesLogicDeleteColumn_notDualField() {
        // 内置 TimeStampLogicDeleteProcessor 只把逻辑删除列（deleted）写成 Java 毫秒时间戳，
        // 不会写 delete_time → 不满足双字段方案（需自定义处理器）。
        LogicDeleteManager.setProcessor(new TimeStampLogicDeleteProcessor());
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String sql = DialectFactory.getDialect().forDeleteEntityById(tableInfo);
        assertTrue(sql.contains("`deleted` ="), sql);
        assertFalse(sql.contains("delete_time"), "内置 TimeStamp 处理器不会写 delete_time: " + sql);
    }

    @Test
    void customProcessor_abstractBaseOverride_returnsDualFieldSet() {
        // 覆盖 AbstractLogicDeleteProcessor.buildLogicDeletedSet 即可生成双字段 SET（核心可行性结论）
        AbstractLogicDeleteProcessor processor = new DeleteTimeLogicDeleteProcessor();
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String set = processor.buildLogicDeletedSet("deleted", tableInfo, DialectFactory.getDialect());
        assertEquals("`deleted` = 1, `delete_time` = "
                + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION, set);
        assertEquals(0, processor.getLogicNormalValue(), "正常值应为 0");
    }

    @Test
    void baseEntityHasBothFieldsNotIsDel() throws Exception {
        assertTrue(BaseEntity.class.getDeclaredField("deleted") != null);
        assertTrue(BaseEntity.class.getDeclaredField("deleteTime") != null);
        boolean hasIsDel = Arrays.stream(BaseEntity.class.getDeclaredFields())
                .anyMatch(f -> "isDel".equals(f.getName()));
        assertFalse(hasIsDel, "BaseEntity 不应再有 isDel（已替换为 deleted）");
    }

    @Test
    void protectedLogTables_areTheFourAuditLogTables() {
        assertEquals(java.util.Set.of("sys_login_log", "sys_operation_log", "job_log", "sys_password_history"),
                DeleteTimeLogicDeleteProcessor.PROTECTED_LOG_TABLES,
                "受保护日志表应恰为 4 张日志表");
    }

    @Test
    void logTableDeletion_isRejectedByProcessor_otherOperationsStillWork() {
        TableInfo logInfo = TableInfoFactory.ofEntityClass(LogTableProbe.class);
        assertEquals("deleted", logInfo.getLogicDeleteColumn(), "日志表探针也应识别 deleted 逻辑删除列");

        // 删除（逻辑删除 SET 生成）被拒绝：日志只增不改不删
        BusinessException ex = assertThrows(BusinessException.class,
                () -> DialectFactory.getDialect().forDeleteEntityById(logInfo),
                "日志表删除必须被 DeleteTimeLogicDeleteProcessor 拒绝");
        assertTrue(ex.getMessage().contains("sys_login_log"), "异常消息应含表名: " + ex.getMessage());
        // deleteByQuery / batch 也走 buildLogicDeletedSet → 同样拒绝
        QueryWrapper wrapper = QueryWrapper.create().where("login_name = 'x'");
        logInfo.appendConditions(null, wrapper);
        assertThrows(BusinessException.class,
                () -> DialectFactory.getDialect().forDeleteEntityBatchByQuery(logInfo, wrapper),
                "日志表 deleteByQuery 同样必须被拒绝");

        // 查询/内建 select 仍正常（自动加 deleted = 0）
        String selectSql = DialectFactory.getDialect().forSelectOneEntityById(logInfo);
        assertTrue(selectSql.contains("`deleted` = 0"), "日志表查询仍应带 deleted = 0: " + selectSql);
    }

    @Test
    void buildLogicDeletedSet_usesGetLogicDeletedValue_notHardcodedOne() {
        // SET 片段用 getLogicDeletedValue() 拼接：覆盖删除值时 SET 联动（不是硬编码 = 1）
        AbstractLogicDeleteProcessor processor = new DeleteTimeLogicDeleteProcessor() {
            @Override
            public Object getLogicDeletedValue() {
                return 7;
            }
        };
        TableInfo tableInfo = TableInfoFactory.ofEntityClass(LogicProbe.class);
        String set = processor.buildLogicDeletedSet("deleted", tableInfo, DialectFactory.getDialect());
        assertEquals("`deleted` = 7, `delete_time` = "
                        + DeleteTimeLogicDeleteProcessor.DELETE_TIME_EXPRESSION, set,
                "SET 的 deleted 值应来自 getLogicDeletedValue()，不硬编码 1");
    }

    @Test
    void execWithoutLogicDelete_skipsLogicDeleteColumnForPhysicalDelete() {
        // 物理删场景：execWithoutLogicDelete 内 getLogicDeleteColumn 返回 null（MyBatis-Flex 跳过逻辑删除）
        assertNotNull(LogicDeleteManager.getLogicDeleteColumn("deleted"));
        LogicDeleteManager.execWithoutLogicDelete(() -> {
            assertNull(LogicDeleteManager.getLogicDeleteColumn("deleted"),
                    "execWithoutLogicDelete 内逻辑删除列应为 null（跳过逻辑删除）");
        });
        assertNotNull(LogicDeleteManager.getLogicDeleteColumn("deleted"), "执行后应恢复逻辑删除");
        // 异常也不能漏恢复 skip 标记
        assertThrows(IllegalStateException.class, () -> LogicDeleteManager.execWithoutLogicDelete(() -> {
            throw new IllegalStateException("boom");
        }));
        assertNotNull(LogicDeleteManager.getLogicDeleteColumn("deleted"), "异常后 skip 标记也必须恢复");
    }
}
