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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 权限系统三段式权限码契约回归测试（终态 = V1__init_full.sql 全量种子）。
 *
 * <p>锁定：</p>
 * <ol>
 *     <li>契约清单全部权限码三段式且动作合法；</li>
 *     <li>Controller 的 {@code @SaCheckPermission} 注解码全部三段式且可在 V1 种子与契约清单中找到；</li>
 *     <li>V1 的 {@code sys_permission} 种子恰好 139 个唯一码：基线 96 + jobLog 正文查看 1 +
 *         system:app 6 + PM 36；{@code sys:apikey:manage} 已退役不残留；</li>
 *     <li>V1 的角色授权矩阵：admin 106、user 20、project_owner/project_admin 各 33、project_member 22；</li>
 *     <li>文档第 3 节清单 = 基线 96 + system:app 6 = 102（PM 码在文档 2.8 节单独定义）。</li>
 * </ol>
 */
class PermissionCodeContractTest {

    private static final Pattern ANNOTATION = Pattern.compile("@SaCheckPermission\\s*\\(([^)]*)\\)");
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");
    private static final Pattern CODE_LITERAL = Pattern.compile("'([a-z]+:[a-zA-Z-]+:[a-zA-Z]+)'");
    private static final Pattern DOC_GROUP_LINE = Pattern.compile(
            "(?m)^[ \\t]*-[ \\t]+([a-z]+:[a-zA-Z]+)[ \\t]*:[ \\t]*\\{([^}]*)\\}");
    private static final Pattern DOC_EXPLICIT_CODE = Pattern.compile("\\b[a-z]+:[a-zA-Z-]+:[a-z]+\\b");

    private static final String V1 = "ruan-starter/src/main/resources/db/migration/V1__init_full.sql";
    private static final String ADMIN_ROLE_UUID = "0x018CC251F40071D7834F5E1CC912B79F";
    private static final String USER_ROLE_UUID = "0x018CC251F4017C588B8D7F32383C0581";

    @Test
    void contractCodeList_hasUniqueCodes() {
        List<String> codes = ContractPermissionCodes.all();
        assertEquals(139, codes.size(),
                "当前有效权限码 = 基线 96 + jobLog logView 1 + system:app 6 + PM 36 = 139");
        assertEquals(codes.size(), new HashSet<>(codes).size(), "契约权限码不得重复");
        assertFalse(codes.contains("sys:apikey:manage"), "sys:apikey:manage 已退役，不得在有效全集");
        assertEquals(140, ContractPermissionCodes.allHistorical().size(), "历史种子 139 + 已退役 1 = 140");
        assertEquals(6, ContractPermissionCodes.app().size(), "system:app 6 个标准动作码");
        assertEquals(36, ContractPermissionCodes.pm().size(), "PM 权限码 36 个（系统域 3 + 项目域 33）");
    }

