package com.ruanzh.sys.service.impl;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysMenu;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.entity.SysPosition;
import com.ruanzh.sys.service.PermissionLoadService;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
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

        // 加载权限信息
        Set<String> permissions = loadUserPermissions(sysAccount.getId());
        loginAccount.setPermissions(permissions);

        // 加载管辖部门ID列表
        List<Long> managedDeptIds = loadUserManagedDeptIds(sysAccount.getId());
        loginAccount.setManagedDeptIds(managedDeptIds);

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
    public LoginAccount reloadUserPermissions(Long userId) {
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
    public List<String> loadUserRoles(Long userId) {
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
    public Set<String> loadUserPermissions(Long userId) {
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
    public List<Long> loadUserManagedDeptIds(Long userId) {
        try {
            return sysAccountBizService.getUserAccessibleDeptIds(userId);
        } catch (Exception e) {
            log.error("加载用户管辖部门信息失败: userId={}", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<Object> loadUserMenus(Long userId) {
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
    public void clearUserPermissionCache(Long userId) {
        try {
            // 清除各种权限相关缓存
            sysAccountBizService.clearUserPermissionCache(userId);
            sysMenuBizService.refreshUserMenuCache(userId);
            sysPermissionService.refreshUserPermissionCache(userId);
            
            log.debug("用户权限缓存清除完成: userId={}", userId);
        } catch (Exception e) {
            log.error("清除用户权限缓存失败: userId={}", userId, e);
        }
    }

    @Override
    public void clearUsersPermissionCache(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        
        for (Long userId : userIds) {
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

        // 1. 按 parentId 分组（null 视为 0）
        Map<Long, List<SysMenu>> childrenMap = menus.stream()
                .collect(groupingBy(m -> m.getParentId() != null ? m.getParentId() : 0L));

        // 2. 转换为 Map 并为每个菜单设置子菜单列表
        Map<Long, Map<String, Object>> menuObjMap = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            Map<String, Object> obj = convertMenuToObject(menu);
            Long menuId = menu.getId();

            // 查找并设置子菜单
            List<SysMenu> children = childrenMap.get(menuId);
            if (children != null && !children.isEmpty()) {
                List<Map<String, Object>> childObjs = children.stream()
                        .map(c -> {
                            Map<String, Object> childObj = convertMenuToObject(c);
                            menuObjMap.put(c.getId(), childObj);
                            return childObj;
                        })
                        .collect(Collectors.toList());
                obj.put("children", childObjs);
            }

            menuObjMap.put(menuId, obj);
        }

        // 3. 返回根节点（parentId = 0）
        List<SysMenu> roots = childrenMap.getOrDefault(0L, Collections.emptyList());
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