package com.ruanzh;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V1__init_full.sql + V2__bot_init.sql 终态契约。
 *
 * <p>纯 SQL 文本断言，不连库；锁定 sys_app 元数据列白名单、sys_menu.app_id 归属、
 * 应用与菜单种子、5 个 bot 账户与 user 角色绑定；V2 不含凭据、API Key 或业务数据种子。</p>
 */
class V1V2MigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V1 = "V1__init_full.sql";
    private static final String V2 = "V2__bot_init.sql";

    private static final String ADMIN_APP_ID = "0x018CC251F50070008000000000000001";
    private static final String PM_APP_ID = "0x018CC251F50070008000000000000002";
    private static final String USER_ROLE_ID = "0x018CC251F4017C588B8D7F32383C0581";

    @Test
    void v1SysAppHasMetadataColumnsWithoutPermissionOrShellFields() throws IOException {
        String ddl = tableDdl(read(V1), "sys_app");
        List<String> columns = new ArrayList<>();
        Matcher column = Pattern.compile("^\\s*`([a-z_]+)` ", Pattern.MULTILINE).matcher(ddl);
        while (column.find()) {
            columns.add(column.group(1));
        }
        assertEquals(List.of("id", "app_code", "app_name", "icon", "base_path", "default_path",
                "sort_order", "status", "created", "created_by", "updated", "updated_by", "version",
                "deleted", "delete_time"), columns, "sys_app 列清单必须精确匹配元数据白名单");
        assertTrue(ddl.contains("UNIQUE KEY `uk_sys_app_code_dt` (`app_code`,`delete_time`)"),
                "sys_app 唯一键 (app_code, delete_time)");
        assertTrue(ddl.contains("KEY `idx_sys_app_sort` (`sort_order`,`status`,`delete_time`)"),
                "sys_app 索引 (sort_order, status, delete_time)");
    }

    @Test
    void v1SeedsTwoAppsWithoutPermissionOrShellColumns() throws IOException {
        String sql = read(V1);
        assertEquals(2, count(sql, "INSERT INTO `sys_app`"), "sys_app 种子恰好 2 条");
        assertTrue(sql.contains("'ruan-admin','Ruan 管理后台','Settings','/','/dashboard',10,1"),
                "ruan-admin 种子字段");
        assertTrue(sql.contains("'pm-workspace','项目管理','FolderKanban','/pm','/pm/project',20,1"),
                "pm-workspace 种子字段");
    }

    @Test
    void v1SysMenuHasAppIdAndOwnershipIndex() throws IOException {
        String ddl = tableDdl(read(V1), "sys_menu");
        assertTrue(ddl.contains("`app_id` binary(16) NOT NULL COMMENT '归属应用ID'"),
                "sys_menu.app_id 必须 BINARY(16) NOT NULL");
        assertTrue(ddl.contains("KEY `idx_sys_menu_app_parent` (`app_id`,`parent_id`,`sort_order`)"),
                "sys_menu 应用归属索引");
        String sql = read(V1);
        List<String> menuRows = new ArrayList<>();
        Matcher matcher = Pattern.compile("INSERT INTO `sys_menu`[^\\n]*").matcher(sql);
        while (matcher.find()) {
            menuRows.add(matcher.group());
        }
        assertEquals(24, menuRows.size(), "V1 菜单种子共 24 条");
        long adminMenus = menuRows.stream().filter(row -> row.contains(ADMIN_APP_ID)).count();
        long pmMenus = menuRows.stream().filter(row -> row.contains(PM_APP_ID)).count();
        assertEquals(20, adminMenus, "ruan-admin 归属菜单 20 条");
        assertEquals(4, pmMenus, "pm-workspace 归属 PM 菜单 4 条");
        assertEquals(24, adminMenus + pmMenus, "所有菜单都必须归属到一个应用");
    }

    @Test
    void v1SystemAppPermissionAndMenuSeeded() throws IOException {
        String sql = read(V1);
        for (String action : List.of("create", "update", "delete", "view", "export", "count")) {
            assertTrue(sql.contains("'system:app:" + action + "'"),
                    "缺少 system:app:" + action + " 权限码种子");
        }
        assertTrue(sql.contains(ADMIN_APP_ID + ",'应用管理','system:app'"),
                "应用管理菜单必须归属 ruan-admin");
        assertTrue(sql.contains("'/system/app','/system/app/page'"), "应用管理菜单路径/组件");
        assertTrue(sql.contains("0x018CC251F52070008000000000000010"),
                "应用管理菜单固定 UUID v7");
        assertTrue(sql.contains("0x018CC251F52070008000000000000011,0x018CC251F40071D7834F5E1CC912B79F,"
                        + "0x018CC251F52070008000000000000010"),
                "应用管理菜单必须仅授权 admin 角色");
    }

    @Test
    void v1EveryMenuPathHasMatchingFrontendRoute() throws IOException {
        String sql = read(V1);
        List<String> paths = new ArrayList<>();
        Matcher menuRow = Pattern.compile("INSERT INTO `sys_menu`[^\\n]*").matcher(sql);
        while (menuRow.find()) {
            String pathValue = sqlColumns(menuRow.group()).get(6);
            if (!"NULL".equals(pathValue)) {
                paths.add(pathValue.replace("'", ""));
            }
        }
        assertEquals(20, paths.size(), "V1 带 path 的菜单种子共 20 条");
        Path appRoot = root().resolve("ruan-frontend/src/app");
        for (String path : paths) {
            assertTrue(path.startsWith("/"), "菜单 path 必须以 / 开头: " + path);
            boolean dashboardRoute = Files.isRegularFile(
                    appRoot.resolve("(dashboard)").resolve(path.substring(1)).resolve("page.tsx"));
            boolean pmRoute = Files.isRegularFile(
                    appRoot.resolve("(pm)").resolve(path.substring(1)).resolve("page.tsx"));
            assertTrue(dashboardRoute || pmRoute,
                    "菜单 path 在前端路由组中缺少对应 page.tsx: " + path);
        }
        assertTrue(paths.contains("/system/sysDict/data"), "字典数据路径必须为 /system/sysDict/data");
        assertTrue(paths.contains("/system/app"), "应用管理路径必须为 /system/app");
    }

    @Test
    void v2UsesOnlyInsertIgnoreAndFixedUuids() throws IOException {
        String sql = read(V2);
        assertEquals(2, count(sql, "INSERT IGNORE INTO "), "V2 共 2 个 INSERT IGNORE 种子块（账户、角色绑定）");
        assertFalse(Pattern.compile("(?m)^\\s*INSERT INTO\\s").matcher(sql).find(),
                "V2 不得出现不带 IGNORE 的 INSERT");
        assertFalse(sql.contains("UUID_TO_BIN(UUID())"), "V2 不得使用随机 UUID");
        assertFalse(sql.contains("UUID()"), "V2 主键必须全部固定 UUID v7");
        assertFalse(Pattern.compile("['\"]sk_[A-Za-z0-9]{8,}").matcher(sql).find(),
                "V2 不得包含明文 sk_ secret");
    }

    @Test
    void v2SeedsFiveBotsWithFixedUuidsAndUserRole() throws IOException {
        String sql = read(V2);
        Map<Integer, String> bots = new HashMap<>();
        Matcher account = Pattern.compile(
                "INSERT IGNORE INTO sys_account\\s[\\s\\S]*?;").matcher(sql);
        while (account.find()) {
            Matcher row = Pattern.compile(
                    "\\(0x018CC251F6007000800000000000000(\\d),'([a-z_]+)','!BOT_PASSWORD_UNSET!',0,")
                    .matcher(account.group());
            while (row.find()) {
                bots.put(Integer.parseInt(row.group(1)), row.group(2));
            }
        }
        assertEquals(Map.of(
                1, "bot_zongzhi",
                2, "bot_laoba",
                3, "bot_reviewer",
                4, "bot_tester",
                5, "bot_deploy"), bots, "V2 必须种子 5 个固定 UUID v7 的 bot 账户");
        assertFalse(sql.contains("$2a$10$"), "V2 不得内置可登录的统一 BCrypt 口令哈希（由凭据初始化脚本运行时生成）");

        int userRoleBindings = 0;
        Matcher role = Pattern.compile("INSERT IGNORE INTO sys_account_role\\s[\\s\\S]*?;").matcher(sql);
        while (role.find()) {
            Matcher row = Pattern.compile(
                    "\\(0x018CC251F6017000800000000000000\\d,0x018CC251F6007000800000000000000\\d,"
                            + Pattern.quote(USER_ROLE_ID) + ",").matcher(role.group());
            while (row.find()) {
                userRoleBindings++;
            }
        }
        assertEquals(5, userRoleBindings, "5 个 bot 必须全部绑定系统角色 user");
    }

    @Test
    void v2SeedsOnlyBotsAndRoleBindingsWithoutCredentialsOrBusinessData() throws IOException {
        String sql = read(V2);
        for (String forbidden : List.of(
                "sys_api_key", "secret_hash", "pm_project", "pm_task", "pm_task_state",
                "pm_task_activity", "pm_project_member", "pm_project_member_manage",
                "sys_notification", "BOTSMOKE")) {
            assertFalse(sql.contains(forbidden), "V2 不得包含凭据或业务数据种子: " + forbidden);
        }
        assertFalse(Pattern.compile("(?i)\\$2[aby]\\$").matcher(sql).find(),
                "V2 不得包含可登录 BCrypt 口令哈希");
        assertEquals(2, count(sql, "INSERT IGNORE INTO "), "V2 仅保留账户与角色绑定两个种子块");
    }

    // ==================== helpers ====================

    private static String read(String file) throws IOException {
        return Files.readString(root().resolve(MIGRATION_DIR).resolve(file), StandardCharsets.UTF_8);
    }

    private static String tableDdl(String sql, String table) {
        Matcher matcher = Pattern.compile(
                "CREATE TABLE `" + Pattern.quote(table) + "` \\(([\\s\\S]*?)\\) ENGINE=").matcher(sql);
        assertTrue(matcher.find(), "缺少建表: " + table);
        return matcher.group(1);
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

    /** 按逗号拆分单条 INSERT VALUES(...)，忽略引号内的逗号。 */
    private static List<String> sqlColumns(String insertLine) {
        int start = insertLine.indexOf("VALUES (") + "VALUES (".length();
        String values = insertLine.substring(start, insertLine.lastIndexOf(");"));
        List<String> columns = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < values.length(); i++) {
            char c = values.charAt(i);
            if (c == '\'' && (current.length() == 0 || current.charAt(current.length() - 1) != '\\')) {
                quoted = !quoted;
            }
            if (c == ',' && !quoted) {
                columns.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        columns.add(current.toString().trim());
        return columns;
    }

    private static Path root() {
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 8 && dir != null; i++) {
            if (Files.isRegularFile(dir.resolve(MIGRATION_DIR).resolve(V1))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未定位到仓库根目录");
    }
}
