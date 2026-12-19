package com.ruanzh.job.contract;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V22 迁移契约测试：解析 SQL 文本，确认日志类大表的查询索引被正确、幂等地创建。
 *
 * <p>纯字符串断言，不需要数据库/Spring 上下文；按项目根目录（向上查找 pom.xml + ruan-starter）定位迁移文件。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class V22IndexMigrationContractTest {

    private static final String V22 = "ruan-starter/src/main/resources/db/migration/V22__add_log_query_indexes.sql";
    private static final String V21 = "ruan-starter/src/main/resources/db/migration/V21__add_updated_indexes.sql";

    /** 迁移文件里每个幂等块：INDEX_NAME = 'xxx' ... 'CREATE INDEX xxx ON table (columns)' */
    private static final Pattern IDEMPOTENT_BLOCK = Pattern.compile(
            "INDEX_NAME\\s*=\\s*'([^']+)'\\),\\s*'SELECT 1',\\s*"
                    + "'CREATE INDEX ([^']+)'\\s*\\);\\s*"
                    + "PREPARE\\s+\\w+\\s+FROM\\s+@\\w+;\\s*"
                    + "EXECUTE\\s+\\w+;\\s*"
                    + "DEALLOCATE PREPARE\\s+\\w+;");

    @Test
    void v22_definesExpectedIndexesOnActualQueryColumns() throws IOException {
        String sql = readProjectFile(V22);

        Map<String, String> expected = new LinkedHashMap<>();
        // sys_login_log：login_time 排序/范围、status 过滤 + login_time
        expected.put("idx_sys_login_log_login_time",
                "CREATE INDEX idx_sys_login_log_login_time ON sys_login_log (login_time)");
        expected.put("idx_sys_login_log_status_login_time",
                "CREATE INDEX idx_sys_login_log_status_login_time ON sys_login_log (status, login_time)");
        // job_log：按 job_name 过滤 + created 排序、status + created、start_time 范围
        expected.put("idx_job_log_job_name_created",
                "CREATE INDEX idx_job_log_job_name_created ON job_log (job_name, created)");
        expected.put("idx_job_log_status_created",
                "CREATE INDEX idx_job_log_status_created ON job_log (status, created)");
        expected.put("idx_job_log_start_time",
                "CREATE INDEX idx_job_log_start_time ON job_log (start_time)");
        // sys_operation_log：status 过滤 + operation_time 排序
        expected.put("idx_operation_log_status_time",
                "CREATE INDEX idx_operation_log_status_time ON sys_operation_log (status, operation_time)");

        for (Map.Entry<String, String> entry : expected.entrySet()) {
            assertTrue(sql.contains("INDEX_NAME = '" + entry.getKey() + "'"),
                    "V22 缺少索引定义: " + entry.getKey());
            assertTrue(sql.contains("'" + entry.getValue() + "'"),
                    "V22 的 CREATE INDEX 语句与预期列不一致: " + entry.getValue());
        }
    }

    @Test
    void v22_everyCreateIndexIsIdempotentInformationSchemaPreparedBlock() throws IOException {
        String sql = stripSqlComments(readProjectFile(V22));

        // 不允许裸 CREATE INDEX（MySQL 8 不支持 IF NOT EXISTS，重复执行会报 Duplicate key name）
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim().toUpperCase();
            assertFalse(trimmed.startsWith("CREATE INDEX"),
                    "V22 不得包含裸 CREATE INDEX，必须走 information_schema + PREPARE 幂等写法: " + line);
            assertFalse(trimmed.startsWith("ALTER TABLE"),
                    "V22 不应改表结构: " + line);
        }

        Matcher matcher = IDEMPOTENT_BLOCK.matcher(sql);
        List<String> names = new ArrayList<>();
        while (matcher.find()) {
            String indexName = matcher.group(1);
            assertTrue(matcher.group(2).startsWith(indexName + " ON "),
                    "INDEX_NAME 与 CREATE INDEX 的索引名必须一致: " + matcher.group(2));
            names.add(indexName);
            assertTrue(sql.contains("EXISTS (SELECT 1 FROM information_schema.STATISTICS"),
                    "每个索引创建前必须查 information_schema.STATISTICS: " + indexName);
            assertTrue(sql.contains("TABLE_SCHEMA = DATABASE()"), "必须按当前库判断索引是否存在");
        }
        // 每个定义都必须走幂等块
        int expectedBlocks = countOccurrences(readProjectFile(V22), "INDEX_NAME = '");
        assertEquals(expectedBlocks, names.size(), "V22 中每个 INDEX_NAME 都必须落在标准幂等块中");
        assertEquals(names.size(), new java.util.HashSet<>(names).size(), "V22 内不得重复定义同名索引");
        assertTrue(names.size() >= 6, "V22 至少应包含 6 个索引定义，实际: " + names);
    }

    @Test
    void v22_doesNotDuplicateIndexNamesExistingInEarlierMigrations() throws IOException {
        Path root = findProjectRoot();
        Path migrationDir = root.resolve("ruan-starter/src/main/resources/db/migration");
        List<String> v22Names = definedIndexNames(readProjectFile(V22));

        try (var stream = Files.list(migrationDir)) {
            List<Path> older = stream.filter(p -> {
                String name = p.getFileName().toString();
                return name.endsWith(".sql") && name.startsWith("V")
                        && versionOf(name) < 22;
            }).toList();
            for (Path file : older) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                Matcher matcher = Pattern.compile("INDEX_NAME\\s*=\\s*'([^']+)'").matcher(text);
                while (matcher.find()) {
                    String existing = matcher.group(1);
                    assertFalse(v22Names.contains(existing),
                            "V22 不得重复创建旧迁移已有的索引: " + existing + "（已有于 " + file.getFileName() + "）");
                }
            }
        }
    }

    @Test
    void v22_sqlParenthesesAreBalancedAfterStrippingComments() throws IOException {
        // 防止 IF( EXISTS( ... ) ... ); 多/少括号导致 Flyway 迁移语法错误
        String sql = stripSqlComments(readProjectFile(V22));
        long open = sql.chars().filter(c -> c == '(').count();
        long close = sql.chars().filter(c -> c == ')').count();
        assertEquals(open, close, "V22 括号必须配平: open=" + open + ", close=" + close);
    }

    @Test
    void v21_sqlParenthesesAreBalancedAfterStrippingComments() throws IOException {
        // V21 与 V22 同批索引迁移，一并校验，避免历史笔误导致启动迁移失败
        String sql = stripSqlComments(readProjectFile(V21));
        long open = sql.chars().filter(c -> c == '(').count();
        long close = sql.chars().filter(c -> c == ')').count();
        assertEquals(open, close, "V21 括号必须配平: open=" + open + ", close=" + close);
    }

    @Test
    void jobLogUpdatedIndexAlreadyCoveredByV21() throws IOException {
        // 需求清单中的 job_log(updated) 已由 V21 统一补过，V22 不重复建
        assertTrue(readProjectFile(V21).contains("INDEX_NAME = 'idx_job_log_updated'"),
                "V21 应已包含 job_log(updated) 索引");
    }

    private static List<String> definedIndexNames(String sql) {
        List<String> names = new ArrayList<>();
        Matcher matcher = Pattern.compile("INDEX_NAME\\s*=\\s*'([^']+)'").matcher(sql);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private static int versionOf(String fileName) {        Matcher m = Pattern.compile("^V(\\d+)__").matcher(fileName);
        if (!m.find()) {
            return -1;
        }
        return Integer.parseInt(m.group(1));
    }

    private static String stripSqlComments(String sql) {
        StringBuilder out = new StringBuilder();
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--")) {
                continue;
            }
            out.append(line).append('\n');
        }
        return out.toString();
    }

    private static String readProjectFile(String relativePath) throws IOException {
        return Files.readString(findProjectRoot().resolve(relativePath), StandardCharsets.UTF_8);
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
