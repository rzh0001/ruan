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
import java.util.HashMap;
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
 * PM 全量迁移契约（合并入 V1__init_full.sql）：
 * 纯 SQL 文本断言，不连库；锁定 11 张 pm_ 表最终结构、唯一键、全局状态模板、
 * 项目角色与 PM 权限码种子、PM 菜单归属 pm-workspace 及角色授权。
 *
 * @author ruanzh
 * @since 1.0
 */
class PmMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V1 = "V1__init_full.sql";
    private static final String V2 = "V2__bot_init.sql";
    private static final String V3 = "V3__drop_pm_project_base_branch.sql";

    /** 11 张 pm_ 表。 */
    private static final List<String> PM_TABLES = List.of(
            "pm_project", "pm_plan", "pm_task", "pm_task_standard", "pm_task_case",
            "pm_task_activity", "pm_task_attachment", "pm_project_member",
            "pm_project_member_manage", "pm_bad_case", "pm_task_state");

    /** 表 -> 业务唯一键（末列 delete_time，5 张）。 */
    private static final Map<String, String> UNIQUE_KEYS = new LinkedHashMap<>();

    static {
        UNIQUE_KEYS.put("pm_project", "UNIQUE KEY `uk_pm_project_key_dt` (`key`,`delete_time`)");
        UNIQUE_KEYS.put("pm_task", "UNIQUE KEY `uk_pm_task_project_num_dt` (`project_id`,`num`,`delete_time`)");
        UNIQUE_KEYS.put("pm_task_attachment",
                "UNIQUE KEY `uk_pm_att_owner_file_dt` (`owner_type`,`owner_id`,`file_id`,`delete_time`)");
        UNIQUE_KEYS.put("pm_project_member",
                "UNIQUE KEY `uk_pm_member_dt` (`project_id`,`account_id`,`delete_time`)");
        UNIQUE_KEYS.put("pm_task_state",
                "UNIQUE KEY `uk_pm_task_state_scope_code_dt` (`project_id`,`code`,`delete_time`)");
    }

    private static final Map<String, List<String>> REQUIRED_COLUMNS = new LinkedHashMap<>();

    static {
        REQUIRED_COLUMNS.put("pm_project", List.of("id", "key", "name", "description", "repo_url",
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

    private static final String ADMIN_ROLE_UUID = "0x018CC251F40071D7834F5E1CC912B79F";
    private static final String USER_ROLE_UUID = "0x018CC251F4017C588B8D7F32383C0581";
    private static final String OWNER_ROLE_UUID = "0x018CC251F43070008000000000000001";
    private static final String ADMIN_PROJECT_ROLE_UUID = "0x018CC251F43070008000000000000002";
    private static final String MEMBER_ROLE_UUID = "0x018CC251F43070008000000000000003";
    private static final String PM_APP_UUID = "0x018CC251F50070008000000000000002";

    private static final List<String> PROJECT_CODES = List.of(
            "pm:task:read", "pm:task:create", "pm:task:comment", "pm:task:edit", "pm:task:delete", "pm:task:verify",
            "pm:standard:read", "pm:standard:create", "pm:standard:update", "pm:standard:delete",
            "pm:case:read", "pm:case:create", "pm:case:update", "pm:case:delete",
            "pm:attachment:upload", "pm:attachment:read", "pm:attachment:delete",
            "pm:badcase:read", "pm:badcase:create", "pm:badcase:update", "pm:badcase:delete",
            "pm:member:read", "pm:member:invite", "pm:member:approve", "pm:member:update", "pm:member:remove",
            "pm:project:read", "pm:project:update", "pm:plan:read", "pm:plan:create", "pm:plan:update",
            "pm:plan:delete", "pm:task-state:read");

    private static final List<String> SYSTEM_CODES = List.of(
            "pm:module:access", "pm:project:create", "pm:project:manage");

    @Test
    void migrationDir_containsOnlyV1V2AndV3() throws IOException {
        List<String> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(root().resolve(MIGRATION_DIR))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".sql"))
                    .sorted()
                    .forEach(files::add);
        }
        assertEquals(List.of(V1, V2, V3), files, "Flyway 目录只包含 V1、V2 与 V3 增量迁移");
    }

    @Test
    void v3_dropsPmProjectBaseBranchOnly() throws IOException {
        assertTrue(tableDdl(readV1(), "pm_project").contains("`base_branch`"),
                "V1 基线保留 pm_project.base_branch（不可编辑已执行迁移）");
        String sql = readMigration(V3).trim();
        assertEquals("ALTER TABLE `pm_project` DROP COLUMN `base_branch`;", sql,
                "V3 只允许删除 pm_project.base_branch");
    }

    @Test
    void v1_sysRoleHasScopeColumnAndIndex() throws IOException {
        String ddl = tableDdl(readV1(), "sys_role");
        assertTrue(ddl.contains("`scope` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'system'"),
                "sys_role.scope 默认 system");
        assertTrue(ddl.contains("COMMENT '角色作用域：system=系统角色，project=项目角色'"), "scope 中文 COMMENT");
        assertTrue(ddl.contains("KEY `idx_role_scope` (`scope`)"), "scope 索引");
        String sql = readV1();
        for (String[] role : new String[][]{
                {"0x018CC251F43070008000000000000001", "project_owner"},
                {"0x018CC251F43070008000000000000002", "project_admin"},
                {"0x018CC251F43070008000000000000003", "project_member"}}) {
            assertTrue(sql.contains("(" + role[0] + ",'"),
                    "缺少项目角色: " + role[1]);
            assertTrue(sql.contains("'" + role[1] + "','project'"), "角色 scope=project: " + role[1]);
        }
    }

    @Test
    void v1_createsElevenPmTablesWithAuditAndLogicDeleteColumns() throws IOException {
        String sql = readV1();
        for (String table : PM_TABLES) {
            String ddl = tableDdl(sql, table);
            for (String column : REQUIRED_COLUMNS.get(table)) {
                assertTrue(ddl.contains("`" + column + "`"), table + " 缺少列: " + column);
            }
            assertTrue(ddl.contains("PRIMARY KEY (`id`)"), table + " 主键 id");
            assertTrue(ddl.contains("`deleted` tinyint(1) NOT NULL DEFAULT '0'"), table + " deleted 列");
            assertTrue(ddl.contains("`delete_time` bigint NOT NULL DEFAULT '0'"), table + " delete_time 列");
            assertTrue(ddl.contains("COMMENT '删除标记：0=正常，1=已删除'"), table + " deleted 中文 COMMENT");
            assertTrue(ddl.contains("COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）'"),
                    table + " delete_time 中文 COMMENT");
            assertTrue(ddl.contains("`version`"), table + " 带 version");
            assertTrue(ddl.contains("`created`"), table + " 带 created");
            assertTrue(tableStatement(sql, table).contains("ENGINE=InnoDB"), table + " InnoDB");
            assertTrue(tableStatement(sql, table).contains("utf8mb4"), table + " utf8mb4");
            assertTrue(tableStatement(sql, table).contains("COMMENT='"), table + " 表中文 COMMENT");
        }
        assertEquals(11, PM_TABLES.size());
    }

    @Test
    void v1_uniqueKeysAllIncludeDeleteTimeAsLastColumn() throws IOException {
        String sql = readV1();
        for (Map.Entry<String, String> entry : UNIQUE_KEYS.entrySet()) {
            String ddl = tableDdl(sql, entry.getKey());
            assertTrue(ddl.contains(entry.getValue()),
                    entry.getKey() + " 唯一键必须为 [" + entry.getValue() + "]（含 delete_time 末列）");
            Matcher matcher = Pattern.compile("UNIQUE KEY `([^`]+)` \\(([^)]*)\\)").matcher(ddl);
            while (matcher.find()) {
                assertTrue(matcher.group(2).trim().endsWith("`delete_time`"),
                        entry.getKey() + " 唯一键 " + matcher.group(1) + " 必须以 delete_time 结尾: " + matcher.group(2));
            }
        }
        long uniqueCount = PM_TABLES.stream().filter(t -> tableDdl(sql, t).contains("UNIQUE KEY")).count();
        assertEquals(5, uniqueCount, "带业务唯一键的 pm_ 表恰好 5 张");
    }

    @Test
    void v1_columnSemanticsMatchFinalConstraints() throws IOException {
        String sql = readV1();
        String taskState = tableDdl(sql, "pm_task_state");
        assertTrue(taskState.contains("`project_id` binary(16) DEFAULT NULL"),
                "pm_task_state.project_id 可 NULL（全局模板行）");
        String badCase = tableDdl(sql, "pm_bad_case");
        assertTrue(badCase.matches("(?s).*`source` varchar\\(16\\) COLLATE utf8mb4_unicode_ci NOT NULL.*"),
                "pm_bad_case.source 必填 NOT NULL");
        assertTrue(badCase.contains("`task_id` binary(16) NOT NULL"), "pm_bad_case.task_id NOT NULL");
        assertTrue(badCase.contains("DEFAULT 'open'"), "pm_bad_case.status 默认 open");
        String task = tableDdl(sql, "pm_task");
        assertTrue(task.contains("DEFAULT 'backlog'"), "pm_task.status 默认 backlog");
        assertTrue(task.contains("DEFAULT '3'"), "pm_task.priority 默认 3");
        String activity = tableDdl(sql, "pm_task_activity");
        assertTrue(activity.contains("`operation` varchar(24) COLLATE utf8mb4_unicode_ci NOT NULL"),
                "operation NOT NULL");
        assertTrue(activity.contains("`actor_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL"),
                "actor_type NOT NULL");
        assertTrue(activity.contains("`metadata` json"), "metadata JSON");
        String project = tableDdl(sql, "pm_project");
        assertTrue(project.contains("`num_seq` int NOT NULL DEFAULT '0'"), "pm_project.num_seq 计数器默认 0");
        assertTrue(tableDdl(sql, "pm_project_member").contains("scope=project"),
                "role_id 注释说明 scope=project");
    }

    @Test
    void v1_seedsElevenGlobalTemplateStatesWithFixedUuid() throws IOException {
        String sql = readV1();
        List<String> rows = new ArrayList<>();
        Matcher matcher = Pattern.compile("INSERT INTO `pm_task_state`[^\\n]*;").matcher(sql);
        while (matcher.find()) {
            rows.add(matcher.group());
        }
        assertEquals(11, rows.size(), "必须种子 pm_task_state 全局模板 11 个预设状态");
        String all = String.join("\n", rows);
        for (String code : List.of("backlog", "todo", "designing", "developing", "reviewing", "testing",
                "deploying", "verifying", "blocked", "done", "closed")) {
            assertTrue(all.contains("'" + code + "'"), "缺少预设状态: " + code);
        }
        assertTrue(all.contains("NULL,'backlog','待规划'"), "全局模板行 project_id 必须为 NULL");
        for (int i = 1; i <= 11; i++) {
            assertTrue(all.contains(String.format("0x018CC251F450700080000000000000%02d", i)),
                    "缺少固定 UUID v7 全局状态主键 #" + i);
        }
        assertFalse(all.contains("UUID_TO_BIN"), "pm_task_state 种子必须固定 UUID v7（不随机）");
    }

    @Test
    void v1_seedsAllPmPermissionCodes_threeSegmentAndFixedUuid() throws IOException {
        String sql = readV1();
        Set<String> seeded = new HashSet<>();
        Matcher matcher = Pattern.compile("INSERT INTO `sys_permission` \\([^)]*\\) VALUES \\((0x[0-9A-F]+),'[^']*','(pm:[^']+)'")
                .matcher(sql);
        while (matcher.find()) {
            String code = matcher.group(2);
            assertTrue(code.matches("pm:[a-zA-Z-]+:[a-zA-Z]+"), "三段式: " + code);
            seeded.add(code);
        }
        List<String> expected = new ArrayList<>(SYSTEM_CODES);
        expected.addAll(PROJECT_CODES);
        assertEquals(36, expected.size(), "PM 权限码 = 系统域 3 + 项目域 33");
        assertEquals(new HashSet<>(expected), seeded, "V1 必须种子全部 PM 权限码（系统域 3 + 项目域 33）");
        assertFalse(seeded.contains("pm:task:transition"), "无 pm:task:transition（状态自由编辑无流程控制）");
        assertEquals(new HashSet<>(ALL_CODES), new HashSet<>(PmPermissionCodes.ALL_CODES),
                "PmPermissionCodes 常量必须与种子全集一致");
    }

    @Test
    void v1_grantsAdminSystemDomainCodesOnlyAndUserModuleAccessAndProjectCreate() throws IOException {
        String sql = readV1();
        Map<String, Set<String>> grants = rolePermissionCodes(sql);
        Set<String> adminGrants = filterPrefix(grants.getOrDefault(ADMIN_ROLE_UUID, Set.of()), "pm:");
        assertEquals(Set.of("pm:module:access", "pm:project:create", "pm:project:manage"), adminGrants,
                "admin 系统角色只能授予 PM 系统域 3 码（不得含项目域码）");
        Set<String> userGrants = filterPrefix(grants.getOrDefault(USER_ROLE_UUID, Set.of()), "pm:");
        assertEquals(Set.of("pm:module:access", "pm:project:create"), userGrants,
                "user 系统角色仅授予 pm:module:access + pm:project:create");
        for (String systemCode : SYSTEM_CODES) {
            assertTrue(PermissionDomain.allows(PermissionConstants.RoleScope.SYSTEM, systemCode),
                    "PermissionDomain 允许系统角色绑定该 PM 系统域码: " + systemCode);
            assertFalse(PermissionDomain.allows(PermissionConstants.RoleScope.PROJECT, systemCode),
                    "PermissionDomain 不允许项目角色绑定系统域码: " + systemCode);
        }
        for (String projectCode : PROJECT_CODES) {
            assertFalse(PermissionDomain.allows(PermissionConstants.RoleScope.SYSTEM, projectCode),
                    "PermissionDomain 不允许系统角色绑定项目域码: " + projectCode);
            assertTrue(PermissionDomain.allows(PermissionConstants.RoleScope.PROJECT, projectCode),
                    "PermissionDomain 允许项目角色绑定项目域码: " + projectCode);
        }
    }

    @Test
    void v1_projectRoleGrantsFollowMatrix() throws IOException {
        Map<String, Set<String>> grants = rolePermissionCodes(readV1());
        Set<String> owner = grants.getOrDefault(OWNER_ROLE_UUID, Set.of());
        Set<String> admin = grants.getOrDefault(ADMIN_PROJECT_ROLE_UUID, Set.of());
        Set<String> member = grants.getOrDefault(MEMBER_ROLE_UUID, Set.of());

        assertEquals(new HashSet<>(PROJECT_CODES), owner, "project_owner 拥有全部 33 个项目域码");
        assertEquals(owner, admin, "project_admin 权限码集合与 project_owner 相同（转让/删项目另按 role_code 校验）");
        assertEquals(22, member.size(), "project_member 应持有 22 个项目域码");
        assertTrue(owner.containsAll(member));
        assertTrue(member.containsAll(List.of("pm:task:read", "pm:task:create", "pm:task:comment",
                "pm:task:edit", "pm:task:verify", "pm:standard:read", "pm:standard:create",
                "pm:standard:update", "pm:standard:delete", "pm:case:read", "pm:case:create",
                "pm:case:update", "pm:case:delete", "pm:attachment:upload", "pm:attachment:read",
                "pm:attachment:delete", "pm:badcase:read", "pm:badcase:create", "pm:member:read",
                "pm:project:read", "pm:plan:read", "pm:task-state:read")));
        assertFalse(member.contains("pm:task:delete"), "project_member 不可删任务");
        assertFalse(member.contains("pm:member:update"), "project_member 无成员管理码");
        assertFalse(member.contains("pm:project:update"), "project_member 不可改项目设置");
        assertFalse(member.contains("pm:badcase:update"), "project_member 不可改 bad case");
    }

    @Test
    void v1_seedsFourPmMenusUnderPmWorkspaceAndGrantsAdminAndUser() throws IOException {
        String sql = readV1();
        List<String> pmMenuRows = new ArrayList<>();
        Matcher row = Pattern.compile("INSERT INTO `sys_menu`[^\\n]*").matcher(sql);
        while (row.find()) {
            if (row.group().contains(PM_APP_UUID)) {
                pmMenuRows.add(row.group());
            }
        }
        assertEquals(4, pmMenuRows.size(), "PM 菜单种子恰好 4 条，全部归属 pm-workspace");
        String menus = String.join("\n", pmMenuRows);
        assertTrue(menus.contains("'项目管理','pm',NULL,1,'/pm',NULL,NULL,'FolderKanban'"),
                "顶级目录「项目管理」menu_code=pm、menu_type=1");
        assertTrue(menus.contains("'项目列表','pm:project',"), "项目列表菜单");
        assertTrue(menus.contains("'/pm/project','/pm/project/page'"), "项目列表 path/component");
        assertTrue(menus.contains("'任务看板','pm:task',"), "任务看板菜单");
        assertTrue(menus.contains("'/pm/task','/pm/task/page'"), "任务看板 path/component");
        assertTrue(menus.contains("'Bad Case 经验库','pm:badcase',"), "Bad Case 菜单");
        assertTrue(menus.contains("'/pm/bad-case','/pm/bad-case/page'"), "Bad Case path/component");
        assertTrue(menus.contains("'pm:module:access',7,1"), "目录 permission_code=pm:module:access、sort_order=7");
        for (int i = 1; i <= 4; i++) {
            assertTrue(menus.contains(String.format("0x018CC251F470700080000000000000%02d", i)),
                    "PM 菜单固定 UUID v7 #" + i);
        }

        List<String> pmMenuIds = List.of(
                "0x018CC251F47070008000000000000001",
                "0x018CC251F47070008000000000000002",
                "0x018CC251F47070008000000000000003",
                "0x018CC251F47070008000000000000004");
        Map<String, Set<String>> menuGrants = roleMenuGrants(sql);
        for (String roleUuid : List.of(ADMIN_ROLE_UUID, USER_ROLE_UUID)) {
            Set<String> granted = menuGrants.getOrDefault(roleUuid, Set.of());
            assertTrue(granted.containsAll(pmMenuIds), "PM 菜单必须授予角色: " + roleUuid);
        }
    }

    // ==================== helpers ====================

    private static String readV1() throws IOException {
        return readMigration(V1);
    }

    private static String readMigration(String file) throws IOException {
        return Files.readString(root().resolve(MIGRATION_DIR).resolve(file), StandardCharsets.UTF_8);
    }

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

    private static String tableDdl(String sql, String table) {
        Matcher matcher = Pattern.compile(
                "CREATE TABLE `" + Pattern.quote(table) + "` \\(([\\s\\S]*?)\\) ENGINE=").matcher(sql);
        assertTrue(matcher.find(), "缺少建表: " + table);
        return matcher.group(1);
    }

    private static String tableStatement(String sql, String table) {
        Matcher matcher = Pattern.compile(
                "CREATE TABLE `" + Pattern.quote(table) + "` \\([\\s\\S]*?;").matcher(sql);
        assertTrue(matcher.find(), "缺少建表: " + table);
        return matcher.group();
    }

    /** 解析 V1：permission id -> code，以及 role id -> 权限码集合。 */
    private static Map<String, Set<String>> rolePermissionCodes(String sql) {
        Map<String, String> permissionIdToCode = new HashMap<>();
        Matcher perms = Pattern.compile(
                "INSERT INTO `sys_permission` \\([^)]*\\) VALUES \\((0x[0-9A-F]+),'[^']*','([^']+)'").matcher(sql);
        while (perms.find()) {
            permissionIdToCode.put(perms.group(1), perms.group(2));
        }
        Map<String, Set<String>> grants = new HashMap<>();
        Matcher rows = Pattern.compile(
                "INSERT INTO `sys_role_permission`[^\\n]*VALUES \\([^,]+,(0x[0-9A-F]+),(0x[0-9A-F]+),")
                .matcher(sql);
        while (rows.find()) {
            String code = permissionIdToCode.get(rows.group(2));
            if (code != null) {
                grants.computeIfAbsent(rows.group(1), ignored -> new HashSet<>()).add(code);
            }
        }
        return grants;
    }

    /** 解析 V1：role id -> menu id 集合。 */
    private static Map<String, Set<String>> roleMenuGrants(String sql) {
        Map<String, Set<String>> grants = new HashMap<>();
        Matcher rows = Pattern.compile(
                "INSERT INTO `sys_role_menu`[^\\n]*VALUES \\([^,]+,(0x[0-9A-F]+),(0x[0-9A-F]+),").matcher(sql);
        while (rows.find()) {
            grants.computeIfAbsent(rows.group(1), ignored -> new HashSet<>()).add(rows.group(2));
        }
        return grants;
    }

    private static Set<String> filterPrefix(Set<String> codes, String prefix) {
        Set<String> result = new HashSet<>();
        for (String code : codes) {
            if (code.startsWith(prefix)) {
                result.add(code);
            }
        }
        return result;
    }

    private static final List<String> ALL_CODES = List.of(
            "pm:module:access", "pm:project:create", "pm:project:manage",
            "pm:task:read", "pm:task:create", "pm:task:comment", "pm:task:edit", "pm:task:delete", "pm:task:verify",
            "pm:standard:read", "pm:standard:create", "pm:standard:update", "pm:standard:delete",
            "pm:case:read", "pm:case:create", "pm:case:update", "pm:case:delete",
            "pm:attachment:upload", "pm:attachment:read", "pm:attachment:delete",
            "pm:badcase:read", "pm:badcase:create", "pm:badcase:update", "pm:badcase:delete",
            "pm:member:read", "pm:member:invite", "pm:member:approve", "pm:member:update", "pm:member:remove",
            "pm:project:read", "pm:project:update", "pm:plan:read", "pm:plan:create", "pm:plan:update",
            "pm:plan:delete", "pm:task-state:read");
}
