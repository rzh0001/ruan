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
 *     <li>{@code com.ruanzh.base}（不含子包）只按<b>职责语义</b>放行：{@code Base*} 命名且为抽象基类
 *     或接口、不含 Spring 装配注解（{@code @Configuration/@Component/@Service/@RestController}）、
 *     不是 {@code *Util/*Utils/*TypeHandler/*KeyGenerator} 的类（新增合法 Base* 抽象基类/接口自动放行）；
 *     存量豁免唯一来源 {@link #FROZEN_BASE_LEGACY}（仅豁免当前存量、不强制存在、不随新增扩张；
 *     阶段 1 迁移时只清空其中 3 个 UUID 历史债名，保留合法具体基类 BaseController/BaseEntity）；禁止新增其它类；</li>
 *     <li>{@code com.ruanzh.base} 下禁止任何子包（仅历史债冻结的 {@code base.util} 例外）；</li>
 *     <li>{@code com.ruanzh.base.util} 只允许历史债冻结清单（{@link #FROZEN_BASE_UTIL_LEGACY}，
 *     当前只有 {@code ExcelExportUtil}），禁止新增第二个文件；</li>
 *     <li>不存在嵌套 {@code util.util} / {@code base.*.util} 这类错位工具包：{@code base} 下不允许
 *     两级以上子包，{@code ...util.util...} 也不允许出现；</li>
 *     <li>工具包入口按「模块归属（{@code ruan-commons} / {@code ruan-modules/*}）+ 包层级」判，
 *     不硬枚举包名：{@code ruan-commons} 只允许平铺的 {@code com.ruanzh.util}（其它
 *     {@code com.ruanzh.X.util} 属公共包内错位工具包），{@code ruan-modules/*} 允许单层
 *     {@code com.ruanzh.X.util}（模块私有工具）；禁止 {@code com.ruanzh.util} 子包、{@code util.util}
 *     嵌套、{@code base.*.util} 与更深层级 util 包。</li>
 * </ol>
 *
 * <p>另有 2 条合成目录测试：{@code scanIgnoresExcludedDirsAndFindsPackageFiles} 验证排除目录
 * （{@code .agents/node_modules/target/.git}）不被计入；{@code guardRulesCatchViolations}
 * 用 {@code @TempDir} 构造违规与合法（新增 Base* 抽象基类/接口）结构，证明上面的断言并非恒真，
 * 每条规则都能真正拦下违规且不误伤合法 Base 类。</p>
 *
 * <p><b>历史债冻结清单与未来收紧路径</b>：{@code FROZEN_BASE_LEGACY} 中的
 * {@code BaseController} / {@code BaseEntity} 是合法的具体全模块基类（仅因不抽象而登记，并非
 * 历史债）；阶段 1 迁移 UUID 三件套（{@code UuidV7Generator} / {@code UuidBinaryTypeHandler} /
 * {@code UuidV7Config} → {@code com.ruanzh.orm}）时<b>只清空这 3 个 UUID 历史债名</b>，
 * <b>保留 {@code BaseController} / {@code BaseEntity}</b>（或把语义规则放宽为允许无装配注解的
 * 具体 {@code Base*} 类），不要清空整个集合；{@code FROZEN_BASE_UTIL_LEGACY} 含
 * {@code ExcelExportUtil}（→ {@code com.ruanzh.util}）。迁移完成后 {@code base} 只允许满足 Base*
 * 职责语义规则的抽象基类/接口（+ 保留的合法具体 Base* 类）、{@code base.util} 不允许任何文件
 * （包不存在）。冻结清单只豁免存量、不强制存在、不随新增扩张，也不做「必须存在」的反向断言。</p>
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
     * {@code com.ruanzh.base} 职责语义规则（绝不写死类名白名单）：只放行 {@code Base*} 命名且为
     * 抽象基类或接口、不含 Spring 装配注解、不是工具/TypeHandler/KeyGenerator 的类 —— 新增合法
     * {@code Base*} 抽象基类/接口自动放行。
     */
    private static final String BASE_CLASS_PREFIX = "Base";

    /** 工具/框架组件类名后缀：即使以 {@code Base*} 命名也禁止（工具类、TypeHandler、KeyGenerator）。 */
    private static final List<String> FORBIDDEN_BASE_CLASS_SUFFIXES = List.of(
            "Util", "Utils", "TypeHandler", "KeyGenerator");

    /** 禁止出现在 {@code com.ruanzh.base} 类上的 Spring 装配/组件注解（具体装配类不允许进 base）。 */
    private static final List<String> FORBIDDEN_BASE_ANNOTATIONS = List.of(
            "@Configuration", "@Component", "@Service", "@RestController", "@Controller", "@Repository");

    /**
     * 存量豁免清单：{@code com.ruanzh.base} 中当前不满足 Base* 抽象基类/接口职责语义规则、但属
     * 合法存量须放行的类。包含两类：
     * <ul>
     *     <li>{@code BaseController} / {@code BaseEntity}：<b>合法的具体全模块基类</b>（仅因不抽象
     *     而登记，并非历史债，长期保留）；</li>
     *     <li>{@code UuidV7Generator} / {@code UuidBinaryTypeHandler} / {@code UuidV7Config}：
     *     阶段 1 迁移到 {@code com.ruanzh.orm} 的 UUID v7 历史债。</li>
     * </ul>
     * <b>仅豁免当前存量、不强制存在、不随新增扩张</b>；<b>阶段 1 迁移完成后只清空这 3 个 UUID
     * 历史债名，保留 {@code BaseController} / {@code BaseEntity}</b>（或把语义规则放宽为允许无装配
     * 注解的具体 {@code Base*} 类），不要清空整个集合。清空历史债后
     * {@code com.ruanzh.base} 只允许满足 Base* 职责规则的抽象基类/接口与保留的合法具体基类。
     */
    private static final Set<String> FROZEN_BASE_LEGACY = Set.of(
            "BaseController", "BaseEntity",
            "UuidV7Generator", "UuidBinaryTypeHandler", "UuidV7Config");

    /**
     * 历史债冻结清单：{@code com.ruanzh.base.util} 中冻结不动的 1 个工具类（迁移目标
     * {@code com.ruanzh.util}）。仅作存量豁免、不做「必须存在」的反向断言；
     * <b>阶段 1 Excel 迁移完成后清空本组豁免</b>（改为 {@code Set.of()}），门禁自动收紧为
     * {@code base.util} 不允许任何文件（即 {@code base} 下不存在任何子包）。
     */
    private static final Set<String> FROZEN_BASE_UTIL_LEGACY = Set.of("ExcelExportUtil");

    /** 需要跳过的目录名（任意层级）：工具工作区副本、依赖目录、构建产物。 */
    private static final Set<String> EXCLUDED_DIRS = Set.of(".agents", "node_modules", "target", ".git");

    /** 公共根包名：{@code com.ruanzh}。 */
    private static final String ROOT_PACKAGE = "com.ruanzh";

    /** 公共模块目录名：其主源码下的 {@code com.ruanzh.*.util} 属公共包内错位工具包（仅平铺的 {@code com.ruanzh.util} 合法）。 */
    private static final String COMMONS_MODULE_DIR = "ruan-commons";

    /** 业务模块聚合目录名：{@code ruan-modules/<module>/src/main/java} 下的 {@code com.ruanzh.X.util} 为模块私有工具。 */
    private static final String MODULES_DIR = "ruan-modules";

    /** 模块主源码目录标记（用于从仓库相对路径判定文件归属哪类模块）。 */
    private static final String MAIN_SOURCE_MARKER = "/src/main/java/";

    @Test
    void basePackageOnlyAllowsBaseAbstractClassesOrInterfacesAndFrozenLegacy() throws IOException {
        Path root = locateRoot();
        Map<String, Set<String>> byPackage = scanMainPackages(root);
        Set<String> baseFiles = byPackage.getOrDefault(ROOT_PACKAGE + ".base", Set.of());

        // 校验时需要读源码判定「Base* 抽象基类/接口 / 没有装配注解 / 非工具类」责任规则
        Map<String, String> sources = new TreeMap<>();
        for (String file : baseFiles) {
            sources.put(file, Files.readString(root.resolve(file)));
        }
        Set<String> unexpected = findUnexpectedBaseClasses(root, baseFiles);
        assertTrue(unexpected.isEmpty(),
                "com.ruanzh.base 只允许 Base* 抽象基类/接口（无 @Configuration/@Component 等装配注解、"
                        + "非 *Util/*Utils/*TypeHandler/*KeyGenerator）" + " + 存量豁免清单 " + FROZEN_BASE_LEGACY
                        + "；违规文件: " + unexpected + "（判定依据见 findUnexpectedBaseClasses）");

        // 反向防呆：Base 类是各模块继承的基础契约，至少要存在 1 个合法类（防误删/误移后门禁空转）。
        // 判定不写死类名：满足 Base* 抽象基类/接口语义规则，或属冻结清单存量豁免。
        assertFalse(baseFiles.isEmpty(), "com.ruanzh.base 不应为空");
        long allowedBaseCount = baseFiles.stream()
                .filter(file -> FROZEN_BASE_LEGACY.contains(simpleName(file))
                        || isAllowedBaseRuleClass(simpleName(file), sources.get(file)))
                .count();
        assertTrue(allowedBaseCount > 0,
                "com.ruanzh.base 至少要有 1 个合法 Base 类（冻结清单存量豁免或 Base* 抽象基类/接口），实际文件: "
                        + baseFiles + "，源码判定: " + describeBaseClassVerdicts(sources));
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

        // 冻结清单只豁免存量、不做「必须存在」的反向断言：阶段 1 ExcelExportUtil 迁移完成后清空
        // FROZEN_BASE_UTIL_LEGACY（改为 Set.of()），本断言自动收紧为 base.util 不允许任何文件。
        Set<String> unexpected = findUnexpectedBaseUtilFiles(baseUtilFiles);
        assertTrue(unexpected.isEmpty(),
                "com.ruanzh.base.util 只允许历史债冻结清单 " + FROZEN_BASE_UTIL_LEGACY
                        + "（阶段 1 ExcelExportUtil 迁移到 com.ruanzh.util 后清空豁免），"
                        + "禁止新增第二个文件；违规文件: " + unexpected);
    }

    /**
     * 工具包入口约束（按「模块归属 + 包层级」结构判，不硬枚举公共根包名）：
     * <ul>
     *     <li>{@code ruan-commons} 下只允许平铺的公共入口 {@code com.ruanzh.util}，其它
     *     {@code com.ruanzh.X.util}（X 为该模块内任意包名，如 {@code orm.util} / {@code web.util}）
     *     属公共包内错位工具包；</li>
     *     <li>{@code ruan-modules/*} 下允许单层 {@code com.ruanzh.X.util}（模块私有工具，X 任意）；</li>
     *     <li>禁止 {@code com.ruanzh.util} 子包、{@code ...util.util...} 嵌套、{@code base.*.util}
     *     与 {@code com.ruanzh.X.Y.util} 更深层级工具包；历史债 {@code com.ruanzh.base.util} 由
     *     {@link #FROZEN_BASE_UTIL_LEGACY} 单独冻结。</li>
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
     * Base* 抽象基类/接口必须放行。用 {@link TempDir} 构造结构，断言各检测函数与
     * {@code scanMainPackages} 都能报出具体违规文件/包。
     */
    @Test
    void guardRulesCatchViolations(@TempDir Path tempRoot) throws IOException {
        // 合规基线：存量 4 个 Base 类（抽象基类/接口/具体类混合，与真实仓库一致）+ 历史债冻结清单
        // + base.util 的 ExcelExportUtil + 公共 util + 模块私有 util（结构判据：ruan-modules/* 单层 X.util 合法）
        writeExistingBaseClasses(tempRoot);
        writeFrozenBaseLegacy(tempRoot);
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/util/ExcelExportUtil.java");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/util/PageUtils.java");
        writeJava(tempRoot, "ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/util/ScheduleUtils.java");
        writeJava(tempRoot, "ruan-modules/ruan-module-system/src/main/java/com/ruanzh/sys/util/SysUtil.java");

        Map<String, Set<String>> clean = scanMainPackages(tempRoot);
        assertTrue(findUnexpectedBaseClasses(tempRoot, clean.get("com.ruanzh.base")).isEmpty(), "合规基线不应误报");
        assertTrue(findUnexpectedBaseSubPackages(clean.keySet()).isEmpty(), "合规基线不应误报");
        assertTrue(findUnexpectedBaseUtilFiles(clean.get("com.ruanzh.base.util")).isEmpty(), "合规基线不应误报");
        assertTrue(findIllegalUtilPackages(clean).isEmpty(), "合规基线不应误报");

        // 正向 1：新增第 5 个合法 Base* 抽象基类 / 接口（不写死 4 个类名，应自动放行）
        writeAbstractBase(tempRoot, "BaseAuditEntity", "@Getter");
        writeInterfaceBase(tempRoot, "BaseReportService");
        Map<String, Set<String>> positive = scanMainPackages(tempRoot);
        assertTrue(findUnexpectedBaseClasses(tempRoot, positive.get("com.ruanzh.base")).isEmpty(),
                "新增合法 Base* 抽象基类/接口应自动放行，实际误报: "
                        + findUnexpectedBaseClasses(tempRoot, positive.get("com.ruanzh.base")));

        // 负向：Base* 具体工具类、带 @Configuration 的 Base* 配置类、非抽象的 Base* 具体类都应被拦截
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseFooUtil.java");
        writeConfigBase(tempRoot, "BaseBarConfig");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/BaseConcrete.java");
        writeAbstractBase(tempRoot, "BaseBadUtil", ""); // 即使抽象，后缀 Util 也禁止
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
        Set<String> baseViolations = findUnexpectedBaseClasses(tempRoot, dirty.get("com.ruanzh.base"));
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseFooUtil.java") && v.contains("后缀")),
                "负向：BaseFooUtil（Base* 工具类，含禁止后缀 Util）必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBarConfig.java") && v.contains("装配/组件注解")),
                "负向：@Configuration 的 BaseBarConfig 必须按装配注解规则被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseConcrete.java") && v.contains("不是 abstract")),
                "负向：非抽象 BaseConcrete 必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBadUtil.java") && v.contains("后缀")),
                "负向：抽象但后缀 Util 的 BaseBadUtil 也必须被报出，实际: " + baseViolations);
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/ExtraHelper.java") && v.contains("非 Base*")),
                "违规 1 未拦截：base 中新增非 Base 类必须被报出，实际: " + baseViolations);
        assertTrue(findUnexpectedBaseSubPackages(dirty.keySet()).contains("com.ruanzh.base.foo"),
                "违规 2 未拦截：base 下新增子包必须被报出");
        assertTrue(findUnexpectedBaseUtilFiles(dirty.get("com.ruanzh.base.util")).stream()
                        .anyMatch(file -> file.endsWith("/base/util/AnotherUtil.java")),
                "违规 3 未拦截：base.util 中新增第二个文件必须被报出");
        Set<String> illegalUtils = findIllegalUtilPackages(dirty);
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

    /** 单独验证 @Configuration 的具体 Base* 类被装配注解规则拦截（与「非抽象」规则独立可证）。 */
    @Test
    void baseConfigClassWithSpringAnnotationIsRejected(@TempDir Path tempRoot) throws IOException {
        writeAbstractBase(tempRoot, "BaseEntity", "@Data");
        writeConfigBase(tempRoot, "BaseBarConfig");
        writeJava(tempRoot, "ruan-commons/src/main/java/com/ruanzh/base/util/ExcelExportUtil.java");

        Map<String, Set<String>> byPackage = scanMainPackages(tempRoot);
        Set<String> baseViolations = findUnexpectedBaseClasses(tempRoot, byPackage.get("com.ruanzh.base"));
        assertTrue(baseViolations.stream().anyMatch(v -> v.contains("/BaseBarConfig.java") && v.contains("装配/组件注解")),
                "@Configuration 的 BaseBarConfig 必须按装配注解规则被报出，实际: " + baseViolations);
        // 冻结清单里 UuidV7Config 本身带 @Configuration，仍按冻结清单纯放行（存量豁免）
        assertTrue(baseViolations.stream().noneMatch(v -> v.contains("UuidV7Config")),
                "冻结清单内的 UuidV7Config 不应被报出，实际: " + baseViolations);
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
     * 找到 {@code com.ruanzh.base} 中违反「Base* 职责语义规则 + 存量豁免清单」的违规文件（完整相对路径）。
     *
     * <p>放行条件（任一）：</p>
     * <ul>
     *     <li>存量豁免清单内（{@link #FROZEN_BASE_LEGACY}：合法具体基类 BaseController/BaseEntity
     *     与阶段 1 待迁移的 3 个 UUID 历史债名；仅豁免当前存量、不强制存在、不随新增扩张）；</li>
     *     <li>满足 {@code Base*} 职责语义规则：类名以 {@code Base} 开头、源码声明为
     *     {@code abstract class} 或 {@code interface}、不含 Spring 装配/组件注解
     *     （{@link #FORBIDDEN_BASE_ANNOTATIONS}）、类名不以工具/框架组件后缀结尾
     *     （{@link #FORBIDDEN_BASE_CLASS_SUFFIXES}）。</li>
     * </ul>
     */
    private static Set<String> findUnexpectedBaseClasses(Path root, Set<String> baseFiles) throws IOException {
        Set<String> unexpected = new TreeSet<>();
        for (String file : baseFiles) {
            String name = simpleName(file);
            if (FROZEN_BASE_LEGACY.contains(name)) {
                continue;
            }
            String source = Files.readString(root.resolve(file));
            if (!isAllowedBaseRuleClass(name, source)) {
                unexpected.add(file + "（" + classifyBaseClassViolation(name, source) + "）");
            }
        }
        return unexpected;
    }

    /** 判断类名 + 源码是否满足 {@code com.ruanzh.base} 的 Base* 职责语义规则（冻结清单由调用方处理）。 */
    private static boolean isAllowedBaseRuleClass(String className, String source) {
        return isBaseNamedClass(className)
                && isAbstractClassOrInterface(source)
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

    /** 判断源码声明的是 {@code abstract class} 或 {@code interface}（去掉注释与字符串后匹配声明关键字）。 */
    private static boolean isAbstractClassOrInterface(String source) {
        String code = stripJavaComments(source);
        // 去掉字符串字面量，避免字符串里出现 "abstract class" 误判
        code = code.replaceAll("\"(?:\\\\.|[^\"\\\\])*\"", "\"\"");
        // 抽象类：abstract ... class Name 或 interface Name（public/private 等修饰符可出现在 abstract 前后）
        // interface 需排除 @interface 注解声明（前面不得紧跟 @）
        return code.matches("(?s).*\\babstract\\s+(?:public\\s+|protected\\s+|static\\s+|final\\s+)*class\\b.*")
                || code.matches("(?s).*(?<!@)\\binterface\\s+[A-Za-z_$][\\w$]*.*");
    }

    /** 生成类违规原因（便于失败消息定位）。 */
    private static String classifyBaseClassViolation(String className, String source) {
        List<String> reasons = new ArrayList<>();
        if (!isBaseNamedClass(className)) {
            reasons.add("非 Base* 命名");
        }
        if (!isAbstractClassOrInterface(source)) {
            reasons.add("不是 abstract class 或 interface");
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
            if (FROZEN_BASE_LEGACY.contains(name)) {
                verdict = "允许(冻结豁免)";
            } else if (isAllowedBaseRuleClass(name, entry.getValue())) {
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
     * 找到全部工具包入口违规（按「模块归属 + 包层级结构」判定，不硬枚举公共根包名）：
     * <ul>
     *     <li>来源 {@code ruan-commons} 的 {@code com.ruanzh.*.util}（除平铺 {@code com.ruanzh.util} 与冻结
     *     {@code com.ruanzh.base.util}）→ 公共包内错位工具包（公共工具唯一入口只能平铺放 {@code com.ruanzh.util}）；</li>
     *     <li>来源 {@code ruan-modules/*} 的 {@code com.ruanzh.X.util}（X 为任意单层包名）→ 模块私有工具，合法；</li>
     *     <li>任何 {@code com.ruanzh.util.*} 子包、{@code ...util.util...} 嵌套、{@code com.ruanzh.{module}.{sub}.util}
     *     等更深层 util，以及 {@code base} 下的 {@code base.*.util} → 违规。</li>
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
            // 唯一例外：历史债 com.ruanzh.base.util（由 FROZEN_BASE_UTIL_LEGACY 冻结，阶段 1 迁移后清空）
            boolean frozenBaseUtil = segments.length == 2 && "base".equals(segments[0]) && "util".equals(segments[1]);
            // 工具包合法形态只有两种：com.ruanzh.util（1 段）或 com.ruanzh.X.util（2 段）
            int depth = segments.length - 1;
            if (depth == 0) {
                continue; // com.ruanzh.util 合法（公共平铺入口）
            }
            if (depth == 1) {
                if (frozenBaseUtil) {
                    continue;
                }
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

    /** 写入 3 个历史债冻结的 UUID 类（UuidV7Config 带 @Configuration，按冻结豁免放行）。 */
    private static void writeFrozenBaseLegacy(Path root) throws IOException {
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/UuidV7Generator.java",
                "package com.ruanzh.base;\n\npublic class UuidV7Generator {\n}\n");
        writeSource(root, "ruan-commons/src/main/java/com/ruanzh/base/UuidBinaryTypeHandler.java",
                "package com.ruanzh.base;\n\npublic class UuidBinaryTypeHandler {\n}\n");
        writeConfigBase(root, "UuidV7Config");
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
