package com.ruanzh.user.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V27 迁移契约：一级菜单「API 密钥」种子（用户个人域 U3 前端入口）+ admin/user 两条角色菜单授权。
 *
 * <p>只读迁移 SQL 文本断言（不连库）。</p>
 */
class ApiKeyMenuMigrationContractTest {

    private static final String V27 =
            "ruan-starter/src/main/resources/db/migration/V27__seed_api_key_menu.sql";

    @Test
    void v27_seedsTopLevelApiKeyMenu_withPathComponentIconSortAndNullPermission() throws IOException {
        Path root = locateRoot();
        Path v27 = root.resolve(V27);
        assertTrue(Files.isRegularFile(v27), "未找到 V27 迁移: " + v27);
        String sql = Files.readString(v27, StandardCharsets.UTF_8);
        String upper = sql.toUpperCase(Locale.ROOT);
        String stripped = stripLineComments(sql).toUpperCase(Locale.ROOT);

        // sys_menu INSERT IGNORE + 关键列值
        assertTrue(stripped.contains("INSERT IGNORE INTO SYS_MENU"), "V27 必须 INSERT IGNORE INTO sys_menu");
        assertTrue(sql.contains("'API 密钥'"), "菜单名必须是 'API 密钥'");
        assertTrue(sql.contains("'api-key'"), "menu_code 必须是 'api-key'");
        assertTrue(sql.contains("'/api-key'"), "path 必须是 '/api-key'");
        assertTrue(sql.contains("'/api-key/page'"), "component 必须是 '/api-key/page'");
        assertTrue(sql.contains("'Key'"), "icon 必须是 'Key'（前端 icon-mapper 已有）");
        // menu_type=2（菜单）、parent_id NULL（顶级）、permission_code NULL、sort_order=6、status=1、is_hidden=0
        assertTrue(stripped.matches("(?is).*'api-key'\\s*,\\s*NULL\\s*,\\s*2\\s*,\\s*'/api-key'.*"),
                "api-key 菜单行必须是 parent_id NULL + menu_type 2");
        assertTrue(sql.matches("(?is).*'/api-key/page'\\s*,\\s*'Key'\\s*,\\s*NULL\\s*,\\s*6\\s*,\\s*1\\s*,\\s*0\\s*\\).*"),
                "菜单行必须 component='/api-key/page'、icon='Key'、permission_code NULL、sort_order=6、status=1、is_hidden=0");
        assertTrue(stripped.contains("IS_HIDDEN"), "V27 必须显式写 is_hidden=0");
        // 固定 UUID v7 幂等（不得用 UUID_TO_BIN(UUID())）
        assertTrue(sql.contains("0192b000-0000-7000-8000-000000000001"), "菜单主键必须固定 UUID v7");
        assertFalse(sql.contains("UUID_TO_BIN(UUID())"), "V27 不得使用随机 UUID（必须固定 UUID v7 幂等）");
        // 不涉及权限码（permission_code NULL）：不得种子 sys_permission
        assertFalse(stripped.contains("INTO SYS_PERMISSION"), "V27 不种子 sys_permission（permission_code NULL）");

        // admin/user 两条 sys_role_menu 授权 + INSERT IGNORE SELECT by menu_code='api-key'
        int grants = count(upper, "INTO SYS_ROLE_MENU");
        assertEquals(2, grants, "V27 必须两条 sys_role_menu 授权（admin + user）");
        assertTrue(sql.contains("018cc251-f400-71d7-834f-5e1cc912b79f"), "必须给 admin 角色授权");
        assertTrue(sql.contains("018cc251-f401-7c58-8b8d-7f32383c0581"), "必须给 user 普通用户角色授权");
        assertTrue(stripped.matches("(?is).*INSERT IGNORE INTO SYS_ROLE_MENU \\(ID, ROLE_ID, MENU_ID\\)\\s*SELECT .*MENU_CODE = 'API-KEY'.*"),
                "授权必须 INSERT IGNORE SELECT 按 menu_code='api-key' 关联 menu_id");
        assertTrue(upper.contains("0192B000-0000-7000-8000-000000000002"), "admin 授权 id 固定 UUID v7");
        assertTrue(upper.contains("0192B000-0000-7000-8000-000000000003"), "user 授权 id 固定 UUID v7");
    }

    @Test
    void v27_doesNotModifyEarlierMigrations_andVersionsAreContinuous() throws IOException {
        Path root = locateRoot();
        String v27 = Files.readString(root.resolve(V27), StandardCharsets.UTF_8);
        // 只动 sys_menu / sys_role_menu，不改其他表、不含 DELETE/UPDATE/ALTER
        String stripped = stripLineComments(v27).toUpperCase(Locale.ROOT);
        assertFalse(stripped.contains("DELETE "), "V27 不得 DELETE");
        assertFalse(stripped.contains("UPDATE "), "V27 不得 UPDATE");
        assertFalse(stripped.contains("ALTER TABLE"), "V27 不得 ALTER TABLE");
        assertFalse(stripped.contains("SYS_PERMISSION"), "V27 不触碰 sys_permission");

        // 版本从 1 连续到 27（V26→V27 连续）
        List<String> versions = new ArrayList<>();
        try (var stream = Files.list(root.resolve("ruan-starter/src/main/resources/db/migration"))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(n -> n.matches("V\\d+__.*\\.sql"))
                    .forEach(n -> versions.add(n.substring(1, n.indexOf("__"))));
        }
        versions.sort((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)));
        assertEquals("28", versions.get(versions.size() - 1),
                "V28 必须为最新迁移版本（PM 阶段 1：sys_role.scope + 11 张 pm_ 表 + PM 权限种子），实际: " + versions);
        assertEquals(List.of("25", "26", "27", "28"), versions.subList(versions.size() - 4, versions.size()),
                "版本必须连续（V25→V26→V27→V28）");
        for (int i = 0; i < versions.size(); i++) {
            assertEquals(String.valueOf(i + 1), versions.get(i), "版本必须从 1 连续递增: " + versions);
        }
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
        for (int i = 0; i < 8 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("ruan-commons")) && Files.isRegularFile(dir.resolve("pom.xml"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未定位到仓库根目录");
    }
}
