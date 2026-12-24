package com.ruanzh.base;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 包结构门禁（目录结构阶段 0）：把 docs/后端开发规范.md「包结构」的硬性约束固化为自动化断言，
 * 防止新的业务类/工具类/配置类继续落入 {@code com.ruanzh.base} 及其子包，也防止模块工具跑到
 * 公共包或出现嵌套 util 包。
 *
 * <p>本测试是<b>源码扫描门禁</b>：显式枚举各模块主源码入口 {@code src/main/java/com/ruanzh}
 * （{@code ruan-commons}、{@code ruan-starter}、{@code ruan-modules/*}，不做全仓递归），天然避开
 * {@code target/}、{@code .git/}、{@code node_modules/} 与 {@code .agents/worktrees} 等嵌套副本，
 * 不需要数据库、Spring 上下文或新增依赖，兼容独立 worktree。</p>
 *
 * <p>仓库级断言共 5 条（每条失败消息都会列出违规文件/包路径与违反的规则）：</p>
 * <ol>
 *     <li>{@code com.ruanzh.base}（不含子包）只允许 4 个 Base 类 + 历史债冻结清单；禁止新增任何非 Base 类；</li>
 *     <li>{@code com.ruanzh.base} 下禁止任何子包（仅历史债冻结的 {@code base.util} 例外）；</li>
 *     <li>{@code com.ruanzh.base.util} 只允许历史债冻结清单（当前只有 {@code ExcelExportUtil}），
 *     禁止新增第二个文件；</li>
 *     <li>不存在嵌套 {@code util.util} / {@code base.*.util} 这类错位工具包：{@code base} 下不允许
 *     两级以上子包，{@code ...util.util...} 也不允许出现；</li>
 *     <li>工具包只允许挂在公共入口 {@code com.ruanzh.util}（平铺）或模块入口
 *     {@code com.ruanzh.{module}.util}（{@code {module}} 不得是公共根包名，公共包下的
 *     {@code com.ruanzh.orm.util} / {@code web.util} / {@code common.util} / {@code context.util}
 *     等属错位工具包），禁止更深层级 util 包与公共工具包下再开子包。</li>
 * </ol>
 *
 * <p>另有 2 条合成目录测试：{@code scanIgnoresExcludedDirsAndFindsPackageFiles} 验证排除目录
 * （{@code .agents/node_modules/target/.git}）不被计入；{@code guardRulesCatchViolations}
 * 用 {@code @TempDir} 构造违规结构，证明上面的断言并非恒真，每条规则都能真正拦下违规。</p>
 *
 * <p><b>历史债冻结清单与未来收紧路径</b>：阶段 1 UUID 三件套（{@code UuidV7Generator} /
 * {@code UuidBinaryTypeHandler} / {@code UuidV7Config} → {@code com.ruanzh.orm}）与
 * {@code ExcelExportUtil}（→ {@code com.ruanzh.util}）迁移完成后，只需清空下面两组豁免常量
 * （{@link #FROZEN_BASE_LEGACY}、{@link #FROZEN_BASE_UTIL_LEGACY} 都改为 {@code Set.of()}，
 * 并同步把相应 {@code Set.of(...)} 字面量删除），门禁自动收紧为「{@code base} 只允许 4 个 Base 类、
 * {@code base.util} 不允许任何文件（包不存在）」；如需连 {@code base.util} 包本身也不允许，
 * 可把 {@link #FROZEN_BASE_UTIL_LEGACY} 清空后直接删除对应 {@code base.util} 例外包名。</p>
 *
 * <p>扫描口径与 {@code NativeSelectGuardTest} 一致：排除 {@code .agents/}（Orca 等工具的工作区副本，
 * 如 {@code .agents/worktrees/<wt>/...}）、{@code node_modules/}、{@code target/}、{@code .git/}，
 * 避免嵌套 worktree 副本误报。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class PackageStructureGuardTest {

    /** {@code com.ruanzh.base} 允许的 4 个 Base 类（全模块继承的抽象基类，职责钉死）。 */
    private static final Set<String> ALLOWED_BASE_CLASSES = Set.of(
            "BaseController", "BaseEntity", "BaseService", "BaseServiceImpl");

    /**
     * 历史债冻结清单：{@code com.ruanzh.base} 中冻结不动的 3 个 UUID v7 相关类（迁移目标
     * {@code com.ruanzh.orm}）。<b>阶段 1 UUID 迁移完成后删除本组豁免</b>（改为 {@code Set.of()}，
     * 或删除常量并把引用处改为 {@code Set.of()}），门禁自动收紧为 {@code base} 只允许
     * {@link #ALLOWED_BASE_CLASSES} 中的 4 个 Base 类。
     */
    private static final Set<String> FROZEN_BASE_LEGACY = Set.of(
            "UuidV7Generator", "UuidBinaryTypeHandler", "UuidV7Config");

    /**
     * 历史债冻结清单：{@code com.ruanzh.base.util} 中冻结不动的 1 个工具类（迁移目标
     * {@code com.ruanzh.util}）。<b>阶段 1 Excel 迁移完成后删除本组豁免</b>（改为 {@code Set.of()}，
     * 或删除常量并把引用处改为 {@code Set.of()}），门禁自动收紧为 {@code base.util} 不存在任何文件
     * （即 {@code base} 下不存在任何子包）。
     */
    private static final Set<String> FROZEN_BASE_UTIL_LEGACY = Set.of("ExcelExportUtil");

    /** 需要跳过的目录名（任意层级）：工具工作区副本、依赖目录、构建产物。 */
    private static final Set<String> EXCLUDED_DIRS = Set.of(".agents", "node_modules", "target", ".git");

    /** 公共根包名：{@code com.ruanzh}。 */
    private static final String ROOT_PACKAGE = "com.ruanzh";

    /**
     * {@code com.ruanzh} 下公共根包（ruan-commons 平铺职责包，职责钉死在 docs/后端开发规范.md
     * 「公共包」职责表）：{@code com.ruanzh.{此集合}.util} 属于公共包内错位工具包，禁止出现；
     * 公共工具唯一入口是平铺的 {@code com.ruanzh.util}，模块私有工具只能放
     * {@code com.ruanzh.{businessModule}.util}（第一段不是本集合中的公共包名）。
     */
    private static final Set<String> COMMONS_ROOT_PACKAGES = Set.of(
            "base", "common", "constant", "context", "annotation", "validation", "orm", "web",
            "apikey", "idempotent", "util");

    @Test
    void basePackageOnlyAllowsFourBaseClassesAndFrozenLegacy() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        Set<String> baseFiles = byPackage.getOrDefault(ROOT_PACKAGE + ".base", Set.of());

        Set<String> unexpected = findUnexpectedBaseClasses(baseFiles);
        assertTrue(unexpected.isEmpty(),
                "com.ruanzh.base 包（不含子包）只允许 4 个 Base 类 "
                        + ALLOWED_BASE_CLASSES + " + 历史债冻结清单 " + FROZEN_BASE_LEGACY
                        + "，禁止再新增任何非 Base 类；违规文件: " + unexpected);

        // 反向防呆：允许的 4 个 Base 类必须真实存在（防止有人误删后用空清单掩盖）
        assertTrue(baseFiles.size() >= ALLOWED_BASE_CLASSES.size(),
                "com.ruanzh.base 必须至少包含 4 个 Base 类 " + ALLOWED_BASE_CLASSES
                        + "，实际扫描到: " + baseFiles);
        for (String expected : ALLOWED_BASE_CLASSES) {
            assertTrue(baseFiles.stream().anyMatch(file -> expected.equals(simpleName(file))),
                    "com.ruanzh.base 缺少 Base 类 " + expected + "，实际文件: " + baseFiles);
        }

        // 反向防呆：历史债冻结清单里的 3 个 UUID 类必须仍在原位（阶段 1 迁移前防止被误删/误迁后
        // 豁免清单腐化）。阶段 1 迁移完成后 FROZEN_BASE_LEGACY 被清空（改为 Set.of()），本循环自动失效。
        for (String frozen : FROZEN_BASE_LEGACY) {
            boolean present = baseFiles.stream().anyMatch(file -> frozen.equals(simpleName(file)));
            assertTrue(present,
                    "历史债文件 com.ruanzh.base." + frozen + " 应仍冻结在原位（阶段 1 UUID 迁移前不得删除）; "
                            + "实际文件: " + baseFiles);
        }
    }

    @Test
    void basePackageForbidsSubPackagesExceptFrozenBaseUtil() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        // 兜底：扫描结果为空时，下面的「违规子包为空」断言会恒真通过，必须先确认真的扫到了主源码包
        assertFalse(byPackage.isEmpty(), "未扫描到任何 com.ruanzh 下的主源码包，疑似仓库根定位错误");

        Set<String> unexpectedPackages = findUnexpectedBaseSubPackages(byPackage.keySet());
        assertTrue(unexpectedPackages.isEmpty(),
                "com.ruanzh.base 下禁止任何子包（仅历史债冻结的 com.ruanzh.base.util 例外）; "
                        + "违规子包: " + unexpectedPackages);

        // base.util 若存在，其下包不允许再有更深层子包（防 base.util.xxx 继续嵌套）
        Set<String> deeper = new TreeSet<>();
        for (String pkg : byPackage.keySet()) {
            if (pkg.startsWith(ROOT_PACKAGE + ".base.util.")) {
                deeper.add(pkg);
            }
        }
        assertTrue(deeper.isEmpty(),
                "com.ruanzh.base.util 下禁止任何子包（工具类只能有一个入口 com.ruanzh.util）; "
                        + "违规子包: " + deeper);
    }

    @Test
    void baseUtilPackageOnlyAllowsFrozenLegacy() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        Set<String> baseUtilFiles = byPackage.getOrDefault(ROOT_PACKAGE + ".base.util", Set.of());

        Set<String> unexpected = findUnexpectedBaseUtilFiles(baseUtilFiles);
        assertTrue(unexpected.isEmpty(),
                "com.ruanzh.base.util 只允许历史债冻结清单 " + FROZEN_BASE_UTIL_LEGACY
                        + "（阶段 1 ExcelExportUtil 迁移到 com.ruanzh.util 后删除豁免），"
                        + "禁止新增第二个文件；违规文件: " + unexpected);

        // 历史债文件仍在原位（迁移前防止被误删导致 base.util 包提前消失、门禁失真）。
        // 阶段 1 迁移完成后 FROZEN_BASE_UTIL_LEGACY 被清空（改为 Set.of()），本循环自动失效，
        // 同时 baseUtilPackageOnlyAllowsFrozenLegacy 的「只允许冻结清单」断言自动收紧为「不允许任何文件」。
        for (String frozen : FROZEN_BASE_UTIL_LEGACY) {
            boolean present = baseUtilFiles.stream().anyMatch(file -> frozen.equals(simpleName(file)));
            assertTrue(present,
                    "历史债文件 com.ruanzh.base.util." + frozen + " 应仍冻结在原位（阶段 1 迁移前不得删除）; "
                            + "实际扫描到: " + baseUtilFiles);
        }
    }

    /**
     * 工具包入口约束：{@code util} 包只允许出现在两处——公共工具唯一入口 {@code com.ruanzh.util}
     * 与模块工具 {@code com.ruanzh.{module}.util}（即相对根包路径为 1 段或 2 段），历史债
     * {@code com.ruanzh.base.util} 受 {@link #FROZEN_BASE_UTIL_LEGACY} 冻结；禁止
     * {@code ...util.util}（嵌套工具包）、{@code base.*.util}（base 子包下的错位工具）以及
     * {@code com.ruanzh.{module}.{sub}.util} 这类更深层级工具包。
     */
    @Test
    void utilPackagesOnlyAnchorAtCommonRootOrModuleRoot() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);

        Set<String> violations = findIllegalUtilPackages(byPackage.keySet());
        assertTrue(violations.isEmpty(),
                "禁止嵌套 util.util / base.*.util / 更深层级 util 包：新模块工具只能放 "
                        + "com.ruanzh.{module}.util，公共工具唯一入口 com.ruanzh.util；违规包: " + violations);

        // 公共工具入口 com.ruanzh.util 必须存在（证明确实扫描到了工具包）
        assertTrue(byPackage.containsKey(ROOT_PACKAGE + ".util"),
                "应存在公共工具包 com.ruanzh.util（公共工具唯一入口），实际包: " + byPackage.keySet());
    }

    /**
     * 负向自测（合成目录）：门禁的各条规则必须真的能拦截违规，而不是恒真断言。用 {@link TempDir}
     * 构造违规结构，断言各检测函数与 {@code scanMainPackages} 都能报出具体违规文件/包。
     */
    @Test
    void guardRulesCatchViolations(@TempDir Path tempRoot) throws IOException {
        // 合规基线：4 个 Base 类 + base.util 的 ExcelExportUtil + 公共/模块 util
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseEntity.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseController.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseService.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseServiceImpl.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/util/ExcelExportUtil.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/util/PageUtils.java");

        Map<String, Set<String>> clean = scanMainPackages(tempRoot);
        assertTrue(findUnexpectedBaseClasses(clean.get("com.ruanzh.base")).isEmpty(), "合规基线不应误报");
        assertTrue(findUnexpectedBaseSubPackages(clean.keySet()).isEmpty(), "合规基线不应误报");
        assertTrue(findUnexpectedBaseUtilFiles(clean.get("com.ruanzh.base.util")).isEmpty(), "合规基线不应误报");
        assertTrue(findIllegalUtilPackages(clean.keySet()).isEmpty(), "合规基线不应误报");

        // 违规 1：base 中新增非 Base 类
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/ExtraHelper.java");
        // 违规 2：base 下新增子包（非 base.util）
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/foo/Foo.java");
        // 违规 3：base.util 新增第二个文件
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/util/AnotherUtil.java");
        // 违规 4：嵌套 util.util 与更深层 util 包
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/job/util/util/Nested.java");
        writeJava(tempRoot, "ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/service/util/DeepUtil.java");
        // 违规 5：公共工具包下再开子包（公共工具入口应平铺）
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/util/sub/SubUtil.java");
        // 违规 6：公共包下的错位工具包（com.ruanzh.{公共包}.util，公共工具唯一入口是平铺 com.ruanzh.util）
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/orm/util/Fake.java");
        // 违规 6b：更深层级（模块子包下）的错位工具包 com.ruanzh.{module}.{sub}.util
        writeJava(tempRoot, "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/constant/util/ConstUtil.java");

        Map<String, Set<String>> dirty = scanMainPackages(tempRoot);
        assertTrue(findUnexpectedBaseClasses(dirty.get("com.ruanzh.base")).stream()
                        .anyMatch(file -> file.endsWith("/base/ExtraHelper.java")),
                "违规 1 未拦截：base 中新增非 Base 类必须被报出");
        assertTrue(findUnexpectedBaseSubPackages(dirty.keySet()).contains("com.ruanzh.base.foo"),
                "违规 2 未拦截：base 下新增子包必须被报出");
        assertTrue(findUnexpectedBaseUtilFiles(dirty.get("com.ruanzh.base.util")).stream()
                        .anyMatch(file -> file.endsWith("/base/util/AnotherUtil.java")),
                "违规 3 未拦截：base.util 中新增第二个文件必须被报出");
        Set<String> illegalUtils = findIllegalUtilPackages(dirty.keySet());
        assertTrue(illegalUtils.stream().anyMatch(v -> v.contains("util.util")),
                "违规 4 未拦截：嵌套 util.util 必须被报出，实际: " + illegalUtils);
        assertTrue(illegalUtils.stream().anyMatch(v -> v.contains("com.ruanzh.job.service.util")),
                "违规 4 未拦截：更深层 util 包必须被报出，实际: " + illegalUtils);
        assertTrue(illegalUtils.stream().anyMatch(v -> v.contains("com.ruanzh.util.sub")),
                "违规 5 未拦截：公共工具包下子包必须被报出，实际: " + illegalUtils);
        assertTrue(illegalUtils.stream().anyMatch(v -> v.contains("com.ruanzh.orm.util")),
                "违规 6 未拦截：公共包下的错位工具包（orm.util）必须被报出，实际: " + illegalUtils);
        assertTrue(illegalUtils.stream().anyMatch(v -> v.contains("com.ruanzh.sys.constant.util")),
                "违规 6b 未拦截：更深层级错位工具包（sys.constant.util）必须被报出，实际: " + illegalUtils);
    }

    /**
     * 合成目录契约测试：扫描结果按「包名 -> 文件相对路径集合」返回，且排除目录与真实环境一致：
     * {@code .agents/worktrees} 副本、{@code node_modules}、{@code target}、{@code .git} 下的
     * {@code src/main/java/com/ruanzh} 不得被扫描计入，避免嵌套 worktree 副本造成误报。
     */
    @Test
    void scanIgnoresExcludedDirsAndFindsPackageFiles(@TempDir Path tempRoot) throws IOException {
        // 真实模块路径下的文件：应被扫描到，且键为相对路径
        Path realBase = tempRoot.resolve("ruan-commons/src/main/java/com/ruanzh/base");
        Files.createDirectories(realBase);
        Files.writeString(realBase.resolve("BaseEntity.java"), "package com.ruanzh.base;\nclass BaseEntity {}");
        Path realUtil = tempRoot.resolve("ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/util");
        Files.createDirectories(realUtil);
        Files.writeString(realUtil.resolve("ScheduleUtils.java"), "package com.ruanzh.job.util;\nclass ScheduleUtils {}");

        // 以下均应被排除，不得出现在扫描结果中
        Path nested = tempRoot.resolve(".agents/worktrees/other-wt/ruan-commons/src/main/java/com/ruanzh/base");
        Files.createDirectories(nested);
        Files.writeString(nested.resolve("FakeInBase.java"), "package com.ruanzh.base;\nclass FakeInBase {}");
        Path nodeModules = tempRoot.resolve("node_modules/pkg/src/main/java/com/ruanzh/base");
        Files.createDirectories(nodeModules);
        Files.writeString(nodeModules.resolve("FakeInNodeModules.java"), "package com.ruanzh.base;\nclass FakeInNodeModules {}");
        Path target = tempRoot.resolve("ruan-commons/target/generated/src/main/java/com/ruanzh/base");
        Files.createDirectories(target);
        Files.writeString(target.resolve("FakeInTarget.java"), "package com.ruanzh.base;\nclass FakeInTarget {}");
        Path gitDir = tempRoot.resolve(".git/hooks/src/main/java/com/ruanzh/base");
        Files.createDirectories(gitDir);
        Files.writeString(gitDir.resolve("FakeInGit.java"), "package com.ruanzh.base;\nclass FakeInGit {}");

        Map<String, Set<String>> actual = scanMainPackages(tempRoot);

        assertEquals(Set.of("ruan-commons/src/main/java/com/ruanzh/base/BaseEntity.java"), actual.get("com.ruanzh.base"),
                "嵌套副本/依赖目录/构建产物不得被扫描计入（.agents/node_modules/target/.git 必须忽略）");
        assertEquals(Set.of("ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/util/ScheduleUtils.java"),
                actual.get("com.ruanzh.job.util"), "真实模块工具包应被扫描到并给出相对路径");
        assertTrue(actual.keySet().stream().noneMatch(pkg -> pkg.contains(".agents")),
                "扫描结果的包名不得包含 .agents 等排除目录: " + actual.keySet());
    }

    /** 在 {@code com.ruanzh.base} 中找到不在「4 个 Base 类 + 历史债冻结清单」内的违规文件（完整相对路径）。 */
    private static Set<String> findUnexpectedBaseClasses(Set<String> baseFiles) {
        Set<String> allowed = new TreeSet<>(ALLOWED_BASE_CLASSES);
        allowed.addAll(FROZEN_BASE_LEGACY);
        Set<String> unexpected = new TreeSet<>();
        for (String file : baseFiles) {
            if (!allowed.contains(simpleName(file))) {
                unexpected.add(file);
            }
        }
        return unexpected;
    }

    /** 找到 {@code com.ruanzh.base} 下除历史债冻结的 {@code base.util} 外的所有子包。 */
    private static Set<String> findUnexpectedBaseSubPackages(Set<String> allPackages) {
        Set<String> allowedPackages = Set.of(ROOT_PACKAGE + ".base", ROOT_PACKAGE + ".base.util");
        Set<String> unexpected = new TreeSet<>();
        for (String pkg : allPackages) {
            boolean underBase = pkg.equals(ROOT_PACKAGE + ".base") || pkg.startsWith(ROOT_PACKAGE + ".base.");
            if (underBase && !allowedPackages.contains(pkg)) {
                unexpected.add(pkg);
            }
        }
        return unexpected;
    }

    /** 找到 {@code com.ruanzh.base.util} 中不在历史债冻结清单内的违规文件（完整相对路径）。 */
    private static Set<String> findUnexpectedBaseUtilFiles(Set<String> baseUtilFiles) {
        Set<String> unexpected = new TreeSet<>();
        for (String file : baseUtilFiles) {
            if (!FROZEN_BASE_UTIL_LEGACY.contains(simpleName(file))) {
                unexpected.add(file);
            }
        }
        return unexpected;
    }

    /**
     * 找到全部工具包入口违规：{@code ...util.util}（嵌套工具包）、{@code base.*.util}
     * （base 子包下的错位工具）、公共包内的错位工具包（如 {@code com.ruanzh.orm.util} /
     * {@code web.util} / {@code common.util} / {@code context.util}，即 {@code com.ruanzh.{公共根包}.util}，
     * 公共根包见 {@link #COMMONS_ROOT_PACKAGES}）、{@code com.ruanzh.util} 下子包，以及不在
     * 「公共 {@code com.ruanzh.util} / 模块 {@code com.ruanzh.{module}.util}」两级入口上的更深层 util 包。
     */
    private static Set<String> findIllegalUtilPackages(Set<String> allPackages) {
        Set<String> violations = new TreeSet<>();
        for (String pkg : allPackages) {
            if (!pkg.equals(ROOT_PACKAGE + ".util") && !pkg.startsWith(ROOT_PACKAGE + ".")) {
                continue;
            }
            String relative = pkg.equals(ROOT_PACKAGE) ? "" : pkg.substring(ROOT_PACKAGE.length() + 1);
            String[] segments = relative.isEmpty() ? new String[0] : relative.split("\\.");

            // 1) 任意层级的嵌套 util.util
            for (int i = 0; i + 1 < segments.length; i++) {
                if ("util".equals(segments[i]) && "util".equals(segments[i + 1])) {
                    violations.add("嵌套 util.util: " + pkg);
                    break;
                }
            }
            // 只检查「工具包」本身（最后一段是 util 的包）是否挂在合法位置
            boolean isUtilPackage = segments.length > 0 && "util".equals(segments[segments.length - 1]);
            if (!isUtilPackage) {
                // 4) 公共工具包 com.ruanzh.util 与模块工具包 com.ruanzh.{module}.util 都是平铺单包，不允许子包
                if (pkg.startsWith(ROOT_PACKAGE + ".util.")) {
                    violations.add("com.ruanzh.util 下不允许子包（公共工具唯一入口为平铺包）: " + pkg);
                }
                continue;
            }
            // 合法入口：com.ruanzh.util（segments=[util]）或 com.ruanzh.{module}.util（segments=[module, util]，
            // 且 module 不能是公共包名——公共包内再挂 util 属于错位工具包，公共工具唯一入口是平铺的 com.ruanzh.util）。
            // 唯一例外：历史债 com.ruanzh.base.util（由 FROZEN_BASE_UTIL_LEGACY 冻结，阶段 1 迁移后清空）。
            boolean frozenBaseUtil = segments.length == 2 && "base".equals(segments[0]) && "util".equals(segments[1]);
            boolean validAnchor = frozenBaseUtil
                    || segments.length == 1
                    || (segments.length == 2 && !COMMONS_ROOT_PACKAGES.contains(segments[0]));
            if (!validAnchor) {
                violations.add("util 包不合法锚点（工具只能是公共 com.ruanzh.util 或模块 com.ruanzh.{module}.util，"
                        + "com.ruanzh.{公共包}.util 属错位工具包）: " + pkg);
            }
            // 2) base 子包下的错位工具（如 base.foo.util）；base.util 是历史债，单独冻结
            if (segments.length >= 2 && "base".equals(segments[0]) && !"util".equals(segments[1])) {
                violations.add("base 子包下的错位工具包: " + pkg);
            }
            // 3) base 下多级工具包（如 base.foo.util / base.util.bar）：工具唯一入口只能是 com.ruanzh.util
            if (segments.length >= 3 && "base".equals(segments[0])) {
                violations.add("base 下多级工具包（工具唯一入口只能是 com.ruanzh.util）: " + pkg);
            }
        }
        return violations;
    }

    /** 在临时目录写一个空壳 Java 源文件，用于合成目录扫描用例。 */
    private static void writeJava(Path root, String relativeFile) throws IOException {
        Path file = root.resolve(relativeFile);
        Files.createDirectories(file.getParent());
        String fileName = file.getFileName().toString();
        String className = fileName.endsWith(".java") ? fileName.substring(0, fileName.length() - ".java".length()) : fileName;
        Files.writeString(file, "class " + className + " {}\n");
    }

    /**
     * 扫描指定仓库根下所有 {@code src/main/java} 主源码目录的 {@code com/ruanzh} 包结构。
     *
     * <p>显式枚举模块主源码入口，不做全仓递归、也不依赖固定深度：</p>
     * <ul>
     *     <li>单模块目录：{@code ruan-commons}、{@code ruan-starter} 的 {@code src/main/java/com/ruanzh}；</li>
     *     <li>业务模块目录：{@code ruan-modules/*}{@code /src/main/java/com/ruanzh}（一级子目录即模块）。</li>
     * </ul>
     * <p>因此天然不会进入 {@code .agents/worktrees}（可能嵌套整个仓库）、{@code node_modules}、
     * {@code target} 等副本；{@code scanPackageDir} 递归中仍显式跳过 {@link #EXCLUDED_DIRS}，双重保险。
     * 返回键为包名（如 {@code com.ruanzh.base.util}），值为该包下 Java 文件的仓库相对路径集合
     * （使用 {@code /} 分隔）。</p>
     */
    static Map<String, Set<String>> scanMainPackages(Path root) throws IOException {
        Map<String, Set<String>> packages = new TreeMap<>();
        for (Path entry : modulePackageRoots(root)) {
            scanPackageDir(entry, "com.ruanzh", root, packages);
        }
        return packages;
    }

    /** 显式枚举模块主源码包入口 {@code <module>/src/main/java/com/ruanzh}（不递归全仓）。 */
    private static List<Path> modulePackageRoots(Path root) throws IOException {
        List<Path> entries = new ArrayList<>();
        // 单模块目录（聚合 pom 之外的直接子模块）
        for (String module : List.of("ruan-commons", "ruan-starter")) {
            Path candidate = root.resolve(module).resolve("src/main/java/com/ruanzh");
            if (Files.isDirectory(candidate)) {
                entries.add(candidate);
            }
        }
        // 业务模块目录：ruan-modules/<module>/src/main/java/com/ruanzh
        Path modulesDir = root.resolve("ruan-modules");
        if (Files.isDirectory(modulesDir)) {
            try (var listing = Files.list(modulesDir)) {
                for (Path moduleDir : listing.toList()) {
                    if (!Files.isDirectory(moduleDir) || EXCLUDED_DIRS.contains(moduleDir.getFileName().toString())) {
                        continue;
                    }
                    Path candidate = moduleDir.resolve("src/main/java/com/ruanzh");
                    if (Files.isDirectory(candidate)) {
                        entries.add(candidate);
                    }
                }
            }
        }
        return entries;
    }

    /** 递归扫描单个包目录，填充包名 -> 文件相对路径集合并继续扫描子包目录。 */
    private static void scanPackageDir(Path packageDir, String packageName, Path root,
                                       Map<String, Set<String>> packages) throws IOException {
        // 先登记本包下的 .java 文件
        try (var listing = Files.list(packageDir)) {
            for (Path entry : listing.toList()) {
                if (entry.getFileName().toString().endsWith(".java") && Files.isRegularFile(entry)) {
                    packages.computeIfAbsent(packageName, key -> new TreeSet<>()).add(relativePath(root, entry));
                }
            }
        }
        // 再递归子包目录（跳过排除目录）
        try (var listing = Files.list(packageDir)) {
            for (Path entry : listing.toList()) {
                if (!Files.isDirectory(entry)) {
                    continue;
                }
                String dirName = entry.getFileName().toString();
                if (EXCLUDED_DIRS.contains(dirName)) {
                    continue;
                }
                scanPackageDir(entry, packageName + "." + dirName, root, packages);
            }
        }
    }

    private static String relativePath(Path root, Path file) {
        return root.relativize(file).toString().replace(File.separatorChar, '/');
    }

    /** 文件相对路径的简单类名（去目录与前缀）。 */
    private static String simpleName(String relativeFile) {
        String name = relativeFile.substring(relativeFile.lastIndexOf('/') + 1);
        return name.endsWith(".java") ? name.substring(0, name.length() - ".java".length()) : name;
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
