package com.ruanzh.user.service.biz;

import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyEndpointRegistry;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProject;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 契约 3/8：账户实际可达接口权限码派生与写入校验（不写死固定字面量名单，超管可达码动态派生）：
 * <ul>
 *     <li>系统域集合由 {@code @RequirePermission} 注解实际使用的码派生，与
 *         {@code loadUserPermissions} 及 {@code sys_permission(type=3,status=1)} 取交集；</li>
 *     <li>项目域集合由账户所有有效项目的角色权限并集派生，中文名/描述/分组来自 {@code sys_permission}；</li>
 *     <li>超管展示具体码、不展示 {@code *}，写入校验同样受可达集合约束；</li>
 *     <li>禁止写入菜单码、`*`、旧 5 组粗码、未持有码；空集合法（fail-closed）。</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserApiKeyPermissionBizServiceTest {

    @Mock private ApiKeyEndpointRegistry endpointRegistry;
    @Mock private PermissionLoadService permissionLoadService;
    @Mock private SysPermissionMapper sysPermissionMapper;
    @Mock private SysRoleMapper sysRoleMapper;
    @Mock private SysRolePermissionMapper sysRolePermissionMapper;
    @Mock private PmProjectMapper pmProjectMapper;
    @Mock private PmProjectMemberMapper pmProjectMemberMapper;

    private UserApiKeyPermissionBizService service;
    private final UUID accountId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new UserApiKeyPermissionBizService(endpointRegistry, permissionLoadService,
                sysPermissionMapper, sysRoleMapper, sysRolePermissionMapper, pmProjectMapper, pmProjectMemberMapper);
        when(endpointRegistry.usedPermissionCodes()).thenReturn(
                Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.PROJECT_CREATE));
        when(sysPermissionMapper.selectListByQuery(any())).thenReturn(activePermissions());
    }

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    /** 模拟 sys_permission(permission_type=3 AND status=1)：含全部 PM 码 + 纯菜单码 + 停用码。 */
    private static List<SysPermission> activePermissions() {
        List<SysPermission> list = new java.util.ArrayList<>();
        for (String code : PmPermissionCodes.ALL_CODES) {
            list.add(new SysPermission().setPermissionCode(code)
                    .setPermissionName("名称-" + code)
                    .setDescription("描述-" + code)
                    .setPermissionType(3).setStatus(1));
        }
        // 纯菜单码（不在 sys_permission 接口权限表内，且其它模块码不得进入）
        list.add(new SysPermission().setPermissionCode("system:user:view")
                .setPermissionName("账户查看").setPermissionType(3).setStatus(1));
        return list;
    }

    private void bindNormalUser(String... codes) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(false);
        account.setPermissions(Set.of(codes));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        when(permissionLoadService.loadUserPermissions(accountId)).thenReturn(Set.of(codes));
        when(permissionLoadService.loadUserRoles(accountId)).thenReturn(List.of("user"));
    }

    private void bindSuperAdmin() {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(true);
        account.setPermissions(Set.of("*"));
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    @Test
    void reachablePermissions_superAdmin_returnsConcreteCodesOnly_noWildcard() {
        bindSuperAdmin();
        List<UserApiKeyPermissionVO> options = service.reachablePermissions(accountId);
        Set<String> codes = service.reachableCodes(accountId);

        assertEquals(35, codes.size(), "超管展示 35 个具体可达码（2 系统域 + 33 项目域，由注解+权限系统派生）");
        assertFalse(codes.contains("*"), "超管不展示 *");
        assertFalse(codes.contains(PmPermissionCodes.PROJECT_MANAGE),
                "pm:project:manage 未被 @RequirePermission 使用，不是 API Key 可达码");
        assertTrue(codes.containsAll(List.of(PmPermissionCodes.PLAN_READ,
                        PmPermissionCodes.TASK_STATE_READ, PmPermissionCodes.PROJECT_READ)),
                "V30 新增 3 个读码须在可达集合内");
        assertFalse(codes.contains("system:user:view"), "不得展示其它模块码");
        assertEquals(Set.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.PROJECT_CREATE),
                options.stream().filter(vo -> UserApiKeyPermissionBizService.DOMAIN_SYSTEM.equals(vo.domain()))
                        .map(UserApiKeyPermissionVO::code).collect(java.util.stream.Collectors.toSet()));
        for (UserApiKeyPermissionVO option : options) {
            assertEquals("名称-" + option.code(), option.name(), "中文名必须来自 sys_permission");
            assertEquals("描述-" + option.code(), option.description(), "中文描述必须来自 sys_permission");
            assertEquals("pm", option.module());
        }
    }

    @Test
    void reachablePermissions_normalUser_onlyAccountHeldCodes() {
        bindNormalUser(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_READ);
        List<UserApiKeyPermissionVO> options = service.reachablePermissions(accountId);
        Set<String> codes = service.reachableCodes(accountId);
        // 系统域：仅 pm:module:access（来自 loadUserPermissions ∩ @RequirePermission）；
        // 项目域：账户无任何项目成员记录 → 空集
        assertEquals(Set.of(PmPermissionCodes.MODULE_ACCESS), codes);
        assertEquals("名称-pm:module:access", options.get(0).name());
        assertEquals(UserApiKeyPermissionBizService.DOMAIN_SYSTEM, options.get(0).domain());
    }

    @Test
    void validateAllowedPermissionCodes_superAdminAndNormalUser_cannotEscalate() {
        bindSuperAdmin();
        // 超管同样只能写入 35 个可达码，不能写 *、菜单码、旧 5 组粗码、其它模块码、pm:project:manage
        assertThrows(ApiKeyAuthException.class, () -> service.validateAllowedPermissionCodes(accountId, List.of("*")));
        assertThrows(ApiKeyAuthException.class, () -> service.validateAllowedPermissionCodes(accountId,
                List.of(PmPermissionCodes.PROJECT_MANAGE)));
        assertThrows(ApiKeyAuthException.class, () -> service.validateAllowedPermissionCodes(accountId, List.of("system:user:view")));
        assertThrows(ApiKeyAuthException.class, () -> service.validateAllowedPermissionCodes(accountId,
                List.of("pm:read", "pm:write", "pm:admin", "pm:project", "file:upload")));
        assertThrows(ApiKeyAuthException.class,
                () -> service.validateAllowedPermissionCodes(accountId, List.of("sys:apikey:manage")));
        // 空集合法（fail-closed）
        service.validateAllowedPermissionCodes(accountId, List.of());
        service.validateAllowedPermissionCodes(accountId, null);
        // 合法可达码通过
        service.validateAllowedPermissionCodes(accountId,
                List.of(PmPermissionCodes.MODULE_ACCESS, PmPermissionCodes.TASK_READ,
                        PmPermissionCodes.PLAN_READ, PmPermissionCodes.TASK_STATE_READ, PmPermissionCodes.PROJECT_READ));

        bindNormalUser(PmPermissionCodes.MODULE_ACCESS);
        assertThrows(ApiKeyAuthException.class,
                () -> service.validateAllowedPermissionCodes(accountId, List.of(PmPermissionCodes.TASK_CREATE)),
                "普通用户不得写入未持有码");
        service.validateAllowedPermissionCodes(accountId, List.of(PmPermissionCodes.MODULE_ACCESS));
    }
}
