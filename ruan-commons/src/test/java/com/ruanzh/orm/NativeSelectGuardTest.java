package com.ruanzh.orm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 原生 {@code @Select} 门禁：MyBatis-Flex 的数据权限钩子只对 QueryWrapper/BaseMapper 生成的 SQL 生效，
 * 新增原生 SQL 查询会静默绕过行级隔离。本测试锁定现有存量清单，新增或增加必须走评审并改造为
 * QueryWrapper / 显式授权查询服务。
 *
 * <p>扫描仓库根时排除 {@code .agents/}（Orca 等工具的工作区副本，如
 * {@code .agents/worktrees/<wt>/...}）与 {@code node_modules/}，避免嵌套 worktree 副本被重复
 * 计入造成误报。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class NativeSelectGuardTest {

    /** 存量 @Select 清单（文件 -> 条数），只减不增；新增请先消除数据权限绕过风险。 */
    private static final Map<String, Integer> BASELINE = Map.of(
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/AccountMapper.java", 16,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysAccountMapper.java", 2,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysAccountRoleMapper.java", 3,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysDataPermissionMapper.java", 9,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysPermissionMapper.java", 11,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysRoleMapper.java", 10,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysRoleMenuMapper.java", 2,
            "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/SysRolePermissionMapper.java", 2
    );

    /** 需要跳过的目录名（任意层级）：工具工作区副本、依赖目录、构建产物。 */
    private static final java.util.Set<String> EXCLUDED_DIRS = java.util.Set.of(".agents", "node_modules", "target", ".git");

    @Test
    void noNewNativeSelectQueriesMayBypassDataPermission() throws IOException {
        Path root = locateRoot();
        assertEquals(BASELINE, scanNativeSelects(root),
                "禁止新增 @Select 业务查询：它绕过数据权限注入，请改用 QueryWrapper/BaseMapper 或显式授权查询服务");
    }

    @Test
    void nestedWorktreeCopiesUnderDotAgentsAreIgnored(@TempDir Path tempRoot) throws IOException {
        // 真实模块路径下 1 个 @Select
        Path module = tempRoot.resolve("ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(module);
        Files.writeString(module.resolve("FooMapper.java"), "interface FooMapper { @Select(\"select 1\") int x(); }");
        // .agents/worktrees 下嵌套副本含多个 @Select：不得被计入门禁
        Path nested = tempRoot.resolve(".agents/worktrees/other-wt/ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao");
        Files.createDirectories(nested);
        Files.writeString(nested.resolve("FooMapper.java"),
                "interface FooMapper { @Select(\"select 1\") int a(); @Select(\"select 2\") int b(); }");
        // node_modules/target 下的源码副本同样忽略
        Path nodeModules = tempRoot.resolve("node_modules/pkg/src/main/java");
        Files.createDirectories(nodeModules);
        Files.writeString(nodeModules.resolve("Bar.java"), "@Select(\"x\")");
        Path target = tempRoot.resolve("ruan-commons/target/generated/src/main/java");
        Files.createDirectories(target);
        Files.writeString(target.resolve("Gen.java"), "@Select(\"x\")");

        Map<String, Integer> actual = scanNativeSelects(tempRoot);

        assertEquals(Map.of(
                "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/dao/FooMapper.java", 1), actual,
                "嵌套 .agents/worktrees 副本与 node_modules/target 不得被扫描计入");
    }

    /**
     * 扫描指定根目录下所有 {@code /src/main/java/} 源文件的 {@code @Select(} 计数。
     * 跳过 {@code .agents}、{@code node_modules}、{@code target}、{@code .git} 目录（任意层级）。
     */
    static Map<String, Integer> scanNativeSelects(Path root) throws IOException {
        Map<String, Integer> actual = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                Path relativePath = root.relativize(path);
                if (containsExcludedDir(relativePath)) {
                    continue;
                }
                String relative = relativePath.toString().replace(File.separatorChar, '/');
                if (!relative.contains("/src/main/java/")) {
                    continue;
                }
                int count = countOccurrences(Files.readString(path), "@Select(");
                if (count > 0) {
                    actual.put(relative, count);
                }
            }
        }
        return actual;
    }

    private static boolean containsExcludedDir(Path relativePath) {
        for (Path segment : relativePath) {
            if (EXCLUDED_DIRS.contains(segment.toString())) {
                return true;
            }
        }
        return false;
    }

    private static int countOccurrences(String text, String token) {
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
