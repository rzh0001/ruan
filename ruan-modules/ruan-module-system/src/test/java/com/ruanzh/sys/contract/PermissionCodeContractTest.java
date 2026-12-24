package com.ruanzh.sys.contract;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 权限系统三段式权限码契约回归测试。
 *
 * 锁定 docs/permission-system-contract.md 的验收约束：
 *   1) 契约清单中全部权限码符合三段式，且动作合法（Section 1 / 6）；
 *   2) src/main/java 下 Controller 的 @SaCheckPermission 注解码无两段式（Section 6）；
 *   3) V5__permission_code_seed.sql 的 sys_permission 种子段恰好 96 个唯一码且与契约全集相等，
 *      授权段 admin=96 / user=18 数量精确（Section 3 / 6）；
 *   4) 反向校验：main Java 源码里出现的每个 @SaCheckPermission 码都必须在契约清单与 V5 种子中。
 *
 * 全部为纯字符串 / 文件文本断言，不需要数据库、Spring 上下文或新增依赖。
 */
class PermissionCodeContractTest {

    /** 匹配 @SaCheckPermission(...) 整体，捕获括号内容（含 value=/数组/换行写法）。 */
    private static final Pattern ANNOTATION = Pattern.compile("@SaCheckPermission\\s*\\(([^)]*)\\)");
    /** 捕获括号内的字符串字面量。 */
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");
    /** 匹配形如 'x:y:z' 的权限码字面量（中文名称/描述不含冒号，天然排除）。 */
    private static final Pattern CODE_LITERAL = Pattern.compile("'([a-z]+:[a-zA-Z]+:[a-zA-Z]+)'");
    /** 契约文档第 3 节分组清单行，如 "- system:account: {create,update,...} (6)"。 */
    private static final Pattern DOC_GROUP_LINE = Pattern.compile(
            "(?m)^[ \\t]*-[ \\t]+([a-z]+:[a-zA-Z]+)[ \\t]*:[ \\t]*\\{([^}]*)\\}");
    /** 契约文档第 3 节中直接出现的三段式码（若文档补充逐条清单也能识别）。 */
    private static final Pattern DOC_EXPLICIT_CODE = Pattern.compile("\\b[a-z]+:[a-zA-Z]+:[a-z]+\\b");
    /** V5 授权 INSERT 中 admin / user 角色 UUID。 */
    private static final String ADMIN_ROLE_UUID = "018cc251-f400-71d7-834f-5e1cc912b79f";
    private static final String USER_ROLE_UUID = "018cc251-f401-7c58-8b8d-7f32383c0581";

    @Test
    void contractCodeList_hasUniqueCodes() {
        List<String> codes = ContractPermissionCodes.all();
        assertEquals(97, codes.size(),
                "V5/V7 基线 96 个 + V16 扩展 1 个 = 97 个当前有效权限码（V25 的 sys:apikey:manage 已由 V26 退役）");
        assertEquals(codes.size(), new HashSet<>(codes).size(), "契约权限码不得重复");
        // 退役码不再属于当前有效全集；历史上种子过共 98 个（含退役码）
        assertFalse(codes.contains("sys:apikey:manage"), "V26 退役后 sys:apikey:manage 不得再在有效权限码中");
        assertEquals(98, ContractPermissionCodes.allHistorical().size(), "历史种子 96 + 2 = 98");
    }

    @Test
    void allContractCodes_matchThreeSegmentFormatAndAllowedAction() {
        List<Executable> checks = new ArrayList<>();
        for (String code : ContractPermissionCodes.all()) {
            checks.add(() -> {
                assertTrue(ContractPermissionCodes.THREE_SEGMENT.matcher(code).matches(),
                        "权限码必须匹配 ^[a-z]+:[a-zA-Z]+:[a-zA-Z]+$ : " + code);
                String[] parts = code.split(":", -1);
                assertEquals(3, parts.length, "权限码必须恰好三段: " + code);
                assertTrue(ContractPermissionCodes.ALLOWED_MODULES.contains(parts[0]),
                        "非法模块: " + code);
                assertTrue(ContractPermissionCodes.ALLOWED_ACTIONS.contains(parts[2]),
                        "非法动作: " + code);
            });
        }
        assertAll("契约权限码格式与动作", checks.toArray(new Executable[0]));
    }

