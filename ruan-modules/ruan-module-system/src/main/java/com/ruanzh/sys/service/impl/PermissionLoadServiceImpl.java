package com.ruanzh.sys.service.impl;
import java.util.UUID;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.ruanzh.sys.service.biz.DataScopeMergeService;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.biz.SysMenuBizService;
import com.ruanzh.sys.service.SysPermissionService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.sys.service.SysPositionService;
import com.ruanzh.sys.service.SysAccountBusinessService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.groupingBy;

/**
 * 权限加载服务实现类
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionLoadServiceImpl implements PermissionLoadService {

    private final SysAccountService sysAccountService;
    private final SysAccountBizService sysAccountBizService;
    private final SysRoleService sysRoleService;
    private final SysMenuBizService sysMenuBizService;
    private final SysPermissionService sysPermissionService;
    private final SysDeptService sysDeptService;
    private final SysPositionService sysPositionService;
    private final SysAccountBusinessService sysAccountBusinessService;
    private final DataScopeMergeService dataScopeMergeService;

    @Override
    public LoginAccount buildLoginAccount(SysAccount sysAccount) {
        if (sysAccount == null) {
            return null;
        }

        LoginAccount loginAccount = new LoginAccount();
        loginAccount.setId(sysAccount.getId());
        loginAccount.setLoginName(sysAccount.getLoginName());
        loginAccount.setAccountType(sysAccount.getAccountType());
        loginAccount.setNickname(sysAccount.getNickname());
        loginAccount.setRealName(sysAccount.getRealName());
        loginAccount.setMobile(sysAccount.getMobile());
        loginAccount.setEmail(sysAccount.getEmail());
        loginAccount.setAvatar(sysAccount.getAvatar());
        loginAccount.setDataScope(sysAccount.getDataScope());
        loginAccount.setStatus(sysAccount.getStatus());
        loginAccount.setRemark(sysAccount.getRemark());
        loginAccount.setDeptId(sysAccount.getDeptId());
        loginAccount.setPositionId(sysAccount.getPositionId());

        // 设置部门信息
        if (sysAccount.getDeptId() != null) {
            SysDept dept = sysDeptService.getById(sysAccount.getDeptId());
            if (dept != null) {
                loginAccount.setDeptName(dept.getDeptName());
                loginAccount.setDeptPath(dept.getDeptPath());
            }
        }

        // 设置职位信息
        if (sysAccount.getPositionId() != null) {
            SysPosition position = sysPositionService.getById(sysAccount.getPositionId());
            if (position != null) {
                loginAccount.setPositionName(position.getPositionName());
                loginAccount.setPositionLevel(position.getPositionLevel());
            }
        }

        // 设置是否部门主管
        loginAccount.setIsDeptLeader(sysAccountBusinessService.isDeptLeader(sysAccount));

        // 加载角色信息
        List<String> roles = loadUserRoles(sysAccount.getId());
        loginAccount.setRoles(roles);

        // 超级管理员唯一来源：角色列表包含 "admin"。accountType==1（V1 种子账户类型）
        // 不再授予数据级超管；种子 admin 同时具备 admin 角色，故无回归影响。
        // 该标记独立于 dataScope，供 LoginAccount.isSuperAdmin() 及数据权限方言放行使用。
        boolean isSuperAdmin = roles != null && roles.contains("admin");
        loginAccount.setSuperAdmin(isSuperAdmin);

        // 加载权限信息
        Set<String> permissions = loadUserPermissions(sysAccount.getId());
        loginAccount.setPermissions(permissions);

        // 方案B：基于「角色能级 + 当前部门上下文」合并计算数据权限。
        // 初始选中主部门，合并结果写回 dataScope/managedDeptIds/currentDeptId 等字段，
        // 数据权限方言层无需任何改动即可消费。合并失败时失败关闭为 SELF_ONLY（空部门集合），绝不回退放行。
        try {
            UUID initialDeptId = dataScopeMergeService.resolveInitialDeptId(sysAccount);
            dataScopeMergeService.applyDeptScope(loginAccount, initialDeptId);
            loginAccount.setAvailableDepts(dataScopeMergeService.buildAvailableDepts(sysAccount, initialDeptId));
        } catch (Exception e) {
            // 失败关闭：合并异常时绝不能回退到账户级 ALL 放行。superAdmin 仍保留上面按角色计算出的值。
            log.error("方案B数据权限合并失败，失败关闭为 SELF_ONLY: userId={}", sysAccount.getId(), e);
            loginAccount.setDataScope(DataScopeConstants.SELF_ONLY);
            loginAccount.setRoleDataScope(DataScopeConstants.SELF_ONLY);
            loginAccount.setManagedDeptIds(Collections.emptyList());
            loginAccount.setAvailableDepts(Collections.emptyList());
            loginAccount.setCurrentDeptId(null);
        }
        List<UUID> managedDeptIds = loginAccount.getManagedDeptIds();

        // 加载菜单信息
        List<Object> menus = loadUserMenus(sysAccount.getId());
        loginAccount.setMenus(menus);

        // 设置权限加载时间
        loginAccount.setPermissionLoadTime(LocalDateTime.now());

        log.info("用户权限信息加载完成: userId={}, roles={}, permissions={}, managedDepts={}", 
                sysAccount.getId(), roles.size(), permissions.size(), managedDeptIds.size());

        return loginAccount;
    }

    @Override
    public LoginAccount reloadUserPermissions(UUID userId) {
        SysAccount sysAccount = sysAccountService.getById(userId);
        if (sysAccount == null) {
            return null;
        }
        
        // 清除缓存
        clearUserPermissionCache(userId);
        
        // 重新构建权限信息
        return buildLoginAccount(sysAccount);
    }

    @Override
    public List<String> loadUserRoles(UUID userId) {
        try {
            List<SysRole> roles = sysRoleService.getRolesByUserId(userId);
            return roles.stream()
                    .filter(role -> role.getStatus() != null && role.getStatus() == 1) // 只获取启用的角色
                    .map(SysRole::getRoleCode)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("加载用户角色信息失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public Set<String> loadUserPermissions(UUID userId) {
        try {
            // 获取用户的菜单权限
            List<String> menuPermissions = sysMenuBizService.getUserPermissions(userId);
            
            // 获取用户的接口权限
            List<String> apiPermissions = sysPermissionService.getUserPermissionCodes(userId);
            
            // 合并权限
            Set<String> allPermissions = new HashSet<>();
            if (menuPermissions != null) {
                allPermissions.addAll(menuPermissions);
            }
            if (apiPermissions != null) {
                allPermissions.addAll(apiPermissions);
            }
            
            return allPermissions;
        } catch (Exception e) {
            log.error("加载用户权限信息失败: userId={}", userId, e);
            return new HashSet<>();
        }
    }

    @Override
    public List<UUID> loadUserManagedDeptIds(UUID userId) {
        try {
            return sysAccountBizService.getUserAccessibleDeptIds(userId);
        } catch (Exception e) {
            log.error("加载用户管辖部门信息失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<Object> loadUserMenus(UUID userId) {
        try {
            List<SysMenu> menuTree = sysMenuBizService.getUserMenuTree(userId);
            // 转换为前端需要的格式
            return convertMenusToObjects(menuTree);
        } catch (Exception e) {
            log.error("加载用户菜单信息失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public void clearUserPermissionCache(UUID userId) {
        // 每个缓存独立清理，避免前一个失败导致后续缓存残留脏数据。
        try {
            sysAccountBizService.clearUserPermissionCache(userId);
        } catch (Exception e) {
            log.error("清除账号权限缓存失败: userId={}", userId, e);
        }
        try {
            sysMenuBizService.refreshUserMenuCache(userId);
        } catch (Exception e) {
            log.error("清除菜单缓存失败: userId={}", userId, e);
        }
        try {
            sysPermissionService.refreshUserPermissionCache(userId);
        } catch (Exception e) {
            log.error("清除权限码缓存失败: userId={}", userId, e);
        }
        // 重要-2 闭环：API Key 认证的 LoginAccount 快照缓存（apikey:account:{accountId}）的失效已由上面的
        // sysAccountBizService.clearUserPermissionCache(userId) 统一完成（递增该账号的代际版本号，事务提交后执行）
        log.debug("用户权限缓存清除完成: userId={}", userId);
    }

    @Override
    public void clearUsersPermissionCache(List<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        
        for (UUID userId : userIds) {
            clearUserPermissionCache(userId);
        }
        
        log.info("批量清除用户权限缓存完成: userCount={}", userIds.size());
    }

    /**
     * 将菜单列表转换为前端需要的树形对象格式
     * <p>
     * 从扁平列表构建父子嵌套结构：按 parentId 分组，将子菜单挂载到父菜单的 children 字段
     *
     * @param menus 扁平菜单列表
     * @return 树形对象列表（仅返回根节点）
     */
    private List<Object> convertMenusToObjects(List<SysMenu> menus) {
        if (menus == null || menus.isEmpty()) {
            return new ArrayList<>();
        }

        // 顶层菜单 parentId 为 null（UUID 改造后不再使用 0 哨兵）。
        // Collectors.groupingBy 不接受 null key，故用固定哨兵 UUID 替代，
        // 键永不与真实业务 UUID（UUID v7）冲突。
        final UUID nullParentSentinel = UUID.fromString("00000000-0000-0000-0000-000000000001");

        // 1. 按 parentId 分组（null -> 哨兵）
        Map<UUID, List<SysMenu>> childrenMap = menus.stream()
                .collect(groupingBy(m -> m.getParentId() != null ? m.getParentId() : nullParentSentinel));

        // 1.5 环检测与打破：脏数据可能出现 parentId 互指成环，若直接挂载，Jackson 序列化
        //     树时会无限递归导致 StackOverflowError。沿 parentId 向上追溯，一旦回到已访问
        //     节点即判定成环，把当前节点从原父分组移出并提升为根节点，断开回路（节点仍可见）。
        Map<UUID, SysMenu> menuById = new HashMap<>();
        for (SysMenu menu : menus) {
            menuById.put(menu.getId(), menu);
        }
        for (SysMenu menu : menus) {
            Set<UUID> chain = new HashSet<>();
            UUID cursor = menu.getId();
            while (cursor != null && !chain.contains(cursor)) {
                chain.add(cursor);
                SysMenu parent = menuById.get(cursor);
                cursor = parent == null ? null : parent.getParentId();
            }
            if (cursor == null) {
                continue; // 正常：追溯到顶或悬空 parentId，未成环
            }
            // cursor 已在 chain 中 => 存在环，断开当前节点与其父的关系并提升为根
            UUID parentId = menu.getParentId();
            if (parentId != null) {
                List<SysMenu> siblings = childrenMap.get(parentId);
                if (siblings != null) {
                    siblings.removeIf(m -> m.getId().equals(menu.getId()));
                }
            }
            childrenMap.computeIfAbsent(nullParentSentinel, k -> new ArrayList<>()).add(menu);
            log.warn("检测到菜单 parentId 成环，已提升为根节点断开回路: menuId={}", menu.getId());
        }

        // 2. 先为所有菜单建立唯一的对象实例（一步完成），保证父子引用的是同一对象。
        //    旧实现在父节点循环里为子节点新建对象，随后子节点又被外层循环新建并覆盖，
        //    导致父节点 children 里的对象丢失 grandchildren（三级菜单消失）。
        Map<UUID, Map<String, Object>> menuObjMap = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            menuObjMap.put(menu.getId(), convertMenuToObject(menu));
        }

        // 3. 再从 childrenMap 取子节点，直接挂载 menuObjMap 中的共享实例（可递归到任意层级）
        for (SysMenu menu : menus) {
            List<SysMenu> children = childrenMap.get(menu.getId());
            if (children != null && !children.isEmpty()) {
                List<Map<String, Object>> childObjs = children.stream()
                        .map(c -> menuObjMap.get(c.getId()))
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
                menuObjMap.get(menu.getId()).put("children", childObjs);
            }
        }

        // 4. 返回根节点（parentId = null 的分组）
        List<SysMenu> roots = childrenMap.getOrDefault(nullParentSentinel, Collections.emptyList());
        return roots.stream()
                .map(m -> menuObjMap.get(m.getId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 将单个菜单转换为前端需要的 Map 对象
     *
     * @param menu 菜单
     * @return Map 对象
     */
    private Map<String, Object> convertMenuToObject(SysMenu menu) {
        Map<String, Object> menuObj = new LinkedHashMap<>();
        menuObj.put("id", menu.getId());
        menuObj.put("menuName", menu.getMenuName());
        menuObj.put("menuCode", menu.getMenuCode());
        menuObj.put("menuType", menu.getMenuType());
        menuObj.put("path", menu.getPath());
        menuObj.put("component", menu.getComponent());
        menuObj.put("redirect", menu.getRedirect());
        menuObj.put("icon", menu.getIcon());
        menuObj.put("sortOrder", menu.getSortOrder());
        menuObj.put("isHidden", menu.getIsHidden());
        menuObj.put("isCache", menu.getIsCache());
        menuObj.put("permissionCode", menu.getPermissionCode());
        return menuObj;
    }
}
