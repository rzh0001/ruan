package com.ruanzh.sys.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.service.SysPermissionService;
import org.springframework.stereotype.Service;

/**
 * 权限表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class SysPermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission>  implements SysPermissionService{

}
