package com.ruanzh.sys.service.impl;

import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.service.SysRoleService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.mybatisflex.core.BaseMapper;
import java.util.List;

/**
 * 角色表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {

    private final SysRoleMapper sysRoleMapper;

    @Override
    public BaseMapper<SysRole> getMapper() {
        return sysRoleMapper;
    }

    @Override
    public Class<SysRole> getEntityClass() {
        return SysRole.class;
    }

    @Override
    public List<SysRole> getRolesByUserId(Long userId) {
        return sysRoleMapper.selectRolesByAccountId(userId);
    }

    @Override
    public Integer getUserDataScope(Long userId) {
        Integer dataScope = sysRoleMapper.selectAccountMaxDataScope(userId);
        // 如果用户没有角色，返回最小权限（个人数据）
        return dataScope != null ? dataScope : 3;
    }

}