package com.ruanzh.user.contract;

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
 * 全量初始化迁移契约：一级菜单「API 密钥」种子（用户个人域入口）+ admin/user 两条角色菜单授权。
 *
 * <p>只读迁移 SQL 文本断言（不连库）。</p>
 */
class ApiKeyMenuMigrationContractTest {

    private static final String MIGRATION_DIR = "ruan-starter/src/main/resources/db/migration";
    private static final String API_KEY_MENU_UUID = "0x0192B000000070008000000000000001";
    private static final String ADMIN_ROLE_UUID = "0x018CC251F40071D7834F5E1CC912B79F";
    private static final String USER_ROLE_UUID = "0x018CC251F4017C588B8D7F32383C0581";
    private static final String ADMIN_APP_UUID = "0x018CC251F50070008000000000000001";

    @Test
    void v1_seedsTopLevelApiKeyMenuUnderAdminApp() throws IOException {
        String sql = readV1();
        assertTrue(sql.contains("INSERT INTO `sys_menu`"), "V1 必须种子 sys_menu");
        assertTrue(sql.contains(API_KEY_MENU_UUID), "API 密钥菜单主键必须固定 UUID v7");
        Matcher menu = Pattern.compile(
                "INSERT INTO `sys_menu`[^\\n]*" + Pattern.quote(ADMIN_APP_UUID)
                        + ",'API 密钥','api-key',NULL,2,'/api-key','/api-key/page',NULL,'Key',NULL,0,1,0,NULL,6,1,")
                .matcher(sql);
        assertTrue(menu.find(), "API 密钥菜单必须归属 ruan-admin、parent_id NULL、menu_type 2、"
                + "path=/api-key、component=/api-key/page、icon=Key、permission_code NULL、sort_order=6、status=1、is_hidden=0");
        assertFalse(sql.contains("UUID_TO_BIN(UUID())"), "V1 种子不得使用随机 UUID（必须固定 UUID v7）");
    }

    @Test
    void v1_grantsApiKeyMenuToAdminAndUser() throws IOException {
        String sql = readV1();
        Matcher grant = Pattern.compile("INSERT INTO `sys_role_menu`[^\\n]*VALUES \\(([^,]+),([^,]+),"
                + Pattern.quote(API_KEY_MENU_UUID) + ",").matcher(sql);
        List<String> roleIds = new ArrayList<>();
        while (grant.find()) {
            roleIds.add(grant.group(2).trim());
        }
        assertEquals(List.of(ADMIN_ROLE_UUID, USER_ROLE_UUID), roleIds,
                "API 密钥菜单必须恰好授予 admin 与 user 两个系统角色");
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
        assertEquals(List.of("V1__init_full.sql", "V2__bot_init.sql",
                        "V3__drop_pm_project_base_branch.sql"), files,
                "Flyway 目录只包含 V1、V2 与 V3 增量迁移");
    }

    private static String readV1() throws IOException {
        return Files.readString(locateRoot().resolve(MIGRATION_DIR).resolve("V1__init_full.sql"),
                StandardCharsets.UTF_8);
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
