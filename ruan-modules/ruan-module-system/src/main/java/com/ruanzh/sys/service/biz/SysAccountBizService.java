package com.ruanzh.sys.service.biz;
import java.util.UUID;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.SysDeptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.ruanzh.sys.entity.table.SysAccountTableDef.SYS_ACCOUNT;
import static com.ruanzh.sys.entity.table.SysDeptTableDef.SYS_DEPT;

/**
 * 系统账户业务服务
 * 处理复杂的账户业务逻辑
 * 
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class SysAccountBizService {
    
    private final SysAccountService sysAccountService;
    private final SysDeptService sysDeptService;
    
    /**
     * 根据登录名查找账户
     * @param loginName 登录名
     * @return 账户信息
     */
    public Optional<SysAccount> findByLoginName(String loginName) {
        if (loginName == null || loginName.trim().isEmpty()) {
            return Optional.empty();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.LOGIN_NAME.eq(loginName.trim()));
        
        SysAccount account = sysAccountService.getMapper().selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }
    
    /**
     * 根据邮箱查找账户
     * @param email 邮箱地址
     * @return 账户信息
     */
    public Optional<SysAccount> findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return Optional.empty();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.EMAIL.eq(email.trim()));
        
        SysAccount account = sysAccountService.getMapper().selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }
    
    /**
     * 根据激活令牌查找账户
     * @param activationToken 激活令牌
     * @return 账户信息
     */
    public Optional<SysAccount> findByActivationToken(String activationToken) {
        if (activationToken == null || activationToken.trim().isEmpty()) {
            return Optional.empty();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.ACTIVATION_TOKEN.eq(activationToken.trim()));
        
        SysAccount account = sysAccountService.getMapper().selectOneByQuery(queryWrapper);
        return Optional.ofNullable(account);
    }
    
    /**
     * 检查登录名是否已存在
     * @param loginName 登录名
     * @return true if 存在
     */
    public boolean existsByLoginName(String loginName) {
        return findByLoginName(loginName).isPresent();
    }
    
    /**
     * 检查邮箱是否已存在
     * @param email 邮箱地址
     * @return true if 存在
     */
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }
    
    /**
     * 检查账户激活链接是否过期
     * @param account 账户实体
     * @return true if 过期
     */
    public boolean isActivationExpired(SysAccount account) {
        return account.getActivationExpired() != null && 
               account.getActivationExpired().isBefore(java.time.LocalDateTime.now());
    }
    
    /**
     * 验证账户状态是否有效
     * @param account 账户实体
     * @return true if 有效
     */
    public boolean isAccountValid(SysAccount account) {
        if (account == null) {
            return false;
        }
        
        // 检查账户状态（假设1为激活状态）
        return account.getStatus() != null && account.getStatus() == 1;
    }
    
    /**
     * 获取用户可访问的部门ID列表
     *
     * <p>依据用户的数据权限范围（{@code sys_account.data_scope}）计算可访问部门：</p>
     * <ul>
     *     <li>ALL(1) → 返回空列表（方言层对 ALL 跳过注入，保持原行为）</li>
     *     <li>DEPT_AND_CHILD(2) → 本部门 + 所有下级部门（通过 dept_path 前缀匹配）</li>
     *     <li>DEPT_ONLY(3) → 仅本部门</li>
     *     <li>SELF_ONLY(4) / CUSTOM(5) → 返回空列表（方言层不注入部门条件，由业务层自行处理）</li>
     * </ul>
     *
     * @param userId 用户ID
     * @return 可访问的部门ID列表
     */
    public List<UUID> getUserAccessibleDeptIds(UUID userId) {
        if (userId == null) {
            log.debug("计算用户可访问部门: userId 为空，返回空列表");
            return Collections.emptyList();
        }

        SysAccount account = sysAccountService.getById(userId);
        if (account == null) {
            log.debug("计算用户可访问部门: 用户不存在 userId={}，返回空列表", userId);
            return Collections.emptyList();
        }

        Integer dataScope = account.getDataScope();
        UUID deptId = account.getDeptId();
        log.debug("计算用户可访问部门: userId={}, dataScope={}, deptId={}", userId, dataScope, deptId);

        if (dataScope == null || deptId == null) {
            // 未配置数据范围或未分配部门：保守返回空列表（不注入过滤条件）
            return Collections.emptyList();
        }

        if (dataScope == PermissionConstants.DataScope.ALL) {
            // 全部数据权限：方言层对 ALL 直接跳过注入
            return Collections.emptyList();
        }
        if (dataScope == PermissionConstants.DataScope.DEPT_AND_CHILD) {
            // 本部门及下级部门
            return collectDeptAndChildren(deptId);
        }
        if (dataScope == PermissionConstants.DataScope.DEPT_ONLY) {
            // 仅本部门
            return Collections.singletonList(deptId);
        }
        if (dataScope == PermissionConstants.DataScope.SELF_ONLY) {
            // 仅本人数据权限：不按部门过滤，由业务层处理
            return Collections.emptyList();
        }
        if (dataScope == PermissionConstants.DataScope.CUSTOM) {
            // 自定义数据权限：语义为「按 sys_data_permission 分配表逐条校验」，与部门维度无关。
            // 方言侧不注入部门条件（见 RuanDataPermissionDialect），由业务层调用
            // SysDataPermissionService.getAccessibleDataIds / hasDataPermission 处理。
            log.debug("用户为自定义数据权限，由业务层按分配表处理: userId={}", userId);
            return Collections.emptyList();
        }
        return Collections.emptyList();
    }

    /**
     * 收集指定部门及其所有下级部门的 ID 列表
     *
     * <p>dept_path 格式：顶级部门为自己的 ID，下级部门为「父路径 + "," + 自身ID」。
     * 因此「本部门及下级」等价于 {@code dept_path = 本部门路径 OR dept_path LIKE '本部门路径,%'}。</p>
     *
     * @param deptId 部门ID
     * @return 本部门及所有下级部门的 ID 列表（含 deptId 自身）
     */
    private List<UUID> collectDeptAndChildren(UUID deptId) {
        SysDept dept = sysDeptService.getById(deptId);
        if (dept == null) {
            log.warn("收集下级部门失败: 部门不存在 deptId={}，退回仅本部门", deptId);
            return Collections.singletonList(deptId);
        }

        String ownPath = dept.getDeptPath();
        if (ownPath == null || ownPath.isEmpty()) {
            // 路径异常（理论上顶级部门至少有自己的ID），退回仅本部门
            return Collections.singletonList(deptId);
        }

        // dept_path = 本部门路径，或以「本部门路径 + ,」开头的所有下级
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(SYS_DEPT.ID)
                .where(SYS_DEPT.DEPT_PATH.eq(ownPath))
                .or(SYS_DEPT.DEPT_PATH.likeRight(ownPath + ","));

        List<SysDept> deptList = sysDeptService.getMapper().selectListByQuery(queryWrapper);

        List<UUID> result = new ArrayList<>(deptList.size());
        for (SysDept item : deptList) {
            if (item.getId() != null) {
                result.add(item.getId());
            }
        }
        log.debug("收集本部门及下级部门: deptId={}, path={}, count={}", deptId, ownPath, result.size());
        return result;
    }
    
    /**
     * 清除用户权限缓存
     * @param userId 用户ID
     */
    public void clearUserPermissionCache(UUID userId) {
        // TODO: 实现权限缓存清除逻辑
        log.debug("清除用户权限缓存: userId={}", userId);
    }
}