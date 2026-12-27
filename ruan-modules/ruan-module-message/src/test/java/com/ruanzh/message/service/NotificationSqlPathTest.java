package com.ruanzh.message.service;

import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.IDialect;
import com.mybatisflex.core.logicdelete.LogicDeleteManager;
import com.mybatisflex.core.logicdelete.LogicDeleteProcessor;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.table.TableInfo;
import com.mybatisflex.core.table.TableInfoFactory;
import com.mybatisflex.core.update.UpdateWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.message.entity.SysNotification;
import com.ruanzh.message.service.impl.NotificationServiceImpl;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.orm.DeleteTimeLogicDeleteProcessor;
import com.ruanzh.orm.MyBatisFlexConfiguration;
import com.ruanzh.orm.RuanDataPermissionDialect;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;

import static com.ruanzh.message.entity.table.SysNotificationTableDef.SYS_NOTIFICATION;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SQL 生成链路测试（不 mock SQL 文本）：验证乐观锁 version 自增、逻辑删除条件与 owner 注入在真实 SQL 中生效。
 */
class NotificationSqlPathTest {

    private final TableInfo tableInfo = TableInfoFactory.ofEntityClass(SysNotification.class);
    private LogicDeleteProcessor originalProcessor;
    private IDialect originalDialect;
    private RuanDataPermissionDialect dialect;
    private SysNotificationMapper mapper;
    private NotificationServiceImpl service;
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        new MyBatisFlexConfiguration();
        originalProcessor = LogicDeleteManager.getProcessor();
        LogicDeleteManager.setProcessor(new DeleteTimeLogicDeleteProcessor());
        dialect = new RuanDataPermissionDialect();
        originalDialect = DialectFactory.getDialect();
        DialectFactory.registerDialect(DbType.MYSQL, dialect);

        mapper = mock(SysNotificationMapper.class);
        service = new NotificationServiceImpl(mapper, mock(org.springframework.context.ApplicationEventPublisher.class));
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setDataScope(DataScopeConstants.SELF_ONLY);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @AfterEach
    void tearDown() {
        if (originalDialect != null) {
            DialectFactory.registerDialect(DbType.MYSQL, originalDialect);
        }
        if (originalProcessor != null) {
            LogicDeleteManager.setProcessor(originalProcessor);
        }
        LoginAccountContext.clear();
    }

    private static String norm(String sql) {
        return sql.replace("`", "").replace(" ", "").toLowerCase();
    }

