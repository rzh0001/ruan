package com.ruanzh.pm.contract;

import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.constant.PermissionDomain;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PM 迁移契约（V28 阶段 1 基座 + V30 细粒度读码种子）：
 * 纯 SQL 文本断言，不连库；锁定 PRD §5.3 / §5.8.2 / §8.3.3 的 DDL 与种子约定、幂等写法、
 * 版本连续与不改已发布迁移（含 V25/V28/V29）。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V28_FILE = "V28__pm_module_foundation.sql";
    private static final String V30_FILE = "V30__pm_read_permission_codes.sql";

    /** 11 张 pm_ 表（PRD §5.3）。 */
    private static final List<String> PM_TABLES = List.of(
            "pm_project", "pm_plan", "pm_task", "pm_task_standard", "pm_task_case",
            "pm_task_activity", "pm_task_attachment", "pm_project_member",
            "pm_project_member_manage", "pm_bad_case", "pm_task_state");

    /** 表 → 业务唯一键（含 delete_time 末列，PRD 唯一键约定，5 张）。 */
    private static final Map<String, String> UNIQUE_KEYS = new LinkedHashMap<>();

    static {
        UNIQUE_KEYS.put("pm_project", "UNIQUE KEY uk_pm_project_key_dt (`key`, delete_time)");
        UNIQUE_KEYS.put("pm_task", "UNIQUE KEY uk_pm_task_project_num_dt (project_id, num, delete_time)");
        UNIQUE_KEYS.put("pm_task_attachment",
                "UNIQUE KEY uk_pm_att_owner_file_dt (owner_type, owner_id, file_id, delete_time)");
        UNIQUE_KEYS.put("pm_project_member", "UNIQUE KEY uk_pm_member_dt (project_id, account_id, delete_time)");
        UNIQUE_KEYS.put("pm_task_state", "UNIQUE KEY uk_pm_task_state_scope_code_dt (project_id, code, delete_time)");
    }

    /** 每张表必须有的列（PRD §5.3 逐表核对）。 */
    private static final Map<String, List<String>> REQUIRED_COLUMNS = new LinkedHashMap<>();

    static {
        REQUIRED_COLUMNS.put("pm_project", List.of("id", "`key`", "name", "description", "repo_url", "base_branch",
                "num_seq", "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_plan", List.of("id", "project_id", "name", "goal", "start_date", "end_date",
                "status", "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_task", List.of("id", "project_id", "num", "type", "title", "description", "status",
                "priority", "assignee_id", "reporter_id", "parent_id", "plan_id", "estimate", "created",
                "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_task_standard", List.of("id", "project_id", "task_id", "content", "status",
                "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_task_case", List.of("id", "project_id", "standard_id", "content", "status",
                "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_task_activity", List.of("id", "project_id", "task_id", "operation", "actor_id",
                "actor_type", "body", "metadata", "session_id", "model", "created", "created_by", "updated",
                "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_task_attachment", List.of("id", "project_id", "file_id", "owner_type", "owner_id",
                "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_project_member", List.of("id", "project_id", "account_id", "role_id", "joined_at",
                "created", "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_project_member_manage", List.of("id", "project_id", "account_id", "type", "status",
                "requested_by", "handled_by", "handled_at", "target_role_id", "expires_at", "message", "created",
                "created_by", "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_bad_case", List.of("id", "project_id", "task_id", "activity_id", "content",
                "lesson", "source", "category", "status", "standard_id", "actor_type", "created", "created_by",
                "updated", "updated_by", "version", "deleted", "delete_time"));
        REQUIRED_COLUMNS.put("pm_task_state", List.of("id", "project_id", "code", "name", "color", "category",
                "sort_order", "created", "created_by", "updated", "updated_by", "version", "deleted",
                "delete_time"));
    }

    /** 系统域 PM 权限码（3 个，scope=system 角色持有）。 */
    private static final List<String> SYSTEM_CODES = List.of(
            "pm:module:access", "pm:project:create", "pm:project:manage");

    /** V28 项目域 PM 权限码（30 个，全部展开；V30 另增 3 个读码见 {@link #V30_READ_CODES}）。 */
    private static final List<String> PROJECT_CODES = List.of(
            "pm:task:read", "pm:task:create", "pm:task:comment", "pm:task:edit", "pm:task:delete", "pm:task:verify",
            "pm:standard:read", "pm:standard:create", "pm:standard:update", "pm:standard:delete",
            "pm:case:read", "pm:case:create", "pm:case:update", "pm:case:delete",
            "pm:attachment:upload", "pm:attachment:read", "pm:attachment:delete",
            "pm:badcase:read", "pm:badcase:create", "pm:badcase:update", "pm:badcase:delete",
            "pm:member:read", "pm:member:invite", "pm:member:approve", "pm:member:update", "pm:member:remove",
            "pm:project:update", "pm:plan:create", "pm:plan:update", "pm:plan:delete");

    /** V30 新增项目域细粒度读码（3 个）。 */
    private static final List<String> V30_READ_CODES = List.of(
            "pm:plan:read", "pm:task-state:read", "pm:project:read");

    /** V30 新权限码固定 UUID v7（与 SQL 种子一一对应）。 */
    private static final List<String> V30_PERMISSION_UUIDS = List.of(
            "018cc251-f466-7000-8000-000000000001",
            "018cc251-f466-7000-8000-000000000002",
            "018cc251-f466-7000-8000-000000000003");

    private static final String ADMIN_ROLE_UUID = "018cc251-f400-71d7-834f-5e1cc912b79f";
    private static final String USER_ROLE_UUID = "018cc251-f401-7c58-8b8d-7f32383c0581";
    private static final String OWNER_ROLE_UUID = "018cc251-f430-7000-8000-000000000001";
    private static final String ADMIN_PROJECT_ROLE_UUID = "018cc251-f430-7000-8000-000000000002";
    private static final String MEMBER_ROLE_UUID = "018cc251-f430-7000-8000-000000000003";

    private static Path root() {
        Path dir = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 8 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("ruan-commons")) && Files.isRegularFile(dir.resolve("pom.xml"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未定位到仓库根目录");
    }

    private static String readV28() throws IOException {
        return Files.readString(root().resolve(MIGRATION_DIR).resolve(V28_FILE), StandardCharsets.UTF_8);
    }

    private static String readV30() throws IOException {
        return Files.readString(root().resolve(MIGRATION_DIR).resolve(V30_FILE), StandardCharsets.UTF_8);
    }

    /** 剥离 SQL 行注释与块注释。 */
    private static String stripComments(String sql) {
        String noBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return noBlock.replaceAll("(?m)--[^\\r\\n]*", " ");
    }

    // ==================== 版本与不改历史迁移 ====================

    @Test
    void v30_isLatestMigration_andVersionsAreContinuousFromV1() throws IOException {
        List<String> versions = new ArrayList<>();
        try (Stream<Path> stream = Files.list(root().resolve(MIGRATION_DIR))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(n -> n.matches("V\\d+__.*\\.sql"))
                    .forEach(n -> versions.add(n.substring(1, n.indexOf("__"))));
        }
        versions.sort((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)));
        assertEquals("30", versions.get(versions.size() - 1), "V30 为最新迁移版本，实际: " + versions);
        assertEquals(List.of("27", "28", "29", "30"), versions.subList(versions.size() - 4, versions.size()),
                "版本必须连续（V27→V28→V29→V30）");
        for (int i = 0; i < versions.size(); i++) {
            assertEquals(String.valueOf(i + 1), versions.get(i), "版本必须从 1 连续递增: " + versions);
        }
        // V27 及之前文件不改：V27 仍种子 api-key 菜单（内容不变）
        String v27 = Files.readString(root().resolve(MIGRATION_DIR).resolve("V27__seed_api_key_menu.sql"),
                StandardCharsets.UTF_8);
        assertTrue(v27.contains("'api-key'"), "V27 已发布迁移不得被改写");
        // V28 只新增对象，不删/不改历史迁移内容（本文件不出现修改已有权限码/旧表的 DDL）
        String stripped = stripComments(readV28()).toUpperCase(Locale.ROOT);
        assertFalse(stripped.matches("(?s).*\\bDROP\\s+(TABLE|INDEX|COLUMN)\\b.*"), "V28 不得 DROP 既有对象");
        assertFalse(stripped.contains("SYS_API_KEY"), "V28 不触碰 API Key 基建（V25/V26/V27 已完成）");
        assertFalse(stripped.contains("SYS_OPERATION_LOG"), "V28 不重复做审计三列（V25 已落地）");
    }

    // ==================== 1) sys_role.scope 列 ====================

    @Test
    void v28_addsSysRoleScopeColumn_idempotently_withChineseCommentAndIndex() throws IOException {
        String sql = readV28();
        assertTrue(sql.contains("TABLE_NAME = 'sys_role'"), "必须按 information_schema 判断 sys_role 列存在");
        assertTrue(sql.contains("COLUMN_NAME = 'scope'"), "必须判断 scope 列是否存在（幂等加列）");
        assertTrue(sql.contains("'ALTER TABLE sys_role ADD COLUMN scope VARCHAR(16) NOT NULL DEFAULT ''system'' COMMENT ''角色作用域：system=系统角色，project=项目角色'' AFTER role_code'"),
                "scope 列定义：VARCHAR(16) NOT NULL DEFAULT system + 中文 COMMENT AFTER role_code");
        assertTrue(sql.contains("UPDATE sys_role SET scope = 'system' WHERE scope IS NULL OR scope = ''"),
                "存量角色统一回落 system（幂等兜底）");
        assertTrue(sql.contains("INDEX_NAME = 'idx_role_scope'"), "scope 索引存在性判断");
        assertTrue(sql.contains("'CREATE INDEX idx_role_scope ON sys_role (scope)'"), "scope 索引");
    }

    // ==================== 2) 11 张 pm_ 表 DDL ====================

    @Test
    void v28_createsElevenPmTables_idempotently_withAuditAndLogicDeleteColumns() throws IOException {
        String sql = readV28();
        for (String table : PM_TABLES) {
            int start = sql.indexOf("CREATE TABLE IF NOT EXISTS " + table);
            assertTrue(start >= 0, "缺少幂等建表: " + table);
            int end = sql.indexOf(";", start);
            String ddl = sql.substring(start, end);
            for (String column : REQUIRED_COLUMNS.get(table)) {
                assertTrue(Pattern.compile("(?m)^\\s*`?" + Pattern.quote(column) + "`?\\s+").matcher(ddl).find(),
                        table + " 缺少列: " + column);
            }
            assertTrue(ddl.contains("PRIMARY KEY (id)"), table + " 主键 id");
            assertTrue(ddl.matches("(?s).*\\bdeleted\\s+TINYINT\\(1\\)\\s+NOT NULL DEFAULT 0.*"), table + " 带 deleted 列");
            assertTrue(ddl.matches("(?s).*\\bdelete_time\\s+BIGINT\\s+NOT NULL DEFAULT 0.*"), table + " 带 delete_time 列");
            assertTrue(ddl.contains("COMMENT '删除标记：0=正常，1=已删除'"), table + " deleted 中文 COMMENT");
            assertTrue(ddl.contains("COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'"),
                    table + " delete_time 中文 COMMENT");
            assertTrue(ddl.contains("version"), table + " 带 version");
            assertTrue(ddl.contains("created"), table + " 带 created");
            assertTrue(ddl.contains("ENGINE = InnoDB"), table + " InnoDB");
            assertTrue(ddl.contains("utf8mb4"), table + " utf8mb4");
            assertTrue(ddl.contains("COMMENT = '"), table + " 表中文 COMMENT");
        }
        assertEquals(11, PM_TABLES.size());
    }

    @Test
    void v28_uniqueKeys_allIncludeDeleteTime_asLastColumn() throws IOException {
        String sql = readV28();
        for (Map.Entry<String, String> entry : UNIQUE_KEYS.entrySet()) {
            String table = entry.getKey();
            int start = sql.indexOf("CREATE TABLE IF NOT EXISTS " + table);
            int end = sql.indexOf(";", start);
            String ddl = sql.substring(start, end);
            assertTrue(ddl.contains(entry.getValue()),
                    table + " 唯一键必须为 [" + entry.getValue() + "]（含 delete_time 末列）");
            // 唯一键不得缺 delete_time（防止删后重建撞唯一键）
            Matcher m = Pattern.compile("UNIQUE KEY (\\w+) \\(([^)]*)\\)").matcher(ddl);
            while (m.find()) {
                assertTrue(m.group(2).trim().endsWith("delete_time"),
                        table + " 唯一键 " + m.group(1) + " 必须以 delete_time 结尾: " + m.group(2));
            }
        }
        // 5 张带业务唯一键的表
        long uniqueCount = PM_TABLES.stream().filter(t -> {
            int s = sql.indexOf("CREATE TABLE IF NOT EXISTS " + t);
            return sql.substring(s, sql.indexOf(";", s)).contains("UNIQUE KEY");
        }).count();
        assertEquals(5, uniqueCount, "带业务唯一键的 pm_ 表恰好 5 张");
    }

    @Test
    void v28_columnSemantics_keyConstraints() throws IOException {
        String sql = readV28();
        // pm_task_state：project_id NULL = 全局模板；唯一键 (project_id, code, delete_time)
        String taskState = tableDdl(sql, "pm_task_state");
        assertTrue(taskState.contains("project_id  BINARY(16)  NULL"), "pm_task_state.project_id 可 NULL（全局模板行）");
        assertTrue(taskState.contains("UNIQUE KEY uk_pm_task_state_scope_code_dt (project_id, code, delete_time)"));
        // pm_bad_case.source 必填 NOT NULL；task_id NOT NULL；status 默认 open；lesson/category/actor_type 可空
        String badCase = tableDdl(sql, "pm_bad_case");
        assertTrue(badCase.matches("(?s).*source\\s+VARCHAR\\(16\\)\\s+NOT NULL.*"), "pm_bad_case.source 必填 NOT NULL");
        assertTrue(badCase.matches("(?s).*task_id\\s+BINARY\\(16\\)\\s+NOT NULL.*"), "pm_bad_case.task_id NOT NULL");
        assertTrue(badCase.contains("DEFAULT 'open'"), "pm_bad_case.status 默认 open");
        // pm_task：status 默认 backlog / priority 默认 3；唯一键含 num
        String task = tableDdl(sql, "pm_task");
        assertTrue(task.contains("DEFAULT 'backlog'"), "pm_task.status 默认 backlog");
        assertTrue(task.contains("DEFAULT 3"), "pm_task.priority 默认 3");
        // pm_task_activity：operation/actor_type NOT NULL；metadata JSON；session_id/model 可空
        String activity = tableDdl(sql, "pm_task_activity");
        assertTrue(activity.matches("(?s).*operation\\s+VARCHAR\\(24\\)\\s+NOT NULL.*"), "operation NOT NULL");
        assertTrue(activity.matches("(?s).*actor_type\\s+VARCHAR\\(16\\)\\s+NOT NULL.*"), "actor_type NOT NULL");
        assertTrue(activity.contains("metadata    JSON"), "metadata JSON");
        // pm_project.num_seq 计数器
        String project = tableDdl(sql, "pm_project");
        assertTrue(project.contains("num_seq") && project.contains("DEFAULT 0"), "pm_project.num_seq 计数器默认 0");
        assertTrue(project.contains("UNIQUE KEY uk_pm_project_key_dt (`key`, delete_time)"));
        // pm_project_member.role_id 注释说明 scope=project
        assertTrue(tableDdl(sql, "pm_project_member").contains("scope=project"), "role_id 注释说明 scope=project");
    }

    private static String tableDdl(String sql, String table) {
        int start = sql.indexOf("CREATE TABLE IF NOT EXISTS " + table);
        assertTrue(start >= 0, "缺少建表: " + table);
        return sql.substring(start, sql.indexOf(";", start));
    }

    // ==================== 3) pm_task_state 全局模板 11 个预设状态 ====================

    @Test
    void v28_seedsElevenGlobalTemplateStates_withFixedUuidAndInsertIgnore() throws IOException {
        String sql = readV28();
        int start = sql.indexOf("INSERT IGNORE INTO pm_task_state");
        assertTrue(start >= 0, "必须种子 pm_task_state 全局模板 11 个预设状态");
        int end = sql.indexOf(";", start);
        String seed = sql.substring(start, end);
        for (String code : List.of("backlog", "todo", "designing", "developing", "reviewing", "testing",
                "deploying", "verifying", "blocked", "done", "closed")) {
            assertTrue(seed.contains("'" + code + "'"), "缺少预设状态: " + code);
        }
        // 全局模板行 project_id IS NULL + 固定 UUID v7 + INSERT IGNORE 幂等
        assertEquals(11, count(seed, "NULL, '"), "11 个全局模板行 project_id 必须为 NULL");
        for (int i = 1; i <= 11; i++) {
            assertTrue(seed.contains(String.format("018cc251-f450-7000-8000-0000000000%02d", i)),
                    "缺少固定 UUID v7 全局状态主键 #" + i);
        }
        // pm_task_state 全局模板行：固定 UUID v7 主键（重跑 INSERT IGNORE 幂等）；授权行另用逐行随机主键（见授权用例）
        assertFalse(seed.contains("UUID_TO_BIN(UUID())"), "pm_task_state 种子必须固定 UUID v7（不随机）");
    }

    // ==================== 4) 项目角色 + 权限码种子 ====================

    @Test
    void v28_seedsThreeProjectRoles_withScopeProject() throws IOException {
        String sql = readV28();
        int start = sql.indexOf("INSERT IGNORE INTO sys_role ");
        assertTrue(start >= 0, "必须种子项目域角色");
        int end = sql.indexOf(";", start);
        String seed = sql.substring(start, end);
        for (String[] role : new String[][]{
                {"018cc251-f430-7000-8000-000000000001", "project_owner"},
                {"018cc251-f430-7000-8000-000000000002", "project_admin"},
                {"018cc251-f430-7000-8000-000000000003", "project_member"}}) {
            assertTrue(seed.contains(role[0]), "角色固定 UUID v7: " + role[1]);
            assertTrue(seed.contains("'" + role[1] + "', 'project'"), "角色 scope=project: " + role[1]);
        }
        assertTrue(sql.contains("UPDATE sys_role SET scope = 'project'"), "项目角色 scope 幂等兜底");
    }

    @Test
    void v28_seedsAllPmPermissionCodes_threeSegment_andFixedUuid() throws IOException {
        String sql = readV28();
        Set<String> seeded = new HashSet<>();
        Matcher m = Pattern.compile("INSERT IGNORE INTO sys_permission[\\s\\S]*?;").matcher(sql);
        while (m.find()) {
            Matcher code = Pattern.compile("'(pm:[a-zA-Z]+:[a-zA-Z]+)'").matcher(m.group());
            while (code.find()) {
                seeded.add(code.group(1));
            }
        }
        List<String> expected = new ArrayList<>(SYSTEM_CODES);
        expected.addAll(PROJECT_CODES);
        assertEquals(33, expected.size(), "PM 权限码 = 系统域 3 + 项目域 30");
        assertEquals(expected.size(), new HashSet<>(expected).size(), "无重复");
        assertEquals(new HashSet<>(expected), seeded, "V28 必须种子全部 PM 权限码（系统域 3 + 项目域 30）");
        // 全部三段式 pm:{资源}:{动作}
        for (String code : seeded) {
            assertTrue(code.matches("pm:[a-zA-Z]+:[a-zA-Z]+"), "三段式: " + code);
        }
        // 每个种子码都有固定 UUID v7 主键（不随机；仅 sys_permission 种子块内断言）
        Matcher permSeeds = Pattern.compile("INSERT IGNORE INTO sys_permission[\\s\\S]*?;").matcher(sql);
        while (permSeeds.find()) {
            assertFalse(permSeeds.group().contains("UUID_TO_BIN(UUID())"), "sys_permission 权限码种子必须固定 UUID v7");
        }
        // 项目角色不可有 pm:task:transition（状态自由编辑，无流转码）
        assertFalse(seeded.contains("pm:task:transition"), "无 pm:task:transition（状态自由编辑无流程控制）");
    }

    @Test
    void v28_grantsAdminSystemDomainCodesOnly_userModuleAccessAndProjectCreate() throws IOException {
        String sql = readV28();
        // 域约束（PRD §5.8.2(7) / PermissionDomain）：系统角色只能绑系统域码、项目角色只能绑项目域码。
        // admin 是系统角色 → 只能授予 PM 系统域 3 码，绝不能授予任何项目域码（由项目角色持有）。
        Set<String> adminGrants = grantBlockCodes(sql, ADMIN_ROLE_UUID);
        assertEquals(Set.of("pm:module:access", "pm:project:create", "pm:project:manage"), adminGrants,
                "admin 系统角色只能授予 PM 系统域 3 码（不得含 30 个项目域码）");
        assertEquals(3, adminGrants.size(), "admin PM 授权恰好 3 个系统域码");
        for (String projectCode : PROJECT_CODES) {
            assertFalse(adminGrants.contains(projectCode),
                    "admin 系统角色不得绑定项目域码（PermissionDomain 约束）: " + projectCode);
        }
        for (String systemCode : SYSTEM_CODES) {
            assertTrue(adminGrants.contains(systemCode), "admin 授予系统域码: " + systemCode);
            assertTrue(PermissionDomain.allows(PermissionConstants.RoleScope.SYSTEM, systemCode),
                    "PermissionDomain 必须允许系统角色绑定该 PM 系统域码: " + systemCode);
            assertFalse(PermissionDomain.allows(PermissionConstants.RoleScope.PROJECT, systemCode),
                    "PermissionDomain 不允许项目角色绑定系统域码: " + systemCode);
        }
        for (String projectCode : PROJECT_CODES) {
            assertFalse(PermissionDomain.allows(PermissionConstants.RoleScope.SYSTEM, projectCode),
                    "PermissionDomain 不允许系统角色绑定项目域码: " + projectCode);
            assertTrue(PermissionDomain.allows(PermissionConstants.RoleScope.PROJECT, projectCode),
                    "PermissionDomain 允许项目角色绑定项目域码: " + projectCode);
        }
        // V28 SQL 层面不得再用 LIKE 'pm:%' 把全部 pm 码授予 admin
        assertFalse(sql.contains("permission_code LIKE 'pm:%'"),
                "V28 不得用 LIKE 'pm:%' 把项目域码授予 admin（与 PermissionDomain 冲突）");
        // admin 授权块写法：显式 IN 列表；授权行主键逐行 UUID_TO_BIN(UUID())（与 V5 相同）。
        // 不能固定主键：一次 INSERT IGNORE ... SELECT 多行时固定主键会 PRIMARY 冲突被 IGNORE，只剩第一行。
        assertTrue(sql.contains("SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('"
                        + ADMIN_ROLE_UUID + "'), p.id\nFROM sys_permission p\nWHERE p.permission_code IN "
                        + "('pm:module:access', 'pm:project:create', 'pm:project:manage')"),
                "admin 授权为 IN ('pm:module:access', 'pm:project:create', 'pm:project:manage') 且逐行随机主键");

        // user：仅 pm:module:access + pm:project:create（否则普通用户进不了模块/建不了项目）
        Set<String> userGrants = grantBlockCodes(sql, USER_ROLE_UUID);
        assertEquals(Set.of("pm:module:access", "pm:project:create"), userGrants,
                "user 系统角色仅授予 pm:module:access + pm:project:create（不得含项目域码）");
        assertTrue(sql.contains("UUID_TO_BIN(UUID()), UUID_TO_BIN('"
                        + USER_ROLE_UUID + "'), p.id\nFROM sys_permission p\nWHERE p.permission_code IN "
                        + "('pm:module:access', 'pm:project:create')"),
                "user 仅授予 pm:module:access + pm:project:create（逐行随机主键）");
    }

    /**
     * 阻断-1 附带的真库实测发现：所有 {@code sys_role_permission} 授权 INSERT ... SELECT 必须用逐行随机主键
     * {@code UUID_TO_BIN(UUID())}（V5 同款幂等写法，唯一键 {@code uk_role_permission_dt} + INSERT IGNORE 保证幂等）；
     * 若用固定主键，一次 SELECT 多码时只有第一行插入成功（其余 PRIMARY 冲突被 IGNORE），授权数量会严重缺失。
     */
    @Test
    void v28_rolePermissionGrantInserts_usePerRowRandomUuid_noFixedPrimaryKey() throws IOException {
        String sql = readV28();
        Matcher m = Pattern.compile("INSERT IGNORE INTO sys_role_permission[\\s\\S]*?;").matcher(sql);
        int grantBlocks = 0;
        while (m.find()) {
            grantBlocks++;
            String block = m.group();
            assertTrue(block.contains("SELECT UUID_TO_BIN(UUID()),"),
                    "授权块主键必须逐行 UUID_TO_BIN(UUID())（不得固定主键，否则多码直插只剩一行）: " + block);
            assertFalse(block.matches("(?s).*SELECT UUID_TO_BIN\\(\\s*'018cc251[^']*'.*"),
                    "授权块不得使用固定 UUID 主键: " + block);
            assertTrue(block.matches("(?s).*FROM sys_permission p\\s+WHERE p\\.permission_code (IN|LIKE).*"),
                    "授权块必须按 permission_code 关联 sys_permission: " + block);
        }
        assertEquals(5, grantBlocks, "V28 共 5 个 PM 授权 INSERT ... SELECT（admin/user/owner/admin/member）");
    }

    @Test
    void v28_projectRoleDefaultGrants_followMatrix() throws IOException {
        String sql = readV28();
        // 取各项目角色授权块（INSERT ... SELECT ... WHERE p.permission_code IN ( ... );）
        Map<String, Set<String>> grants = new LinkedHashMap<>();
        grants.put(OWNER_ROLE_UUID, grantBlockCodes(sql, OWNER_ROLE_UUID));
        grants.put(ADMIN_PROJECT_ROLE_UUID, grantBlockCodes(sql, ADMIN_PROJECT_ROLE_UUID));
        grants.put(MEMBER_ROLE_UUID, grantBlockCodes(sql, MEMBER_ROLE_UUID));

        // project_member：全部 read + task:create/comment/edit/verify + standard/case 增删改 + badcase:create
        //                  + attachment:upload/read/delete + badcase:read + member:read
        Set<String> member = grants.get(MEMBER_ROLE_UUID);
        assertTrue(member.containsAll(List.of("pm:task:read", "pm:task:create", "pm:task:comment", "pm:task:edit",
                "pm:task:verify")), "project_member 任务码: " + member);
        assertFalse(member.contains("pm:task:delete"), "project_member 不可删任务");
        assertFalse(member.contains("pm:member:update"), "project_member 无成员管理码");
        assertFalse(member.contains("pm:project:update"), "project_member 不可改项目设置");
        assertFalse(member.contains("pm:member:invite"), "project_member 不可邀请成员");
        assertTrue(member.containsAll(List.of("pm:standard:create", "pm:standard:update", "pm:standard:delete",
                "pm:case:create", "pm:case:update", "pm:case:delete")), "project_member 标准/案例增删改");
        assertTrue(member.containsAll(List.of("pm:attachment:upload", "pm:attachment:read", "pm:attachment:delete")),
                "project_member 附件码");
        assertTrue(member.containsAll(List.of("pm:badcase:read", "pm:badcase:create")), "project_member 仅 badcase 读/创建");
        assertFalse(member.contains("pm:badcase:update"), "project_member 不可改 bad case");

        // project_admin：member 全部 + task:delete + member:* + project:update + plan:* + badcase:update/delete
        Set<String> admin = grants.get(ADMIN_PROJECT_ROLE_UUID);
        assertTrue(admin.containsAll(member), "project_admin ⊇ project_member");
        assertTrue(admin.containsAll(List.of("pm:task:delete", "pm:member:read", "pm:member:invite",
                "pm:member:approve", "pm:member:update", "pm:member:remove", "pm:project:update",
                "pm:plan:create", "pm:plan:update", "pm:plan:delete", "pm:badcase:update", "pm:badcase:delete")),
                "project_admin 额外码: " + admin);

        // project_owner：admin 全部 + 转让/删项目由 role_code=project_owner 校验（权限码集合与 admin 相同 + 全部）
        Set<String> owner = grants.get(OWNER_ROLE_UUID);
        assertTrue(owner.containsAll(admin), "project_owner ⊇ project_admin");
        assertTrue(owner.containsAll(PROJECT_CODES), "project_owner 拥有全部项目域码");
        // 固定角色不可改/不可删注释说明
        assertTrue(sql.contains("不可改"), "注释说明固定项目角色 role_code 不可改/不可删");
    }

    @Test
    void v28_seedsPmMenus_andGrantsAdminAndUser() throws IOException {
        String sql = readV28();
        Matcher menu = Pattern.compile("INSERT IGNORE INTO sys_menu[\\s\\S]*?;").matcher(sql);
        int menuCount = 0;
        while (menu.find()) {
            menuCount++;
        }
        assertEquals(4, menuCount, "PM 菜单种子：目录 + 项目列表 + 任务看板 + Bad Case 经验库");
        assertTrue(sql.contains("'项目管理', 'pm', NULL, 1"), "顶级目录「项目管理」menu_code=pm、menu_type=1");
        assertTrue(sql.contains("'/pm/project', '/pm/project/page'"), "项目列表菜单 path/component");
        assertTrue(sql.contains("'/pm/task', '/pm/task/page'"), "任务看板菜单 path/component");
        assertTrue(sql.contains("'/pm/bad-case', '/pm/bad-case/page'"), "Bad Case 经验库菜单 path/component");
        assertTrue(sql.contains("'pm:module:access', 7, 1, 0"), "目录 permission_code=pm:module:access、sort_order=7、status=1、is_hidden=0");
        // 菜单授权：admin 4 + user 4
        Matcher roleMenu = Pattern.compile("INSERT IGNORE INTO sys_role_menu[\\s\\S]*?;").matcher(sql);
        assertTrue(roleMenu.find(), "必须种子 sys_role_menu 授权");
        String roleMenuSql = roleMenu.group();
        assertEquals(4, count(roleMenuSql, ADMIN_ROLE_UUID), "admin 授予 4 个 PM 菜单");
        assertEquals(4, count(roleMenuSql, USER_ROLE_UUID), "user 授予 4 个 PM 菜单（与 pm:module:access 一起 seed，否则前端无入口）");
        // 固定菜单/授权 UUID v7
        for (int i = 1; i <= 4; i++) {
            assertTrue(sql.contains(String.format("018cc251-f470-7000-8000-0000000000%02d", i)), "菜单固定 UUID v7 #" + i);
        }
        assertTrue(sql.contains("'pm:badcase'") || sql.contains("pm:badcase"), "Bad Case 菜单 permission_code");
    }

    // ==================== 幂等写法 ====================

    @Test
    void v28_idempotentStatements_guardedByInformationSchemaAndPrepared() throws IOException {
        String sql = stripComments(readV28());
        // 加列/建索引全部走 information_schema + PREPARE/EXECUTE/DEALLOCATE（MySQL 8 无 IF NOT EXISTS）
        int prepares = count(sql, "PREPARE ruan_v28_stmt FROM @ruan_v28_sql;");
        int executes = count(sql, "EXECUTE ruan_v28_stmt;");
        int deallocs = count(sql, "DEALLOCATE PREPARE ruan_v28_stmt;");
        assertEquals(2, prepares, "V28 共 2 个幂等块（scope 加列 + idx_role_scope 索引），实际 " + prepares);
        assertEquals(prepares, executes, "每个 PREPARE 都必须 EXECUTE");
        assertEquals(prepares, deallocs, "每个 PREPARE 都必须 DEALLOCATE");
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim().toUpperCase(Locale.ROOT);
            assertFalse(trimmed.startsWith("ALTER TABLE"), "不得含裸 ALTER TABLE: " + line);
            assertFalse(trimmed.startsWith("CREATE INDEX"), "不得含裸 CREATE INDEX: " + line);
            assertFalse(trimmed.startsWith("CREATE UNIQUE INDEX"), "不得含裸 CREATE UNIQUE INDEX: " + line);
        }
        assertTrue(sql.contains("EXISTS (SELECT 1 FROM information_schema."), "必须按 information_schema 存在性判断");
        assertTrue(sql.contains("TABLE_SCHEMA = DATABASE()"), "必须按当前库判断");
        // 建表幂等：CREATE TABLE IF NOT EXISTS；种子幂等：INSERT IGNORE
        assertEquals(11, count(sql.toUpperCase(Locale.ROOT), "CREATE TABLE IF NOT EXISTS "), "11 张表均 IF NOT EXISTS 幂等建表");
        assertTrue(count(sql.toUpperCase(Locale.ROOT), "INSERT IGNORE INTO ") >= 15, "种子全部 INSERT IGNORE 幂等");
        // 括号/引号配平（单引号成对，'' 转义计入）
        assertTrue(sql.chars().filter(c -> c == '\'').count() % 2 == 0, "单引号必须成对配平");
        long open = sql.chars().filter(c -> c == '(').count();
        long close = sql.chars().filter(c -> c == ')').count();
        assertEquals(open, close, "括号必须配平");
    }

    // ==================== V30 细粒度读码种子与授权 ====================

    @Test
    void v30_seedsThreeReadCodes_withFixedUuidV7AndApiPermissionFlags() throws IOException {
        String sql = stripComments(readV30());
        Matcher insert = Pattern.compile("INSERT IGNORE INTO sys_permission[\\s\\S]*?;").matcher(sql);
        assertTrue(insert.find(), "V30 必须种子 sys_permission");
        String block = insert.group();
        assertFalse(insert.find(), "V30 只有 1 个 sys_permission 种子 INSERT");
        assertFalse(block.contains("UUID_TO_BIN(UUID())"), "sys_permission 主键必须为固定 UUID v7");
        assertEquals(3, count(block, "UUID_TO_BIN('018cc251-f466-"), "恰好 3 行权限种子");

        String[] expectedRows = {
                "UUID_TO_BIN('" + V30_PERMISSION_UUIDS.get(0) + "'), '计划-查看', 'pm:plan:read', 3, '查看项目计划列表', 350, 1)",
                "UUID_TO_BIN('" + V30_PERMISSION_UUIDS.get(1) + "'), '任务状态-查看', 'pm:task-state:read', 3, '查看项目生效任务状态列表', 351, 1)",
                "UUID_TO_BIN('" + V30_PERMISSION_UUIDS.get(2) + "'), '项目-查看', 'pm:project:read', 3, '查看项目详情与项目列表（API Key 须指定 projectId）', 352, 1)"
        };
        for (int i = 0; i < expectedRows.length; i++) {
            assertTrue(block.contains(expectedRows[i]), "权限种子行完整匹配（中文名/码/type=3/status=1）: " + expectedRows[i]);
            String code = V30_READ_CODES.get(i);
            assertTrue(code.matches("pm:[a-zA-Z-]+:[a-zA-Z-]+"), "三段式权限码: " + code);
            assertTrue(PermissionDomain.allows(PermissionConstants.RoleScope.PROJECT, code),
                    "V30 读码属于项目域: " + code);
            assertFalse(PermissionDomain.allows(PermissionConstants.RoleScope.SYSTEM, code),
                    "V30 读码不属于系统域: " + code);
        }
    }

    @Test
    void v30_grantsOnlyThreeDefaultProjectRoles_withPerRowRandomUuid() throws IOException {
        String sql = stripComments(readV30());
        Matcher m = Pattern.compile("INSERT IGNORE INTO sys_role_permission[\\s\\S]*?;").matcher(sql);
        Map<String, Set<String>> grantsByRole = new LinkedHashMap<>();
        while (m.find()) {
            String block = m.group();
            assertTrue(block.contains("SELECT UUID_TO_BIN(UUID()),"), "授权主键必须逐行 UUID_TO_BIN(UUID())");
            assertFalse(block.contains("permission_code LIKE"), "授权必须显式 IN 列表，禁止 LIKE 泛化");
            assertTrue(block.contains("IN ('pm:plan:read', 'pm:task-state:read', 'pm:project:read')"),
                    "授权必须恰好 3 个 V30 读码: " + block);
            Matcher role = Pattern.compile("UUID_TO_BIN\\('([^']+)'\\)").matcher(block);
            assertTrue(role.find(), "授权块须指定角色 UUID");
            grantsByRole.put(role.group(1), grantBlockCodes(sql, role.group(1)));
        }
        assertEquals(3, grantsByRole.size(), "V30 恰好 3 个项目角色授权块");
        for (String roleUuid : List.of(OWNER_ROLE_UUID, ADMIN_PROJECT_ROLE_UUID, MEMBER_ROLE_UUID)) {
            assertEquals(new HashSet<>(V30_READ_CODES), grantsByRole.get(roleUuid),
                    "默认项目角色须获授全部 3 个 V30 读码: " + roleUuid);
        }
        assertFalse(grantsByRole.containsKey(ADMIN_ROLE_UUID), "系统角色 admin 不得直接授 V30 项目域码");
        assertFalse(grantsByRole.containsKey(USER_ROLE_UUID), "系统角色 user 不得直接授 V30 项目域码");

        String upper = sql.toUpperCase(Locale.ROOT);
        assertFalse(upper.contains("UPDATE ") || upper.contains("DELETE ") || upper.contains("ALTER TABLE")
                || upper.contains("DROP "), "V30 只做 INSERT IGNORE 种子，不改已有数据/结构");
        assertTrue(sql.chars().filter(c -> c == '\'').count() % 2 == 0, "单引号配平");
    }

    @Test
    void pmPermissionCodes_projectCodesMatchV28PlusV30_withoutProjectManage() {
        Set<String> expected = new HashSet<>(PROJECT_CODES);
        expected.addAll(V30_READ_CODES);
        assertEquals(33, expected.size(), "项目域码 = V28 30 + V30 3 = 33");
        assertEquals(expected, new HashSet<>(PmPermissionCodes.PROJECT_CODES),
                "PmPermissionCodes.PROJECT_CODES 必须与 V28+V30 种子一致");
        assertEquals(33, PmPermissionCodes.PROJECT_CODES.size(), "PROJECT_CODES 无重复");
        assertFalse(PmPermissionCodes.PROJECT_CODES.contains(PmPermissionCodes.PROJECT_MANAGE),
                "pm:project:manage 是系统域码，不得混入 PROJECT_CODES（即不可作为 API Key 项目域可授予码）");
    }

    // ==================== helpers ====================

    private static int count(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    /** 取某角色 UUID 对应授权 INSERT 的 WHERE permission_code IN (...) 列表中的权限码集合。 */
    private static Set<String> grantBlockCodes(String sql, String roleUuid) {
        Set<String> codes = new HashSet<>();
        Matcher m = Pattern.compile("INSERT IGNORE INTO sys_role_permission[\\s\\S]*?;").matcher(sql);
        while (m.find()) {
            String block = m.group();
            if (!block.contains(roleUuid)) {
                continue;
            }
            Matcher code = Pattern.compile("'(pm:[a-zA-Z-]+:[a-zA-Z-]+)'").matcher(block);
            while (code.find()) {
                codes.add(code.group(1));
            }
        }
        assertFalse(codes.isEmpty(), "未找到角色授权块: " + roleUuid);
        return codes;
    }
}
