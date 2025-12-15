package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.service.SysRolePermissionService;
import org.springframework.stereotype.Service;

/**
 * 角色权限关联表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysRolePermissionServiceImpl extends ServiceImpl<SysRolePermissionMapper, SysRolePermission>  implements SysRolePermissionService{

}
