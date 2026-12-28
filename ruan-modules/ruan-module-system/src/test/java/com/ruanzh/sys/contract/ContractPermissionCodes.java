package com.ruanzh.sys.contract;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 契约权限码测试夹具：单一真相源 docs/permission-system-contract.md 第 3 节
 * 「完整权限码清单」的机器可读展开。测试只依赖 JDK + JUnit5，不引入新依赖。
 *
 * 契约原文标题曾写「共 90 个」，实为笔误；按第 3 节逐项展开为 96 个：
 *   system 10 个标准资源 × 6 = 60
 *   system  4 个关联资源 × 4 = 16
 *   job     2 个资源       × 6 = 12
 *   file    2 个资源       × 4 =  8
 *                              合计 96
 */
public final class ContractPermissionCodes {

    /** 契约第 1 节规定的三段式格式，资源允许连字符（如 pm:task-state:read），动作允许驼峰（如 logView）。 */
    public static final Pattern THREE_SEGMENT = Pattern.compile("^[a-z]+:[a-zA-Z-]+:[a-zA-Z]+$");

    /** 契约第 1 节：模块白名单。 */
    public static final Set<String> ALLOWED_MODULES =
            Set.of("system", "job", "file", "dev", "dashboard", "sys", "pm");

    /** 契约第 1 节：动作白名单。 */
    public static final Set<String> ALLOWED_ACTIONS =
            Set.of("view", "create", "update", "delete", "export", "count", "logView", "manage",
                    "access", "read", "comment", "edit", "verify", "upload", "invite", "approve", "remove");

    private static final String[] FULL = {"create", "update", "delete", "view", "export", "count"};
    private static final String[] CRUD = {"create", "update", "delete", "view"};

    /** 资源前缀 → 动作集合，顺序与契约第 3 节清单一致。 */
    private static final Map<String, String[]> GROUPS = new LinkedHashMap<>();

    static {
        // 2.1 system 标准资源（10 个，含 export/count）
        for (String resource : new String[]{"account", "role", "dept", "menu", "dict", "dictData",
                "config", "position", "permission", "loginLog"}) {
            GROUPS.put("system:" + resource, FULL);
        }
        // 2.2 system 关联表资源（4 个，无 export/count）
        for (String resource : new String[]{"rolePermission", "roleMenu", "accountRole", "dataPermission"}) {
            GROUPS.put("system:" + resource, CRUD);
        }
        // 2.4 job 模块（2 个，标准 9 接口 → 含 export/count）
        for (String resource : new String[]{"jobInfo", "jobLog"}) {
            GROUPS.put("job:" + resource, FULL);
        }
        // 2.5 file 模块（2 个，仅 CRUD）
        for (String resource : new String[]{"my", "config"}) {
            GROUPS.put("file:" + resource, CRUD);
        }
    }

    private ContractPermissionCodes() {
    }

    /** V5/V7 基线权限码：契约第 3 节逐项展开的 96 个码。 */
    public static List<String> base() {
        List<String> codes = new ArrayList<>(96);
        GROUPS.forEach((prefix, actions) -> {
            for (String action : actions) {
                codes.add(prefix + ":" + action);
            }
        });
        return codes;
    }

    /**
     * 当前有效扩展码：仅 V16 运行日志正文查看（job:jobLog:logView，仅 admin），不改写 V5 的 96 码基线。
     *
     * <p>V25 扩展码 sys:apikey:manage 已由 V26__retire_apikey_manage_permission.sql 退役
     * （API Key 生命周期改为用户自管，不再需要权限码），不再属于「当前有效」契约全集
     * （见 {@link #RETIRED}）。</p>
     */
    public static List<String> extension() {
        return List.of("job:jobLog:logView");
    }

    /** 应用管理权限码（system:app:*，6 个，仅 admin 授权）。 */
    public static List<String> app() {
        List<String> codes = new ArrayList<>(6);
        for (String action : FULL) {
            codes.add("system:app:" + action);
        }
        return codes;
    }

    /** PM 模块权限码（系统域 3 + 项目域 33 = 36 个，与 PmPermissionCodes 全集一致）。 */
    public static List<String> pm() {
        return List.of(
                "pm:module:access", "pm:project:create", "pm:project:manage",
                "pm:task:read", "pm:task:create", "pm:task:comment", "pm:task:edit", "pm:task:delete", "pm:task:verify",
                "pm:standard:read", "pm:standard:create", "pm:standard:update", "pm:standard:delete",
                "pm:case:read", "pm:case:create", "pm:case:update", "pm:case:delete",
                "pm:attachment:upload", "pm:attachment:read", "pm:attachment:delete",
                "pm:badcase:read", "pm:badcase:create", "pm:badcase:update", "pm:badcase:delete",
                "pm:member:read", "pm:member:invite", "pm:member:approve", "pm:member:update", "pm:member:remove",
                "pm:project:read", "pm:project:update", "pm:plan:read", "pm:plan:create", "pm:plan:update",
                "pm:plan:delete", "pm:task-state:read");
    }

    /** V26 已退役的权限码（V25 种子、V26 物理删除；有效全集不再包含它，仅留档/反向校验用）。 */
    public static List<String> retired() {
        return List.of("sys:apikey:manage");
    }

    /**
     * 当前有效契约全部权限码：基线 96 + jobLog 正文查看 1 + system:app 6 + PM 36 = 139 个。
     * sys:apikey:manage 已退役，不在有效全集。
     */
    public static List<String> all() {
        List<String> codes = new ArrayList<>(base());
        codes.addAll(extension());
        codes.addAll(app());
        codes.addAll(pm());
        return codes;
    }

    /** 历史上种子过的全部权限码：当前有效 139 + 已退役 1 = 140 个。 */
    public static List<String> allHistorical() {
        List<String> codes = new ArrayList<>(all());
        codes.addAll(retired());
        return codes;
    }

    /**
     * 从测试工作目录（Maven surefire 下为模块 basedir）向上定位多模块项目根目录。
     * 根目录标记：同时含有 pom.xml、ruan-modules/、ruan-starter/。
     */
    public static Path findProjectRoot() {
        Path dir = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        for (int i = 0; i < 10 && dir != null; i++) {
            if (Files.isRegularFile(dir.resolve("pom.xml"))
                    && Files.isDirectory(dir.resolve("ruan-modules"))
                    && Files.isDirectory(dir.resolve("ruan-starter"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("无法定位项目根目录；user.dir=" + System.getProperty("user.dir"));
    }
}
