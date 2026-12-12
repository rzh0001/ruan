package com.ruanzh.sys.service.biz;

import com.ruanzh.common.DeptScopeOption;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysAccountDept;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.SysAccountDeptService;
import com.ruanzh.sys.service.SysDataPermissionService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.sys.service.SysRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 数据权限合并服务测试（方案B）。
 *
 * <p>覆盖两条主线：</p>
 * <ol>
 *     <li>纯函数 {@link DataScopeMergeService#mergeEffectiveScope} 的全部边界
 *         （超管、ALL、高能级突破、双 null 失败关闭为 SELF_ONLY、CUSTOM）；</li>
 *     <li>初始部门解析、可用部门组装、切部门重算与会话写回的行为。</li>
 * </ol>
 */
@ExtendWith(MockitoExtension.class)
class DataScopeMergeServiceTest {

    @Mock
    private SysAccountDeptService accountDeptService;
    @Mock
    private SysRoleService roleService;
    @Mock
    private SysDeptService deptService;
    @Mock
    private SysPositionService positionService;
    @Mock
    private SysDataPermissionService dataPermissionService;
    @Mock
    private AccountMapper accountMapper;

    private DataScopeMergeService service;

    @BeforeEach
    void setUp() {
        service = new DataScopeMergeService(
                accountDeptService, roleService, deptService,
                positionService, dataPermissionService, accountMapper);
    }

    // ============ 纯合并规则 ============

    @Test
    void merge_superAdmin_alwaysAll() {
        assertEquals(DataScopeConstants.ALL,
                DataScopeMergeService.mergeEffectiveScope(true, DataScopeConstants.SELF_ONLY, DataScopeConstants.CUSTOM));
    }

    @Test
    void merge_roleAll_breaksDeptLimit() {
        // 高能级角色（ALL）突破本部门框定
        assertEquals(DataScopeConstants.ALL,
                DataScopeMergeService.mergeEffectiveScope(false, DataScopeConstants.ALL, DataScopeConstants.DEPT_ONLY));
    }

    @Test
    void merge_deptAll_wins() {
        assertEquals(DataScopeConstants.ALL,
                DataScopeMergeService.mergeEffectiveScope(false, DataScopeConstants.DEPT_ONLY, DataScopeConstants.ALL));
    }

    @Test
    void merge_roleIsUpperBound_deptCanOnlyNarrow() {
        // 数字越大越窄：角色能级是「最宽上限」，部门只能在角色允许范围内收紧。
        // role=DEPT_AND_CHILD(2) + dept=DEPT_ONLY(3) → 部门收紧为 3
        assertEquals(DataScopeConstants.DEPT_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false,
                        DataScopeConstants.DEPT_AND_CHILD, DataScopeConstants.DEPT_ONLY));
        // role=SELF_ONLY(4) + dept=DEPT_ONLY(3) → 部门不能放宽到角色之外，保持 4
        assertEquals(DataScopeConstants.SELF_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false,
                        DataScopeConstants.SELF_ONLY, DataScopeConstants.DEPT_ONLY));
    }

    @Test
    void merge_bothNull_failClosedToSelfOnly() {
        // 角色/部门双 null 不再兼容放行：null 按 SELF_ONLY 处理，失败关闭
        assertEquals(DataScopeConstants.SELF_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false, null, null));
    }

    @Test
    void collectDeptAndChildren_nullDept_returnsEmptyList() throws Exception {
        // 传入 null 部门ID时必须返回空列表，且不得查询部门表
        java.lang.reflect.Method method = DataScopeMergeService.class
                .getDeclaredMethod("collectDeptAndChildren", UUID.class);
        method.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<UUID> result = (List<UUID>) method.invoke(service, new Object[]{null});
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verifyNoInteractions(deptService);
    }

    @Test
    void merge_oneNull_takesTheOther() {
        assertEquals(DataScopeConstants.DEPT_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false, null, DataScopeConstants.DEPT_ONLY));
        assertEquals(DataScopeConstants.SELF_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false, DataScopeConstants.SELF_ONLY, null));
    }

    @Test
    void merge_customRole_upperBoundKeepsCustom() {
        // CUSTOM(5) 是角色能级上限，与数值档位合并时维持 CUSTOM；
        // 部门约束在 resolveManagedDeptIds 中以「授权集合 ∩ 当前部门」实现。
        assertEquals(DataScopeConstants.CUSTOM,
                DataScopeMergeService.mergeEffectiveScope(false, DataScopeConstants.CUSTOM, DataScopeConstants.DEPT_ONLY));
        assertEquals(DataScopeConstants.CUSTOM,
                DataScopeMergeService.mergeEffectiveScope(false, DataScopeConstants.CUSTOM, null));
    }

    @Test
    void merge_selfOnlyWinsOverCustom() {
        // SELF_ONLY 比 CUSTOM 更窄：CUSTOM 是显式集合可含他人数据，不能因 5>4 被放大
        assertEquals(DataScopeConstants.SELF_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false,
                        DataScopeConstants.SELF_ONLY, DataScopeConstants.CUSTOM));
        assertEquals(DataScopeConstants.SELF_ONLY,
                DataScopeMergeService.mergeEffectiveScope(false,
                        DataScopeConstants.CUSTOM, DataScopeConstants.SELF_ONLY));
        // ALL 仍可突破 SELF_ONLY
        assertEquals(DataScopeConstants.ALL,
                DataScopeMergeService.mergeEffectiveScope(false,
                        DataScopeConstants.SELF_ONLY, DataScopeConstants.ALL));
    }

    // ============ 初始部门解析 ============

    @Test
    void resolveInitialDeptId_prefersPrimary() {
        UUID accountId = UUID.randomUUID();
        UUID primaryDept = UUID.randomUUID();
        UUID otherDept = UUID.randomUUID();
        SysAccount account = SysAccount.builder().id(accountId).build();
        SysAccountDept other = SysAccountDept.builder().deptId(otherDept).isPrimary(0).build();
        SysAccountDept primary = SysAccountDept.builder().deptId(primaryDept).isPrimary(1).build();

        when(accountDeptService.listEnabledByAccount(accountId)).thenReturn(List.of(other, primary));

        assertEquals(primaryDept, service.resolveInitialDeptId(account));
    }

    @Test
    void resolveInitialDeptId_fallbackToAccountDept_whenNoRelation() {
        UUID accountId = UUID.randomUUID();
        UUID legacyDept = UUID.randomUUID();
        SysAccount account = SysAccount.builder().id(accountId).deptId(legacyDept).build();

        when(accountDeptService.listEnabledByAccount(accountId)).thenReturn(List.of());

        assertEquals(legacyDept, service.resolveInitialDeptId(account));
    }

    // ============ 可切换部门组装 ============

    @Test
    void buildAvailableDepts_marksCurrentAndPrimary() {
        UUID accountId = UUID.randomUUID();
        UUID deptA = UUID.randomUUID();
        UUID deptB = UUID.randomUUID();
        UUID posB = UUID.randomUUID();
        SysAccount account = SysAccount.builder().id(accountId).build();
        SysAccountDept relA = SysAccountDept.builder()
                .deptId(deptA).dataScope(DataScopeConstants.DEPT_ONLY).isPrimary(1).build();
        SysAccountDept relB = SysAccountDept.builder()
                .deptId(deptB).positionId(posB).dataScope(null).isPrimary(0).build();

        when(accountDeptService.listEnabledByAccount(accountId)).thenReturn(List.of(relA, relB));
        when(deptService.getById(deptA)).thenReturn(SysDept.builder().deptName("A").build());
        when(deptService.getById(deptB)).thenReturn(SysDept.builder().deptName("B").build());
        when(positionService.getById(posB)).thenReturn(
                SysPosition.builder().positionName("经理").dataScope(DataScopeConstants.DEPT_AND_CHILD).build());

        List<DeptScopeOption> options = service.buildAvailableDepts(account, deptB);

        assertEquals(2, options.size());
        DeptScopeOption optA = options.stream().filter(o -> deptA.equals(o.getDeptId())).findFirst().orElseThrow();
        DeptScopeOption optB = options.stream().filter(o -> deptB.equals(o.getDeptId())).findFirst().orElseThrow();
        assertTrue(optA.getPrimary());
        assertFalse(optA.getCurrent());
        assertEquals(DataScopeConstants.DEPT_ONLY, optA.getDataScope());
        assertTrue(optB.getCurrent());
        assertFalse(optB.getPrimary());
        // relB 无自身 scope，继承其职位 scope
        assertEquals(DataScopeConstants.DEPT_AND_CHILD, optB.getDataScope());
        assertEquals("经理", optB.getPositionName());
    }

    // ============ 切部门重算 ============

    @Test
    void applyDeptScope_writesBackContextAndManagedDepts() {
        UUID userId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();
        UUID positionId = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(false);

        SysAccountDept rel = SysAccountDept.builder()
                .deptId(deptId).positionId(positionId)
                .dataScope(DataScopeConstants.DEPT_ONLY).build();
        when(accountDeptService.getByAccountAndDept(userId, deptId)).thenReturn(rel);
        // 角色能级 SELF_ONLY(4) 比部门 DEPT_ONLY(3) 窄：部门不能把自己放宽到 DEPT_ONLY，
        // 合并后仍为 SELF_ONLY(4)
        when(roleService.getUserDataScope(userId)).thenReturn(DataScopeConstants.SELF_ONLY);
        when(positionService.getById(positionId)).thenReturn(
                SysPosition.builder().positionName("主管").build());
        when(deptService.getById(deptId)).thenReturn(SysDept.builder().deptName("研发部").build());

        service.applyDeptScope(loginAccount, deptId);

        assertEquals(DataScopeConstants.SELF_ONLY, loginAccount.getDataScope());
        assertEquals(DataScopeConstants.SELF_ONLY, loginAccount.getEffectiveDataScope());
        assertEquals(DataScopeConstants.SELF_ONLY, loginAccount.getRoleDataScope());
        assertEquals(deptId, loginAccount.getCurrentDeptId());
        assertEquals(deptId, loginAccount.getDeptId());
        assertEquals("研发部", loginAccount.getDeptName());
        assertEquals(positionId, loginAccount.getPositionId());
        // SELF_ONLY：方言按 created_by 注入，无需部门集合
        assertTrue(loginAccount.getManagedDeptIds().isEmpty());
        verify(roleService).getUserDataScope(userId);
    }

    @Test
    void applyDeptScope_customIntersectsWithCurrentDept() {
        // CUSTOM 授权集合必须与当前会话部门（含后代）取交集，切部门才真正改变可见范围
        UUID userId = UUID.randomUUID();
        UUID anchorDept = UUID.randomUUID();
        UUID otherDept = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(false);

        SysAccountDept rel = SysAccountDept.builder()
                .deptId(anchorDept).dataScope(DataScopeConstants.CUSTOM).build();
        when(accountDeptService.getByAccountAndDept(userId, anchorDept)).thenReturn(rel);
        when(roleService.getUserDataScope(userId)).thenReturn(DataScopeConstants.CUSTOM);
        when(dataPermissionService.getAccessibleDataIds(userId, "dept"))
                .thenReturn(List.of(anchorDept, otherDept));
        // deptPath 为空 → collectDeptAndChildren 直接返回锚点自身，无需 mock mapper
        when(deptService.getById(anchorDept)).thenReturn(SysDept.builder().deptName("研发部").build());

        service.applyDeptScope(loginAccount, anchorDept);

        assertEquals(DataScopeConstants.CUSTOM, loginAccount.getEffectiveDataScope());
        assertEquals(List.of(anchorDept), loginAccount.getManagedDeptIds());
        assertEquals(anchorDept, loginAccount.getCurrentDeptId());
    }

    @Test
    void applyDeptScope_customCannotExceedRoleUpperBound() {
        // role=DEPT_ONLY(3) 是上限，即便部门配置 CUSTOM 且授权到其它部门，也只能看到锚点部门
        UUID userId = UUID.randomUUID();
        UUID anchorDept = UUID.randomUUID();
        UUID otherDept = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(false);

        SysAccountDept rel = SysAccountDept.builder()
                .deptId(anchorDept).dataScope(DataScopeConstants.CUSTOM).build();
        when(accountDeptService.getByAccountAndDept(userId, anchorDept)).thenReturn(rel);
        when(roleService.getUserDataScope(userId)).thenReturn(DataScopeConstants.DEPT_ONLY);
        when(dataPermissionService.getAccessibleDataIds(userId, "dept"))
                .thenReturn(List.of(anchorDept, otherDept));
        when(deptService.getById(anchorDept)).thenReturn(SysDept.builder().deptName("研发部").build());

        service.applyDeptScope(loginAccount, anchorDept);

        assertEquals(DataScopeConstants.CUSTOM, loginAccount.getEffectiveDataScope());
        assertEquals(List.of(anchorDept), loginAccount.getManagedDeptIds());
    }

    @Test
    void applyDeptScope_selfOnlyRoleCannotBeWidenedByCustomDept() {
        // role=SELF_ONLY(4) + dept=CUSTOM(5)：必须收敛为 SELF_ONLY，不加载 CUSTOM 部门集合
        UUID userId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(false);

        SysAccountDept rel = SysAccountDept.builder()
                .deptId(deptId).dataScope(DataScopeConstants.CUSTOM).build();
        when(accountDeptService.getByAccountAndDept(userId, deptId)).thenReturn(rel);
        when(roleService.getUserDataScope(userId)).thenReturn(DataScopeConstants.SELF_ONLY);

        service.applyDeptScope(loginAccount, deptId);

        assertEquals(DataScopeConstants.SELF_ONLY, loginAccount.getEffectiveDataScope());
        assertTrue(loginAccount.getManagedDeptIds().isEmpty());
        verifyNoInteractions(dataPermissionService);
    }

    @Test
    void applyDeptScope_customCannotExceedDeptUpperBound() {
        // role=CUSTOM 但部门配置 DEPT_ONLY：CUSTOM 授权不得越过当前部门锚点
        UUID userId = UUID.randomUUID();
        UUID anchorDept = UUID.randomUUID();
        UUID otherDept = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(false);

        SysAccountDept rel = SysAccountDept.builder()
                .deptId(anchorDept).dataScope(DataScopeConstants.DEPT_ONLY).build();
        when(accountDeptService.getByAccountAndDept(userId, anchorDept)).thenReturn(rel);
        when(roleService.getUserDataScope(userId)).thenReturn(DataScopeConstants.CUSTOM);
        when(dataPermissionService.getAccessibleDataIds(userId, "dept"))
                .thenReturn(List.of(anchorDept, otherDept));
        when(deptService.getById(anchorDept)).thenReturn(SysDept.builder().deptName("研发部").build());

        service.applyDeptScope(loginAccount, anchorDept);

        assertEquals(DataScopeConstants.CUSTOM, loginAccount.getEffectiveDataScope());
        assertEquals(List.of(anchorDept), loginAccount.getManagedDeptIds());
    }

    @Test
    void applyDeptScope_customWithoutGrant_failsClosed() {
        UUID userId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(false);

        SysAccountDept rel = SysAccountDept.builder()
                .deptId(deptId).dataScope(DataScopeConstants.CUSTOM).build();
        when(accountDeptService.getByAccountAndDept(userId, deptId)).thenReturn(rel);
        when(roleService.getUserDataScope(userId)).thenReturn(DataScopeConstants.CUSTOM);
        when(dataPermissionService.getAccessibleDataIds(userId, "dept")).thenReturn(List.of());

        service.applyDeptScope(loginAccount, deptId);

        assertEquals(DataScopeConstants.CUSTOM, loginAccount.getEffectiveDataScope());
        // 无授权时注入失败关闭哨兵，查询为空
        assertEquals(List.of(UUID.fromString("00000000-0000-0000-0000-000000000005")),
                loginAccount.getManagedDeptIds());
    }

    @Test
    void applyDeptScope_superAdmin_allowsAll() {
        UUID userId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(userId);
        loginAccount.setSuperAdmin(true);

        when(accountDeptService.getByAccountAndDept(userId, deptId)).thenReturn(null);
        when(accountMapper.selectOneById(userId)).thenReturn(
                SysAccount.builder().id(userId).deptId(deptId).build());

        service.applyDeptScope(loginAccount, deptId);

        assertEquals(DataScopeConstants.ALL, loginAccount.getEffectiveDataScope());
        assertTrue(loginAccount.getManagedDeptIds().isEmpty());
    }
}