    @Test
    void allContractCodes_matchThreeSegmentFormatAndAllowedAction() {
        List<Executable> checks = new ArrayList<>();
        for (String code : ContractPermissionCodes.all()) {
            checks.add(() -> {
                assertTrue(ContractPermissionCodes.THREE_SEGMENT.matcher(code).matches(),
                        "权限码必须匹配 ^[a-z]+:[a-zA-Z-]+:[a-zA-Z]+$ : " + code);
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

    @Test
    void contractDoc_section3CodesMatchFixture() throws IOException {
        Set<String> docCodes = docSection3Codes();
        assertEquals(102, docCodes.size(),
                "契约文档第 3 节应展开 96 个基线权限码 + 6 个 system:app 权限码");
        Set<String> expected = new HashSet<>(ContractPermissionCodes.base());
        expected.addAll(ContractPermissionCodes.app());
        assertEquals(expected, docCodes,
                "契约文档第 3 节权限码集合必须与 base() + app() 完全相等");
    }

    @Test
    void controllers_haveNoTwoSegmentPermissionCodes() throws IOException {
        Path root = ContractPermissionCodes.findProjectRoot();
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
        assertFalse(controllers.isEmpty(), "未扫描到任何 Controller 源文件，路径解析可能有误: " + root);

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
                    checks.add(() -> assertTrue(ContractPermissionCodes.THREE_SEGMENT.matcher(code).matches(),
                            "@SaCheckPermission 注解码格式非法: " + location));
                }
            }
        }
        assertTrue(annotationCount[0] > 0, "未扫描到任何 @SaCheckPermission 注解，扫描逻辑可能有误");
        assertAll("Controller 权限注解不得出现两段式码", checks.toArray(new Executable[0]));
    }

    @Test
    void v1PermissionSeed_hasExactly139UniqueCodesMatchingContract() throws IOException {
        String v1 = Files.readString(ContractPermissionCodes.findProjectRoot().resolve(V1),
                StandardCharsets.UTF_8);
        List<String> codes = extractCodes(sysPermissionSeedSegment(v1));
        assertEquals(139, codes.size(), "V1 sys_permission 种子应恰好写入 139 个有效权限码");
        assertEquals(codes.size(), new LinkedHashSet<>(codes).size(), "V1 种子权限码不得重复");
        assertEquals(new HashSet<>(ContractPermissionCodes.all()), new HashSet<>(codes),
                "V1 sys_permission 种子码集合必须与契约全集完全相等");
        assertFalse(v1.contains("sys:apikey:manage"), "已退役 sys:apikey:manage 不得出现在 V1");
    }

    @Test
    void v1RoleGrants_matchFinalMatrix() throws IOException {
        String v1 = Files.readString(ContractPermissionCodes.findProjectRoot().resolve(V1),
                StandardCharsets.UTF_8);
        Map<String, Set<String>> grants = rolePermissionCodes(v1);

        Set<String> expectedAdmin = new HashSet<>(ContractPermissionCodes.base());
        expectedAdmin.addAll(ContractPermissionCodes.extension());
        expectedAdmin.addAll(ContractPermissionCodes.app());
        expectedAdmin.addAll(Set.of("pm:module:access", "pm:project:create", "pm:project:manage"));
        assertEquals(106, expectedAdmin.size(), "admin 期望持有 106 个权限码");
        assertEquals(expectedAdmin, grants.getOrDefault(ADMIN_ROLE_UUID, Set.of()),
                "admin 必须持有基线 96 + logView + system:app 6 + PM 系统域 3");

        Set<String> expectedUser = ContractPermissionCodes.base().stream()
                .filter(code -> code.endsWith(":view"))
                .collect(Collectors.toSet());
        expectedUser.add("pm:module:access");
        expectedUser.add("pm:project:create");
        assertEquals(20, expectedUser.size(), "user 期望持有 20 个权限码");
        assertEquals(expectedUser, grants.getOrDefault(USER_ROLE_UUID, Set.of()),
                "user 必须持有基线 18 个 :view 码 + pm:module:access + pm:project:create");

        Set<String> admin = grants.getOrDefault(ADMIN_ROLE_UUID, Set.of());
        Set<String> user = grants.getOrDefault(USER_ROLE_UUID, Set.of());
        assertTrue(admin.containsAll(ContractPermissionCodes.app()), "system:app:* 授予 admin");
        ContractPermissionCodes.app().forEach(code ->
                assertFalse(user.contains(code), "system:app:* 不得授予普通用户: " + code));
        assertTrue(admin.containsAll(ContractPermissionCodes.extension()), "jobLog logView 授予 admin");
        ContractPermissionCodes.extension().forEach(code ->
                assertFalse(user.contains(code), "jobLog logView 不得授予普通用户: " + code));
    }

    @Test
    void v1ProjectRoleGrants_haveExpectedProjectDomainCounts() throws IOException {
        String v1 = Files.readString(ContractPermissionCodes.findProjectRoot().resolve(V1),
                StandardCharsets.UTF_8);
        Map<String, Set<String>> grants = rolePermissionCodes(v1);
        Set<String> projectCodes = ContractPermissionCodes.pm().stream()
                .filter(PermissionCodeContractTest::isProjectDomain)
                .collect(Collectors.toSet());
        assertEquals(33, projectCodes.size());
        assertEquals(projectCodes, grants.getOrDefault("0x018CC251F43070008000000000000001", Set.of()),
                "project_owner 持有全部 33 个项目域码");
        assertEquals(projectCodes, grants.getOrDefault("0x018CC251F43070008000000000000002", Set.of()),
                "project_admin 持有全部 33 个项目域码");
        Set<String> member = grants.getOrDefault("0x018CC251F43070008000000000000003", Set.of());
        assertEquals(22, member.size(), "project_member 持有 22 个项目域码");
        assertFalse(member.contains("pm:task:delete"));
        assertFalse(member.contains("pm:member:invite"));
    }

    @Test
    void annotationCodes_areInContractAndV1Seed() throws IOException {
        Path root = ContractPermissionCodes.findProjectRoot();
        Set<String> codes = collectMainJavaPermissionCodes(root);
        assertFalse(codes.isEmpty(), "未在 main Java 源码扫描到任何 @SaCheckPermission 码: " + root);

        Set<String> contract = new HashSet<>(ContractPermissionCodes.all());
        String v1 = Files.readString(root.resolve(V1), StandardCharsets.UTF_8);
        Set<String> v1SeedCodes = new HashSet<>(extractCodes(sysPermissionSeedSegment(v1)));

        List<String> notInContract = new ArrayList<>();
        List<String> notSeeded = new ArrayList<>();
        for (String code : codes) {
            if (!contract.contains(code)) {
                notInContract.add(code);
            }
            if (!v1SeedCodes.contains(code)) {
                notSeeded.add(code);
            }
        }
        assertAll("main 源码权限注解反向校验",
                () -> assertTrue(notInContract.isEmpty(), "@SaCheckPermission 注解码不在契约清单中: " + notInContract),
                () -> assertTrue(notSeeded.isEmpty(), "@SaCheckPermission 注解码不在 V1 种子中: " + notSeeded));
    }

    @Test
    void extractCodes_ignoresSqlComments() {
        String sample = "-- 'system:account:create' 行注释里的码不应计入\n"
                + "/* 'system:role:delete' 块注释里的码不应计入 */\n"
                + "VALUES ('pm:task-state:read');";
        assertEquals(List.of("pm:task-state:read"), extractCodes(sample),
                "extractCodes 必须先剥离 SQL 注释再匹配，且支持资源段连字符");
    }

    private static boolean isProjectDomain(String code) {
        return code.startsWith("pm:") && !Set.of("pm:module:access", "pm:project:create", "pm:project:manage")
                .contains(code);
    }

    private static String sysPermissionSeedSegment(String sql) {
        StringBuilder builder = new StringBuilder();
        Matcher matcher = Pattern.compile("INSERT INTO `sys_permission`[^\\n]*;").matcher(stripSqlComments(sql));
        while (matcher.find()) {
            builder.append(matcher.group()).append('\n');
        }
        return builder.toString();
    }

    private static List<String> extractCodes(String sqlSegment) {
        List<String> codes = new ArrayList<>();
        Matcher matcher = CODE_LITERAL.matcher(stripSqlComments(sqlSegment));
        while (matcher.find()) {
            codes.add(matcher.group(1));
        }
        return codes;
    }

    private static String stripSqlComments(String sql) {
        String withoutBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return withoutBlock.replaceAll("(?m)--[^\\r\\n]*", " ");
    }

    private static Map<String, Set<String>> rolePermissionCodes(String v1) {
        Map<String, String> permissionIdToCode = new HashMap<>();
        Matcher perms = Pattern.compile(
                "INSERT INTO `sys_permission` \\([^)]*\\) VALUES \\((0x[0-9A-F]+),'[^']*','([^']+)'").matcher(v1);
        while (perms.find()) {
            permissionIdToCode.put(perms.group(1), perms.group(2));
        }
        Map<String, Set<String>> grants = new HashMap<>();
        Matcher rows = Pattern.compile(
                "INSERT INTO `sys_role_permission`[^\\n]*VALUES \\([^,]+,(0x[0-9A-F]+),(0x[0-9A-F]+),")
                .matcher(v1);
        while (rows.find()) {
            String code = permissionIdToCode.get(rows.group(2));
            if (code != null) {
                grants.computeIfAbsent(rows.group(1), ignored -> new HashSet<>()).add(code);
            }
        }
        return grants;
    }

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

    private static int indexOfIgnoreCase(String text, String needle) {
        return indexOfIgnoreCase(text, needle, 0);
    }

    private static int indexOfIgnoreCase(String text, String needle, int fromIndex) {
        return text.toUpperCase(Locale.ROOT).indexOf(needle.toUpperCase(Locale.ROOT), fromIndex);
    }
}
