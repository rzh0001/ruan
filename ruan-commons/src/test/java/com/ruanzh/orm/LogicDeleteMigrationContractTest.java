package com.ruanzh.orm;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 逻辑删除迁移契约（V23 加 deleted + delete_time 列 / V24 唯一键改为 (业务key..., delete_time)）：
 * 纯 SQL 文本断言，不连库；确认列覆盖表清单、唯一键覆盖、无生成列、幂等写法与语法配平，
 * 防止改坏迁移导致 Flyway 启动失败。
 *
 * @author ruanzh
 * @since 1.0
 */
class LogicDeleteMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V23 = "V23__add_logic_delete_column.sql";
    private static final String V24 = "V24__logic_delete_unique_keys.sql";

    /** V25：新增全局认证基建表 sys_api_key（随建表自带 deleted + delete_time，第 25 张）。 */
    private static final String V25 = "V25__api_key_auth.sql";

    /** V23 应追加 deleted + delete_time 的 24 张 @Table 实体表（含 4 日志表；QRTZ_*、无实体的 sys_file_upload_log、已废弃 dev_* 不在内）。 */
    private static final List<String> DELETED_TABLES = List.of(
            "sys_account", "sys_role", "sys_menu", "sys_permission", "sys_dept",
            "sys_position", "sys_dict", "sys_dict_data", "sys_config", "job_info",
            "sys_file_config", "sys_file", "sys_file_folder", "sys_user_file",
            "sys_user_file_share", "sys_account_role", "sys_role_menu",
            "sys_role_permission", "sys_account_dept", "sys_data_permission",
            "sys_login_log", "sys_operation_log", "job_log", "sys_password_history");

    /** V23 中 4 张日志表：BaseEntity 统一带 deleted+delete_time，日志表恒 0、不提供删除功能。 */
    private static final List<String> LOG_TABLES = List.of(
            "sys_login_log", "sys_operation_log", "job_log", "sys_password_history");

    /** V24 应改造唯一键（改为 (业务key..., delete_time)）的 14 张带业务唯一键的表。 */
    private static final List<String> UNIQUE_KEY_TABLES = List.of(
            "sys_account", "sys_role", "sys_menu", "sys_permission", "sys_dept",
            "sys_dict", "sys_dict_data", "sys_config", "sys_position",
            "sys_user_file_share", "sys_account_role", "sys_role_menu",
            "sys_role_permission", "sys_account_dept");

    /** 原唯一索引/约束名（V24 应 DROP 它、并用 旧名_dt 新唯一索引承接）。 */
    private static final List<String> OLD_UNIQUE_INDEXES = List.of(
            "uni_login_name", "role_code", "uk_menu_code", "uk_permission_code",
            "uk_dept_code", "uk_dict_code", "uk_dict_code_value", "uk_config_key",
            "uk_position_code", "uk_share_code", "uk_account_role", "uk_role_menu",
            "uk_role_permission", "uk_account_dept");

    /** 表 -> 原唯一索引名（唯一键改造三分支断言用）。 */
    private static final Map<String, String> OLD_UNIQUE_INDEX_MAP = Map.ofEntries(
            Map.entry("sys_account", "uni_login_name"),
            Map.entry("sys_role", "role_code"),
            Map.entry("sys_menu", "uk_menu_code"),
            Map.entry("sys_permission", "uk_permission_code"),
            Map.entry("sys_dept", "uk_dept_code"),
            Map.entry("sys_position", "uk_position_code"),
            Map.entry("sys_dict", "uk_dict_code"),
            Map.entry("sys_dict_data", "uk_dict_code_value"),
            Map.entry("sys_config", "uk_config_key"),
            Map.entry("sys_user_file_share", "uk_share_code"),
            Map.entry("sys_account_role", "uk_account_role"),
            Map.entry("sys_role_menu", "uk_role_menu"),
            Map.entry("sys_role_permission", "uk_role_permission"),
            Map.entry("sys_account_dept", "uk_account_dept"));

    /** 表 -> 业务唯一键列（不含 delete_time）。 */
    private static final Map<String, String> UNIQUE_KEY_COLUMNS = Map.ofEntries(
            Map.entry("sys_account", "login_name"),
            Map.entry("sys_role", "role_code"),
            Map.entry("sys_menu", "menu_code"),
            Map.entry("sys_permission", "permission_code"),
            Map.entry("sys_dept", "dept_code"),
            Map.entry("sys_position", "position_code"),
            Map.entry("sys_dict", "dict_code"),
            Map.entry("sys_dict_data", "dict_code, dict_value"),
            Map.entry("sys_config", "config_key"),
            Map.entry("sys_user_file_share", "share_code"),
            Map.entry("sys_account_role", "account_id, role_id"),
            Map.entry("sys_role_menu", "role_id, menu_id"),
            Map.entry("sys_role_permission", "role_id, permission_id"),
            Map.entry("sys_account_dept", "account_id, dept_id"));

    @Test
    void v23_addsDeletedAndDeleteTimeToAllTables() throws IOException {
        String sql = readMigration(V23);
        for (String table : DELETED_TABLES) {
            assertTrue(sql.contains("TABLE_NAME = '" + table + "'"), "V23 缺少表: " + table);
            assertTrue(sql.contains("'ALTER TABLE " + table + " ADD COLUMN deleted "),
                    "V23 缺少 ALTER TABLE ... ADD COLUMN deleted: " + table);
            assertTrue(sql.contains("'ALTER TABLE " + table + " ADD COLUMN delete_time "),
                    "V23 缺少 ALTER TABLE ... ADD COLUMN delete_time: " + table);
            // delete_time 是普通列（不参与逻辑删除），注释/说明有中文
            assertTrue(sql.contains("COMMENT ''删除标记：0=正常，1=已删除''"), "缺少 deleted 中文 COMMENT");
            assertTrue(sql.contains("COMMENT ''删除时间戳："), "缺少 delete_time 中文 COMMENT");
        }
        // 日志表（4 张）必须先于/一并加两列（BaseEntity 统一带 deleted+deleteTime）
        for (String logTable : LOG_TABLES) {
            assertTrue(sql.contains("'ALTER TABLE " + logTable + " ADD COLUMN deleted "),
                    "V23 缺少日志表 deleted 列: " + logTable);
            assertTrue(sql.contains("'ALTER TABLE " + logTable + " ADD COLUMN delete_time "),
                    "V23 缺少日志表 delete_time 列: " + logTable);
        }
        // 无实体/框架表不得加列
        for (String excluded : List.of("sys_file_upload_log", "QRTZ_")) {
            assertFalse(sql.contains("TABLE_NAME = '" + excluded + "'")
                            || sql.contains("ALTER TABLE " + excluded + " ADD COLUMN deleted"),
                    "V23 不应为无实体/框架表加列: " + excluded);
        }
        // 不再有 is_del 列
        assertFalse(sql.contains("is_del"), "V23 不应再有 is_del 列（已改双字段 deleted/delete_time）: " + sql);
    }

    @Test
    void v23_everyAlterIsGuardedIdempotentPreparedStatement() throws IOException {
        String sql = stripLineComments(readMigration(V23));
        assertNoBareDdl(sql, "V23");
        int deletedGuards = countOccurrences(sql, "COLUMN_NAME = 'deleted'");
        int deleteTimeGuards = countOccurrences(sql, "COLUMN_NAME = 'delete_time'");
        int alters = countOccurrences(sql, "'ALTER TABLE ");
        int prepares = countOccurrences(sql, "PREPARE ruan_v23_stmt FROM @ruan_v23_sql;");
        int executes = countOccurrences(sql, "EXECUTE ruan_v23_stmt;");
        int deallocs = countOccurrences(sql, "DEALLOCATE PREPARE ruan_v23_stmt;");
        assertEquals(DELETED_TABLES.size(), deletedGuards, "每张表都要有 deleted 存在性判断");
        assertEquals(DELETED_TABLES.size(), deleteTimeGuards, "每张表都要有 delete_time 存在性判断");
        assertEquals(DELETED_TABLES.size() * 2, alters, "deleted + delete_time 各一条 ALTER");
        assertEquals(alters, prepares, "每个 ALTER 都必须走 PREPARE");
        assertEquals(alters, executes, "每个 PREPARE 都必须 EXECUTE");
        assertEquals(alters, deallocs, "每个 PREPARE 都必须 DEALLOCATE");
        assertTrue(sql.contains("TABLE_SCHEMA = DATABASE()"), "必须按当前库判断列是否存在");
    }

    @Test
    void v24_dropsOldUniqueAndCreatesNewUniqueWithDeleteTime() throws IOException {
        String sql = readMigration(V24);
        for (String table : UNIQUE_KEY_TABLES) {
            assertTrue(sql.contains("TABLE_NAME = '" + table + "'"), "V24 缺少唯一键改造表: " + table);
        }
        for (String oldIndex : OLD_UNIQUE_INDEXES) {
            assertTrue(sql.contains("DROP INDEX " + oldIndex), "V24 缺少 DROP INDEX " + oldIndex);
            assertTrue(sql.contains("ADD UNIQUE INDEX " + oldIndex + "_dt ("),
                    "V24 缺少新唯一索引 " + oldIndex + "_dt: " + oldIndex);
        }
        // 新唯一索引 = 业务key + delete_time（各表列清单）
        assertTrue(sql.contains("ADD UNIQUE INDEX uni_login_name_dt (login_name, delete_time)"),
                "sys_account 新唯一键应含 delete_time");
        assertTrue(sql.contains("ADD UNIQUE INDEX role_code_dt (role_code, delete_time)"),
                "sys_role 新唯一键应含 delete_time");
        assertTrue(sql.contains("ADD UNIQUE INDEX uk_dict_code_value_dt (dict_code, dict_value, delete_time)"),
                "sys_dict_data 复合唯一键应含两业务列 + delete_time");
        assertTrue(sql.contains("ADD UNIQUE INDEX uk_account_role_dt (account_id, role_id, delete_time)"),
                "sys_account_role 复合唯一键应含两业务列 + delete_time");
        assertTrue(sql.contains("ADD UNIQUE INDEX uk_role_menu_dt (role_id, menu_id, delete_time)"),
                "sys_role_menu 复合唯一键应含两业务列 + delete_time");
        assertTrue(sql.contains("ADD UNIQUE INDEX uk_role_permission_dt (role_id, permission_id, delete_time)"),
                "sys_role_permission 复合唯一键应含两业务列 + delete_time");
        assertTrue(sql.contains("ADD UNIQUE INDEX uk_account_dept_dt (account_id, dept_id, delete_time)"),
                "sys_account_dept 复合唯一键应含两业务列 + delete_time");
    }

    @Test
    void v24_noGeneratedColumnsAnymore() throws IOException {
        String sql = readMigration(V24);
        assertFalse(sql.contains("GENERATED ALWAYS AS"), "V24 不应再有生成列（方案已废弃）: " + sql);
        assertFalse(sql.contains("_uk "), "V24 不应再有 *_uk 生成列: " + sql);
        assertFalse(sql.contains("_alive"), "V24 不应再有 *_alive 唯一索引: " + sql);
        assertFalse(sql.contains("STORED"), "V24 不应再有 STORED 生成列: " + sql);
        assertFalse(sql.contains("VIRTUAL"), "V24 不应再有 VIRTUAL 生成列: " + sql);
        assertFalse(sql.contains("is_del"), "V24 不应引用 is_del: " + sql);
    }

    @Test
    void v24_addsSupportingIndexesForDroppedUniqueKeysAndForeignKeys() throws IOException {
        String sql = readMigration(V24);
        // 外键依赖索引（必须在 DROP 原 uk_* 前存在，否则 InnoDB 报 1035）
        for (String fkIndex : List.of("idx_sar_account_id", "idx_srm_role_id",
                "idx_srp_role_id", "idx_ad_account")) {
            assertTrue(sql.contains("INDEX_NAME = '" + fkIndex + "'"), "缺少外键支持索引判断: " + fkIndex);
            assertTrue(sql.contains("CREATE INDEX " + fkIndex + " ON "), "缺少外键支持索引创建: " + fkIndex);
        }
        // 原唯一索引移除后，按原业务键查询的普通索引
        for (String queryIndex : List.of("idx_account_login_name", "idx_config_key",
                "idx_share_code", "idx_dict_code_dict_value")) {
            assertTrue(sql.contains("INDEX_NAME = '" + queryIndex + "'"), "缺少查询支持索引判断: " + queryIndex);
            assertTrue(sql.contains("CREATE INDEX " + queryIndex + " ON "), "缺少查询支持索引创建: " + queryIndex);
        }
        // 外键支持索引必须先于 DROP 原唯一索引出现
        assertTrue(sql.indexOf("CREATE INDEX idx_srm_role_id") < sql.indexOf("DROP INDEX uk_role_menu"),
                "idx_srm_role_id 必须先于 DROP INDEX uk_role_menu 创建");
        assertTrue(sql.indexOf("CREATE INDEX idx_sar_account_id") < sql.indexOf("DROP INDEX uk_account_role"),
                "idx_sar_account_id 必须先于 DROP INDEX uk_account_role 创建");
        assertTrue(sql.indexOf("CREATE INDEX idx_srp_role_id") < sql.indexOf("DROP INDEX uk_role_permission"),
                "idx_srp_role_id 必须先于 DROP INDEX uk_role_permission 创建");
        assertTrue(sql.indexOf("CREATE INDEX idx_ad_account") < sql.indexOf("DROP INDEX uk_account_dept"),
                "idx_ad_account 必须先于 DROP INDEX uk_account_dept 创建");
    }

    @Test
    void v24_everyBlockIsGuardedPreparedStatement() throws IOException {
        String sql = stripLineComments(readMigration(V24));
        assertNoBareDdl(sql, "V24");
        int prepares = countOccurrences(sql, "PREPARE ruan_v24_stmt FROM @ruan_v24_sql;");
        int executes = countOccurrences(sql, "EXECUTE ruan_v24_stmt;");
        int deallocs = countOccurrences(sql, "DEALLOCATE PREPARE ruan_v24_stmt;");
        assertTrue(prepares > 0, "V24 必须走 PREPARE 幂等写法");
        assertEquals(prepares, executes, "每个 PREPARE 都必须 EXECUTE");
        assertEquals(prepares, deallocs, "每个 PREPARE 都必须 DEALLOCATE");
        // 每个 PREPARE 至少一个 information_schema 存在性判断；唯一键块为三分支（额外一层 EXISTS 判新索引），
        // 故 guards >= prepares，且 guards 必须覆盖全部块
        int guards = countOccurrences(sql, "EXISTS (SELECT 1 FROM information_schema.");
        assertTrue(guards >= prepares, "每个 PREPARE 都必须有 information_schema 存在性判断: " + guards + " < " + prepares);
    }

    @Test
    void v24_uniqueKeyBlocks_haveThreeBranchIdempotency_noSilentSkip() throws IOException {
        String sql = readMigration(V24);
        // 每张唯一键表：旧索引存在 -> DROP+ADD；旧不存在且新存在 -> SELECT 1；都不存在 -> 只 ADD 新索引
        // 避免「旧索引被人工删掉但新索引不存在」时静默跳过、表无唯一约束。
        for (String table : UNIQUE_KEY_TABLES) {
            String old = OLD_UNIQUE_INDEX_MAP.get(table);
            String fresh = old + "_dt";
            String cols = UNIQUE_KEY_COLUMNS.get(table);

            // 该表唯一键改造块注释开始（与支撑索引块区分：注释以 "-- <table>：<old>(" 开头）
            String commentMarker = "-- " + table + "：" + old + "(";
            int blockStart = sql.indexOf(commentMarker);
            assertTrue(blockStart >= 0, "缺少 " + table + " 唯一键改造块: " + commentMarker);
            int blockEnd = sql.indexOf("DEALLOCATE PREPARE ruan_v24_stmt;", blockStart);
            assertTrue(blockEnd > blockStart, table + " 唯一键块不完整");
            String block = sql.substring(blockStart, blockEnd);

            // 分支 1：旧索引存在 -> DROP 旧 + ADD 新（新唯一索引含业务列 + delete_time）
            assertTrue(block.contains("INDEX_NAME = '" + old + "'"), table + " 缺少旧索引存在性判断");
            assertTrue(block.contains("'ALTER TABLE " + table + " DROP INDEX " + old
                            + ", ADD UNIQUE INDEX " + fresh + " (" + cols + ", delete_time)'"),
                    table + " 缺少 旧存在时 DROP+ADD 分支");
            // 分支 2/3：嵌套 IF 判新索引存在性；存在 -> SELECT 1；不存在 -> 只 ADD 新索引
            assertTrue(block.contains("INDEX_NAME = '" + fresh + "'"), table + " 缺少新索引存在性判断");
            assertTrue(block.contains("'SELECT 1'"), table + " 缺少新已存在跳过分支");
            assertTrue(block.contains("'ALTER TABLE " + table + " ADD UNIQUE INDEX " + fresh
                            + " (" + cols + ", delete_time)'"),
                    table + " 缺少「旧、新都不存在 → 只 ADD 新索引」兜底分支");
            // 确认分支 2/3 是嵌套 IF（不是同一层 IF 把 ADD 忽略）
            assertTrue(block.contains("IF("), table + " 缺少嵌套 IF 三分支结构");
            // 旧存在分支必须同时 DROP（不能只 ADD 新而留着旧唯一索引）
            assertTrue(block.contains("DROP INDEX " + old), table + " 旧存在分支必须 DROP 旧索引");
        }
    }

    @Test
    void v25_addsDeletedAndDeleteTimeToSysApiKey_final25Tables() throws IOException {
        String sql = readMigration(V25);
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS sys_api_key"), "V25 幂等建表 sys_api_key");
        assertTrue(sql.contains("deleted     TINYINT(1)   NOT NULL DEFAULT 0"), "V25 sys_api_key 带 deleted 列");
        assertTrue(sql.contains("delete_time BIGINT       NOT NULL DEFAULT 0"), "V25 sys_api_key 带 delete_time 列");
        assertTrue(sql.contains("COMMENT '删除标记：0=正常，1=已删除'"),
                "sys_api_key.deleted 中文 COMMENT（建表内联，V25 建表语句不转义）");
        assertTrue(sql.contains("COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'"),
                "sys_api_key.delete_time 中文 COMMENT");
        assertTrue(sql.contains("UNIQUE KEY uk_sys_api_key_key (`key`)"), "key 唯一键永不复用（不含 delete_time）");
        // 全库最终带 deleted + delete_time 的 @Table 实体表 = V23 的 24 张 + V25 的 sys_api_key = 25 张
        List<String> all = new ArrayList<>(DELETED_TABLES);
        all.add("sys_api_key");
        assertEquals(25, all.size(), "全库带 deleted+delete_time 的 @Table 实体表为 25 张");
        assertEquals(24, DELETED_TABLES.size(), "V23 依旧 24 张（历史事实）");
    }

    @Test
    void migrations_quoteCountAndParenthesesAreBalanced() throws IOException {
        for (String file : List.of(V23, V24)) {
            String raw = readMigration(file);
            String stripped = stripLineComments(raw);
            assertTrue(stripped.chars().filter(c -> c == '\'').count() % 2 == 0,
                    file + " 单引号必须成对配平（SQL 字符串含 '' 转义）");
            long open = stripped.chars().filter(c -> c == '(').count();
            long close = stripped.chars().filter(c -> c == ')').count();
            assertEquals(open, close, file + " 括号必须配平");
        }
    }

    /** 不允许裸 DDL（除注释外的行首 CREATE INDEX / ALTER TABLE），必须包在 IF 的 SQL 字符串里。 */
    private static void assertNoBareDdl(String strippedSql, String file) {
        for (String line : strippedSql.split("\\R")) {
            String trimmed = line.trim().toUpperCase();
            assertFalse(trimmed.startsWith("CREATE INDEX"), file + " 不得含裸 CREATE INDEX: " + line);
            assertFalse(trimmed.startsWith("ALTER TABLE"), file + " 不得含裸 ALTER TABLE: " + line);
            assertFalse(trimmed.startsWith("CREATE UNIQUE INDEX"), file + " 不得含裸 CREATE UNIQUE INDEX: " + line);
        }
    }

    private static String readMigration(String file) throws IOException {
        Path root = locateRoot();
        return Files.readString(root.resolve(MIGRATION_DIR).resolve(file), StandardCharsets.UTF_8);
    }

    private static String stripLineComments(String sql) {
        List<String> kept = new ArrayList<>();
        for (String line : sql.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                kept.add(line);
            }
        }
        return String.join("\n", kept);
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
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