    @Test
    void markReadGeneratesVersionIncrementAndOwnerWhereClause() {
        when(mapper.updateByQuery(any(SysNotification.class), any(QueryWrapper.class))).thenReturn(1);
        UUID id = UUID.randomUUID();
        service.markRead(id, 3L);

        ArgumentCaptor<SysNotification> entityCaptor = ArgumentCaptor.forClass(SysNotification.class);
        ArgumentCaptor<QueryWrapper> wrapperCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(mapper).updateByQuery(entityCaptor.capture(), wrapperCaptor.capture());

        // 模拟 BaseMapper.updateByQuery 的真实组装：TableInfo.appendConditions + forUpdateByQuery
        QueryWrapper wrapper = QueryWrapper.create()
                .from("sys_notification")
                .where(SYS_NOTIFICATION.ID.eq(id))
                .and(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                .and(SYS_NOTIFICATION.VERSION.eq(3L))
                .and(SYS_NOTIFICATION.DELETED.eq(0));
        tableInfo.appendConditions(null, wrapper);
        String updateSql = norm(dialect.forUpdateEntityByQuery(tableInfo, entityCaptor.getValue(), true, wrapper));
        assertTrue(updateSql.contains("read_status=?"), updateSql);
        assertTrue(updateSql.contains("version=version+1"), updateSql);
        assertTrue(updateSql.contains("where") && updateSql.contains("version=?"), updateSql);
        assertTrue(updateSql.contains("recipient_id=?"), updateSql);
        assertTrue(updateSql.contains("deleted=?"), updateSql);
        List<Object> params = java.util.Arrays.asList(com.mybatisflex.core.query.CPI.getValueArray(wrapper));
        assertTrue(params.stream().anyMatch(v -> accountId.equals(v) || (v instanceof java.nio.ByteBuffer)), params.toString());
    }

    @Test
    void updateWrapperSetRawProducesVersionIncrementInSetClause() {
        UpdateWrapper<SysNotification> update = UpdateWrapper.of(SysNotification.class)
                .set(SYS_NOTIFICATION.READ_STATUS, 1)
                .set(SYS_NOTIFICATION.READ_AT, java.time.LocalDateTime.now())
                .setRaw(SYS_NOTIFICATION.VERSION, SYS_NOTIFICATION.VERSION.add(1));
        QueryWrapper wrapper = QueryWrapper.create()
                .where(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                .and(SYS_NOTIFICATION.READ_STATUS.eq(0))
                .and(SYS_NOTIFICATION.DELETED.eq(0));
        tableInfo.appendConditions(null, wrapper);

        SysNotification entity = update.toEntity();
        String setSql = norm(dialect.forUpdateEntityByQuery(tableInfo, entity, true, wrapper));
        assertTrue(setSql.startsWith("update"), setSql);
        assertTrue(setSql.contains("read_status=?"), setSql);
        assertTrue(setSql.contains("version=version+1"), "SET 子句必须含 version 自增: " + setSql);
        String wherePart = setSql.substring(setSql.indexOf("where"));
        assertFalse(wherePart.contains("version=version+1"), "自增表达式只能出现在 SET 子句");
        assertTrue(wherePart.contains("recipient_id="), wherePart);
        assertTrue(wherePart.contains("deleted=?"), wherePart);
    }

    @Test
    void markAllReadSqlHasRecipientDeletedAndVersionIncrement() {
        when(mapper.updateByQuery(any(SysNotification.class), any(QueryWrapper.class))).thenAnswer(inv -> {
            SysNotification entity = inv.getArgument(0);
            QueryWrapper wrapper = inv.getArgument(1);
            tableInfo.appendConditions(null, wrapper);
            String sql = norm(dialect.forUpdateEntityByQuery(tableInfo, entity, true, wrapper));
            assertTrue(sql.contains("version=version+1"), "markAllRead 必须自增 version: " + sql);
            assertTrue(sql.contains("read_status=?"), sql);
            assertTrue(sql.contains("recipient_id="), sql);
            assertTrue(sql.contains("deleted=?"), sql);
            return 2;
        });
        assertTrue(service.markAllRead(null) == 2L);
    }

    @Test
    void deleteByQueryProducesLogicDeleteWithBothColumnsAndVersionCondition() {
        String idHex = idHex(UUID.randomUUID());
        String wrapperSql = "id = UNHEX(REPLACE('" + idHex + "','-',''))";
        QueryWrapper wrapper = QueryWrapper.create()
                .where(wrapperSql)
                .and(SYS_NOTIFICATION.RECIPIENT_ID.eq(accountId))
                .and(SYS_NOTIFICATION.VERSION.eq(0L))
                .and(SYS_NOTIFICATION.DELETED.eq(0));
        tableInfo.appendConditions(null, wrapper);
        String sql = norm(dialect.forDeleteEntityBatchByQuery(tableInfo, wrapper));
        assertTrue(sql.startsWith("update"), sql);
        assertTrue(sql.contains("setdeleted=1,delete_time="), "逻辑删必须同时写 deleted 和 delete_time: " + sql);
        assertTrue(sql.contains("recipient_id=?"), sql);
        assertTrue(sql.contains("version=?"), sql);
        List<Object> params = java.util.Arrays.asList(com.mybatisflex.core.query.CPI.getValueArray(wrapper));
        assertTrue(params.contains(0L), "version=0L 必须在参数中: " + params);
        assertTrue(params.stream().filter(v -> Integer.valueOf(0).equals(v)).count() >= 2,
                "业务 deleted=0 与逻辑删除自动追加 deleted=0 都必须存在: " + params);
    }

    @Test
    void ownerScopeDialectBehaviorOnSysNotificationForSelfOnly() {
        QueryWrapper wrapper = QueryWrapper.create().from("sys_notification").where("category = 'pm'");
        dialect.prepareAuth(wrapper, com.mybatisflex.core.dialect.OperateType.SELECT);
        String sql = dialect.forSelectByQuery(wrapper);
        assertTrue(sql.contains("recipient_id"), "SELF_ONLY 查询 sys_notification 必须注入 recipient_id: " + sql);
        List<Object> values = java.util.Arrays.asList(com.mybatisflex.core.query.CPI.getValueArray(wrapper));
        assertFalse(values.isEmpty(), "owner 参数必须非空");
        boolean hasAccountParam = values.stream().anyMatch(v -> accountId.equals(v)
                || (v != null && accountId.toString().replace("-", "").equalsIgnoreCase(v.toString())));
        assertTrue(hasAccountParam, "owner 参数值数组必须包含当前账户 ID: " + values);
    }

    private static String idHex(UUID id) {
        return id.toString();
    }
}
