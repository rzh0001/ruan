package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.annotation.DataScope;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.ruanzh.sys.SysAccountConstant.STATUS_BLOCKED;
import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;

/**
 * 用户表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class SysAccountServiceImpl extends ServiceImpl<AccountMapper, SysAccount> implements SysAccountService {

    private final AccountMapper accountMapper;
    private final SysAccountRoleMapper sysAccountRoleMapper;
    private final SysRoleService sysRoleService;
    private final SysDeptService sysDeptService;

    @Override
    public boolean save(SysAccount entity) {
        // 安全检查
        Optional<SysAccount> byLoginName = findByLoginName(entity.getLoginName());
        if (byLoginName.isPresent()) {
            throw new BusinessException("Login Name Duplicate");
        }

        return super.save(entity);
    }

    @Override
    public Optional<SysAccount> findByLoginName(String loginName) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName));
        SysAccount sysAccount = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(sysAccount);
    }

    @Override
    public Optional<SysAccount> findByEmail(String email) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .where(SYS_ACCOUNT.EMAIL.eq(email));
        SysAccount sysAccount = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(sysAccount);
    }

    @Override
    public Optional<SysAccount> findByActivationToken(String token) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .where(SYS_ACCOUNT.ACTIVATION_TOKEN.eq(token));
        SysAccount sysAccount = accountMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(sysAccount);
    }

    @Override
    public void blockAccount(Long id) {
        updateChain().set(SYS_ACCOUNT.STATUS, STATUS_BLOCKED)
                     .where(SYS_ACCOUNT.ID.eq(id)).update();
        
        // 清除用户权限缓存
        clearUserPermissionCache(id);
    }

    @Override
    @Transactional
    public void assignRoles(Long userId, List<Long> roleIds) {
        // 验证用户是否存在
        SysAccount user = getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 删除原有角色关联
        sysAccountRoleMapper.deleteByUserId(userId);

        // 添加新的角色关联
        if (roleIds != null && !roleIds.isEmpty()) {
            List<SysAccountRole> accountRoles = roleIds.stream()
                    .map(roleId -> {
                        SysAccountRole accountRole = new SysAccountRole();
                        accountRole.setAccountId(userId);
                        accountRole.setRoleId(roleId);
                        return accountRole;
                    })
                    .collect(Collectors.toList());
            
            sysAccountRoleMapper.insertBatch(accountRoles);
        }

        // 清除用户权限缓存
        clearUserPermissionCache(userId);
    }

    @Override
    public List<Long> getUserRoleIds(Long userId) {
        return sysAccountRoleMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    public DataScopeEnum getUserDataScope(Long userId) {
        return sysRoleService.getUserDataScope(userId);
    }

    @Override
    public List<Long> getUserAccessibleDeptIds(Long userId) {
        SysAccount user = getById(userId);
        if (user == null) {
            return new ArrayList<>();
        }

        DataScopeEnum dataScope = getUserDataScope(userId);
        
        switch (dataScope) {
            case ALL:
                // 全部数据权限 - 返回所有部门ID
                return accountMapper.selectAllDeptIds();
                
            case DEPT_AND_CHILD:
                // 本部门及下级部门 - 如果是部门主管，返回管辖部门；否则返回本部门及下级
                if (isDeptLeader(userId)) {
                    return sysDeptService.getManagedDeptIds(userId);
                } else if (user.getDeptId() != null) {
                    return accountMapper.selectDeptAndChildIds(user.getDeptId());
                }
                break;
                
            case DEPT_ONLY:
                // 本部门数据权限
                if (user.getDeptId() != null) {
                    List<Long> deptIds = new ArrayList<>();
                    deptIds.add(user.getDeptId());
                    return deptIds;
                }
                break;
                
            case SELF_ONLY:
            default:
                // 仅本人数据权限 - 返回空列表，由业务层处理
                return new ArrayList<>();
        }
        
        return new ArrayList<>();
    }

    @Override
    public boolean isDeptLeader(Long userId) {
        SysAccount user = getById(userId);
        return user != null && Boolean.TRUE.equals(user.getIsDeptLeader());
    }

    @Override
    public SysAccount getUserDetailInfo(Long userId) {
        return accountMapper.selectUserDetailInfo(userId);
    }

    @Override
    public List<SysAccount> getUsersByDeptPath(String deptPath) {
        return accountMapper.selectByDeptPath(deptPath);
    }

    @Override
    public List<SysAccount> getDeptLeaders() {
        return accountMapper.selectDeptLeaders();
    }

    @Override
    public void clearUserPermissionCache(Long userId) {
        // TODO: 实现用户权限缓存清除逻辑
        // 例如：redisTemplate.delete("user:permissions:" + userId);
        // 例如：redisTemplate.delete("user:menus:" + userId);
        // 例如：redisTemplate.delete("user:roles:" + userId);
    }

    @Override
    @DataScope(deptAlias = "dept_id", userAlias = "create_by")
    public List<SysAccount> getAccountsWithDataScope() {
        // 这个方法会自动应用数据权限过滤
        // 根据当前用户的权限范围，只返回有权限查看的用户数据
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.STATUS.ne(STATUS_BLOCKED));
        queryWrapper.orderBy(SYS_ACCOUNT.CREATED.desc());
        
        return accountMapper.selectListByQuery(queryWrapper);
    }

    @Override
    @DataScope(deptAlias = "dept_id", userAlias = "create_by")
    public List<SysAccount> searchAccountsByKeyword(String keyword) {
        // 带数据权限的用户搜索
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.STATUS.ne(STATUS_BLOCKED))
                .and(SYS_ACCOUNT.LOGIN_NAME.like(keyword)
                     .or(SYS_ACCOUNT.NICKNAME.like(keyword))
                     .or(SYS_ACCOUNT.EMAIL.like(keyword)));
        queryWrapper.orderBy(SYS_ACCOUNT.CREATED.desc());
        
        return accountMapper.selectListByQuery(queryWrapper);
    }
}
