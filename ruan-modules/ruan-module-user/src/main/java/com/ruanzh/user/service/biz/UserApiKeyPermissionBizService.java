package com.ruanzh.user.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.user.entity.vo.UserApiKeyPermissionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.sys.entity.table.SysPermissionTableDef.SYS_PERMISSION;
import static com.ruanzh.sys.entity.table.SysRolePermissionTableDef.SYS_ROLE_PERMISSION;
import static com.ruanzh.sys.entity.table.SysRoleTableDef.SYS_ROLE;

/**
 * API Key 「账户实际可达接口权限码」聚合与写入校验（方案 E v1.0 §3.2）。
 *
 * <p><b>不写死固定字面量名单</b>：系统域集合由 {@link ApiKeyEndpointRegistry#usedPermissionCodes()}
 * （运行期所有 {@code @RequirePermission} 注解实际使用的码）派生并与
 * {@link PermissionLoadService#loadUserPermissions(UUID)} 及
 * {@code sys_permission(permission_type=3 AND status=1)} 取交集；项目域集合由权限系统域常量
 * {@link PmPermissionCodes#PROJECT_CODES} 与账户在全部有效项目的角色权限并集、
 * {@code sys_permission(permission_type=3 AND status=1)} 取交集。中文名/描述/分组均来自
 * {@code sys_permission}。</p>
 *
 * <p><b>跨项目并集上限</b>：项目域码按账户所有有效项目角色权限并集展示，实际调用仍受目标项目角色权限
 * 与数据权限约束；超管只展示具体码、不展示 {@code *}，且写入校验同样受可达集合约束。</p>
 *
 * <p>实时查库不缓存，避免角色/权限变更后旧可达集合继续放行提权。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class UserApiKeyPermissionBizService {

    /** 系统域标识。 */
    public static final String DOMAIN_SYSTEM = "system";
    /** 项目域标识。 */
    public static final String DOMAIN_PROJECT = "project";

    private final ApiKeyEndpointRegistry endpointRegistry;
    private final PermissionLoadService permissionLoadService;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final PmProjectMapper pmProjectMapper;
    private final PmProjectMemberMapper pmProjectMemberMapper;

    /**
     * 查询当前账户实际持有且 API Key 可达的接口权限码列表（含中文元数据）。
     *
     * @param accountId sys_account.id
     * @return 按 domain / module / code 稳定排序的不可重复列表
     */
    public List<UserApiKeyPermissionVO> reachablePermissions(UUID accountId) {
        if (accountId == null) {
            return List.of();
        }
        Map<String, SysPermission> activePermissions = activeInterfacePermissions();
        boolean superAdmin = isSuperAdmin(accountId);
        Set<String> accountPermissions = superAdmin ? Set.of() : permissionLoadService.loadUserPermissions(accountId);

        Set<String> systemCodes = new LinkedHashSet<>();
        for (String code : endpointRegistry.usedPermissionCodes()) {
            if (activePermissions.containsKey(code) && (superAdmin || contains(accountPermissions, code))) {
                systemCodes.add(code);
            }
        }
        Set<String> projectCodes = new LinkedHashSet<>();
        Set<String> grantedProjectCodes = superAdmin ? null : grantedProjectCodes(accountId);
        for (String code : PmPermissionCodes.PROJECT_CODES) {
            if (activePermissions.containsKey(code)
                    && (superAdmin || contains(grantedProjectCodes, code))) {
                projectCodes.add(code);
            }
        }

        List<UserApiKeyPermissionVO> result = new ArrayList<>(systemCodes.size() + projectCodes.size());
        for (String code : systemCodes) {
            result.add(toVo(code, DOMAIN_SYSTEM, activePermissions.get(code)));
        }
        for (String code : projectCodes) {
            result.add(toVo(code, DOMAIN_PROJECT, activePermissions.get(code)));
        }
        result.sort(Comparator.comparing((UserApiKeyPermissionVO vo) -> DOMAIN_SYSTEM.equals(vo.domain()) ? 0 : 1)
                .thenComparing(UserApiKeyPermissionVO::module)
                .thenComparing(UserApiKeyPermissionVO::code));
        return result;
    }

    /** 账户实际可达码集合（写入校验的唯一权威）。 */
    public Set<String> reachableCodes(UUID accountId) {
        Set<String> codes = new LinkedHashSet<>();
        for (UserApiKeyPermissionVO option : reachablePermissions(accountId)) {
            codes.add(option.code());
        }
        return codes;
    }

    /**
     * 写入校验：{@code allowedPermissionCodes ⊆ 账户实际可达码}（超管同样校验，禁止 {@code *}、
     * 旧 5 组粗码、菜单码、未持有码）；空集合法（表示不允许任何接口）。
     *
     * @throws ApiKeyAuthException 403：包含超出账户实际可达范围的权限码
     */
    public void validateAllowedPermissionCodes(UUID accountId, List<String> requested) {
        if (requested == null || requested.isEmpty()) {
            return;
        }
        Set<String> reachable = reachableCodes(accountId);
        List<String> illegal = new ArrayList<>();
        for (String code : requested) {
            String trimmed = code == null ? "" : code.trim();
            if (!reachable.contains(trimmed)) {
                illegal.add(trimmed.isEmpty() ? "<空>" : trimmed);
            }
        }
        if (!illegal.isEmpty()) {
            throw ApiKeyAuthException.forbidden(
                    "不允许写入超出账户实际可达范围的接口权限码: " + String.join("、", illegal));
        }
    }

    /** 是否超管：优先请求级快照，无快照按角色编码 {@code admin} 判定（与 PermissionLoadServiceImpl 同口径）。 */
    private boolean isSuperAdmin(UUID accountId) {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot != null && snapshot.loggedIn() && snapshot.loginAccount() != null
                && accountId.equals(snapshot.loginAccount().getId())) {
            return Boolean.TRUE.equals(snapshot.loginAccount().getSuperAdmin());
        }
        return permissionLoadService.loadUserRoles(accountId).contains("admin");
    }

    /** 查询启用的接口权限（permission_type=3 AND status=1），同时过滤纯菜单码。 */
    private Map<String, SysPermission> activeInterfacePermissions() {
        if (sysPermissionMapper == null) {
            return Map.of();
        }
        List<SysPermission> permissions = sysPermissionMapper.selectListByQuery(QueryWrapper.create()
                .where(SYS_PERMISSION.PERMISSION_TYPE.eq(3))
                .and(SYS_PERMISSION.STATUS.eq(1)));
        Map<String, SysPermission> byCode = new HashMap<>();
        if (permissions != null) {
            for (SysPermission permission : permissions) {
                if (permission != null && permission.getPermissionCode() != null
                        && !permission.getPermissionCode().isBlank()) {
                    byCode.put(permission.getPermissionCode().trim(), permission);
                }
            }
        }
        return byCode;
    }

    /**
     * 账户在全部有效项目的角色权限并集（批量查询，无 N+1；等价于逐项目
     * {@code ProjectPermissionService.permissionsOf} 并集去重）：
     * 有效成员 → 有效项目 → 有效项目角色（scope=project & status=1）→ 启用权限码。
     */
    private Set<String> grantedProjectCodes(UUID accountId) {
        if (pmProjectMemberMapper == null || pmProjectMapper == null) {
            return Set.of();
        }
        List<PmProjectMember> members = pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(accountId)));
        if (members == null || members.isEmpty()) {
            return Set.of();
        }
        Set<UUID> projectIds = new LinkedHashSet<>();
        Set<UUID> roleIds = new LinkedHashSet<>();
        for (PmProjectMember member : members) {
            if (member != null) {
                if (member.getProjectId() != null) {
                    projectIds.add(member.getProjectId());
                }
                if (member.getRoleId() != null) {
                    roleIds.add(member.getRoleId());
                }
            }
        }
        if (projectIds.isEmpty() || roleIds.isEmpty()) {
            return Set.of();
        }
        // 有效项目（逻辑删自动过滤）
        List<com.ruanzh.pm.entity.PmProject> liveProjects = pmProjectMapper.selectListByQuery(QueryWrapper.create()
                .select(PM_PROJECT.ID)
                .where(PM_PROJECT.ID.in(projectIds)));
        Set<UUID> liveProjectIds = new LinkedHashSet<>();
        if (liveProjects != null) {
            for (com.ruanzh.pm.entity.PmProject project : liveProjects) {
                if (project != null && project.getId() != null) {
                    liveProjectIds.add(project.getId());
                }
            }
        }
        Set<UUID> effectiveRoleIds = new LinkedHashSet<>();
        if (sysRoleMapper != null) {
            List<SysRole> roles = sysRoleMapper.selectListByQuery(QueryWrapper.create()
                    .select(SYS_ROLE.ID)
                    .where(SYS_ROLE.ID.in(roleIds))
                    .and(SYS_ROLE.SCOPE.eq(PermissionConstants.RoleScope.PROJECT))
                    .and(SYS_ROLE.STATUS.eq(1)));
            if (roles != null) {
                for (SysRole role : roles) {
                    if (role != null && role.getId() != null) {
                        effectiveRoleIds.add(role.getId());
                    }
                }
            }
        }
        if (liveProjectIds.isEmpty() || effectiveRoleIds.isEmpty() || sysRolePermissionMapper == null
                || sysPermissionMapper == null) {
            return Set.of();
        }
        // 仅保留属于有效项目的成员角色（避免成员角色来自其它已删项目）
        Set<UUID> validRoleIds = new LinkedHashSet<>();
        for (PmProjectMember member : members) {
            if (member != null && liveProjectIds.contains(member.getProjectId())
                    && effectiveRoleIds.contains(member.getRoleId())) {
                validRoleIds.add(member.getRoleId());
            }
        }
        if (validRoleIds.isEmpty()) {
            return Set.of();
        }
        List<SysRolePermission> rolePermissions = sysRolePermissionMapper.selectListByQuery(QueryWrapper.create()
                .where(SYS_ROLE_PERMISSION.ROLE_ID.in(validRoleIds)));
        Set<UUID> permissionIds = new LinkedHashSet<>();
        if (rolePermissions != null) {
            for (SysRolePermission rp : rolePermissions) {
                if (rp != null && rp.getPermissionId() != null) {
                    permissionIds.add(rp.getPermissionId());
                }
            }
        }
        if (permissionIds.isEmpty()) {
            return Set.of();
        }
        List<SysPermission> permissions = sysPermissionMapper.selectListByQuery(QueryWrapper.create()
                .select(SYS_PERMISSION.PERMISSION_CODE)
                .where(SYS_PERMISSION.ID.in(permissionIds))
                .and(SYS_PERMISSION.STATUS.eq(1)));
        Set<String> codes = new LinkedHashSet<>();
        if (permissions != null) {
            for (SysPermission permission : permissions) {
                if (permission != null && permission.getPermissionCode() != null
                        && !permission.getPermissionCode().isBlank()) {
                    codes.add(permission.getPermissionCode().trim());
                }
            }
        }
        return codes;
    }

    private static UserApiKeyPermissionVO toVo(String code, String domain, SysPermission permission) {
        String name = permission == null || permission.getPermissionName() == null
                ? code : permission.getPermissionName();
        String description = permission == null || permission.getDescription() == null
                ? "" : permission.getDescription();
        int separator = code.indexOf(':');
        String module = separator > 0 ? code.substring(0, separator) : code;
        return new UserApiKeyPermissionVO(code, name, description, domain, module);
    }

    private static boolean contains(Set<String> codes, String code) {
        return codes != null && codes.contains(code);
    }
}
