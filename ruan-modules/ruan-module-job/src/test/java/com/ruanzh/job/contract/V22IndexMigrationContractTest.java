package com.ruanzh.job.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 日志类大表查询索引全量迁移契约：解析 V1__init_full.sql，确认历史 V21/V22 的查询索引
 * 已合并进终态建表语句且无重复。
 */
class V22IndexMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V1 = "V1__init_full.sql";
    private static final String V2 = "V2__bot_init.sql";
    private static final String V3 = "V3__drop_pm_project_base_branch.sql";

    @Test
    void v1_definesExpectedIndexesOnActualQueryColumns() throws IOException {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("idx_sys_login_log_login_time", "sys_login_log");
        expected.put("idx_sys_login_log_status_login_time", "sys_login_log");
        expected.put("idx_job_log_job_name_created", "job_log");
        expected.put("idx_job_log_status_created", "job_log");
        expected.put("idx_job_log_start_time", "job_log");
        expected.put("idx_operation_log_status_time", "sys_operation_log");

        String sql = readV1();
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            String ddl = tableDdl(sql, entry.getValue());
            assertTrue(ddl.contains("KEY `" + entry.getKey() + "`"),
                    entry.getValue() + " 缺少查询索引: " + entry.getKey());
        }
        assertTrue(tableDdl(sql, "job_log").contains("KEY `idx_job_log_updated` (`updated`)"),
                "job_log(updated) 索引必须由 V1 终态承接");
        assertTrue(tableDdl(sql, "sys_login_log").contains("KEY `idx_sys_login_log_updated` (`updated`)"),
                "sys_login_log(updated) 索引必须由 V1 终态承接");
    }

    @Test
    void v1_indexColumnsMatchExpectedDefinitions() throws IOException {
        String sql = readV1();
        assertTrue(tableDdl(sql, "sys_login_log").contains("KEY `idx_sys_login_log_login_time` (`login_time`)"));
        assertTrue(tableDdl(sql, "sys_login_log")
                .contains("KEY `idx_sys_login_log_status_login_time` (`status`,`login_time`)"));
        assertTrue(tableDdl(sql, "job_log")
                .contains("KEY `idx_job_log_job_name_created` (`job_name`,`created`)"));
        assertTrue(tableDdl(sql, "job_log").contains("KEY `idx_job_log_status_created` (`status`,`created`)"));
        assertTrue(tableDdl(sql, "job_log").contains("KEY `idx_job_log_start_time` (`start_time`)"));
        assertTrue(tableDdl(sql, "sys_operation_log")
                .contains("KEY `idx_operation_log_status_time` (`status`,`operation_time`)"));
    }

    @Test
    void v1_hasNoDuplicateIndexNamesWithinEachTable() throws IOException {
        String sql = readV1();
        Matcher tables = Pattern.compile("CREATE TABLE `([^`]+)` \\(([\\s\\S]*?)\\) ENGINE=").matcher(sql);
        int tableCount = 0;
        while (tables.find()) {
            tableCount++;
            String table = tables.group(1);
            Matcher keys = Pattern.compile("KEY `([^`]+)` \\(").matcher(tables.group(2));
            Set<String> names = new HashSet<>();
            while (keys.find()) {
                assertTrue(names.add(keys.group(1)), table + " 内索引名重复: " + keys.group(1));
            }
        }
        assertTrue(tableCount >= 50, "V1 应包含全部业务与框架表");
    }

    @Test
    void migrationDir_containsV1V2AndV3() throws IOException {
        List<String> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(findProjectRoot().resolve(MIGRATION_DIR))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".sql"))
                    .sorted()
                    .forEach(files::add);
        }
        assertEquals(List.of(V1, V2, V3), files, "Flyway 目录只包含 V1、V2 与 V3 增量迁移");
    }

    @Test
    void v1_sqlParenthesesAreBalancedAfterStrippingComments() throws IOException {
        String stripped = stripSqlComments(readV1());
        long open = stripped.chars().filter(c -> c == '(').count();
        long close = stripped.chars().filter(c -> c == ')').count();
        assertEquals(open, close, "V1 括号必须配平: open=" + open + ", close=" + close);
    }

    private static String tableDdl(String sql, String table) {
        Matcher matcher = Pattern.compile(
                "CREATE TABLE `" + Pattern.quote(table) + "` \\(([\\s\\S]*?)\\) ENGINE=").matcher(sql);
        assertTrue(matcher.find(), "缺少建表语句: " + table);
        return matcher.group(1);
    }

    private static String readV1() throws IOException {
        return Files.readString(findProjectRoot().resolve(MIGRATION_DIR).resolve(V1),
                StandardCharsets.UTF_8);
    }

    private static String stripSqlComments(String sql) {
        String withoutBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return withoutBlock.replaceAll("(?m)^\\s*--[^\\r\\n]*", " ");
    }

    private static Path findProjectRoot() {
        Path dir = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        for (int i = 0; i < 10 && dir != null; i++) {
            if (Files.isRegularFile(dir.resolve("pom.xml"))
                    && Files.isDirectory(dir.resolve("ruan-starter"))
                    && Files.isDirectory(dir.resolve("ruan-modules"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("无法定位项目根目录；user.dir=" + System.getProperty("user.dir"));
    }
}
