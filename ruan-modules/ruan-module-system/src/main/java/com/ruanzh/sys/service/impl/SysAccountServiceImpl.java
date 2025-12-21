package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.ruanzh.annotation.DataScope;
import com.ruanzh.sys.dao.AccountMapper;
import com.ruanzh.sys.dao.SysAccountRoleMapper;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysAccountRole;
import com.ruanzh.sys.entity.dto.*;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysRoleService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.util.PasswordUtil;
import com.ruanzh.web.exception.BusinessException;
// import com.ruanzh.web.query.QueryBuilder; // TODO: 暂时注释掉，等待依赖问题解决
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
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

        entity.setPassword(PasswordUtil.encryptPassword(entity.getPassword()));

        return super.save(entity);
    }

    @Override
    public Optional<SysAccount> findByLoginName(String loginName) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                                                .from(SYS_ACCOUNT)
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
        sysAccountRoleMapper.deleteByAccountId(userId);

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
        return sysAccountRoleMapper.selectRoleIdsByAccountId(userId);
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
        return user != null && user.getIsDeptLeader() != null && Integer.valueOf(1).equals(user.getIsDeptLeader());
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

    @Override
    @DataScope(deptAlias = "dept_id", userAlias = "create_by")
    public com.mybatisflex.core.paginate.Page<SysAccount> pageWithConditions(
            com.mybatisflex.core.paginate.Page<SysAccount> page,
            String loginName, String nickname, String email, Integer status, Long deptId) {
        
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        // 添加查询条件
        if (loginName != null && !loginName.trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.LOGIN_NAME.like(loginName));
        }
        if (nickname != null && !nickname.trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.NICKNAME.like(nickname));
        }
        if (email != null && !email.trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.EMAIL.like(email));
        }
        if (status != null) {
            queryWrapper.and(SYS_ACCOUNT.STATUS.eq(status));
        }
        if (deptId != null) {
            queryWrapper.and(SYS_ACCOUNT.DEPT_ID.eq(deptId));
        }
        
        // 排序
        queryWrapper.orderBy(SYS_ACCOUNT.CREATED.desc());
        
        return accountMapper.paginate(page, queryWrapper);
    }

    @Override
    @Transactional
    public boolean resetPassword(Long id, String newPassword) {
        SysAccount user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 这里应该对密码进行加密处理
        // String encryptedPassword = passwordEncoder.encode(newPassword);
        
        return updateChain()
                .set(SYS_ACCOUNT.PASSWORD, newPassword) // 实际应该使用加密后的密码
                .where(SYS_ACCOUNT.ID.eq(id))
                .update();
    }

    @Override
    @Transactional
    public boolean changeStatus(Long id, Integer status) {
        SysAccount user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        boolean result = updateChain()
                .set(SYS_ACCOUNT.STATUS, status)
                .where(SYS_ACCOUNT.ID.eq(id))
                .update();
        
        // 如果是禁用用户，清除权限缓存
        if (result && Integer.valueOf(0).equals(status)) {
            clearUserPermissionCache(id);
        }
        
        return result;
    }

    @Override
    public List<Long> getAccountRoleIds(Long id) {
        return getUserRoleIds(id);
    }

    // ========== 新增的Controller支持方法实现 ==========

    @Override
    @DataScope(deptAlias = "dept_id", userAlias = "created_by")
    public Page<SysAccount> getAccountList(SysAccountQueryDto queryDto) {
        Page<SysAccount> page = new Page<>(queryDto.getEffectivePageNum(), queryDto.getEffectivePageSize());
        
        // 使用注解处理器构建查询条件
        // TODO: 暂时注释掉，等待依赖问题解决
        // QueryBuilder queryBuilder = new QueryBuilder();
        // QueryWrapper queryWrapper = queryBuilder.processQuery(queryDto, SysAccount.class);
        
        // 临时使用手动构建查询条件
        QueryWrapper queryWrapper = QueryWrapper.create();
        
        // 手动添加查询条件（临时方案）
        if (queryDto.getLoginName() != null && !queryDto.getLoginName().trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.LOGIN_NAME.like(queryDto.getLoginName()));
        }
        if (queryDto.getNickname() != null && !queryDto.getNickname().trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.NICKNAME.like(queryDto.getNickname()));
        }
        if (queryDto.getRealName() != null && !queryDto.getRealName().trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.REAL_NAME.like(queryDto.getRealName()));
        }
        if (queryDto.getEmail() != null && !queryDto.getEmail().trim().isEmpty()) {
            queryWrapper.and(SYS_ACCOUNT.EMAIL.like(queryDto.getEmail()));
        }
        
        // 默认排序 - 创建时间倒序
        queryWrapper.orderBy(SYS_ACCOUNT.CREATED.desc());
        
        return accountMapper.paginate(page, queryWrapper);
    }

    @Override
    public SysAccount getAccountById(Long id) {
        SysAccount account = getById(id);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        return account;
    }

    @Override
    @Transactional
    public SysAccount createAccount(SysAccountCreateDto createDto) {
        // 检查登录名是否重复
        Optional<SysAccount> existingAccount = findByLoginName(createDto.loginName());
        if (existingAccount.isPresent()) {
            throw new BusinessException("登录名已存在");
        }
        
        // 检查邮箱是否重复
        if (createDto.email() != null && !createDto.email().trim().isEmpty()) {
            Optional<SysAccount> existingByEmail = findByEmail(createDto.email());
            if (existingByEmail.isPresent()) {
                throw new BusinessException("邮箱已存在");
            }
        }
        
        // 创建账户
        SysAccount account = new SysAccount();
        
        // 使用BeanUtils复制属性，避免大量setter代码
        BeanUtils.copyProperties(createDto, account);
        
        // TODO: 密码加密处理
        // account.setPassword(passwordEncoder.encode(createDto.password()));
        
        save(account);
        
        return account;
    }

    @Override
    @Transactional
    public SysAccount updateAccount(SysAccountUpdateDto updateDto) {
        SysAccount existingAccount = getById(updateDto.id());
        if (existingAccount == null) {
            throw new BusinessException("账户不存在");
        }
        
        // 检查邮箱是否重复（排除自己）
        if (updateDto.email() != null && !updateDto.email().trim().isEmpty()) {
            Optional<SysAccount> existingByEmail = findByEmail(updateDto.email());
            if (existingByEmail.isPresent() && !existingByEmail.get().getId().equals(updateDto.id())) {
                throw new BusinessException("邮箱已存在");
            }
        }
        
        // 使用BeanUtils复制属性，避免大量setter代码
        BeanUtils.copyProperties(updateDto, existingAccount);
        
        // 确保版本号正确设置（乐观锁必需）
        existingAccount.setVersion(updateDto.version());
        
        // 使用updateById进行乐观锁更新
        // MybatisFlexException（包括乐观锁异常）由全局异常处理器统一处理
        boolean updateResult = updateById(existingAccount);
        if (!updateResult) {
            throw new BusinessException("更新失败");
        }
        
        return existingAccount;
    }

    @Override
    @Transactional
    public boolean deleteAccount(Long id) {
        SysAccount account = getById(id);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        
        // 删除账户角色关联
        sysAccountRoleMapper.deleteByAccountId(id);
        
        // 删除账户
        boolean result = removeById(id);
        
        if (result) {
            // 清除权限缓存
            clearUserPermissionCache(id);
        }
        
        return result;
    }

    @Override
    @Transactional
    public boolean batchDeleteAccount(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        
        // 批量删除账户角色关联
        for (Long id : ids) {
            sysAccountRoleMapper.deleteByAccountId(id);
        }
        
        // 批量删除账户
        boolean result = removeByIds(ids);
        
        if (result) {
            // 清除权限缓存
            for (Long id : ids) {
                clearUserPermissionCache(id);
            }
        }
        
        return result;
    }

    @Override
    @Transactional
    public boolean changeAccountStatus(Long id, Integer status) {
        return changeStatus(id, status);
    }

    @Override
    public List<Long> getAccountRoles(Long id) {
        return getAccountRoleIds(id);
    }

    @Override
    @Transactional
    public boolean assignAccountRoles(Long id, List<Long> roleIds) {
        assignRoles(id, roleIds);
        return true;
    }

    @Override
    public Class<SysAccount> getEntityClass() {
        return SysAccount.class;
    }

}