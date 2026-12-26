package com.ruanzh.orm;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V25 迁移契约（sys_api_key 建表 + sys_operation_log 审计三列 + 索引）：
 * 纯 SQL 文本断言，不连库；确认幂等写法（information_schema + PREPARE）、中文 COMMENT、
 * 唯一键不含 delete_time、无裸 DDL、括号/引号配平。
 */
class ApiKeyAuthMigrationContractTest {

    private static final String V25 = "ruan-starter/src/main/resources/db/migration/V25__api_key_auth.sql";

    @Test
    void v25_createsSysApiKeyTable_withColumnsAndUniqueKeyWithoutDeleteTime() throws IOException {
        String sql = readMigration();
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS sys_api_key"), "必须幂等建表（IF NOT EXISTS）");
        for (String column : new String[]{"id", "account_id", "name", "`key`", "secret_hash", "scopes",
                "last_used_at", "expires_at", "revoked", "created", "created_by", "updated", "updated_by",
                "version", "deleted", "delete_time"}) {
            assertTrue(sql.contains(column), "sys_api_key 缺少列: " + column);
        }
        assertTrue(sql.contains("UNIQUE KEY uk_sys_api_key_key (`key`)"), "key 唯一键必须不含 delete_time（key 永不复用）");
        assertTrue(sql.contains("KEY idx_sys_api_key_account (account_id)"), "account_id 索引");
        for (String comment : new String[]{"'主键UUIDv7'", "'绑定的sys_account.id'", "'Key名称/用途'",
                "'公开标识，如pk_8f3a1b2c；格式 pk_[0-9a-z]{8,28}'",
                "'hex(SHA-256(secret))，64位小写hex，不存明文'",
                "'技术白名单：允许的接口code数组，默认[]；不授予业务权限'", "'过期时间，NULL=永不过期'",
                "'是否吊销：0=正常，1=已吊销（业务状态，与deleted分工）'", "'删除标记：0=正常，1=已删除'",
                "COMMENT = 'API Key(key+secret认证)'"}) {
            assertTrue(sql.contains(comment), "sys_api_key 缺少中文 COMMENT: " + comment);
        }
    }

    @Test
    void v25_addsAuditTripleToOperationLog_withIndexes_idempotently() throws IOException {
        String sql = readMigration();
        int authType = sql.indexOf("COLUMN_NAME = 'auth_type'");
        int apiKey = sql.indexOf("COLUMN_NAME = 'api_key'");
        int traceId = sql.indexOf("COLUMN_NAME = 'trace_id'");
        assertTrue(authType > 0 && apiKey > 0 && traceId > 0, "三列均需 information_schema 存在性判断");
        assertTrue(sql.contains("'ALTER TABLE sys_operation_log ADD COLUMN auth_type VARCHAR(16) NULL COMMENT ''认证方式：web=普通会话，apikey=API Key'' AFTER ip'"));
        assertTrue(sql.contains("'ALTER TABLE sys_operation_log ADD COLUMN api_key VARCHAR(32) NULL COMMENT ''API Key公开标识（web请求为NULL）'' AFTER auth_type'"));
        assertTrue(sql.contains("'ALTER TABLE sys_operation_log ADD COLUMN trace_id VARCHAR(64) NULL COMMENT ''链路追踪号（MDC traceId）'' AFTER api_key'"));
        assertTrue(sql.contains("INDEX_NAME = 'idx_operation_log_api_key'"), "api_key 普通索引");
        assertTrue(sql.contains("'CREATE INDEX idx_operation_log_api_key ON sys_operation_log (api_key)'"));
        assertTrue(sql.contains("INDEX_NAME = 'idx_operation_log_trace_id'"), "trace_id 普通索引");
        assertTrue(sql.contains("'CREATE INDEX idx_operation_log_trace_id ON sys_operation_log (trace_id)'"));
    }

