package com.ruanzh.orm;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * API Key 认证基建全量迁移契约（合并入 V1__init_full.sql）：
 * 纯 SQL 文本断言，不连库；锁定 sys_api_key 表结构、操作审计三列与索引、
 * 最终权限码口径（sys:apikey:manage 已退役）以及不落明文 secret。
 */
class ApiKeyAuthMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V1 = "V1__init_full.sql";
    private static final String V2 = "V2__bot_init.sql";
    private static final String V3 = "V3__drop_pm_project_base_branch.sql";

    @Test
    void v1_createsSysApiKeyTable_withFinalColumnsAndUniqueKeyWithoutDeleteTime() throws IOException {
        String sql = read(V1);
        String ddl = tableDdl(sql, "sys_api_key");
        for (String column : List.of("id", "account_id", "name", "key", "secret_hash",
                "allowed_permission_codes", "scopes", "last_used_at", "expires_at", "revoked",
                "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time")) {
            assertTrue(ddl.contains("`" + column + "`"), "sys_api_key 缺少列: " + column);
        }
        assertTrue(ddl.contains("UNIQUE KEY `uk_sys_api_key_key` (`key`)"),
                "key 唯一键必须不含 delete_time（key 永不复用）");
        assertTrue(ddl.contains("KEY `idx_sys_api_key_account` (`account_id`)"), "account_id 索引");
        for (String comment : List.of(
                "'主键UUIDv7'", "'绑定的sys_account.id'", "'Key名称/用途'",
                "'公开标识，如pk_8f3a1b2c；格式 pk_[0-9a-z]{8,28}'",
                "'hex(SHA-256(secret))，64位小写hex，不存明文'",
                "'API Key 允许的三段式接口权限码'",
                "'【已废弃】旧技术白名单 scope，恒写[]，不复用/不解析/不参与判定'",
                "'过期时间，NULL=永不过期'",
                "'是否吊销：0=正常，1=已吊销（业务状态，与deleted分工）'",
                "'删除标记：0=正常，1=已删除'")) {
            assertTrue(ddl.contains(comment), "sys_api_key 缺少中文 COMMENT: " + comment);
        }
        assertTrue(sql.contains("COMMENT='API Key(key+secret认证)'"), "sys_api_key 表中文 COMMENT");
        assertTrue(ddl.contains("`allowed_permission_codes` json NOT NULL DEFAULT (_utf8mb4'[]')"),
                "allowed_permission_codes 必须 JSON NOT NULL DEFAULT ('[]')");
        assertFalse(ddl.contains("`scopes` json NOT NULL DEFAULT (_utf8mb4'[]') COMMENT 'API Key 技术白名单"),
                "scopes 旧注释必须标记为已废弃");
    }

    @Test
    void v1_operationLogHasAuthTripleAndIndexes() throws IOException {
        String sql = read(V1);
        String ddl = tableDdl(sql, "sys_operation_log");
        assertTrue(ddl.contains("`auth_type` varchar(16)"), "缺少 auth_type");
        assertTrue(ddl.contains("COMMENT '认证方式：web=普通会话，apikey=API Key'"), "auth_type 中文 COMMENT");
        assertTrue(ddl.contains("`api_key` varchar(32)"), "缺少 api_key");
        assertTrue(ddl.contains("COMMENT 'API Key公开标识（web请求为NULL）'"), "api_key 中文 COMMENT");
        assertTrue(ddl.contains("`trace_id` varchar(64)"), "缺少 trace_id");
        assertTrue(ddl.contains("COMMENT '链路追踪号（MDC traceId）'"), "trace_id 中文 COMMENT");
        assertTrue(ddl.contains("KEY `idx_operation_log_api_key` (`api_key`)"), "api_key 普通索引");
        assertTrue(ddl.contains("KEY `idx_operation_log_trace_id` (`trace_id`)"), "trace_id 普通索引");
    }

    @Test
    void v1_retiredApiKeyManagePermissionAndKeepsFinalPermissionSet() throws IOException {
        String sql = read(V1);
        assertFalse(sql.contains("sys:apikey:manage"), "V26 退役后 sys:apikey:manage 不得残留");
        assertTrue(sql.contains("'system:app:view'"), "V1 必须种子系统应用权限码");
        assertTrue(sql.contains("'pm:module:access'"), "V1 必须合并 PM 权限码");
        assertTrue(sql.contains("'pm:task-state:read'"), "V1 必须合并 V30 细粒度读码");
    }

    @Test
    void migrations_doNotContainPlaintextSecrets() throws IOException {
        Pattern secret = Pattern.compile("['\"](sk_[A-Za-z0-9]{16,})['\"]");
        for (String file : List.of(V1, V2, V3)) {
            Matcher matcher = secret.matcher(read(file));
            assertFalse(matcher.find(), file + " 不得包含明文 sk_ secret");
            assertFalse(read(file).contains("'sk_"), file + " 不得出现 sk_ 明文凭据");
        }
    }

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

    private static String tableDdl(String sql, String table) {
        Matcher matcher = Pattern.compile(
                "CREATE TABLE `" + Pattern.quote(table) + "` \\(([\\s\\S]*?)\\) ENGINE=").matcher(sql);
        assertTrue(matcher.find(), "缺少建表语句: " + table);
        return matcher.group(1);
    }

    private static String read(String file) throws IOException {
        return Files.readString(locateRoot().resolve(MIGRATION_DIR).resolve(file), StandardCharsets.UTF_8);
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
