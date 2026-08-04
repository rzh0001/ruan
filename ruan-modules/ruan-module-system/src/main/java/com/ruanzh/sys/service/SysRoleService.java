package com.ruanzh.sys.service;
import java.util.UUID;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysRole;
import java.util.List;

/**
 * 角色表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysRoleService extends BaseService<SysRole> {

    /**
     * 根据用户ID获取角色列表
     * 
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRole> getRolesByUserId(UUID userId);

    /**
     * 获取用户数据权限范围
     * 
     * @param userId 用户ID
     * @return 数据权限范围
     */
    Integer getUserDataScope(UUID userId);

}