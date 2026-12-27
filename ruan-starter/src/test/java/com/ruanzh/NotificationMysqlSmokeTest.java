package com.ruanzh;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.message.dao.SysNotificationMapper;
import com.ruanzh.message.entity.SysNotification;
import com.ruanzh.message.entity.dto.NotificationPublishCommand;
import com.ruanzh.message.entity.dto.NotificationQueryDto;
import com.ruanzh.message.entity.vo.NotificationVO;
import com.ruanzh.message.service.NotificationService;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 通知中心真库集成冒烟（仅在显式指定 {@code -Dnoti.smoke.mysql=true} 且已启动临时隔离容器时运行）。
 * 由 {@code scripts/verify-notification-mysql.sh} 驱动，默认 {@code mvn clean test} 跳过。
 */
@EnabledIfSystemProperty(named = "noti.smoke.mysql", matches = "true")
@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = MainApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:13306/ruan_noti_verify?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=${NOTI_SMOKE_DB_PASSWORD}",
        "spring.data.redis.host=127.0.0.1",
        "spring.data.redis.port=16379",
        "spring.data.redis.password=${NOTI_SMOKE_REDIS_PASSWORD}",
        "spring.quartz.auto-startup=false",
        "app.email.mock-enabled=true"
})
@ActiveProfiles("dev")
class NotificationMysqlSmokeTest {

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private SysNotificationMapper notificationMapper;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private DataSource dataSource;

    private final UUID userA = UUID.randomUUID();
    private final UUID userB = UUID.randomUUID();

    @AfterEach
    void tearDown() {
        LoginAccountContext.clear();
        if ("true".equals(System.getProperty("noti.smoke.keepUiSeed"))) {
            return;
        }
        SystemContext.runAsInternal(() -> notificationMapper.deleteByQuery(
                QueryWrapper.create().where("event_key LIKE 'smoke-%' OR event_key LIKE 'smoke-ui-%'")));
    }

    @Test
    void publishUiSeedForBrowserSmoke() throws Exception {
        if (!"true".equals(System.getProperty("noti.smoke.keepUiSeed"))) {
            return;
        }
        UUID adminId = UUID.fromString("018cc251-f402-796a-8157-4e606a2f3958");
        notificationService.publish(new NotificationPublishCommand(
                List.of(adminId), "pm", "pm.smoke.assigned", "【冒烟】你被指派了任务 PM-101",
                "验证顶栏铃铛跳转 /pm 面板标记已读", "task", null, "/dashboard", null,
                java.util.Map.of("taskKey", "PM-101"), "smoke-ui-pm-1", null));
        notificationService.publish(new NotificationPublishCommand(
                List.of(adminId), "system", "system.smoke.profile", "【冒烟】系统资料已更新",
                "点击后应跳转个人中心并标记已读", null, null, "/system/profile", null,
                null, "smoke-ui-system-1", null));
        notificationService.publish(new NotificationPublishCommand(
                List.of(adminId), "security", "security.smoke.login", "【冒烟】异地登录提醒",
                "这是一条无跳转地址的安全类通知", null, null, null, null,
                null, "smoke-ui-sec-1", null));
        // 另外投给非 admin 账户的通知：admin 调用它的 id 应返回 404
        UUID otherId = UUID.randomUUID();
        notificationService.publish(new NotificationPublishCommand(
                List.of(otherId), "pm", "pm.smoke.other", "【冒烟】他人的私有通知",
                "admin 也不应能读取/操作", null, null, null, null,
                null, "smoke-ui-other-1", null));
        long deadline = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < deadline) {
            long cnt = SystemContext.callAsInternal(() -> notificationMapper.selectListByQuery(
                    QueryWrapper.create().where("event_key LIKE 'smoke-ui-%'")).size());
            if (cnt >= 4) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("UI 种子通知异步落库超时");
    }

