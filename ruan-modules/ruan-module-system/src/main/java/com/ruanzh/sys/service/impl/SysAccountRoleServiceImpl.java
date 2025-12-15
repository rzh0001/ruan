package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.service.SysAccountRoleService;
import org.springframework.stereotype.Service;

/**
 * 用户角色关联表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysAccountRoleServiceImpl extends ServiceImpl<SysAccountRoleMapper, SysAccountRole>  implements SysAccountRoleService{

}
