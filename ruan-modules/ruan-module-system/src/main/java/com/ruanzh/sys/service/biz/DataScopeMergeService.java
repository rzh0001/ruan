package com.ruanzh.sys.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.DeptScopeOption;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysAccountDept;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.service.SysAccountDeptService;
import com.ruanzh.sys.service.SysDataPermissionService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.sys.service.SysRoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.sys.entity.table.SysDeptTableDef.SYS_DEPT;

/**
 * 数据权限合并服务（方案 B —— 「角色能级 + 部门上下文」模型）。
 *
 * <p>核心思想：一个账户可挂多个部门，每个部门有各自的数据范围（data_scope），
 * 但同一时刻会话只选中一个部门，查询只在「当前部门上下文」内展开，绝不跨部门
 * 合并查询。最终生效的数据范围由两路来源合并：</p>
 * <ul>
 *     <li><b>角色能级</b>{@code roleScope}：取自 {@code sys_role.data_scope} 的最小值
 *         （数字越小越宽）。超管/业管等高能级角色天然突破本部门框定。</li>
 *     <li><b>部门上下文</b>{@code deptScope}：当前选中部门上配置的 dataScope，
 *         优先级为 sys_account_dept.dataScope → 该部门职位 sys_position.dataScope。</li>
 * </ul>
 *
 * <p>合并规则：超管或任一方 ALL(1) 全放行；双方均空时失败关闭为 SELF_ONLY(4)（null 按 SELF_ONLY 处理）；
 * 任一方 SELF_ONLY(4) 时强制 SELF_ONLY（仅本人，避免部门配置放宽到他人数据）；
 * 其余数值档位取两路中更大（更窄）者——角色能级是「最宽上限」，部门只能在
 * 角色允许范围内继续收紧。CUSTOM(5) 是显式授权集合，不参与序数大小比较：
 * 仅当最终档位为 CUSTOM 时加载 sys_data_permission 的部门级授权集合，并同时
 * 与角色档位、部门档位各自推导出的部门集合取交集（无交集则失败关闭），从而
 * 保证两路来源都是 CUSTOM 的实际上限而非仅仅数值占位。</p>
 *
 * <p>合并结果写回 {@link LoginAccount} 的 {@code dataScope}（方言层直接消费）与
 * {@code managedDeptIds}，方言层无需任何改动即可支持会话级部门切换。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataScopeMergeService {

    private final SysAccountDeptService sysAccountDeptService;
    private final SysRoleService sysRoleService;
    private final SysDeptService sysDeptService;
    private final SysPositionService sysPositionService;
    private final SysDataPermissionService sysDataPermissionService;
    private final AccountMapper accountMapper;

    /** CUSTOM 数据权限中「部门维度」授权项的 dataType 约定值 */
    private static final String CUSTOM_DATA_TYPE_DEPT = "dept";

    /** 失败关闭哨兵：CUSTOM 无任何部门级授权时，注入永不存在的部门ID使查询为空 */
    private static final UUID CUSTOM_NO_ACCESS_SENTINEL =
            UUID.fromString("00000000-0000-0000-0000-000000000005");

    /**
     * 纯函数：合并角色能级与部门上下文，得到最终生效的数据范围档位。
     *
     * <p>抽成静态纯函数便于单元测试覆盖所有边界（超管、ALL、CUSTOM、空值）。</p>
     *
     * @param superAdmin 是否超级管理员
     * @param roleScope  角色能级（sys_role.data_scope 最小值，可空）
     * @param deptScope  部门/职位配置的数据范围（可空）
     * @return 最终生效的数据范围档位
     */
    public static Integer mergeEffectiveScope(boolean superAdmin, Integer roleScope, Integer deptScope) {
        // 超管：全量放行
        if (superAdmin) {
            return DataScopeConstants.ALL;
        }
        // 任一方为 ALL：高能级突破部门框定，全量放行
        if (Integer.valueOf(DataScopeConstants.ALL).equals(roleScope)
                || Integer.valueOf(DataScopeConstants.ALL).equals(deptScope)) {
            return DataScopeConstants.ALL;
        }
        // 双方均空：失败关闭，null 按 SELF_ONLY 处理，未配置数据范围绝不放行
        if (roleScope == null && deptScope == null) {
            return DataScopeConstants.SELF_ONLY;
        }
        if (roleScope == null) {
            return deptScope;
        }
        if (deptScope == null) {
            return roleScope;
        }
        // SELF_ONLY 是比任何部门集合都 narrower 的档位：CUSTOM 是显式授权集合，
        // 可能包含他人的数据，不能因为数字 5>4 就把 SELF_ONLY 放大成 CUSTOM。
        if (roleScope == DataScopeConstants.SELF_ONLY
                || deptScope == DataScopeConstants.SELF_ONLY) {
            return DataScopeConstants.SELF_ONLY;
        }
        // 角色能级是「最宽上限」，部门只能收紧：数字越大越窄，取更窄者。
        // 例：role=DEPT_AND_CHILD(2)、dept=DEPT_ONLY(3) → DEPT_ONLY(3)。
        // CUSTOM 的实际上限在 resolveManagedDeptIds 中按两个来源的集合交集实现。
        return Math.max(roleScope, deptScope);
    }

    /**
     * 解析账户登录后默认选中的部门：优先主部门（is_primary=1），
     * 无主部门标记时取第一个启用关联，存量无关联时回退 sys_account.dept_id。
     *
     * @param account 账户实体
     * @return 初始选中的部门ID（可空）
     */
    public UUID resolveInitialDeptId(SysAccount account) {
        if (account == null || account.getId() == null) {
            return null;
        }
        List<SysAccountDept> relations = sysAccountDeptService.listEnabledByAccount(account.getId());
        if (relations != null && !relations.isEmpty()) {
            for (SysAccountDept rel : relations) {
                if (Integer.valueOf(1).equals(rel.getIsPrimary()) && rel.getDeptId() != null) {
                    return rel.getDeptId();
                }
            }
            // 无主部门标记，取第一个有效关联
            for (SysAccountDept rel : relations) {
                if (rel.getDeptId() != null) {
                    return rel.getDeptId();
                }
            }
        }
        // 存量兼容：回退账户单部门字段
        return account.getDeptId();
    }

    /**
     * 构建当前账户可切换的部门列表。
     *
     * <p>优先读取 sys_account_dept 多部门关联；若无任何关联（存量数据），
     * 回退用 sys_account.dept_id/data_scope/position_id 造一个兼容选项。</p>
     *
     * @param account       账户实体（提供回退来源）
     * @param currentDeptId 当前会话选中的部门ID
     * @return 可切换部门选项列表
     */
    public List<DeptScopeOption> buildAvailableDepts(SysAccount account, UUID currentDeptId) {
        if (account == null || account.getId() == null) {
            return Collections.emptyList();
        }
        List<SysAccountDept> relations = sysAccountDeptService.listEnabledByAccount(account.getId());

        if (relations == null || relations.isEmpty()) {
            // 存量兼容：账户未迁移到多部门表时，用 sys_account 上的单部门信息造一个选项
            if (account.getDeptId() == null) {
                return Collections.emptyList();
            }
            DeptScopeOption option = new DeptScopeOption();
            option.setDeptId(account.getDeptId());
            option.setDeptName(deptNameOf(account.getDeptId()));
            option.setPositionId(account.getPositionId());
            option.setPositionName(positionNameOf(account.getPositionId()));
            option.setDataScope(account.getDataScope());
            option.setPrimary(true);
            option.setCurrent(account.getDeptId().equals(currentDeptId));
            log.debug("账户无多部门关联，回退单部门兼容选项: accountId={}, deptId={}",
                    account.getId(), account.getDeptId());
            return List.of(option);
        }

        List<DeptScopeOption> options = new ArrayList<>(relations.size());
        for (SysAccountDept rel : relations) {
            DeptScopeOption option = new DeptScopeOption();
            option.setDeptId(rel.getDeptId());
            option.setDeptName(deptNameOf(rel.getDeptId()));
            option.setPositionId(rel.getPositionId());
            option.setPositionName(positionNameOf(rel.getPositionId()));
            option.setDataScope(resolveDeptScope(rel));
            option.setPrimary(Integer.valueOf(1).equals(rel.getIsPrimary()));
            option.setCurrent(rel.getDeptId().equals(currentDeptId));
            options.add(option);
        }
        return options;
    }

    /**
     * 对指定部门重算数据权限，并把合并结果写回登录账户（会话级切换的核心）。
     *
     * @param loginAccount 登录账户（原地修改）
     * @param targetDeptId 目标部门ID（当前会话上下文锚点）
     */
    public void applyDeptScope(LoginAccount loginAccount, UUID targetDeptId) {
        if (loginAccount == null || loginAccount.getId() == null) {
            return;
        }
        UUID userId = loginAccount.getId();

        // 1. 部门上下文 scope：优先 sys_account_dept，再该部门职位；无关联则回退 sys_account
        SysAccountDept rel = sysAccountDeptService.getByAccountAndDept(userId, targetDeptId);
        Integer deptScope;
        UUID anchorDeptId = targetDeptId;
        UUID positionId;
        if (rel != null) {
            deptScope = resolveDeptScope(rel);
            positionId = rel.getPositionId();
        } else {
            // 存量兼容：目标部门未建关联时，回退账户自身配置
            SysAccount account = sysAccountServiceSafe(userId);
            deptScope = account == null ? null : account.getDataScope();
            positionId = account == null ? null : account.getPositionId();
            if (anchorDeptId == null && account != null) {
                anchorDeptId = account.getDeptId();
            }
        }

        // 2. 角色能级（sys_role.data_scope 最小值）
        Integer roleScope;
        try {
            roleScope = sysRoleService.getUserDataScope(userId);
        } catch (Exception e) {
            // 角色能级加载失败时不能放行：降级为最窄的「仅本人」，避免异常期间看见全部门数据。
            log.warn("加载角色能级失败，降级为仅本人: userId={}, err={}", userId, e.getMessage());
            roleScope = DataScopeConstants.SELF_ONLY;
        }
        loginAccount.setRoleDataScope(roleScope);

        // 3. 合并
        boolean superAdmin = Boolean.TRUE.equals(loginAccount.getSuperAdmin());
        Integer effectiveScope = mergeEffectiveScope(superAdmin, roleScope, deptScope);

        // 4. 以「当前选中部门」为锚点计算可见部门集合（绝不跨部门合并）
        List<UUID> managedDeptIds =
                resolveManagedDeptIds(userId, effectiveScope, roleScope, deptScope, anchorDeptId);

        // 5. 写回（方言层直接消费 dataScope + managedDeptIds）
        loginAccount.setDataScope(effectiveScope);
        loginAccount.setEffectiveDataScope(effectiveScope);
        loginAccount.setManagedDeptIds(managedDeptIds);
        loginAccount.setCurrentDeptId(anchorDeptId);
        loginAccount.setPositionId(positionId);
        loginAccount.setPositionName(positionNameOf(positionId));
        if (anchorDeptId != null) {
            loginAccount.setDeptId(anchorDeptId);
            loginAccount.setDeptName(deptNameOf(anchorDeptId));
        }

        log.info("会话数据权限已计算: userId={}, deptId={}, roleScope={}, deptScope={}, effective={}, managedDepts={}",
                userId, anchorDeptId, roleScope, deptScope, effectiveScope, managedDeptIds.size());
    }

    /**
     * 根据最终档位与当前部门锚点，计算可见部门ID集合。
     *
     * <p>CUSTOM 不是序数意义上的"最窄档位"，而是显式授权集合。因此当最终档位为
     * CUSTOM 时，除与当前会话部门（含后代）取交集外，还必须与角色能级、部门配置
     * 各自推导出的部门集合取交集——任一方是更窄的档位时，CUSTOM 不得越过该上限。</p>
     */
    private List<UUID> resolveManagedDeptIds(UUID userId, Integer effectiveScope,
                                             Integer roleScope, Integer deptScope, UUID anchorDeptId) {
        if (effectiveScope == null || effectiveScope == DataScopeConstants.ALL) {
            return Collections.emptyList();
        }
        if (effectiveScope == DataScopeConstants.SELF_ONLY) {
            // 仅本人：方言按 created_by 注入，无需部门集合
            return Collections.emptyList();
        }
        if (effectiveScope == DataScopeConstants.CUSTOM) {
            List<UUID> customDeptIds = sysDataPermissionService.getAccessibleDataIds(userId, CUSTOM_DATA_TYPE_DEPT);
            if (customDeptIds == null || customDeptIds.isEmpty()) {
                log.debug("CUSTOM 权限无部门级授权，失败关闭: userId={}", userId);
                return Collections.singletonList(CUSTOM_NO_ACCESS_SENTINEL);
            }
            // CUSTOM 叠加当前会话部门上下文：只保留当前部门及其子部门中已被
            // 显式授权的部门，避免切部门后可见范围不变（跨部门）。
            List<UUID> inContext = new ArrayList<>(customDeptIds);
            if (anchorDeptId != null) {
                Set<UUID> contextDepts = new HashSet<>(collectDeptAndChildren(anchorDeptId));
                inContext.removeIf(id -> !contextDepts.contains(id));
            }
            // 角色能级与部门配置是 CUSTOM 的实际上限：role=DEPT_ONLY 时不得授权到子部门，
            // dept=DEPT_ONLY 时同样收敛到锚点部门，避免把 SELF_ONLY/DEPT_ONLY 放大成 CUSTOM。
            inContext = intersectWithScope(inContext, roleScope, userId, anchorDeptId);
            inContext = intersectWithScope(inContext, deptScope, userId, anchorDeptId);
            if (inContext.isEmpty()) {
                log.debug("CUSTOM 授权与部门/角色上限无交集，失败关闭: userId={}, deptId={}", userId, anchorDeptId);
                return Collections.singletonList(CUSTOM_NO_ACCESS_SENTINEL);
            }
            return inContext;
        }
        // DEPT_AND_CHILD / DEPT_ONLY：以当前选中部门为锚点
        if (anchorDeptId == null) {
            return Collections.emptyList();
        }
        if (effectiveScope == DataScopeConstants.DEPT_AND_CHILD) {
            return collectDeptAndChildren(anchorDeptId);
        }
        if (effectiveScope == DataScopeConstants.DEPT_ONLY) {
            return Collections.singletonList(anchorDeptId);
        }
        return Collections.emptyList();
    }

    /**
     * 将 CUSTOM 授权集合按某一来源的档位再收紧一次。
     *
     * @return 收紧后的新列表；来源为 ALL/NULL/CUSTOM/SELF_ONLY 时不改变传入集合
     *         （SELF_ONLY 已在档位合并阶段处理）。
     */
    private List<UUID> intersectWithScope(List<UUID> base, Integer scope, UUID userId, UUID anchorDeptId) {
        if (base == null || base.isEmpty() || scope == null) {
            return base == null ? Collections.emptyList() : base;
        }
        if (scope == DataScopeConstants.DEPT_ONLY) {
            List<UUID> narrowed = new ArrayList<>(base);
            narrowed.removeIf(id -> !id.equals(anchorDeptId));
            return narrowed;
        }
        if (scope == DataScopeConstants.DEPT_AND_CHILD) {
            Set<UUID> allowed = new HashSet<>(collectDeptAndChildren(anchorDeptId));
            List<UUID> narrowed = new ArrayList<>(base);
            narrowed.removeIf(id -> !allowed.contains(id));
            return narrowed;
        }
        // ALL / CUSTOM / SELF_ONLY：不在这里二次收紧（SELF_ONLY 已由档位合并保证）
        return base;
    }

    /**
     * 收集指定部门及其所有下级部门的 ID（dept_path 前缀匹配）。
     */
    private List<UUID> collectDeptAndChildren(UUID deptId) {
        if (deptId == null) {
            return Collections.emptyList();
        }
        SysDept dept = sysDeptService.getById(deptId);
        if (dept == null) {
            return Collections.singletonList(deptId);
        }
        String ownPath = dept.getDeptPath();
        if (ownPath == null || ownPath.isEmpty()) {
            return Collections.singletonList(deptId);
        }
        QueryWrapper query = QueryWrapper.create()
                .select(SYS_DEPT.ID)
                .where(SYS_DEPT.DEPT_PATH.eq(ownPath))
                .or(SYS_DEPT.DEPT_PATH.likeRight(ownPath + ","));
        List<SysDept> deptList = sysDeptService.getMapper().selectListByQuery(query);
        List<UUID> result = new ArrayList<>(deptList.size());
        for (SysDept item : deptList) {
            if (item.getId() != null) {
                result.add(item.getId());
            }
        }
        return result;
    }

    /**
     * 部门配置 scope 的优先级：sys_account_dept.dataScope → 该部门职位 sys_position.dataScope。
     */
    private Integer resolveDeptScope(SysAccountDept rel) {
        if (rel.getDataScope() != null) {
            return rel.getDataScope();
        }
        if (rel.getPositionId() != null) {
            SysPosition position = sysPositionService.getById(rel.getPositionId());
            if (position != null) {
                return position.getDataScope();
            }
        }
        return null;
    }

    private String deptNameOf(UUID deptId) {
        if (deptId == null) {
            return null;
        }
        SysDept dept = sysDeptService.getById(deptId);
        return dept == null ? null : dept.getDeptName();
    }

    private String positionNameOf(UUID positionId) {
        if (positionId == null) {
            return null;
        }
        SysPosition position = sysPositionService.getById(positionId);
        return position == null ? null : position.getPositionName();
    }

    /** 兼容查询账户，异常时返回 null（不阻断切部门主流程） */
    private SysAccount sysAccountServiceSafe(UUID userId) {
        try {
            // 通过注入的 Mapper 直接查询，避免与 SysAccountBizService 形成潜在循环依赖
            return accountMapper.selectOneById(userId);
        } catch (Exception e) {
            log.warn("查询账户失败: userId={}, err={}", userId, e.getMessage());
            return null;
        }
    }
}
