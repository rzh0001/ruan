package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysAccountRoleMapper sysAccountRoleMapper;

    @Override
    public List<SysRole> getRolesByUserId(Long userId) {
        return sysRoleMapper.selectRolesByAccountId(userId);
    }

    @Override
    @Transactional
    public void assignMenuPermissions(Long roleId, List<Long> menuIds) {
        // 验证角色是否存在
        SysRole role = getById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }

        // 删除原有的菜单权限
        sysRoleMenuMapper.deleteByRoleId(roleId);

        // 添加新的菜单权限
        if (menuIds != null && !menuIds.isEmpty()) {
            List<SysRoleMenu> roleMenus = menuIds.stream()
                    .map(menuId -> {
                        SysRoleMenu roleMenu = new SysRoleMenu();
                        roleMenu.setRoleId(roleId);
                        roleMenu.setMenuId(menuId);
                        return roleMenu;
                    })
                    .collect(Collectors.toList());
            
            sysRoleMenuMapper.insertBatch(roleMenus);
        }

        // 清除相关缓存
        clearRoleCache(roleId);
    }

    @Override
    @Transactional
    public void assignApiPermissions(Long roleId, List<Long> permissionIds) {
        // 验证角色是否存在
        SysRole role = getById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }

        // 删除原有的接口权限
        sysRolePermissionMapper.deleteByRoleId(roleId);

        // 添加新的接口权限
        if (permissionIds != null && !permissionIds.isEmpty()) {
            List<SysRolePermission> rolePermissions = permissionIds.stream()
                    .map(permissionId -> {
                        SysRolePermission rolePermission = new SysRolePermission();
                        rolePermission.setRoleId(roleId);
                        rolePermission.setPermissionId(permissionId);
                        return rolePermission;
                    })
                    .collect(Collectors.toList());
            
            sysRolePermissionMapper.insertBatch(rolePermissions);
        }

        // 清除相关缓存
        clearRoleCache(roleId);
    }

    @Override
    public List<Long> getRoleMenuIds(Long roleId) {
        return sysRoleMenuMapper.selectMenuIdsByRoleId(roleId);
    }

    @Override
    public List<Long> getRolePermissionIds(Long roleId) {
        return sysRolePermissionMapper.selectPermissionIdsByRoleId(roleId);
    }

    @Override
    @Transactional
    public void setRoleDataScope(Long roleId, DataScopeEnum dataScope) {
        SysRole role = getById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }

        role.setDataScope(dataScope.getValue());
        updateById(role);

        // 清除相关缓存
        clearRoleCache(roleId);
    }

    @Override
    public DataScopeEnum getUserDataScope(Long userId) {
        List<SysRole> roles = getRolesByUserId(userId);
        
        // 如果用户没有角色，默认只能查看自己的数据
        if (roles.isEmpty()) {
            return DataScopeEnum.SELF_ONLY;
        }

        // 取所有角色中权限最大的数据范围
        DataScopeEnum maxScope = DataScopeEnum.SELF_ONLY;
        for (SysRole role : roles) {
            DataScopeEnum roleScope = DataScopeEnum.valueOf(role.getDataScope());
            if (roleScope != null && roleScope.getValue() < maxScope.getValue()) {
                maxScope = roleScope;
            }
        }

        return maxScope;
    }

    @Override
    public boolean canDelete(Long roleId) {
        // 检查是否有用户使用该角色
        int userCount = sysAccountRoleMapper.countUsersByRoleId(roleId);
        return userCount == 0;
    }

    @Override
    @Transactional
    public void deleteRoleSafely(Long roleId) {
        if (!canDelete(roleId)) {
            throw new BusinessException("角色正在被使用，无法删除");
        }

        // 删除角色菜单关联
        sysRoleMenuMapper.deleteByRoleId(roleId);
        
        // 删除角色权限关联
        sysRolePermissionMapper.deleteByRoleId(roleId);
        
        // 删除角色
        removeById(roleId);

        // 清除相关缓存
        clearRoleCache(roleId);
    }

    @Override
    public void clearRoleCache(Long roleId) {
        // 获取使用该角色的所有账户
        List<Long> accountIds = sysAccountRoleMapper.selectAccountIdsByRoleId(roleId);
        
        // TODO: 清除账户权限缓存
        // 这里可以集成Redis缓存清除逻辑
        // 例如：redisTemplate.delete("account:permissions:" + accountId);
        
        for (Long accountId : accountIds) {
            // 清除账户权限缓存的逻辑
            clearAccountPermissionCache(accountId);
        }
    }

    /**
     * 清除用户权限缓存
     *
     * @param userId 用户ID
     */
    private void clearAccountPermissionCache(Long accountId) {
        // TODO: 实现账户权限缓存清除逻辑
        // 可以通过Redis或其他缓存机制实现
    }
}
