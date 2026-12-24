package com.ruanzh.sys.constant;

import java.util.Set;

/**
 * 权限码作用域判定（{@code sys_role.scope} 与权限码域一一对应）。
 *
 * <p>系统域与项目域两个正交权限域共用同一套 {@code sys_role} / {@code sys_role_permission} /
 * {@code sys_permission}：</p>
 * <ul>
 *     <li><b>系统域</b>（{@code scope=system} 角色持有）：非 {@code pm:} 前缀的全部权限码 +
 *         PM 系统域码 {@code pm:module:access} / {@code pm:project:create} / {@code pm:project:manage}；</li>
 *     <li><b>项目域</b>（{@code scope=project} 角色持有）：其余 {@code pm:} 前缀权限码
 *         （task/standard/case/attachment/badcase/member/plan 与 {@code pm:project:update}）。</li>
 * </ul>
 *
 * <p>写 {@code sys_role_permission} 时按本类校验：系统角色只能绑系统域码、项目角色只能绑项目域码。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
public final class PermissionDomain {

    /** PM 模块权限码前缀。 */
    public static final String PM_PREFIX = "pm:";

    /** PM 系统域权限码（scope=system 角色持有，管全局动作）：模块准入 + 创建项目 + 全局管理。 */
    public static final Set<String> PM_SYSTEM_CODES =
            Set.of("pm:module:access", "pm:project:create", "pm:project:manage");

    private PermissionDomain() {
    }

    /**
     * 权限码是否为系统域码（非 {@code pm:} 前缀的全部权限码 + PM 系统域码）。
     *
     * @param permissionCode 权限码（可为 null）
     * @return true=系统域码
     */
    public static boolean isSystemCode(String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        String code = permissionCode.trim();
        if (!code.startsWith(PM_PREFIX)) {
            return true;
        }
        return PM_SYSTEM_CODES.contains(code);
    }

    /**
     * 权限码是否为项目域码（{@code pm:} 前缀且不在 PM 系统域码内）。
     *
     * @param permissionCode 权限码（可为 null）
     * @return true=项目域码
     */
    public static boolean isProjectCode(String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        String code = permissionCode.trim();
        return code.startsWith(PM_PREFIX) && !PM_SYSTEM_CODES.contains(code);
    }

    /**
     * 角色作用域是否允许绑定该权限码：{@code project} → 项目域码；其它（{@code system}/null）→ 系统域码。
     *
     * @param roleScope      角色作用域（{@code system} / {@code project}）
     * @param permissionCode 权限码
     * @return true=允许
     */
    public static boolean allows(String roleScope, String permissionCode) {
        if (PermissionConstants.RoleScope.PROJECT.equals(roleScope)) {
            return isProjectCode(permissionCode);
        }
        return isSystemCode(permissionCode);
    }
}
