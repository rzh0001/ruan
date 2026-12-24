package com.ruanzh.sys.contract;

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
 * {@code sys_role.scope} 隔离契约：<b>精确 5 处</b>既有原生 SQL 按 {@code scope='system'} 隔离，
 * 防止项目角色（{@code scope=project}）串进系统权限/菜单/角色列表/数据范围。
 *
 * <p>位置（PRD §5.8.2(7) / PM技术设计.md §2.2）：</p>
 * <ul>
 *     <li>{@code SysPermissionMapper}：{@code selectPermissionsByAccountId}、{@code selectPermissionCodesByAccountId}（2 处）；</li>
 *     <li>{@code SysRoleMapper}：{@code selectAccountMenus}、{@code selectAccountMaxDataScope}、
 *         {@code selectRolesByAccountId}（3 处）。</li>
 * </ul>
 *
 * <p>不新增原生 SQL（只改既有 5 条，只减不增；{@code NativeSelectGuardTest}/{@code NativeWriteSqlGuardTest}
 * 基线不变）。</p>
 */
class SysRoleScopeSqlContractTest {

    private static final String SYS_PERMISSION_MAPPER =
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysPermissionMapper.java";
    private static final String SYS_ROLE_MAPPER =
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysRoleMapper.java";

    private static Path locateRoot() {
        Path dir = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 8 && dir != null; i++) {
            if (Files.isDirectory(dir.resolve("ruan-commons")) && Files.isRegularFile(dir.resolve("pom.xml"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("未定位到仓库根目录");
    }

    private static String read(String relative) throws IOException {
        return Files.readString(locateRoot().resolve(relative), StandardCharsets.UTF_8);
    }

    /** 取 @Select 注解块（从 @Select 到下一个方法体/注解前的 @Select 或文件尾）。 */
    private static List<String> selectBlocks(String java, String... methodNames) {
        List<String> blocks = new ArrayList<>();
        for (String method : methodNames) {
            int methodIdx = java.indexOf(method + "(");
            assertTrue(methodIdx > 0, "未找到方法: " + method);
            int annotationIdx = java.lastIndexOf("@Select(", methodIdx);
            assertTrue(annotationIdx > 0, "方法前未找到 @Select: " + method);
            blocks.add(java.substring(annotationIdx, methodIdx));
        }
        return blocks;
    }

    @Test
    void sysPermissionMapper_twoRawSqlFilterScopeSystem() throws IOException {
        String java = read(SYS_PERMISSION_MAPPER);
        List<String> blocks = selectBlocks(java, "selectPermissionsByAccountId", "selectPermissionCodesByAccountId");
        assertEquals(2, blocks.size());
        for (String block : blocks) {
            assertTrue(block.contains("AND r.scope = 'system'"),
                    "SysPermissionMapper 原生 SQL 必须按 scope='system' 隔离项目角色: " + block);
            assertFalse(block.contains("r.scope = 'project'"), "不得反向过滤");
        }
        // 只改既有 5 条、不新增原生 SQL：方法级 @Select 计数仍为 3（另 1 个 selectPermissionsByRoleId 不变）
        assertEquals(3, count(java, "@Select("), "SysPermissionMapper 原生 @Select 计数不得增加");
    }

    @Test
    void sysRoleMapper_threeRawSqlFilterScopeSystem() throws IOException {
        String java = read(SYS_ROLE_MAPPER);
        List<String> blocks = selectBlocks(java, "selectAccountMenus", "selectAccountMaxDataScope",
                "selectRolesByAccountId");
        assertEquals(3, blocks.size());
        for (String block : blocks) {
            assertTrue(block.contains("r.scope = 'system'"),
                    "SysRoleMapper 原生 SQL 必须按 scope='system' 隔离项目角色: " + block);
        }
        assertEquals(3, count(java, "@Select("), "SysRoleMapper 原生 @Select 计数不得增加");
    }

    @Test
    void exactlyFiveRawSqlIsolated_totalCountUnchanged() throws IOException {
        int scoped = count(read(SYS_PERMISSION_MAPPER), "r.scope = 'system'")
                + count(read(SYS_ROLE_MAPPER), "r.scope = 'system'");
        assertEquals(5, scoped, "精确 5 处原生 SQL 按 scope='system' 隔离（SysPermissionMapper 2 + SysRoleMapper 3）");
    }

    @Test
    void sysRoleAndAuthTables_remainExemptInDialect() throws IOException {
        String dialect = read("ruan-commons/src/main/java/com/ruanzh/orm/RuanDataPermissionDialect.java");
        for (String table : new String[]{"\"sys_role\"", "\"sys_role_permission\"", "\"sys_permission\""}) {
            assertTrue(dialect.contains(table), "元数据表必须沿用 EXEMPT_TABLES 豁免（不重复注册）: " + table);
        }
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
}