    /**
     * 反向锁定文档：测试夹具 ContractPermissionCodes 必须与 docs/permission-system-contract.md
     * 第 3 节「完整权限码清单」完全一致。文档改了而夹具没改，测试必须失败（不再假绿）。
     */
    @Test
    void contractDoc_section3CodesMatchFixture() throws IOException {
        Set<String> docCodes = docSection3Codes();
        assertEquals(96, docCodes.size(),
                "契约文档第 3 节应展开出 96 个基线权限码（V16 扩展码在 2.4/3 注释中单独说明）");
        assertEquals(new HashSet<>(ContractPermissionCodes.base()), docCodes,
                "契约文档第 3 节权限码集合必须与 ContractPermissionCodes.base() 完全相等");
    }

    @Test
    void controllers_haveNoTwoSegmentPermissionCodes() throws IOException {
        Path root = ContractPermissionCodes.findProjectRoot();

        // 只扫描项目自身源码根目录，避开 .agents/worktrees 下的副本（那里仍是旧码，会造成假失败）。
        List<Path> scanRoots = new ArrayList<>();
        addIfExists(scanRoots, root.resolve("ruan-modules"));
        addIfExists(scanRoots, root.resolve("ruan-commons/src/main/java"));
        addIfExists(scanRoots, root.resolve("ruan-starter/src/main/java"));
        assertFalse(scanRoots.isEmpty(), "未找到任何源码扫描根目录: " + root);

        List<Path> controllers = new ArrayList<>();
        for (Path scanRoot : scanRoots) {
            Files.walkFileTree(scanRoot, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String name = file.getFileName().toString();
                    String normalized = file.toString().replace('\\', '/');
                    if (name.endsWith("Controller.java") && normalized.contains("/src/main/java/")) {
                        controllers.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        assertFalse(controllers.isEmpty(),
                "未扫描到任何 Controller 源文件，路径解析可能有误: " + root);

        List<Executable> checks = new ArrayList<>();
        int[] annotationCount = {0};
        for (Path controller : controllers) {
            String content = Files.readString(controller, StandardCharsets.UTF_8);
            Matcher ann = ANNOTATION.matcher(content);
            while (ann.find()) {
                Matcher quoted = QUOTED.matcher(ann.group(1));
                while (quoted.find()) {
                    String code = quoted.group(1);
                    annotationCount[0]++;
                    String[] parts = code.split(":", -1);
                    final String location = root.relativize(controller) + " -> " + code;
                    checks.add(() -> assertEquals(3, parts.length,
                            "@SaCheckPermission 注解码必须三段式，发现两段式码: " + location));
                    checks.add(() -> assertTrue(
                                    ContractPermissionCodes.THREE_SEGMENT.matcher(code).matches(),
                            "@SaCheckPermission 注解码格式非法: " + location));
                }
            }
        }
        assertTrue(annotationCount[0] > 0,
                "未扫描到任何 @SaCheckPermission 注解，扫描逻辑可能有误");
        assertAll("Controller 权限注解不得出现两段式码", checks.toArray(new Executable[0]));
    }

    /**
     * V5 sys_permission 种子段必须恰好写入 96 个互不重复的三段式权限码，
     * 且与契约清单完全相等。不再用「聚合全部 SQL 后 contains」的假绿写法
     * （那样即使删掉种子行、或把码只放在授权 IN 列表里也能通过）。
     */
    @Test
    void v5Seed_hasExactly96UniqueCodesMatchingContract() throws IOException {
        String v5 = Files.readString(findV5Seed(ContractPermissionCodes.findProjectRoot()), StandardCharsets.UTF_8);
        String seedSegment = v5Segment(v5, "INSERT IGNORE INTO sys_permission");
        List<String> codes = extractCodes(seedSegment);

        assertEquals(96, codes.size(), "V5 sys_permission 种子段应恰好写入 96 个基线权限码");
        assertEquals(codes.size(), new LinkedHashSet<>(codes).size(), "V5 种子权限码不得重复");
        assertEquals(new HashSet<>(ContractPermissionCodes.base()), new HashSet<>(codes),
                "V5 sys_permission 种子码集合必须与基线清单完全相等");
    }

    /** 解析 V5 授权 INSERT：admin 恰好 96 个、user 恰好 18 个，且集合精确匹配。 */
    @Test
    void v5RoleGrants_haveExactCounts() throws IOException {
        String v5 = Files.readString(findV5Seed(ContractPermissionCodes.findProjectRoot()), StandardCharsets.UTF_8);

        String adminSegment = v5GrantSegment(v5, ADMIN_ROLE_UUID);
        assertNotNull(adminSegment, "V5 中未找到 admin 角色授权 INSERT");
        List<String> adminCodes = extractCodes(adminSegment);
        assertEquals(96, adminCodes.size(), "admin 授权 IN 列表应恰好包含 96 个基线权限码");
        assertEquals(96, new HashSet<>(adminCodes).size(), "admin 授权 IN 列表不得重复");
        assertEquals(new HashSet<>(ContractPermissionCodes.base()), new HashSet<>(adminCodes),
                "admin 授权码集合必须与基线清单完全相等");

        String userSegment = v5GrantSegment(v5, USER_ROLE_UUID);
        assertNotNull(userSegment, "V5 中未找到 user 角色授权 INSERT");
        List<String> userCodes = extractCodes(userSegment);
        assertEquals(18, userCodes.size(), "user 授权 IN 列表应恰好包含 18 个只读权限码");
        assertEquals(18, new HashSet<>(userCodes).size(), "user 授权 IN 列表不得重复");
        Set<String> expectedViewCodes = ContractPermissionCodes.base().stream()
                .filter(code -> code.endsWith(":view"))
                .collect(Collectors.toSet());
        assertEquals(18, expectedViewCodes.size(), "契约中 :view 权限码应为 18 个");
        assertEquals(expectedViewCodes, new HashSet<>(userCodes),
                "user 授权码集合必须与契约的 :view 子集完全相等");
    }

    @Test
    void v5Seed_codesCoverContract() throws IOException {
        String v5 = Files.readString(findV5Seed(ContractPermissionCodes.findProjectRoot()), StandardCharsets.UTF_8);
        assertFalse(v5.isBlank(), "V5 种子内容为空");
        Set<String> seedCodes = new HashSet<>(extractCodes(v5Segment(v5, "INSERT IGNORE INTO sys_permission")));

        List<String> missing = new ArrayList<>();
        for (String code : ContractPermissionCodes.base()) {
            if (!seedCodes.contains(code)) {
                missing.add(code);
            }
        }
        assertTrue(missing.isEmpty(), "V5 种子段缺少契约权限码: " + missing);
    }

    /** V16 扩展动作：解析 INSERT 字段与 WHERE 条件，锁定 logView 仅种子并授予 admin。 */
    /** V25 扩展码：sys:apikey:manage 仅种子并授予 admin（普通用户不授予），且三段式扩展动作 manage。 */
    @Test
    void v25Extension_sysApikeyManage_seededAndGrantedToAdminOnly() throws IOException {
        Path v25 = ContractPermissionCodes.findProjectRoot()
                .resolve("ruan-starter/src/main/resources/db/migration/V25__api_key_auth.sql");
        assertTrue(Files.isRegularFile(v25), "未找到 V25 API Key 迁移");
        String sql = Files.readString(v25, StandardCharsets.UTF_8);

        String seed = extractInsertSegment(sql, "sys_permission");
        assertTrue(seed.toUpperCase(Locale.ROOT).contains("INSERT IGNORE INTO SYS_PERMISSION (ID, PERMISSION_NAME, PERMISSION_CODE"),
                "V25 sys_permission INSERT 字段不符合契约");
        assertEquals(List.of("sys:apikey:manage"), extractCodes(seed), "V25 必须种子唯一的 sys:apikey:manage 权限码");
        assertTrue(seed.contains("UUID_TO_BIN('0192a000-0000-7000-8000-000000000001')"),
                "V25 权限主键必须使用固定 UUID v7");

        List<String> permissionGrants = grantSegments(sql, "sys_role_permission").stream()
                .filter(segment -> segment.contains("sys:apikey:manage"))
                .toList();
        assertEquals(1, permissionGrants.size(), "V25 只能有一条 sys:apikey:manage 权限授权");
        assertTrue(permissionGrants.get(0).toUpperCase(Locale.ROOT).contains("INSERT IGNORE INTO SYS_ROLE_PERMISSION (ID, ROLE_ID, PERMISSION_ID)"),
                "V25 权限授权 INSERT 字段不符合契约");
        assertTrue(permissionGrants.get(0).contains(ADMIN_ROLE_UUID), "V25 必须给 admin 授予 sys:apikey:manage");
        assertFalse(permissionGrants.get(0).contains(USER_ROLE_UUID), "V25 不得给普通用户授予 sys:apikey:manage");
        assertTrue(permissionGrants.get(0).matches("(?is).*WHERE\\s+p\\.permission_code\\s*=\\s*'sys:apikey:manage'\\s*;.*"),
                "V25 权限授权 WHERE 条件必须精确匹配 sys:apikey:manage");
        assertFalse(sql.contains("UUID_TO_BIN(UUID())"), "V25 授权主键必须使用固定 UUID v7");
    }

    /**
     * V26 退役：按 permission_code='sys:apikey:manage' 物理删除 sys_role_permission（先）与 sys_permission（后）；
     * 幂等语义（DELETE 本身可重跑、不依赖存在性判断）；不改 V5/V25 文件、不动其他权限码。
     */
    @Test
    void v26Retires_sysApikeyManagePermission_andGrants() throws IOException {
        Path root = ContractPermissionCodes.findProjectRoot();
        Path v26 = root.resolve("ruan-starter/src/main/resources/db/migration/V26__retire_apikey_manage_permission.sql");
        assertTrue(Files.isRegularFile(v26), "未找到 V26 退役迁移: " + v26);
        String sql = Files.readString(v26, StandardCharsets.UTF_8);
        String stripped = stripSqlComments(sql);

        // 1) 先删 sys_role_permission（按 permission_id 关联该 permission_code）
        int rpDelete = stripped.toUpperCase(Locale.ROOT).indexOf("DELETE");
        assertTrue(rpDelete >= 0, "V26 必须含 DELETE 语句");
        String upper = stripped.toUpperCase(Locale.ROOT);
        int rpIdx = upper.indexOf("FROM SYS_ROLE_PERMISSION");
        int permIdx = upper.indexOf("FROM SYS_PERMISSION");
        assertTrue(rpIdx >= 0, "V26 必须 DELETE FROM sys_role_permission");
        assertTrue(permIdx >= 0, "V26 必须 DELETE FROM sys_permission");
        assertTrue(rpIdx < permIdx, "必须先删 sys_role_permission 再删 sys_permission");

        // 2) 按 permission_code 精确匹配 sys:apikey:manage（不按其他码、不动其他权限码）
        assertTrue(stripped.matches("(?is).*DELETE\\s+FROM\\s+sys_role_permission\\s+WHERE\\s+permission_id\\s+IN\\s*\\(\\s*SELECT\\s+id\\s+FROM\\s+sys_permission\\s+WHERE\\s+permission_code\\s*=\\s*'sys:apikey:manage'\\s*\\).*"),
                "V26 必须按 permission_code='sys:apikey:manage' 关联删除 sys_role_permission");
        assertTrue(stripped.matches("(?is).*DELETE\\s+FROM\\s+sys_permission\\s+WHERE\\s+permission_code\\s*=\\s*'sys:apikey:manage'.*"),
                "V26 必须按 permission_code='sys:apikey:manage' 精确删除 sys_permission");
        assertEquals(Set.of("sys:apikey:manage"), new HashSet<>(extractCodes(stripped)),
                "V26 只允许触碰 sys:apikey:manage 一个权限码（不得动其他权限码）");

        // 3) 幂等：纯 DELETE（可重跑），不得用 INSERT/UPDATE/ALTER 或依赖存在性（IF EXISTS 等）
        assertFalse(stripped.toUpperCase(Locale.ROOT).contains("INSERT "), "V26 不得 INSERT（只退役删除）");
        assertFalse(stripped.toUpperCase(Locale.ROOT).contains("ALTER TABLE"), "V26 不改表结构");
        assertFalse(stripped.toUpperCase(Locale.ROOT).contains("UPDATE "), "V26 不 UPDATE（只删该权限码及授权）");
        assertEquals(2, countKeyword(stripped, "DELETE"),
                "V26 仅两条 DELETE（sys_role_permission + sys_permission），重复执行 0 行受影响为幂等");

        // 4) 不改 V5 / V25 已发布迁移（V5 仍 96 码、V25 仍种子 sys:apikey:manage；退役只发生在 V26）
        String v25 = Files.readString(root.resolve("ruan-starter/src/main/resources/db/migration/V25__api_key_auth.sql"),
                StandardCharsets.UTF_8);
        assertTrue(v25.contains("'sys:apikey:manage'"), "V25 不得被追改（仍种子 sys:apikey:manage）");
        // 5) 版本连续：V26 是最大迁移版本
        List<String> versions = new ArrayList<>();
        try (var stream = Files.list(root.resolve("ruan-starter/src/main/resources/db/migration"))) {
            stream.map(p -> p.getFileName().toString())
                    .filter(n -> n.matches("V\\d+__.*\\.sql"))
                    .forEach(n -> versions.add(n.substring(1, n.indexOf("__"))));
        }
        versions.sort((a, b) -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b)));
        assertEquals("28", versions.get(versions.size() - 1),
                "V28 为最新迁移版本（PM 阶段 1：sys_role.scope + 11 张 pm_ 表 + PM 权限种子），实际: " + versions);
        assertEquals(List.of("25", "26", "27", "28"), versions.subList(versions.size() - 4, versions.size()),
                "版本必须连续（V25→V26→V27→V28）");
    }

    /** 统计关键词出现次数（大小写不敏感，基于已剥离注释的 SQL）。 */
    private static int countKeyword(String sql, String keyword) {
        Matcher m = Pattern.compile("\\b" + keyword + "\\b", Pattern.CASE_INSENSITIVE).matcher(sql);
        int count = 0;
        while (m.find()) {
            count++;
        }
        return count;
    }

    @Test
    void v16Extension_seededAndGrantedToAdminOnly() throws IOException {
        Path v16 = ContractPermissionCodes.findProjectRoot()
                .resolve("ruan-starter/src/main/resources/db/migration/V16__seed_runtime_log_permission.sql");
        assertTrue(Files.isRegularFile(v16), "未找到 V16 运行日志权限迁移");
        String sql = Files.readString(v16, StandardCharsets.UTF_8);

        String seed = extractInsertSegment(sql, "sys_permission");
        assertTrue(seed.toUpperCase(Locale.ROOT).contains("INSERT IGNORE INTO SYS_PERMISSION (ID, PERMISSION_NAME, PERMISSION_CODE"),
                "V16 sys_permission INSERT 字段不符合契约");
        assertEquals(List.of("job:jobLog:logView"), extractCodes(seed),
                "V16 必须种子唯一的 logView 权限码");
        assertTrue(seed.contains("UUID_TO_BIN('018cc251-f420-7001-8000-000000000001')"),
                "V16 权限主键必须使用固定 UUID v7");

        List<String> permissionGrants = grantSegments(sql, "sys_role_permission").stream()
                .filter(segment -> segment.contains("job:jobLog:logView"))
                .toList();
        assertEquals(1, permissionGrants.size(), "V16 只能有一条 logView 权限授权");
        assertTrue(permissionGrants.get(0).toUpperCase(Locale.ROOT).contains("INSERT IGNORE INTO SYS_ROLE_PERMISSION (ID, ROLE_ID, PERMISSION_ID)"),
                "V16 权限授权 INSERT 字段不符合契约");
        assertTrue(permissionGrants.get(0).contains(ADMIN_ROLE_UUID), "V16 必须给 admin 授予 logView");
        assertFalse(permissionGrants.get(0).contains(USER_ROLE_UUID), "V16 不得给普通用户授予 logView");
        assertTrue(permissionGrants.get(0).matches("(?is).*WHERE\\s+p\\.permission_code\\s*=\\s*'job:jobLog:logView'\\s*;.*"),
                "V16 权限授权 WHERE 条件必须精确匹配 logView");

        List<String> menuGrants = grantSegments(sql, "sys_role_menu");
        assertEquals(1, menuGrants.size(), "V16 只能有一条运行日志菜单授权");
        assertTrue(menuGrants.get(0).toUpperCase(Locale.ROOT).contains("INSERT IGNORE INTO SYS_ROLE_MENU (ID, ROLE_ID, MENU_ID)"),
                "V16 菜单授权 INSERT 字段不符合契约");
        assertTrue(menuGrants.get(0).contains(ADMIN_ROLE_UUID), "V16 必须给 admin 授予运行日志菜单");
        assertFalse(menuGrants.get(0).contains(USER_ROLE_UUID), "V16 不得给普通用户授予运行日志菜单");
        assertTrue(menuGrants.get(0).matches("(?is).*WHERE\\s+m\\.menu_code\\s*=\\s*'job:runtimeLog'\\s*;.*"),
                "V16 菜单授权 WHERE 条件必须精确匹配运行日志菜单");

        assertFalse(sql.contains("UUID_TO_BIN(UUID())"), "V16 授权主键必须使用固定 UUID v7");
    }

    @Test
    void annotationCodes_areInContractAndV5Seed() throws IOException {
        Path root = ContractPermissionCodes.findProjectRoot();
        Set<String> codes = collectMainJavaPermissionCodes(root);
        assertFalse(codes.isEmpty(),
                "未在 main Java 源码扫描到任何 @SaCheckPermission 码，扫描逻辑可能有误: " + root);

        Set<String> contract = new HashSet<>(ContractPermissionCodes.all());
        String v5 = Files.readString(findV5Seed(root), StandardCharsets.UTF_8);
        Set<String> v5SeedCodes = new HashSet<>(extractCodes(v5Segment(v5, "INSERT IGNORE INTO sys_permission")));
        Set<String> extensionCodes = new HashSet<>(ContractPermissionCodes.extension());

        List<String> notInContract = new ArrayList<>();
        List<String> notSeeded = new ArrayList<>();
        for (String code : codes) {
            if (!contract.contains(code)) {
                notInContract.add(code);
            }
            // 基线码由 V5 种子；扩展码由 V16 种子（v16Extension_seededAndGranted 单独校验）。
            if (!v5SeedCodes.contains(code) && !extensionCodes.contains(code)) {
                notSeeded.add(code);
            }
        }
        assertAll("main 源码权限注解反向校验",
                () -> assertTrue(notInContract.isEmpty(),
                        "@SaCheckPermission 注解码不在契约清单中: " + notInContract),
                () -> assertTrue(notSeeded.isEmpty(),
                        "@SaCheckPermission 注解码既不在 V5 种子也不在 V16 扩展清单中: " + notSeeded));
    }

    /** 提取 V16 中指定表的完整 INSERT 语句（不含前置注释）。 */
    private static String extractInsertSegment(String sql, String table) {
        List<String> segments = extractInserts(sql, table);
        assertFalse(segments.isEmpty(), "V16 中未找到表 " + table + " 的 INSERT 语句");
        return segments.get(0);
    }

    /** 提取 V16 中指定表的所有 INSERT 语句。 */
    private static List<String> extractInserts(String sql, String table) {
        List<String> segments = new ArrayList<>();
        Matcher m = Pattern.compile("INSERT\\s+IGNORE\\s+INTO\\s+" + table + "[\\s\\S]*?;",
                Pattern.CASE_INSENSITIVE).matcher(stripSqlComments(sql));
        while (m.find()) {
            segments.add(m.group());
        }
        return segments;
    }

    private static List<String> grantSegments(String sql, String table) {
        List<String> segments = new ArrayList<>();
        Matcher m = Pattern.compile("INSERT\\s+IGNORE\\s+INTO\\s+" + table + "[\\s\\S]*?;",
                Pattern.CASE_INSENSITIVE).matcher(stripSqlComments(sql));
        while (m.find()) {
            segments.add(m.group());
        }
        return segments;
    }

    /**
     * 取 V5 中从 startMarker 起到下一个 INSERT 关键字之前的 SQL 段。
     * 用于只解析真正的种子 VALUES 段，避免把授权 IN 列表里的同代码也算进去（假绿根源）。
     */
    private static String v5Segment(String v5, String startMarker) {
        int start = indexOfIgnoreCase(v5, startMarker);
        assertTrue(start >= 0, "V5 中未找到 INSERT 段: " + startMarker);
        int next = indexOfIgnoreCase(v5, "INSERT", start + startMarker.length());
        return v5.substring(start, next >= 0 ? next : v5.length());
    }

    /** 取 V5 中包含指定 role UUID 的授权 INSERT 段；找不到返回 null。 */
    private static String v5GrantSegment(String v5, String roleUuid) {
        Matcher m = Pattern.compile(
                "INSERT\\s+IGNORE\\s+INTO\\s+sys_role_permission[\\s\\S]*?(?=INSERT\\s|$)",
                Pattern.CASE_INSENSITIVE).matcher(v5);
        while (m.find()) {
            if (m.group().contains(roleUuid)) {
                return m.group();
            }
        }
        return null;
    }

    /**
     * 从 SQL 片段中提取所有形如 'x:y:z' 的权限码字面量。
     * 先剥离 SQL 行注释与块注释，避免注释里的码字面量被当成真实种子/授权而假绿。
     */
    private static List<String> extractCodes(String sqlSegment) {
        List<String> codes = new ArrayList<>();
        Matcher m = CODE_LITERAL.matcher(stripSqlComments(sqlSegment));
        while (m.find()) {
            codes.add(m.group(1));
        }
        return codes;
    }

    /** 剥离 SQL 行注释（--）与块注释后再匹配，注释中的码不算入集合。 */
    private static String stripSqlComments(String sql) {
        String withoutBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return withoutBlock.replaceAll("(?m)--[^\\r\\n]*", " ");
    }

    @Test
    void extractCodes_ignoresSqlComments() {
        String sample = "-- 'system:account:create' 行注释里的码不应计入\n"
                + "/* 'system:role:delete' 块注释里的码不应计入 */\n"
                + "VALUES ('job:jobInfo:create');";
        assertEquals(List.of("job:jobInfo:create"), extractCodes(sample),
                "extractCodes 必须先剥离 SQL 注释再匹配，注释中的码不算入集合");
    }

    private static int indexOfIgnoreCase(String text, String needle) {
        return indexOfIgnoreCase(text, needle, 0);
    }

    private static int indexOfIgnoreCase(String text, String needle, int fromIndex) {
        return text.toUpperCase(Locale.ROOT).indexOf(needle.toUpperCase(Locale.ROOT), fromIndex);
    }

    /** 单独定位 V5 权限码种子：V5 必须独立、精确覆盖全部契约码。 */
    private static Path findV5Seed(Path root) {
        Path v5 = root.resolve("ruan-starter/src/main/resources/db/migration/V5__permission_code_seed.sql");
        assertTrue(Files.isRegularFile(v5), "未找到 V5 种子文件: " + v5);
        return v5;
    }

    /** 兼容多工作目录定位契约文档：相对 cwd、模块上溯、项目根都试一遍。 */
    private static Path findContractDoc() {
        String rel = "docs/permission-system-contract.md";
        List<Path> candidates = new ArrayList<>();
        candidates.add(Paths.get(rel));
        candidates.add(Paths.get("../../" + rel));
        Path cwd = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        candidates.add(cwd.resolve(rel));
        candidates.add(cwd.resolve("../../" + rel));
        candidates.add(ContractPermissionCodes.findProjectRoot().resolve(rel));
        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate.toAbsolutePath().normalize();
            }
        }
        throw new IllegalStateException("未找到契约文档: " + rel + "（已尝试: " + candidates + "）");
    }

    /** 读取契约文档第 3 节，展开分组清单并收集其中出现的所有三段式权限码。 */
    private static Set<String> docSection3Codes() throws IOException {
        String doc = Files.readString(findContractDoc(), StandardCharsets.UTF_8);
        int start = indexOfIgnoreCase(doc, "## 3.");
        assertTrue(start >= 0, "契约文档未找到第 3 节（权限码清单）");
        int end = indexOfIgnoreCase(doc, "## 4.", start + 5);
        String section = doc.substring(start, end >= 0 ? end : doc.length());

        Set<String> codes = new HashSet<>();
        Matcher groups = DOC_GROUP_LINE.matcher(section);
        while (groups.find()) {
            String prefix = groups.group(1);
            for (String action : groups.group(2).split(",")) {
                String trimmed = action.trim();
                if (!trimmed.isEmpty()) {
                    codes.add(prefix + ":" + trimmed);
                }
            }
        }
        Matcher explicit = DOC_EXPLICIT_CODE.matcher(section);
        while (explicit.find()) {
            codes.add(explicit.group());
        }
        return codes;
    }

    /** 扫描全部 main Java 源码的 @SaCheckPermission 码，跳过 worktree、构建输出与测试源码。 */
    private static Set<String> collectMainJavaPermissionCodes(Path root) throws IOException {
        Set<String> codes = new TreeSet<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                Path fileName = dir.getFileName();
                String name = fileName == null ? "" : fileName.toString();
                if (name.equals(".agents") || name.equals("target") || name.equals("node_modules")
                        || name.equals(".git") || name.equals("test") || name.equals("tests")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                String name = file.getFileName().toString();
                String normalized = file.toString().replace('\\', '/');
                if (name.endsWith(".java") && normalized.contains("/src/main/java/")) {
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    Matcher ann = ANNOTATION.matcher(content);
                    while (ann.find()) {
                        Matcher quoted = QUOTED.matcher(ann.group(1));
                        while (quoted.find()) {
                            codes.add(quoted.group(1));
                        }
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return codes;
    }

    private static void addIfExists(List<Path> roots, Path candidate) {
        if (Files.isDirectory(candidate)) {
            roots.add(candidate);
        }
    }
}
