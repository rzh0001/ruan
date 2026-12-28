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
 * 应用与菜单种子、5 个 bot 账户/API Key/项目成员/任务/通知种子。</p>
 */
class V1V2MigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String V1 = "V1__init_full.sql";
    private static final String V2 = "V2__bot_init.sql";

    private static final String ADMIN_APP_ID = "0x018CC251F50070008000000000000001";
    private static final String PM_APP_ID = "0x018CC251F50070008000000000000002";
    private static final String USER_ROLE_ID = "0x018CC251F4017C588B8D7F32383C0581";
    private static final String PROJECT_OWNER_ROLE_ID = "0x018CC251F43070008000000000000001";
    private static final String PROJECT_ADMIN_ROLE_ID = "0x018CC251F43070008000000000000002";
    private static final String PROJECT_MEMBER_ROLE_ID = "0x018CC251F43070008000000000000003";
    private static final String ADMIN_ACCOUNT_ID = "0x018CC251F402796A81574E606A2F3958";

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
    void v2UsesOnlyInsertIgnoreAndFixedUuids() throws IOException {
        String sql = read(V2);
        assertEquals(10, count(sql, "INSERT IGNORE INTO "), "V2 共 10 个 INSERT IGNORE 种子块");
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
    void v2SeedsApiKeysWithAllowedPermissionCodeCountsAndPlaceholderHash() throws IOException {
        String sql = read(V2);
        List<String> keys = new ArrayList<>();
        List<Integer> codeCounts = new ArrayList<>();
        List<String> codeLists = new ArrayList<>();
        Matcher block = Pattern.compile("INSERT IGNORE INTO sys_api_key[\\s\\S]*?;").matcher(sql);
        assertTrue(block.find(), "V2 必须种子 sys_api_key 元数据");
        Matcher row = Pattern.compile(
                "\\(0x018CC251F6027000800000000000000\\d,0x018CC251F6007000800000000000000\\d,"
                        + "'[^']+','(pk_[^']+)','([0-9a-f]{64})',JSON_ARRAY\\(([^)]*)\\)\\s*,'\\[\\]'")
                .matcher(block.group());
        while (row.find()) {
            keys.add(row.group(1));
            assertEquals("0".repeat(64), row.group(2), "secret_hash 必须为 64 个 0 占位");
            List<String> codes = new ArrayList<>();
            Matcher code = Pattern.compile("'([^']+)'").matcher(row.group(3));
            while (code.find()) {
                codes.add(code.group(1));
            }
            codeCounts.add(codes.size());
            codeLists.add(String.join(",", codes));
        }
        assertEquals(List.of("pk_zongzhi0001", "pk_laoba000001", "pk_reviewer001",
                "pk_tester000001", "pk_deploy000001"), keys, "5 把 API Key 公开标识");
        assertEquals(List.of(35, 11, 8, 9, 4), codeCounts, "5 把 API Key 的权限码数量");
        assertEquals("pm:module:access,pm:project:read,pm:plan:read,pm:task-state:read,pm:task:read,"
                        + "pm:badcase:read,pm:member:read,pm:task:create,pm:task:edit,pm:task:comment,pm:task:verify",
                codeLists.get(1), "bot_laoba 11 码");
        assertEquals("pm:module:access,pm:project:read,pm:plan:read,pm:task-state:read,pm:task:read,"
                        + "pm:badcase:read,pm:member:read,pm:attachment:read",
                codeLists.get(2), "bot_reviewer 8 只读码");
        assertEquals("pm:module:access,pm:project:read,pm:plan:read,pm:task-state:read,pm:task:read,"
                        + "pm:badcase:read,pm:member:read,pm:task:comment,pm:task:verify",
                codeLists.get(3), "bot_tester 9 码");
        assertEquals("pm:module:access,pm:project:read,pm:task:read,pm:member:read",
                codeLists.get(4), "bot_deploy 4 只读码");
    }

    @Test
    void v2SeedsBotsmokeProjectSixMembersFiveTasksAndThreeNotifications() throws IOException {
        String sql = read(V2);
        assertTrue(sql.contains("'BOTSMOKE','Orca Bot 测试联调项目'"), "BOTSMOKE 项目种子");
        assertTrue(sql.contains("'master',5,CURRENT_TIMESTAMP"), "BOTSMOKE num_seq 必须为 5");

        Matcher members = Pattern.compile("INSERT IGNORE INTO pm_project_member[\\s\\S]*?;").matcher(sql);
        assertTrue(members.find());
        String memberBlock = members.group();
        assertEquals(6, count(memberBlock, "0x018CC251F60370008000000000000001,"),
                "BOTSMOKE 项目成员恰好 6 行（admin + 5 bot）");
        assertEquals(1, count(memberBlock, PROJECT_OWNER_ROLE_ID),
                "BOTSMOKE 项目必须恰有一个 project_owner");
        Matcher adminMember = Pattern.compile(
                "\\(0x018CC251F60470008000000000000001,0x018CC251F60370008000000000000001,"
                        + Pattern.quote(ADMIN_ACCOUNT_ID) + "," + Pattern.quote(PROJECT_ADMIN_ROLE_ID) + ",")
                .matcher(memberBlock);
        assertTrue(adminMember.find(), "admin 在 BOTSMOKE 必须为 project_admin（不得与 bot_zongzhi 争 owner）");
        Matcher zongzhi = Pattern.compile(
                "\\(0x018CC251F60470008000000000000002,0x018CC251F60370008000000000000001,"
                        + "0x018CC251F60070008000000000000001," + Pattern.quote(PROJECT_OWNER_ROLE_ID) + ",")
                .matcher(memberBlock);
        assertTrue(zongzhi.find(), "bot_zongzhi 在 BOTSMOKE 必须为 project_owner");
        for (int i = 1; i <= 4; i++) {
            String botId = "0x018CC251F6007000800000000000000" + (i + 1);
            String rowId = "0x018CC251F6047000800000000000000" + (i + 2);
            Pattern member = Pattern.compile(
                    "\\(" + Pattern.quote(rowId) + ",0x018CC251F60370008000000000000001,"
                            + Pattern.quote(botId) + "," + Pattern.quote(PROJECT_MEMBER_ROLE_ID) + ",");
            assertTrue(member.matcher(memberBlock).find(),
                    "其余 4 个 bot 在 BOTSMOKE 必须为 project_member: " + botId);
        }

        Matcher tasks = Pattern.compile("INSERT IGNORE INTO pm_task[\\s\\S]*?;").matcher(sql);
        assertTrue(tasks.find());
        String taskBlock = tasks.group();
        assertEquals(5, count(taskBlock, "0x018CC251F60370008000000000000001,"),
                "BOTSMOKE 必须种子 5 条测试任务");
        for (int i = 1; i <= 5; i++) {
            assertTrue(taskBlock.contains("0x018CC251F6067000800000000000000" + i), "任务 UUID #" + i);
        }

        Matcher states = Pattern.compile("INSERT IGNORE INTO pm_task_state[\\s\\S]*?;").matcher(sql);
        assertTrue(states.find(), "V2 必须为 BOTSMOKE 复制 11 条项目级任务状态覆盖行");
        String stateBlock = states.group();
        assertEquals(11, count(stateBlock, "0x018CC251F60370008000000000000001,"),
                "BOTSMOKE 项目级任务状态覆盖必须 11 条");
        for (int i = 1; i <= 11; i++) {
            String suffix = i < 10 ? "0" + i : String.valueOf(i);
            assertTrue(stateBlock.contains("0x018CC251F608700080000000000000" + suffix),
                    "状态覆盖 UUID #" + i);
        }

        Matcher activities = Pattern.compile("INSERT IGNORE INTO pm_task_activity[\\s\\S]*?;").matcher(sql);
        assertTrue(activities.find(), "V2 必须为 5 条种子任务写入创建活动");
        String activityBlock = activities.group();
        assertEquals(5, count(activityBlock, "0x018CC251F60370008000000000000001,"),
                "BOTSMOKE 必须种子 5 条 pm_task_activity（创建任务）");
        for (int i = 1; i <= 5; i++) {
            assertTrue(activityBlock.contains("0x018CC251F6067000800000000000000" + i),
                    "活动对应的任务 UUID #" + i);
            assertTrue(activityBlock.contains("'system','创建任务'"), "活动必须为 system 创建任务");
        }

        Matcher notifications = Pattern.compile("INSERT IGNORE INTO sys_notification[\\s\\S]*?;").matcher(sql);
        assertTrue(notifications.find());
        String notificationBlock = notifications.group();
        assertEquals(3, count(notificationBlock, "0x018CC251F402796A81574E606A2F3958,'in_app'"),
                "必须种子 3 条 admin 通知");
        assertTrue(notificationBlock.contains("'pm.task.assigned'"), "pm 通知种子");
        assertTrue(notificationBlock.contains("'system.notification.seed'"), "system 通知种子");
        assertTrue(notificationBlock.contains("'security.notification.seed'"), "security 通知种子");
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
