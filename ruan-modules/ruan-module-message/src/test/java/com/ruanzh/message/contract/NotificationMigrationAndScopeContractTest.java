package com.ruanzh.message.contract;

import com.ruanzh.orm.MyBatisFlexConfiguration;
import com.ruanzh.orm.RuanDataPermissionDialect;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 全量迁移中的通知表结构与 owner-scope 注册契约。
 */
class NotificationMigrationAndScopeContractTest {

    private static Path findRepoRoot() {
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve("ruan-starter/src/main/resources/db/migration/V1__init_full.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("找不到仓库根目录的 V1__init_full.sql");
    }

    @Test
    void v1CreatesNotificationTableAndRequiredIndexesWithoutPermissionSeeds() throws Exception {
        String sql = Files.readString(findRepoRoot()
                .resolve("ruan-starter/src/main/resources/db/migration/V1__init_full.sql"));
        assertTrue(sql.contains("CREATE TABLE `sys_notification`"));
        assertTrue(sql.contains("`id` binary(16) NOT NULL"));
        assertTrue(sql.contains("`recipient_id` binary(16) NOT NULL"));
        assertTrue(sql.contains("uk_noti_idempotency"));
        assertTrue(sql.contains("(`recipient_id`,`event_key`,`delete_time`)"));
        assertTrue(sql.contains("idx_noti_recipient_created"));
        assertTrue(sql.contains("(`recipient_id`,`read_status`,`created` DESC,`delete_time`)"));
        assertTrue(sql.contains("deleted") && sql.contains("delete_time") && sql.contains("version"));
        assertTrue(sql.contains("`payload_json` json"));
        assertFalse(sql.contains("sys:notification"), "通知表不引入额外权限码种子");
    }

    @Test
    void myBatisFlexConfigurationRegistersOwnerScopeAndNotDeptScope() throws Exception {
        new MyBatisFlexConfiguration();
        RuanDataPermissionDialect dialect = new RuanDataPermissionDialect();

        var field = RuanDataPermissionDialect.class.getDeclaredField("OWNER_SCOPED_TABLES");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, String> owners = (java.util.Map<String, String>) field.get(dialect);
        assertEquals("recipient_id", owners.get("sys_notification"));

        var deptField = RuanDataPermissionDialect.class.getDeclaredField("DEPT_SCOPED_TABLES");
        deptField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, String> depts = (java.util.Map<String, String>) deptField.get(dialect);
        assertFalse(depts.containsKey("sys_notification"), "个人通知不注册部门维度");
    }
}
