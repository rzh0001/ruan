package com.ruanzh.orm;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 迁移契约（V1__init_full.sql + V2__bot_init.sql + V3__drop_pm_project_base_branch.sql）。
 *
 * <p>纯 SQL 文本断言，不连库；锁定逻辑删除双列（deleted + delete_time）、
 * 唯一键末列 delete_time、支撑索引、无生成列/无 is_del 的最终态，
 * 防止全量脚本被改坏导致 Flyway 启动或逻辑删除语义回归。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class LogicDeleteMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V1 = "V1__init_full.sql";
    private static final String V2 = "V2__bot_init.sql";
    private static final String V3 = "V3__drop_pm_project_base_branch.sql";

    /** V1 中带 deleted + delete_time 的 38 张业务/系统表（QRTZ_* 与 sys_file_upload_log 除外）。 */
    private static final List<String> DELETED_TABLES = List.of(
            "job_info", "job_log",
            "pm_bad_case", "pm_plan", "pm_project", "pm_project_member", "pm_project_member_manage",
            "pm_task", "pm_task_activity", "pm_task_attachment", "pm_task_case", "pm_task_standard",
            "pm_task_state",
            "sys_account", "sys_account_dept", "sys_account_role", "sys_api_key", "sys_app",
            "sys_config", "sys_data_permission", "sys_dept", "sys_dict", "sys_dict_data",
            "sys_file", "sys_file_config", "sys_file_folder", "sys_login_log", "sys_menu",
            "sys_notification", "sys_operation_log", "sys_password_history", "sys_permission",
            "sys_position", "sys_role", "sys_role_menu", "sys_role_permission", "sys_user_file",
            "sys_user_file_share");

    /** 不带 deleted/delete_time 的框架表与无实体日志表（12 张）。 */
    private static final List<String> NO_LOGIC_DELETE_TABLES = List.of(
            "QRTZ_BLOB_TRIGGERS", "QRTZ_CALENDARS", "QRTZ_CRON_TRIGGERS", "QRTZ_FIRED_TRIGGERS",
            "QRTZ_JOB_DETAILS", "QRTZ_LOCKS", "QRTZ_PAUSED_TRIGGER_GRPS", "QRTZ_SCHEDULER_STATE",
            "QRTZ_SIMPLE_TRIGGERS", "QRTZ_SIMPROP_TRIGGERS", "QRTZ_TRIGGERS", "sys_file_upload_log");

    /** 表 -> 唯一键名（除 sys_api_key 外，全部以 delete_time 为末列）。 */
    private static final Map<String, String> UNIQUE_KEYS = new LinkedHashMap<>();

    static {
        UNIQUE_KEYS.put("pm_project", "uk_pm_project_key_dt");
        UNIQUE_KEYS.put("pm_task", "uk_pm_task_project_num_dt");
        UNIQUE_KEYS.put("pm_task_attachment", "uk_pm_att_owner_file_dt");
        UNIQUE_KEYS.put("pm_project_member", "uk_pm_member_dt");
        UNIQUE_KEYS.put("pm_task_state", "uk_pm_task_state_scope_code_dt");
        UNIQUE_KEYS.put("sys_account", "uni_login_name_dt");
        UNIQUE_KEYS.put("sys_account_dept", "uk_account_dept_dt");
        UNIQUE_KEYS.put("sys_account_role", "uk_account_role_dt");
        UNIQUE_KEYS.put("sys_app", "uk_sys_app_code_dt");
        UNIQUE_KEYS.put("sys_config", "uk_config_key_dt");
        UNIQUE_KEYS.put("sys_dept", "uk_dept_code_dt");
        UNIQUE_KEYS.put("sys_dict", "uk_dict_code_dt");
        UNIQUE_KEYS.put("sys_dict_data", "uk_dict_code_value_dt");
        UNIQUE_KEYS.put("sys_menu", "uk_menu_code_dt");
        UNIQUE_KEYS.put("sys_notification", "uk_noti_idempotency");
        UNIQUE_KEYS.put("sys_permission", "uk_permission_code_dt");
        UNIQUE_KEYS.put("sys_position", "uk_position_code_dt");
        UNIQUE_KEYS.put("sys_role", "role_code_dt");
        UNIQUE_KEYS.put("sys_role_menu", "uk_role_menu_dt");
        UNIQUE_KEYS.put("sys_role_permission", "uk_role_permission_dt");
        UNIQUE_KEYS.put("sys_user_file_share", "uk_share_code_dt");
    }

    /** 原唯一索引移除后继续保留的查询/外键支撑索引。 */
    private static final List<String> SUPPORTING_INDEXES = List.of(
            "idx_account_login_name", "idx_config_key", "idx_share_code", "idx_dict_code_dict_value",
            "idx_sar_account_id", "idx_srm_role_id", "idx_srp_role_id", "idx_ad_account");

    @Test
    void migrationDir_containsV1V2AndV3() throws IOException {
        List<String> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(locateRoot().resolve(MIGRATION_DIR))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".sql"))
                    .sorted()
                    .forEach(files::add);
        }
        assertEquals(List.of(V1, V2, V3), files, "Flyway 目录只包含 V1、V2 与 V3 增量迁移");
    }

    @Test
    void v1_allEntityTablesHaveDeletedAndDeleteTime() throws IOException {
        String sql = readMigration(V1);
        assertEquals(38, DELETED_TABLES.size(), "带逻辑删除双列的表应为 38 张");
        for (String table : DELETED_TABLES) {
            String ddl = tableDdl(sql, table);
            assertTrue(ddl.contains("`deleted` tinyint(1)"), table + " 缺少 deleted 列");
            assertTrue(ddl.contains("`delete_time` bigint"), table + " 缺少 delete_time 列");
            assertTrue(ddl.contains("COMMENT '删除标记：0=正常，1=已删除'"), table + " 缺少 deleted 中文 COMMENT");
            assertTrue(ddl.contains("COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'"),
                    table + " 缺少 delete_time 中文 COMMENT");
        }
    }

    @Test
    void v1_frameworkTablesDoNotHaveLogicDeleteColumns() throws IOException {
        String sql = readMigration(V1);
        for (String table : NO_LOGIC_DELETE_TABLES) {
            String ddl = tableDdl(sql, table);
            assertFalse(ddl.contains("`deleted`"), table + " 不应有 deleted 列");
            assertFalse(ddl.contains("`delete_time`"), table + " 不应有 delete_time 列");
        }
    }

    @Test
    void v1_uniqueKeysEndWithDeleteTime_exceptApiKeyKeyNeverReused() throws IOException {
        String sql = readMigration(V1);
        assertEquals(21, UNIQUE_KEYS.size(), "带业务唯一键且含 delete_time 的表应为 21 张");
        for (Map.Entry<String, String> entry : UNIQUE_KEYS.entrySet()) {
            String table = entry.getKey();
            String keyName = entry.getValue();
            String ddl = tableDdl(sql, table);
            Matcher matcher = Pattern.compile("UNIQUE KEY `" + Pattern.quote(keyName) + "` \\(([^)]*)\\)").matcher(ddl);
            assertTrue(matcher.find(), table + " 缺少唯一键: " + keyName);
            assertTrue(matcher.group(1).trim().endsWith("`delete_time`"),
                    table + " 唯一键 " + keyName + " 必须以 delete_time 结尾: " + matcher.group(1));
        }
        String apiKeyDdl = tableDdl(sql, "sys_api_key");
        assertTrue(apiKeyDdl.contains("UNIQUE KEY `uk_sys_api_key_key` (`key`)"),
                "sys_api_key.key 唯一键永不复用，不含 delete_time");
        for (String oldUnique : List.of("UNIQUE KEY `uni_login_name`", "UNIQUE KEY `role_code`",
                "UNIQUE KEY `uk_menu_code`", "UNIQUE KEY `uk_permission_code`", "UNIQUE KEY `uk_dept_code`",
                "UNIQUE KEY `uk_dict_code`", "UNIQUE KEY `uk_dict_code_value`", "UNIQUE KEY `uk_config_key`",
                "UNIQUE KEY `uk_position_code`", "UNIQUE KEY `uk_share_code`", "UNIQUE KEY `uk_account_role`",
                "UNIQUE KEY `uk_role_menu`", "UNIQUE KEY `uk_role_permission`", "UNIQUE KEY `uk_account_dept`")) {
            assertFalse(sql.contains(oldUnique), "旧唯一索引不得残留: " + oldUnique);
        }
    }

    @Test
    void v1_supportingIndexesExistForQueryAndForeignKeys() throws IOException {
        String sql = readMigration(V1);
        for (String index : SUPPORTING_INDEXES) {
            assertTrue(sql.contains("KEY `" + index + "`"), "缺少支撑索引: " + index);
        }
    }

    @Test
    void v1_hasNoGeneratedColumnsOrIsDel() throws IOException {
        String sql = readMigration(V1);
        assertFalse(sql.contains("is_del"), "不得保留旧 is_del 字段");
        assertFalse(sql.contains("GENERATED ALWAYS AS"), "不得使用生成列");
        assertFalse(sql.contains("_uk "), "不得使用 *_uk 生成列");
        assertFalse(sql.contains("_alive"), "不得使用 *_alive 唯一索引");
    }

    @Test
    void migrations_quoteCountAndParenthesesAreBalanced() throws IOException {
        for (String file : List.of(V1, V2, V3)) {
            String stripped = stripComments(readMigration(file));
            assertTrue(stripped.chars().filter(c -> c == '\'').count() % 2 == 0,
                    file + " 单引号必须成对配平（SQL 字符串含 '' 转义）");
            long open = stripped.chars().filter(c -> c == '(').count();
            long close = stripped.chars().filter(c -> c == ')').count();
            assertEquals(open, close, file + " 括号必须配平");
        }
    }

    private static String tableDdl(String sql, String table) {
        Pattern pattern = Pattern.compile(
                "CREATE TABLE `" + Pattern.quote(table) + "` \\(([\\s\\S]*?)\\) ENGINE=");
        Matcher matcher = pattern.matcher(sql);
        assertTrue(matcher.find(), "缺少建表语句: " + table);
        return matcher.group(1);
    }

    private static String readMigration(String file) throws IOException {
        return Files.readString(locateRoot().resolve(MIGRATION_DIR).resolve(file), StandardCharsets.UTF_8);
    }

    private static String stripComments(String sql) {
        String withoutBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return withoutBlock.replaceAll("(?m)^\\s*--[^\\r\\n]*", " ");
    }

    private static Path locateRoot() {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("ruan-commons"))
                    && Files.isRegularFile(dir.resolve("pom.xml"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未定位到仓库根目录");
    }
}
