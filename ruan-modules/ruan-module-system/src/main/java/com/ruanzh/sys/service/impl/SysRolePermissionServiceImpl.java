package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.service.SysRolePermissionService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.Collection;

/**
 * 角色权限关联表 服务层实现。
 *
 * <p>角色与权限的关联变化会影响该角色下全部用户，因此写入成功后
 * 清空所有用户的权限缓存。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysRolePermissionServiceImpl extends BaseServiceImpl<SysRolePermissionMapper, SysRolePermission>
        implements SysRolePermissionService {

    private final SysAccountBizService sysAccountBizService;

    @Override
    public boolean save(SysRolePermission entity) {
        boolean success = super.save(entity);
        clearCacheOn(success);
        return success;
    }

    @Override
    public boolean updateById(SysRolePermission entity) {
        boolean success = super.updateById(entity);
        clearCacheOn(success);
        return success;
    }

    @Override
    public boolean removeById(Serializable id) {
        boolean success = super.removeById(id);
        clearCacheOn(success);
        return success;
    }

    @Override
    public boolean removeByIds(Collection<? extends Serializable> ids) {
        boolean success = super.removeByIds(ids);
        clearCacheOn(success);
        return success;
    }

    private void clearCacheOn(boolean success) {
        if (success) {
            sysAccountBizService.clearAllUsersPermissionCache();
        }
    }
}