    @Test
    void flywayPublishIdempotencyIsolationOptimisticLockAndLogicalDelete() throws Exception {
        String key = "smoke-" + UUID.randomUUID();
        NotificationPublishCommand command = new NotificationPublishCommand(
                List.of(userA, userB), "system", "system.smoke.test", "冒烟通知",
                "平台统一入口验证", "task", null, "/dashboard", null,
                java.util.Map.of("source", "smoke"), key, null);
        TransactionTemplate tt = new TransactionTemplate(transactionManager);
        tt.execute(status -> {
            notificationService.publish(command);
            notificationService.publish(command);
            return null;
        });

        awaitRows(key, 2);
        Thread.sleep(500);
        long totalPhysicalRows = countByKey(key);
        assertEquals(2L, totalPhysicalRows, "两次重复发布 × 2 个接收人应只落 2 条（按 recipient+eventKey 幂等）");

        loginAs(userA, false);
        assertEquals(1L, notificationService.unreadCount("system"));
        Page<NotificationVO> myPage = notificationService.pageMyNotifications(
                new NotificationQueryDto(1, 20, "system", null));
        assertEquals(1L, myPage.getTotalRow());
        NotificationVO mine = myPage.getRecords().get(0);
        assertEquals("/dashboard", mine.targetUrl());

        UUID otherId = SystemContext.callAsInternal(() -> notificationMapper.selectListByQuery(
                        QueryWrapper.create().where("event_key = '" + key + "'"))).stream()
                .filter(n -> !userA.equals(n.getRecipientId()))
                .map(SysNotification::getId).findFirst().orElseThrow();
        BusinessException notFound = assertThrows(BusinessException.class,
                () -> notificationService.markRead(otherId, 0L));
        assertEquals(404, notFound.getCode());

        loginAs(userA, true);
        assertEquals(1L, notificationService.unreadCount("system"), "超管也不能跨账户看到他人未读");
        assertEquals(404, assertThrows(BusinessException.class,
                () -> notificationService.markRead(otherId, 0L)).getCode());

        loginAs(userA, false);
        notificationService.markRead(mine.id(), mine.version());
        assertEquals(0L, notificationService.unreadCount("system"));
        SysNotification afterRead = selectPhysicalById(mine.id());
        assertEquals(Long.valueOf(mine.version() + 1), afterRead.getVersion(), "标记已读后乐观锁版本号应精确 +1");
        assertEquals(1, afterRead.getReadStatus());
        assertEquals(409, assertThrows(BusinessException.class,
                () -> notificationService.markRead(mine.id(), mine.version())).getCode());

        notificationService.deleteMyNotification(mine.id(), afterRead.getVersion());
        SysNotification deletedRow = selectPhysicalById(mine.id());
        assertNotNull(deletedRow, "物理行必须仍然存在（逻辑删除）");
        assertEquals(1, deletedRow.getDeleted());
        assertTrue(deletedRow.getDeleteTime() > 0L, "逻辑删除后 delete_time 必须写入非零时间戳");
        assertThrows(BusinessException.class, () -> notificationService.deleteMyNotification(mine.id(), 99L));

        notificationService.publish(command);
        awaitUnreadBackForA(key, 1);
        loginAs(userA, false);
        assertEquals(1L, notificationService.unreadCount("system"), "删除后同 eventKey 可重新投递给本人");
    }

    private void loginAs(UUID id, boolean superAdmin) {
        LoginAccount a = new LoginAccount();
        a.setId(id);
        a.setSuperAdmin(superAdmin);
        a.setDataScope(superAdmin ? 1 : 4);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, a));
    }

    private long countByKey(String key) {
        return SystemContext.callAsInternal(() -> (long) notificationMapper.selectListByQuery(
                QueryWrapper.create().where("event_key = '" + key + "'")).size());
    }

    private void awaitRows(String key, long expected) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (countByKey(key) >= expected) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("等待异步通知落库超时: key=" + key);
    }

    private void awaitUnreadBackForA(String key, long expected) throws Exception {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            UUID current = notificationService.unreadCount("system") == expected ? null : userA;
            if (current == null) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("等待删除后重新投递落库超时: key=" + key);
    }

    private SysNotification selectPhysicalById(UUID id) throws Exception {
        String sql = "SELECT version, deleted, delete_time, read_status FROM sys_notification "
                + "WHERE id = UNHEX(REPLACE(?, '-', ''))";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                SysNotification row = new SysNotification();
                row.setVersion(rs.getLong("version"));
                row.setDeleted(rs.getInt("deleted"));
                row.setDeleteTime(rs.getLong("delete_time"));
                row.setReadStatus(rs.getInt("read_status"));
                return row;
            }
        }
    }
}
