package com.ruanzh.sys.service.impl;
import com.ruanzh.context.SystemContext;
import java.util.UUID;

import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.dao.SysRoleMenuMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.SysRoleMenu;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.biz.SysAccountBizService;
import com.mybatisflex.core.query.QueryWrapper;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.List;

/**
 * 角色表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl extends BaseServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    private final SysAccountBizService sysAccountBizService;
    private final SysRoleMenuMapper sysRoleMenuMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysAccountRoleMapper sysAccountRoleMapper;

    @Override
    public List<SysRole> getRolesByUserId(UUID userId) {
        return getMapper().selectRolesByAccountId(userId);
    }
    
    @Override
    public Integer getUserDataScope(UUID userId) {
        Integer dataScope = getMapper().selectAccountMaxDataScope(userId);
        // 无角色/无有效配置时默认「仅本人」：数字 4 是最窄档位，
        // 不能返回 3(本部门)，否则未分配角色的账户能看见整个部门的数据。
        return dataScope != null ? dataScope : DataScopeConstants.SELF_ONLY;
    }

    /**
     * 角色定义（名称、状态、数据范围等）变更后，失效所有用户的权限缓存。
     */
    @Override
    public void clearCache() {
        sysAccountBizService.clearAllUsersPermissionCache();
    }

    /**
     * 删除角色成功后软删其关联行：sys_role_menu / sys_role_permission / sys_account_role。
     *
     * <p>逻辑删除是 UPDATE，外键 ON DELETE CASCADE 不触发，必须显式清理；
     * {@code deleteByQuery} 生成 {@code UPDATE ... SET deleted=1, delete_time=<毫秒> WHERE role_id=? AND deleted=0}，
     * 与主表删除在同一事务（事务边界在 {@code BaseServiceImpl.deleteEntity}）。</p>
     */
    @Override
    public void deleteSuccess(SysRole entity) {
        if (entity == null || entity.getId() == null) {
            return;
        }
        softDeleteRoleRelations(List.of(entity.getId()));
    }

    /** 批量删除角色：按角色 id 列表一次性 IN 软删其关联行（同一事务）。 */
    @Override
    public void batchDeleteSuccess(List<SysRole> entities) {
        if (entities == null || entities.isEmpty()) {
            return;
        }
        List<UUID> roleIds = entities.stream()
                .filter(java.util.Objects::nonNull)
                .map(SysRole::getId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        softDeleteRoleRelations(roleIds);
    }

    /**
     * 软删指定角色的关联行（role_menu / role_permission / account_role）。
     */
    private void softDeleteRoleRelations(List<UUID> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        // 关联清理是删除主表的内部副作用：统一绕过数据权限过滤（内部查询身份），
        // 避免非超管删除时关联行只清掉权限范围内的一部分。
        SystemContext.runAsInternal(() -> {
            // 按 id 列表一次性 IN 清理（每个关联表 1 条 UPDATE），避免逐 id 循环的 N×3 条 SQL。
            sysRoleMenuMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRoleMenu::getRoleId).in(roleIds));
            sysRolePermissionMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysRolePermission::getRoleId).in(roleIds));
            sysAccountRoleMapper.deleteByQuery(QueryWrapper.create()
                    .where(SysAccountRole::getRoleId).in(roleIds));
        });
    }

}
