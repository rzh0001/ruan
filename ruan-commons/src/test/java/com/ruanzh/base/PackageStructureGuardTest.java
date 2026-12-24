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
 * 包结构门禁：把 docs/后端开发规范.md「包结构」的硬性约束固化为自动化断言，
 * 防止业务类/工具类/配置类落入 {@code com.ruanzh.base} 及其子包，也防止模块工具跑到
 * 公共包或出现嵌套 util 包。
 *
 * <p>本测试是<b>源码扫描门禁</b>：显式枚举各模块主源码入口 {@code src/main/java/com/ruanzh}
 * （{@code ruan-commons}、{@code ruan-starter}、{@code ruan-modules/*}，不做全仓递归），天然避开
 * {@code target/}、{@code .git/}、{@code node_modules/} 与 {@code .agents/worktrees} 等嵌套副本，
 * 不需要数据库、Spring 上下文或新增依赖，兼容独立 worktree。</p>
 *
 * <p>仓库级断言共 5 条（每条失败消息都会列出违规文件/包路径与违反的规则）：</p>
 * <ol>
 *     <li>{@code com.ruanzh.base}（不含子包）只按<b>职责语义</b>放行：{@code Base*} 命名、
 *     不含 Spring 装配/组件注解（{@code @Configuration/@Component/@Service/@RestController} 等）、
 *     不是 {@code *Util/*Utils/*TypeHandler/*KeyGenerator} 后缀的类；抽象基类、接口与无装配注解的
 *     具体 {@code Base*} 基类均自动放行，不设类名豁免清单；</li>
 *     <li>{@code com.ruanzh.base} 下禁止任何子包（含 {@code base.util}）；</li>
 *     <li>{@code base.util} 不允许任何文件（包必须不存在）；</li>
 *     <li>不存在嵌套 {@code util.util} / {@code base.*.util} 这类错位工具包：{@code base} 下不允许
 *     两级以上子包，{@code ...util.util...} 也不允许出现；</li>
 *     <li>工具包入口按「模块归属（{@code ruan-commons} / {@code ruan-modules/*}）+ 包层级」判，
 *     不硬枚举包名：{@code ruan-commons} 只允许平铺的 {@code com.ruanzh.util}（其它
 *     {@code com.ruanzh.X.util} 属公共包内错位工具包），{@code ruan-modules/*} 允许单层
 *     {@code com.ruanzh.X.util}（模块私有工具）；禁止 {@code com.ruanzh.util} 子包、{@code util.util}
 *     嵌套、{@code base.*.util}（含 {@code base.util}）与更深层级 util 包。</li>
 * </ol>
 *
 * <p>另有 2 条合成目录测试：{@code scanIgnoresExcludedDirsAndFindsPackageFiles} 验证排除目录
 * （{@code .agents/node_modules/target/.git}）不被计入；{@code guardRulesCatchViolations}
 * 用 {@code @TempDir} 构造违规与合法（新增具体/抽象 {@code Base*} 基类与接口）结构，证明上面的
 * 断言并非恒真，每条规则都能真正拦下违规且不误伤合法 Base 类。</p>
 *
 * <p>扫描口径与 {@code NativeSelectGuardTest} 一致：排除 {@code .agents/}（Orca 等工具的工作区副本，
 * 如 {@code .agents/worktrees/<wt>/...}）、{@code node_modules/}、{@code target/}、{@code .git/}，
 * 避免嵌套 worktree 副本误报。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
class PackageStructureGuardTest {

    /**
     * {@code com.ruanzh.base} 职责语义规则（绝不写死类名白名单）：只放行 {@code Base*} 命名、
     * 不含 Spring 装配注解、不是工具/TypeHandler/KeyGenerator 后缀的类 —— 抽象基类、接口与
     * 无装配注解的具体 {@code Base*} 基类均自动放行。
     */
    private static final String BASE_CLASS_PREFIX = "Base";

    /** 工具/框架组件类名后缀：即使以 {@code Base*} 命名也禁止（工具类、TypeHandler、KeyGenerator）。 */
    private static final List<String> FORBIDDEN_BASE_CLASS_SUFFIXES = List.of(
            "Util", "Utils", "TypeHandler", "KeyGenerator");

    /** 禁止出现在 {@code com.ruanzh.base} 类上的 Spring 装配/组件注解（具体装配类不允许进 base）。 */
    private static final List<String> FORBIDDEN_BASE_ANNOTATIONS = List.of(
            "@Configuration", "@Component", "@Service", "@RestController", "@Controller", "@Repository");

    /** 需要跳过的目录名（任意层级）：工具工作区副本、依赖目录、构建产物。 */
    private static final Set<String> EXCLUDED_DIRS = Set.of(".agents", "node_modules", "target", ".git");

    /** 公共根包名：{@code com.ruanzh}。 */
    private static final String ROOT_PACKAGE = "com.ruanzh";

    /** 禁止存在的包：{@code base.util}（公共工具唯一入口为 {@code com.ruanzh.util}）。 */
    private static final String BASE_UTIL_PACKAGE = ROOT_PACKAGE + ".base.util";

    /** 公共模块目录名：其主源码下的 {@code com.ruanzh.*.util} 属公共包内错位工具包（仅平铺的 {@code com.ruanzh.util} 合法）。 */
    private static final String COMMONS_MODULE_DIR = "ruan-commons";

    /** 业务模块聚合目录名：{@code ruan-modules/<module>/src/main/java} 下的 {@code com.ruanzh.X.util} 为模块私有工具。 */
    private static final String MODULES_DIR = "ruan-modules";

    /** 模块主源码目录标记（用于从仓库相对路径判定文件归属哪类模块）。 */
    private static final String MAIN_SOURCE_MARKER = "/src/main/java/";

    @Test
    void basePackageOnlyAllowsBaseClassesBySemanticRule() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        Set<String> baseFiles = byPackage.getOrDefault(ROOT_PACKAGE + ".base", Set.of());

        // 校验时需要读源码判定「Base* 命名 / 没有装配注解 / 非工具与框架组件后缀」职责规则
        Map<String, String> sources = new TreeMap<>();
        for (String file : baseFiles) {
            sources.put(file, Files.readString(root.resolve(file)));
        }
        Set<String> unexpected = findUnexpectedBaseClasses(root, baseFiles);
        assertTrue(unexpected.isEmpty(),
                "com.ruanzh.base 只允许 Base* 命名（无 @Configuration/@Component 等装配注解、"
                        + "非 *Util/*Utils/*TypeHandler/*KeyGenerator 后缀）的抽象基类/接口与具体基类；"
                        + "违规文件: " + unexpected + "（判定依据见 findUnexpectedBaseClasses）");

        // 反向防呆：Base 类是各模块继承的基础契约，至少要存在 1 个合法类（防误删/误移后门禁空转）。
        // 判定不写死类名：满足 Base* 职责语义规则即可。
        assertFalse(baseFiles.isEmpty(), "com.ruanzh.base 不应为空");
        long allowedBaseCount = baseFiles.stream()
                .filter(file -> isAllowedBaseRuleClass(simpleName(file), sources.get(file)))
                .count();
        assertTrue(allowedBaseCount > 0,
                "com.ruanzh.base 至少要有 1 个满足 Base* 职责语义规则的合法 Base 类，实际文件: "
                        + baseFiles + "，源码判定: " + describeBaseClassVerdicts(sources));
    }

    @Test
    void basePackageForbidsAllSubPackages() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        // 兜底：扫描结果为空时，下面的「违规子包为空」断言会恒真通过，必须先确认真的扫到了主源码包
        assertFalse(byPackage.isEmpty(), "未扫描到任何 com.ruanzh 下的主源码包，疑似仓库根定位错误");

        Set<String> unexpectedPackages = findUnexpectedBaseSubPackages(byPackage.keySet());
        assertTrue(unexpectedPackages.isEmpty(),
                "com.ruanzh.base 下禁止任何子包（含 base.util 及其更深子包）; "
                        + "违规子包: " + unexpectedPackages);
    }

    @Test
    void baseUtilPackageMustNotExist() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        Set<String> baseUtilFiles = byPackage.getOrDefault(ROOT_PACKAGE + ".base.util", Set.of());

        Set<String> unexpected = findUnexpectedBaseUtilFiles(baseUtilFiles);
        assertTrue(unexpected.isEmpty(),
                "base.util 不允许任何文件（ExcelExportUtil 已迁至 com.ruanzh.util，"
                        + "base 下禁止任何子包）；违规文件: " + unexpected);
    }

    /**
     * 工具包入口约束（按「模块归属 + 包层级」结构判，不硬枚举公共根包名）：
     * <ul>
     *     <li>{@code ruan-commons} 下只允许平铺的公共入口 {@code com.ruanzh.util}，其它
     *     {@code com.ruanzh.X.util}（X 为该模块内任意包名，如 {@code orm.util} / {@code web.util}）
     *     属公共包内错位工具包；</li>
     *     <li>{@code ruan-modules/*} 下允许单层 {@code com.ruanzh.X.util}（模块私有工具，X 任意）；</li>
     *     <li>禁止 {@code com.ruanzh.util} 子包、{@code ...util.util...} 嵌套、{@code base.*.util}
     *     与 {@code com.ruanzh.X.Y.util} 更深层级工具包（{@code base.util} 同样禁止）。</li>
     * </ul>
     */
    @Test
    void utilPackagesOnlyAnchorAtCommonRootOrModuleRoot() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);

        Set<String> violations = findIllegalUtilPackages(byPackage);
        assertTrue(violations.isEmpty(),
                "禁止嵌套 util.util / base.*.util / 更深层级 util 包：新模块工具只能放 "
                        + "com.ruanzh.{module}.util，公共工具唯一入口 com.ruanzh.util；违规包: " + violations);

        // 公共工具入口 com.ruanzh.util 必须存在（证明确实扫描到了工具包）
        assertTrue(byPackage.containsKey(ROOT_PACKAGE + ".util"),
                "应存在公共工具包 com.ruanzh.util（公共工具唯一入口），实际包: " + byPackage.keySet());
    }

    /**
     * 负向/正向自测（合成目录）：门禁的各条规则必须真的能拦截违规，而不是恒真断言，且合法新
     * Base* 抽象基类/接口/无装配注解的具体基类必须放行。用 {@link TempDir} 构造结构，断言各检测函数与
     * {@code scanMainPackages} 都能报出具体违规文件/包。
     */
    @Test
    void guardRulesCatchViolations(@TempDir Path tempRoot) throws IOException {
        // 合规基线：真实仓库的 4 个 Base 类（抽象基类/接口/具体类混合）+ 公共 util
        // + 模块私有 util（结构判据：ruan-modules/* 单层 X.util 合法）；无 base.util，仅按职责语义规则放行
        writeExistingBaseClasses(tempRoot);
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/util/ExcelExportUtil.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/util/PageUtils.java");
        writeJava(tempRoot, "ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/util/ScheduleUtils.java");
        writeJava(tempRoot, "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/util/SysUtil.java");

        Map<String, Set<String>> clean = scanMainPackages(tempRoot);
        assertTrue(findUnexpectedBaseClasses(tempRoot, clean.get("com.ruanzh.base")).isEmpty(), "合规基线不应误报");
        assertTrue(findUnexpectedBaseSubPackages(clean.keySet()).isEmpty(), "合规基线不应误报");
        assertFalse(clean.containsKey(BASE_UTIL_PACKAGE), "合规基线不应存在 base.util");
        assertTrue(findUnexpectedBaseUtilFiles(Set.of()).isEmpty(), "合规基线不应误报");
        assertTrue(findIllegalUtilPackages(clean).isEmpty(), "合规基线不应误报");

        // 正向 1：新增合法 Base* 抽象基类 / 接口 / 无装配注解的具体基类（不写死类名，应自动放行）
        writeAbstractBase(tempRoot, "BaseAuditEntity", "@Getter");
        writeInterfaceBase(tempRoot, "BaseReportService");
        writeConcreteBase(tempRoot, "BaseBizEntity", "@Data");
        Map<String, Set<String>> positive = scanMainPackages(tempRoot);
        assertTrue(findUnexpectedBaseClasses(tempRoot, positive.get("com.ruanzh.base")).isEmpty(),
                "新增合法 Base* 抽象基类/接口/具体基类应自动放行，实际误报: "
                        + findUnexpectedBaseClasses(tempRoot, positive.get("com.ruanzh.base")));

        // 负向：Base* 工具类、带 Spring 装配注解的 Base* 类、UUID v7 三件套都应被拦截
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseFooUtil.java");
        writeConfigBase(tempRoot, "BaseBarConfig");
        writeSource(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseBazService.java",
                "package com.ruanzh.base;\n\n@Service\npublic class BaseBazService {\n}\n");
        writeAbstractBase(tempRoot, "BaseBadUtil", ""); // 即使抽象，后缀 Util 也禁止
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/UuidV7Generator.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/UuidBinaryTypeHandler.java");
        writeConfigBase(tempRoot, "UuidV7Config");
        // 违规 1：base 中新增非 Base 类
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/ExtraHelper.java");
        // 违规 2：base 下新增子包（含 base.util）
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/foo/Foo.java");
        // 违规 3：base.util 文件一律禁止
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
        Set<String> baseViolations = findUnexpectedBaseClasses(tempRoot, dirty.get("com.ruanzh.base"));
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseFooUtil.java") && v.contains("后缀")),
                "负向：BaseFooUtil（Base* 工具类，含禁止后缀 Util）必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBarConfig.java") && v.contains("装配/组件注解")),
                "负向：@Configuration 的 BaseBarConfig 必须按装配注解规则被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBazService.java") && v.contains("装配/组件注解")),
                "负向：@Service 的 BaseBazService 必须按装配注解规则被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBadUtil.java") && v.contains("后缀")),
                "负向：抽象但后缀 Util 的 BaseBadUtil 也必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/UuidV7Generator.java") && v.contains("非 Base*")),
                "负向：UUID 三件套按 Base* 职责语义规则拦截，UuidV7Generator 必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/UuidBinaryTypeHandler.java") && v.contains("非 Base*")),
                "负向：UuidBinaryTypeHandler 必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/UuidV7Config.java") && v.contains("装配/组件注解")),
                "负向：带 @Configuration 的 UuidV7Config 必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/ExtraHelper.java") && v.contains("非 Base*")),
                "违规 1 未拦截：base 中新增非 Base 类必须被报出，实际: " + baseViolations);
        assertTrue(findUnexpectedBaseSubPackages(dirty.keySet()).contains("com.ruanzh.base.foo"),
                "违规 2 未拦截：base 下新增子包必须被报出");
        assertTrue(findUnexpectedBaseSubPackages(dirty.keySet()).contains(BASE_UTIL_PACKAGE),
                "违规 2 未拦截：base.util 子包必须被报出");
        assertTrue(findUnexpectedBaseUtilFiles(dirty.get(BASE_UTIL_PACKAGE)).stream()
                        .anyMatch(file -> file.endsWith("/base/util/AnotherUtil.java")),
                "违规 3 未拦截：base.util 中文件必须被报出");
        Set<String> illegalUtils = findIllegalUtilPackages(dirty);
        assertTrue(illegalUtils.stream().anyMatch(v -> v.contains(BASE_UTIL_PACKAGE)),
                "违规 3 未拦截：base.util 错位工具包必须被报出，实际: " + illegalUtils);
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

    /** 单独验证带 Spring 装配注解的具体 Base* 类被拦截，且无装配注解的具体 Base* 类放行。 */
    @Test
    void baseAnnotatedClassIsRejectedAndConcreteBaseIsAllowed(@TempDir Path tempRoot) throws IOException {
        writeConcreteBase(tempRoot, "BaseEntity", "@Data");
        writeConcreteBase(tempRoot, "BaseController", "@Slf4j");
        writeConfigBase(tempRoot, "BaseBarConfig");

        Map<String, Set<String>> byPackage = scanMainPackages(tempRoot);
        Set<String> baseViolations = findUnexpectedBaseClasses(tempRoot, byPackage.get("com.ruanzh.base"));
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBarConfig.java") && v.contains("装配/组件注解")),
                "@Configuration 的 BaseBarConfig 必须按装配注解规则被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().noneMatch(v -> v.contains("BaseEntity") || v.contains("BaseController")),
                "无装配注解的具体 BaseEntity/BaseController 应放行，实际: " + baseViolations);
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

    /**
     * 找到 {@code com.ruanzh.base} 中违反「Base* 职责语义规则」的违规文件（完整相对路径）。
     *
     * <p>放行条件：满足 {@code Base*} 职责语义规则 —— 类名以 {@code Base} 开头、不含 Spring 装配/组件注解
     * （{@link #FORBIDDEN_BASE_ANNOTATIONS}）、类名不以工具/框架组件后缀结尾
     * （{@link #FORBIDDEN_BASE_CLASS_SUFFIXES}）；抽象基类、接口与无装配注解的具体基类均放行。</p>
     */
    private static Set<String> findUnexpectedBaseClasses(Path root, Set<String> baseFiles) throws IOException {
        Set<String> unexpected = new TreeSet<>();
        for (String file : baseFiles) {
            String name = simpleName(file);
            String source = Files.readString(root.resolve(file));
            if (!isAllowedBaseRuleClass(name, source)) {
                unexpected.add(file + "（" + classifyBaseClassViolation(name, source) + "）");
            }
        }
        return unexpected;
    }

    /** 判断类名 + 源码是否满足 {@code com.ruanzh.base} 的 Base* 职责语义规则。 */
    private static boolean isAllowedBaseRuleClass(String className, String source) {
        return isBaseNamedClass(className)
                && !hasForbiddenBaseAnnotation(source)
                && !hasForbiddenBaseClassSuffix(className);
    }

    private static boolean isBaseNamedClass(String className) {
        return className.startsWith(BASE_CLASS_PREFIX);
    }

    private static boolean hasForbiddenBaseClassSuffix(String className) {
        for (String suffix : FORBIDDEN_BASE_CLASS_SUFFIXES) {
            if (className.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    /** 是否含 Spring 装配/组件类注解（去掉注释后判断，避免注释里提到注解名误报）。 */
    private static boolean hasForbiddenBaseAnnotation(String source) {
        String code = stripJavaComments(source);
        for (String annotation : FORBIDDEN_BASE_ANNOTATIONS) {
            // 词边界匹配：避免 @Configuration 误匹配 @ConfigurationProperties、@Service 误匹配 @ServiceXxx
            if (code.matches("(?s).*" + java.util.regex.Pattern.quote(annotation) + "\\b.*")) {
                return true;
            }
        }
        return false;
    }

    /** 生成类违规原因（便于失败消息定位）。 */
    private static String classifyBaseClassViolation(String className, String source) {
        List<String> reasons = new ArrayList<>();
        if (!isBaseNamedClass(className)) {
            reasons.add("非 Base* 命名");
        }
        if (hasForbiddenBaseAnnotation(source)) {
            reasons.add("含 Spring 装配/组件注解");
        }
        if (hasForbiddenBaseClassSuffix(className)) {
            reasons.add("含禁止类名后缀");
        }
        return String.join("、", reasons);
    }

    /** 失败消息的辅助：列出各 Base 候选文件按规则判定的结果（允许/违规原因）。 */
    private static String describeBaseClassVerdicts(Map<String, String> sources) {
        Map<String, String> verdicts = new TreeMap<>();
        for (var entry : sources.entrySet()) {
            String name = simpleName(entry.getKey());
            String verdict;
            if (isAllowedBaseRuleClass(name, entry.getValue())) {
                verdict = "允许(Base* 规则)";
            } else {
                verdict = "违规[" + classifyBaseClassViolation(name, entry.getValue()) + "]";
            }
            verdicts.put(name, verdict);
        }
        return verdicts.toString();
    }

    /** 去掉 Java 注释（行注释与块注释），用于源码声明判断。 */
    private static String stripJavaComments(String source) {
        String withoutBlockComments = source.replaceAll("(?s)/\\*.*?\\*/", " ");
        return withoutBlockComments.replaceAll("(?m)//.*$", " ");
    }

    /** 找到 {@code com.ruanzh.base} 下所有子包（含 {@code base.util} 及其更深子包）。 */
    private static Set<String> findUnexpectedBaseSubPackages(Set<String> allPackages) {
        Set<String> allowedPackages = Set.of(ROOT_PACKAGE + ".base");
        Set<String> unexpected = new TreeSet<>();
        for (String pkg : allPackages) {
            boolean underBase = pkg.equals(ROOT_PACKAGE + ".base") || pkg.startsWith(ROOT_PACKAGE + ".base.");
            if (underBase && !allowedPackages.contains(pkg)) {
                unexpected.add(pkg);
            }
        }
        return unexpected;
    }

    /** 找到 {@code base.util} 下的全部违规文件（该包不允许存在，有文件即违规，完整相对路径）。 */
    private static Set<String> findUnexpectedBaseUtilFiles(Set<String> baseUtilFiles) {
        return new TreeSet<>(baseUtilFiles);
    }

    /**
     * 找到全部工具包入口违规（按「模块归属 + 包层级结构」判定，不硬枚举公共根包名）：
     * <ul>
     *     <li>来源 {@code ruan-commons} 的 {@code com.ruanzh.*.util}（除平铺 {@code com.ruanzh.util}）
     *     → 公共包内错位工具包（公共工具唯一入口只能平铺放 {@code com.ruanzh.util}）；</li>
     *     <li>来源 {@code ruan-modules/*} 的 {@code com.ruanzh.X.util}（X 为任意单层包名）→ 模块私有工具，合法；</li>
     *     <li>任何 {@code com.ruanzh.util.*} 子包、{@code ...util.util...} 嵌套、{@code com.ruanzh.{module}.{sub}.util}
     *     等更深层 util，以及 {@code base} 下的 {@code base.*.util}（含 {@code base.util}）→ 违规。</li>
     * </ul>
     */
    private static Set<String> findIllegalUtilPackages(Map<String, Set<String>> byPackage) {
        Set<String> violations = new TreeSet<>();
        for (Map.Entry<String, Set<String>> entry : byPackage.entrySet()) {
            String pkg = entry.getKey();
            String[] segments = relativeSegments(pkg);
            boolean isUtilPackage = segments.length > 0 && "util".equals(segments[segments.length - 1]);

            // 1) 任意层级的嵌套 util.util
            for (int i = 0; i + 1 < segments.length; i++) {
                if ("util".equals(segments[i]) && "util".equals(segments[i + 1])) {
                    violations.add("嵌套 util.util: " + pkg);
                    break;
                }
            }
            // 2) com.ruanzh.util 下不允许子包（公共工具唯一入口为平铺包）
            if (!isUtilPackage) {
                if (pkg.startsWith(ROOT_PACKAGE + ".util.")) {
                    violations.add("com.ruanzh.util 下不允许子包（公共工具唯一入口为平铺包）: " + pkg);
                }
                continue;
            }
            // 工具包合法形态只有两种：com.ruanzh.util（1 段）或 com.ruanzh.X.util（2 段）
            int depth = segments.length - 1;
            if (depth == 0) {
                continue; // com.ruanzh.util 合法（公共平铺入口）
            }
            if (depth == 1) {
                // 2 段工具包 com.ruanzh.X.util：被归属到 ruan-commons 的 X≠util 属公共包内错位工具包；
                // 归属到 ruan-modules/* 的为模块私有工具（合法，X 由模块目录/包结构决定，不硬枚举）
                Set<String> files = entry.getValue();
                boolean fromCommons = !files.isEmpty()
                        && files.stream().allMatch(PackageStructureGuardTest::isFromCommonsModule);
                boolean fromModules = !files.isEmpty()
                        && files.stream().allMatch(PackageStructureGuardTest::isFromBusinessModule);
                if (fromCommons) {
                    violations.add("公共包（ruan-commons）下不允许开 util 子包（公共工具唯一入口只能平铺放 com.ruanzh.util）: " + pkg);
                } else if (!fromModules) {
                    violations.add("util 包不合法归属（工具只能是 ruan-commons 的平铺 com.ruanzh.util 或 ruan-modules/* 的模块私有 com.ruanzh.X.util）: " + pkg);
                }
                continue;
            }
            // depth >= 2：com.ruanzh.X.Y.util 等更深层工具包一律违规（模块工具只能处在模块根 util；base.*.util 也在内）
            violations.add("util 包层级过深（工具只能是公共 com.ruanzh.util 或模块 private com.ruanzh.X.util）: " + pkg);
        }
        return violations;
    }

    /** 包名相对 {@code com.ruanzh} 的段数组（非根包返回空数组）。 */
    private static String[] relativeSegments(String pkg) {
        if (!pkg.equals(ROOT_PACKAGE) && !pkg.startsWith(ROOT_PACKAGE + ".")) {
            return new String[0];
        }
        String relative = pkg.equals(ROOT_PACKAGE) ? "" : pkg.substring(ROOT_PACKAGE.length() + 1);
        return relative.isEmpty() ? new String[0] : relative.split("\\.");
    }

    /** 源码仓库相对路径是否属于 ruan-commons 公共模块（按 {@code /src/main/java/} 归并目录判定）。 */
    private static boolean isFromCommonsModule(String relativeFile) {
        int marker = relativeFile.indexOf(MAIN_SOURCE_MARKER);
        if (marker < 0) {
            return false;
        }
        String moduleDir = relativeFile.substring(0, marker);
        return moduleDir.equals(COMMONS_MODULE_DIR);
    }

    /** 源码仓库相对路径是否属于业务模块（{@code ruan-modules/<module>/src/main/java}）。 */
    private static boolean isFromBusinessModule(String relativeFile) {
        int marker = relativeFile.indexOf(MAIN_SOURCE_MARKER);
        if (marker < 0) {
            return false;
        }
        String moduleDir = relativeFile.substring(0, marker);
        if (!moduleDir.startsWith(MODULES_DIR + "/")) {
            return false;
        }
        String moduleName = moduleDir.substring(MODULES_DIR.length() + 1);
        // 必须恰好是一级模块目录（ruan-modules/<module>），不能是更深层子目录
        return !moduleName.isEmpty() && moduleName.indexOf('/') < 0;
    }

    /** 写入一个 abstract Base* 基类源文件（可选注解），用于合规基线与正向放行用例。 */
    private static void writeAbstractBase(Path root, String className, String annotations) throws IOException {
        String source = "package com.ruanzh.base;\n\n"
                + (annotations == null || annotations.isBlank() ? "" : annotations + "\n")
                + "public abstract class " + className + " {\n}\n";
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/" + className + ".java", source);
    }

    /** 写入一个 Base* 接口源文件（interface），用于合规基线/正向放行用例。 */
    private static void writeInterfaceBase(Path root, String className) throws IOException {
        String source = "package com.ruanzh.base;\n\npublic interface " + className + " {\n}\n";
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/" + className + ".java", source);
    }

    /** 写入一个带 {@code @Configuration} 的具体 Base* 配置类（非抽象，应被装配注解规则报出）。 */
    private static void writeConfigBase(Path root, String className) throws IOException {
        String source = "package com.ruanzh.base;\n\n@Configuration\npublic class " + className + " {\n}\n";
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/" + className + ".java", source);
    }

    /** 写入存量 4 个 Base 类（与真实仓库一致：BaseEntity/BaseController 具体类、BaseService 接口、BaseServiceImpl 抽象基类）。 */
    private static void writeExistingBaseClasses(Path root) throws IOException {
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/BaseEntity.java",
                "package com.ruanzh.base;\n\n@Data\npublic class BaseEntity {\n}\n");
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/BaseController.java",
                "package com.ruanzh.base;\n\n@Slf4j\npublic class BaseController {\n}\n");
        writeInterfaceBase(root, "BaseService");
        writeAbstractBase(root, "BaseServiceImpl", "");
    }

    /** 写入一个无 Spring 装配注解的具体 Base* 基类（合法放行，可选注解）。 */
    private static void writeConcreteBase(Path root, String className, String annotations) throws IOException {
        String source = "package com.ruanzh.base;\n\n"
                + (annotations == null || annotations.isBlank() ? "" : annotations + "\n")
                + "public class " + className + " {\n}\n";
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/" + className + ".java", source);
    }

    /** 在临时目录写一个空壳 Java 源文件，用于合成目录扫描用例。 */
    private static void writeJava(Path root, String relativeFile) throws IOException {
        Path file = root.resolve(relativeFile);
        Files.createDirectories(file.getParent());
        String fileName = file.getFileName().toString();
        String className = fileName.endsWith(".java") ? fileName.substring(0, fileName.length() - ".java".length()) : fileName;
        Files.writeString(file, "package " + packageOf(relativeFile) + ";\npublic class " + className + " {}\n");
    }

    /** 写入指定路径的 Java 源文件（原文写入）。 */
    private static void writeSource(Path root, String relativeFile, String source) throws IOException {
        Path file = root.resolve(relativeFile);
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }

    /** 从 {@code .../src/main/java/<pkg>/<File>.java} 相对路径推导包名。 */
    private static String packageOf(String relativeFile) {
        int index = relativeFile.indexOf("/src/main/java/");
        String afterRoot = relativeFile.substring(index + "/src/main/java/".length());
        int slash = afterRoot.lastIndexOf('/');
        return slash < 0 ? "" : afterRoot.substring(0, slash).replace('/', '.');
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
     * 返回键为包名（如 {@code base.util}），值为该包下 Java 文件的仓库相对路径集合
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