    @Test
    void v25_everyDdlIsGuardedPreparedStatement_balancedQuotesAndParentheses() throws IOException {
        String raw = readMigration();
        String stripped = stripLineComments(raw);
        for (String line : stripped.split("\\R")) {
            String trimmed = line.trim().toUpperCase();
            assertFalse(trimmed.startsWith("CREATE INDEX"), "不得含裸 CREATE INDEX: " + line);
            assertFalse(trimmed.startsWith("CREATE UNIQUE INDEX"), "不得含裸 CREATE UNIQUE INDEX: " + line);
            assertFalse(trimmed.startsWith("ALTER TABLE"), "不得含裸 ALTER TABLE: " + line);
            assertFalse(trimmed.startsWith("DROP "), "不得含裸 DROP: " + line);
        }
        int prepares = count(stripped, "PREPARE ruan_v25_stmt FROM @ruan_v25_sql;");
        int executes = count(stripped, "EXECUTE ruan_v25_stmt;");
        int deallocs = count(stripped, "DEALLOCATE PREPARE ruan_v25_stmt;");
        assertEquals(7, prepares, "V25 共 7 个幂等块（2 个 sys_api_key 索引重复保护 + 3 加列 + 2 审计索引）");
        assertEquals(prepares, executes, "每个 PREPARE 都必须 EXECUTE");
        assertEquals(prepares, deallocs, "每个 PREPARE 都必须 DEALLOCATE");
        int guards = count(stripped, "EXISTS (SELECT 1 FROM information_schema.");
        assertTrue(guards >= prepares, "每个 PREPARE 必须有 information_schema 存在性判断: " + guards + " < " + prepares);
        assertTrue(stripped.contains("TABLE_SCHEMA = DATABASE()"), "必须按当前库判断");
        assertTrue(stripped.chars().filter(c -> c == '\'').count() % 2 == 0, "单引号必须成对配平（SQL 字符串含 '' 转义）");
        assertEquals(stripped.chars().filter(c -> c == '(').count(),
                stripped.chars().filter(c -> c == ')').count(), "括号必须配平");
    }

    @Test
    void v25_doesNotModifyEarlierMigrations_orReferencePmTables() throws IOException {
        Path root = locateRoot();
        // 版本号单调递增：V30 是当前最大版本
        List<String> versions = new ArrayList<>();
        try (var stream = Files.list(root.resolve("ruan-starter/src/main/resources/db/migration"))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(n -> n.matches("V\\d+__.*\\.sql"))
                    .forEach(n -> versions.add(n.substring(1, n.indexOf("__"))));
        }
        versions.sort((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)));
        assertEquals("30", versions.get(versions.size() - 1),
                "V30 为最新迁移版本（PM 细粒度读码种子；V29 allowed_permission_codes 新增 + 旧 scopes 标废弃；"
                        + "V28 PM 阶段 1；V27 种子「API 密钥」菜单；V26 退役 sys:apikey:manage；V25 保留不改），实际: " + versions);
        assertTrue(versions.contains("25"), "V25 已发布迁移必须保留（不改 V25 文件）");
        String sql = readMigration();
        assertFalse(sql.toLowerCase().contains("pm_"), "不得触碰 PM 模块表");
        assertFalse(sql.contains("is_del"), "不得引入旧 is_del 字段");
        assertFalse(sql.contains("GENERATED ALWAYS AS"), "不使用生成列");
    }

    @Test
    void v29_addsAllowedPermissionCodesAndDeprecatesScopes_idempotently() throws IOException {
        String v29 = Files.readString(locateRoot().resolve(
                "ruan-starter/src/main/resources/db/migration/V29__api_key_allowed_permission_codes.sql"),
                StandardCharsets.UTF_8);
        String stripped = stripLineComments(v29);
        assertTrue(stripped.contains("ADD COLUMN allowed_permission_codes JSON NOT NULL DEFAULT (''[]'') "
                        + "COMMENT ''API Key 允许的三段式接口权限码''"),
                "V29 必须新增 allowed_permission_codes JSON NOT NULL DEFAULT ('[]') 且带中文 COMMENT");
        assertTrue(stripped.contains("MODIFY COLUMN scopes JSON NOT NULL DEFAULT (''[]'') COMMENT ''【已废弃】"),
                "旧 scopes 列须保留并注释标废弃、恒写 []");
        assertTrue(stripped.contains("COLUMN_NAME = 'allowed_permission_codes'"),
                "加列须按 information_schema 幂等判断");
        int prepares = count(stripped, "PREPARE ruan_v29_stmt FROM @ruan_v29_sql;");
        assertEquals(2, prepares, "V29 共 2 个幂等块（新增列 + 废弃旧列注释）");
        assertEquals(prepares, count(stripped, "EXECUTE ruan_v29_stmt;"));
        assertEquals(prepares, count(stripped, "DEALLOCATE PREPARE ruan_v29_stmt;"));
        assertTrue(stripped.chars().filter(c -> c == '\'').count() % 2 == 0, "单引号配平");
        assertEquals(stripped.chars().filter(c -> c == '(').count(),
                stripped.chars().filter(c -> c == ')').count(), "括号配平");
        assertFalse(stripped.contains("pm_"), "V29 不得触碰业务表");
    }

    private static String readMigration() throws IOException {
        return Files.readString(locateRoot().resolve(V25), StandardCharsets.UTF_8);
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

    private static int count(String text, String token) {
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
            if (Files.isDirectory(dir.resolve("ruan-commons")) && Files.isRegularFile(dir.resolve("pom.xml"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未定位到仓库根目录");
    }
}
