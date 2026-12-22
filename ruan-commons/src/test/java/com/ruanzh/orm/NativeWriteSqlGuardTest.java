package com.ruanzh.orm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 原生 SQL 注解白名单门禁（覆盖 {@code @Select/@Delete/@Update/@Insert}）：
 * MyBatis-Flex 的逻辑删除与数据权限钩子只对 QueryWrapper/BaseMapper 生成的 SQL 生效，
 * 任何原生 SQL 注解都会静默绕过逻辑删除过滤（{@code deleted = 0}）与行级数据权限，
 * 写注解（{@code @Delete/@Update/@Insert}）还会绕过基类 {@code deleteCheck} 等业务校验。
 *
 * <p>本测试扫描 dao 目录（{@code **}{@code /dao/}）下所有 Java 源文件的 4 种原生 SQL 注解，
 * 断言其集合与白名单**完全相等**（只减不增）：</p>
 * <ul>
 *     <li>新增任何 {@code @Select/@Delete/@Update/@Insert} 都会让本测试失败，强制走评审并改造为
 *     QueryWrapper/BaseMapper 或显式授权查询服务；</li>
 *     <li>删除白名单内方法后必须同步本清单（同样失败，防止清单腐化）。</li>
 * </ul>
 *
 * <p>与 {@link NativeSelectGuardTest}（全仓库范围、只锁 {@code @Select} 计数）互补：
 * 本测试聚焦 dao 目录、覆盖 4 种原生 SQL 注解、按「文件 + 注解 + 方法名」粒度锁定。
 * 纯源码扫描，不需要数据库、Spring 上下文或新增依赖。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class NativeWriteSqlGuardTest {

    /** 4 种原生 SQL 注解（只统计注解本身，不统计 {@code @DeleteMapping} 等 MVC 注解）。 */
    private static final Pattern NATIVE_SQL_ANNOTATION = Pattern.compile(
            "@(Select|Delete|Update|Insert)\\s*\\(");

    /**
     * 白名单：dao 目录下允许存在的原生 SQL 注解方法（文件 -> "注解 方法名" 集合）。
     *
     * <p>当前基线 = 9 个在用 {@code @Select}（均已显式带 {@code deleted = 0}，由
     * NativeSelectDeletedFilterContractTest 逐条校验）+ 0 个 {@code @Delete/@Update/@Insert}。
     * 只减不增：新增请先消除逻辑删除/数据权限绕过风险。</p>
     */
    private static final Map<String, Set<String>> WHITELIST = Map.of(
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysDataPermissionMapper.java",
            Set.of("@Select selectAccessibleDataIds", "@Select checkAccountDataPermission"),
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysPermissionMapper.java",
            Set.of("@Select selectPermissionsByAccountId", "@Select selectPermissionsByRoleId",
                    "@Select selectPermissionCodesByAccountId"),
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysRoleMapper.java",
            Set.of("@Select selectAccountMenus", "@Select selectAccountMaxDataScope",
                    "@Select selectRolesByAccountId"),
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysRolePermissionMapper.java",
            Set.of("@Select countRolesByPermissionId")
    );

    /** 需要跳过的目录名（任意层级）：工具工作区副本、依赖目录、构建产物。 */
    private static final Set<String> EXCLUDED_DIRS = Set.of(".agents", "node_modules", "target", ".git");

    @Test
    void daoNativeSqlAnnotationsMustStayInWhitelist() throws IOException {
        Path root = locateRoot();
        assertEquals(WHITELIST, scanDaoNativeSql(root),
                "dao 目录原生 SQL 注解必须与白名单一致：新增 @Select/@Delete/@Update/@Insert 请走评审并"
                        + "改造为 QueryWrapper/BaseMapper 或显式授权查询服务");
    }

    @Test
    void nestedWorktreeCopiesUnderDotAgentsAreIgnored(@TempDir Path tempRoot) throws IOException {
        // 真实 dao 路径下 1 个 @Select
        Path dao = tempRoot.resolve("ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(dao);
        Files.writeString(dao.resolve("FooMapper.java"),
                "interface FooMapper { @Select(\"select 1\") int list(); }");
        // .agents/worktrees 下嵌套副本含多个原生 SQL 注解：不得被计入门禁
        Path nested = tempRoot.resolve(".agents/worktrees/other-wt/ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(nested);
        Files.writeString(nested.resolve("FooMapper.java"),
                "interface FooMapper { @Select(\"select 1\") int a(); @Delete(\"delete from t\") int b(); }");
        // node_modules/target 下的源码副本同样忽略
        Path nodeModules = tempRoot.resolve("node_modules/pkg/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(nodeModules);
        Files.writeString(nodeModules.resolve("BarMapper.java"), "interface BarMapper { @Update(\"update t set a=1\") int x(); }");
        Path target = tempRoot.resolve("ruan-commons/target/generated/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(target);
        Files.writeString(target.resolve("GenMapper.java"), "interface GenMapper { @Insert(\"insert into t values(1)\") int y(); }");

        Map<String, Set<String>> actual = scanDaoNativeSql(tempRoot);

        assertEquals(Map.of(
                "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/FooMapper.java",
                Set.of("@Select list")), actual,
                "嵌套 .agents/worktrees 副本与 node_modules/target 不得被扫描计入");
    }

    @Test
    void deleteUpdateInsertAnnotationsAreAllDetected(@TempDir Path tempRoot) throws IOException {
        Path dao = tempRoot.resolve("ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(dao);
        Files.writeString(dao.resolve("FooMapper.java"),
                "interface FooMapper {\n"
                        + "    @Select(\"SELECT 1\") int a();\n"
                        + "    @Delete(\"DELETE FROM t WHERE id = #{id}\") int b();\n"
                        + "    @Update(\"UPDATE t SET x = 1 WHERE id = #{id}\") int c();\n"
                        + "    @Insert(\"INSERT INTO t(x) VALUES(1)\") int d();\n"
                        + "    @DeleteMapping(\"/x\") void notNativeSql();\n"
                        + "}");

        Map<String, Set<String>> actual = scanDaoNativeSql(tempRoot);

        assertEquals(Map.of(
                "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/FooMapper.java",
                Set.of("@Select a", "@Delete b", "@Update c", "@Insert d")), actual,
                "4 种原生 SQL 注解必须全部被识别，@DeleteMapping 等 MVC 注解不得误报");
    }

    @Test
    void nothingOutsideDaoIsCounted(@TempDir Path tempRoot) throws IOException {
        // 与 dao 同包但不在 dao 目录下的文件不计入门禁
        Path service = tempRoot.resolve("ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/service");
        Files.createDirectories(service);
        Files.writeString(service.resolve("SomeService.java"),
                "class SomeService { @Select(\"SELECT 1\") int a(); @Update(\"UPDATE t SET x=1\") int b(); }");

        assertTrue(scanDaoNativeSql(tempRoot).isEmpty(), "dao 目录之外的注解不计入本门禁");
    }

    /**
     * 扫描指定根目录下所有 dao 目录（路径段含 {@code dao}）内源文件的
     * {@code @Select/@Delete/@Update/@Insert} 注解，返回 文件 -> {"@注解 方法名"}。
     *
     * <p>跳过 {@code .agents}、{@code node_modules}、{@code target}、{@code .git} 目录（任意层级）。
     * 只统计源码中紧跟 {@code (} 的注解写法，因此不会匹配到 {@code @DeleteMapping(}、
     * 注释或字符串字面量中的文本；方法名取注解参数括号结算后紧跟的标识符。</p>
     */
    static Map<String, Set<String>> scanDaoNativeSql(Path root) throws IOException {
        Map<String, Set<String>> actual = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                Path relativePath = root.relativize(path);
                if (containsExcludedDir(relativePath)) {
                    continue;
                }
                String relative = relativePath.toString().replace(File.separatorChar, '/');
                if (!relative.contains("/src/main/java/") || !relative.contains("/dao/")) {
                    continue;
                }
                Set<String> found = scanNativeSqlAnnotations(Files.readString(path));
                if (!found.isEmpty()) {
                    actual.put(relative, found);
                }
            }
        }
        return actual;
    }

    /**
     * 从源文本中提取所有原生 SQL 注解：返回形如 {@code "@Select list"} 的集合。
     *
     * <p>先按括号/字符串深度结算注解参数（SQL 字符串里的括号不影响）；再跳过返回类型、修饰符
     * 与 {@code @Param(...)} 等注解，取方法声明中 {@code (} 前的标识符作为方法名。
     * 若无法配对方法名（例如注解写在字段上），退化为 {@code "@注解 <unknown>"}，
     * 仍会被白名单判失败，避免静默漏检。</p>
     */
    static Set<String> scanNativeSqlAnnotations(String source) {
        Set<String> found = new TreeSet<>();
        Matcher matcher = NATIVE_SQL_ANNOTATION.matcher(source);
        int from = 0;
        while (matcher.find(from)) {
            int open = matcher.end() - 1;
            int close = skipParenthesized(source, open);
            String methodName = readMethodName(source, close + 1);
            found.add("@" + matcher.group(1) + " " + (methodName.isEmpty() ? "<unknown>" : methodName));
            from = close + 1;
        }
        return found;
    }

    /** 从 {@code (} 开始按括号深度找到匹配的 {@code )}，返回其下标（找不到返回文本末尾）。 */
    private static int skipParenthesized(String source, int openParen) {
        int depth = 0;
        boolean inString = false;
        boolean inChar = false;
        boolean escaped = false;
        for (int i = openParen; i < source.length(); i++) {
            char c = source.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\') {
                escaped = true;
                continue;
            }
            if (inString) {
                if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (inChar) {
                if (c == '\'') {
                    inChar = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '\'') {
                inChar = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return source.length() - 1;
    }

    /**
     * 从注解的 {@code )} 之后读取方法名：跳过返回类型、修饰符与参数注解（含 {@code @Param(...)}），
     * 遇到方法签名 {@code (} 时取紧邻的标识符（即 {@code (} 前的最后一个标识符）作为方法名。
     * 若沿途遇到 {@code ;}、{@code =}、{@code {}、{@code }} 等非方法签名终结符，则返回空串。
     */
    private static String readMethodName(String source, int start) {
        int i = start;
        int lastIdentifierStart = -1;
        int lastIdentifierEnd = -1;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '(') {
                // 方法签名的参数列表开始：取紧邻的上一个标识符作为方法名
                return lastIdentifierStart < 0 ? "" : source.substring(lastIdentifierStart, lastIdentifierEnd);
            }
            if (c == '@') {
                // 参数注解（如 @Param("id")）：整体跳过注解名与参数括号
                i++;
                while (i < source.length() && Character.isJavaIdentifierPart(source.charAt(i))) {
                    i++;
                }
                while (i < source.length() && Character.isWhitespace(source.charAt(i))) {
                    i++;
                }
                if (i < source.length() && source.charAt(i) == '(') {
                    i = skipParenthesized(source, i) + 1;
                }
                continue;
            }
            if (Character.isJavaIdentifierPart(c)) {
                lastIdentifierStart = i;
                while (i < source.length() && Character.isJavaIdentifierPart(source.charAt(i))) {
                    i++;
                }
                lastIdentifierEnd = i;
                continue;
            }
            // 遇到 ; = { } 等非方法签名的终结符：注解不在方法上（字段/类注解等），无法配对方法名
            if (c == ';' || c == '=' || c == '{' || c == '}') {
                return "";
            }
            i++;
        }
        return "";
    }

    private static boolean containsExcludedDir(Path relativePath) {
        for (Path segment : relativePath) {
            if (EXCLUDED_DIRS.contains(segment.toString())) {
                return true;
            }
        }
        return false;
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
