package com.ruanzh.sys.service.impl;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.service.SysRoleMenuService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.Collection;

/**
 * 角色菜单关联表 服务层实现。
 *
 * <p>角色与菜单的关联变化会影响该角色下全部用户的菜单树与权限码，
 * 因此写入成功后清空所有用户的权限缓存。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysRoleMenuServiceImpl extends BaseServiceImpl<SysRoleMenuMapper, SysRoleMenu>
        implements SysRoleMenuService {

    private final SysAccountBizService sysAccountBizService;

    @Override
    public boolean save(SysRoleMenu entity) {
        boolean success = super.save(entity);
        clearCacheOn(success);
        return success;
    }

    @Override
    public boolean updateById(SysRoleMenu entity) {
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
