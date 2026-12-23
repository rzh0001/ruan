package com.ruanzh.sys.service.biz;
import java.util.UUID;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.util.SaTokenUtils;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.SysDept;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.sys.service.impl.ApiKeyAuthenticatorImpl;
import com.ruanzh.sys.service.SysDataPermissionService;
import com.ruanzh.sys.service.SysDeptService;
import com.ruanzh.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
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
    private final SysDataPermissionService sysDataPermissionService;
    private final RedisUtil redisUtil;
    private final CacheManager cacheManager;

    /**
     * CUSTOM 数据权限中「部门维度」授权项的 dataType 约定值。
     * sys_data_permission.data_type='dept' 的 data_id 视为可访问部门ID，
     * 并入 LoginAccount.managedDeptIds 后由 RuanDataPermissionDialect 统一注入过滤。
     * 其它 dataType（如 order/task）由业务层通过 hasCustomDataPermission 逐条校验。
     */
    private static final String CUSTOM_DATA_TYPE_DEPT = "dept";

    /**
     * 失败关闭哨兵：CUSTOM 用户无任何部门级授权时返回一个永不存在的部门ID，
     * 使方言注入 dept_id IN (哨兵) 后查询为空，避免「无授权=不过滤=看见全部」的数据泄漏。
     */
    private static final UUID CUSTOM_NO_ACCESS_SENTINEL =
            UUID.fromString("00000000-0000-0000-0000-000000000005");
    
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
     * 根据手机号查找账户
     * @param mobile 手机号
     * @return 账户信息
     */
    public Optional<SysAccount> findByMobile(String mobile) {
        if (mobile == null || mobile.trim().isEmpty()) {
            return Optional.empty();
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.MOBILE.eq(mobile.trim()));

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
     *     <li>SELF_ONLY(4) → 返回空列表（方言层按 created_by 注入「仅本人」条件）</li>
     *     <li>CUSTOM(5) → 加载 sys_data_permission 中 dataType='dept' 的授权部门ID；
     *         无授权时返回失败关闭哨兵（方言注入 dept_id IN (哨兵) 使查询为空）</li>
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
        // 超管唯一来源是角色（会话 isSuperAdmin()），accountType==1 不再授予数据级超管；
        // 统一由下方 dataScope 决定可访问部门。

        Integer dataScope = account.getDataScope();
        UUID deptId = account.getDeptId();
        log.debug("计算用户可访问部门: userId={}, dataScope={}, deptId={}", userId, dataScope, deptId);

        if (dataScope == null) {
            // null 按 SELF_ONLY 处理：保守返回空列表，不按部门放行
            return Collections.emptyList();
        }

        if (Objects.equals(dataScope, PermissionConstants.DataScope.ALL)) {
            // 全部数据权限：方言层对 ALL 直接跳过注入
            return Collections.emptyList();
        }
        if (Objects.equals(dataScope, PermissionConstants.DataScope.DEPT_AND_CHILD)) {
            // 本部门及下级部门（未分配部门时不注入部门过滤）
            return deptId == null ? Collections.emptyList() : collectDeptAndChildren(deptId);
        }
        if (Objects.equals(dataScope, PermissionConstants.DataScope.DEPT_ONLY)) {
            // 仅本部门（未分配部门时不注入部门过滤）
            return deptId == null ? Collections.emptyList() : Collections.singletonList(deptId);
        }
        if (Objects.equals(dataScope, PermissionConstants.DataScope.SELF_ONLY)) {
            // 仅本人数据权限：不按部门过滤，由业务层处理
            return Collections.emptyList();
        }
        if (Objects.equals(dataScope, PermissionConstants.DataScope.CUSTOM)) {
            // 自定义数据权限：按 sys_data_permission 分配表逐条校验。
            // 最小可行接线：约定 dataType="dept" 的授权项代表「可访问的部门」，
            // 将 getAccessibleDataIds 返回的 dataId 并入 managedDeptIds，
            // 由 RuanDataPermissionDialect 的部门维度注入统一生效（方言层无需跨模块依赖 system）。
            // 超管与 ALL 已在上方放行；无部门级授权时失败关闭，避免看见全部数据。
            List<UUID> customDeptIds = sysDataPermissionService.getAccessibleDataIds(userId, CUSTOM_DATA_TYPE_DEPT);
            if (customDeptIds == null || customDeptIds.isEmpty()) {
                log.debug("用户为自定义数据权限但无部门级授权，失败关闭: userId={}", userId);
                return Collections.singletonList(CUSTOM_NO_ACCESS_SENTINEL);
            }
            log.debug("用户为自定义数据权限，加载分配表部门级授权: userId={}, count={}",
                    userId, customDeptIds.size());
            return new ArrayList<>(customDeptIds);
        }
        return Collections.emptyList();
    }

    /**
     * 自定义数据权限（CUSTOM）的单条数据访问校验入口，供业务层在处理 order/task 等
     * 非部门维度数据时调用。
     *
     * <p>必须以「当前会话的 LoginAccount」为准，而不是回读 sys_account 表：会话中的数据权限
     * 已由 DataScopeMergeService 按「角色能级 + 当前部门上下文」合并，回读旧列会绕过部门切换
     * 和 CUSTOM 交集收紧。会话缺失或 userId 与会话不一致时失败关闭。</p>
     *
     * <p>本方法只回答「是否命中 CUSTOM 显式授权」，不是通用访问放行判断：
     * 非 CUSTOM 会话（含超管/ALL）一律返回 false；数据权限由方言层统一处理。</p>
     *
     * @param userId   用户ID（必须与当前会话一致）
     * @param dataType 数据类型（如 order、task、dept）
     * @param dataId   数据ID
     * @return 是否允许访问
     */
    public boolean hasCustomDataPermission(UUID userId, String dataType, UUID dataId) {
        if (userId == null || dataType == null || dataId == null) {
            return false;
        }
        LoginAccount loginAccount;
        try {
            loginAccount = SaTokenUtils.getLoginAccount();
        } catch (Exception e) {
            log.debug("CUSTOM 单条校验失败关闭: 无法读取会话 userId={}", userId, e);
            return false;
        }
        if (loginAccount == null || !userId.equals(loginAccount.getId())) {
            log.debug("CUSTOM 单条校验失败关闭: 会话缺失或 userId 不一致 userId={}", userId);
            return false;
        }
        // 本方法只回答「是否命中 CUSTOM 显式授权」：超管/ALL 不依赖自定义授权，
        // 非 CUSTOM 会话由方言层统一处理，均返回 false。
        if (Boolean.TRUE.equals(loginAccount.isSuperAdmin())
                || Objects.equals(PermissionConstants.DataScope.ALL, loginAccount.getDataScope())
                || !Objects.equals(PermissionConstants.DataScope.CUSTOM, loginAccount.getDataScope())) {
            return false;
        }
        // CUSTOM：先校验显式授权。
        if (!sysDataPermissionService.hasDataPermission(userId, dataType, dataId)) {
            return false;
        }
        // 部门维度授权还必须落在会话已收窄的管辖部门集合内（空集合/哨兵集合失败关闭）。
        if (CUSTOM_DATA_TYPE_DEPT.equals(dataType)) {
            List<UUID> managedDeptIds = loginAccount.getManagedDeptIds();
            return managedDeptIds != null && !managedDeptIds.isEmpty()
                    && !(managedDeptIds.size() == 1 && CUSTOM_NO_ACCESS_SENTINEL.equals(managedDeptIds.get(0)))
                    && managedDeptIds.contains(dataId);
        }
        return true;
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
     * 清除指定用户的权限相关缓存。
     *
     * <p>同时删除按 Spring Cache 规则生成的 Redis 键（{@code cacheName::key}）
     * 与任务约定的字面量键，兼容直接使用 {@code permission:codes:{userId}} 形式的缓存。</p>
     *
     * @param userId 用户ID
     */
    public void clearUserPermissionCache(UUID userId) {
        if (userId == null) {
            return;
        }
        String id = userId.toString();
        // Spring Cache 的 Redis key 由 RedisSerializer.string() 生成，RedisUtil 使用 JDK 序列化键，
        // 直接 delete 字面量键是无效操作；必须通过 CacheManager 按缓存名 evict。
        String[] cacheNames = {"permission:codes", "permission:codes:empty", "menu:permissions", "menu:tree"};
        for (String cacheName : cacheNames) {
            try {
                Cache cache = cacheManager.getCache(cacheName);
                if (cache != null) {
                    cache.evict(id);
                }
            } catch (Exception e) {
                log.error("清除用户缓存失败: cache={}, userId={}", cacheName, userId, e);
            }
        }
        // 重要-2 闭环：API Key 认证的 LoginAccount 快照缓存（apikey:account:{accountId}，60s）同步失效。
        // 失效走「事务提交后」执行：避免清缓存后、提交前并发请求读到未提交前数据把旧快照回填进缓存。
        invalidateAccountSnapshotCache(userId);
        log.debug("清除用户权限缓存: userId={}", userId);
    }

    /**
     * 清除所有用户的权限相关缓存。
     *
     * <p>角色、权限或部门定义发生变化时会影响其下全部用户，直接清空整张缓存表，
     * 避免逐用户删除产生 N 次 Redis 往返。菜单与权限码缓存均由 Redis 缓存管理器托管，
     * 故通过 {@link CacheManager} 逐缓存 evict。</p>
     *
     * <p><b>重要-2 闭环</b>：同时使 API Key 认证的 LoginAccount 快照缓存（{@code apikey:account:*}）
     * 整体失效——不再逐账号删除（没有索引且会产生 N 次 Redis 往返），改为递增全局代际版本号
     * {@code apikey:account:gen}（O(1) 一次 Redis 命令让全部旧代际缓存失配）。角色权限/菜单/部门
     * 变更走的都是本方法（{@code SysRoleServiceImpl/SysRolePermissionServiceImpl/SysPermissionServiceImpl/
     * SysRoleMenuServiceImpl/SysDeptServiceImpl} 的 clearCache），因此「改角色权限/删菜单/改部门后
     * API Key 立即失权」在这一处统一闭环。失效在事务提交后执行（见 {@link #invalidateAllAccountSnapshotCaches()}）。</p>
     */
    public void clearAllUsersPermissionCache() {
        String[] cacheNames = {"permission:codes", "permission:codes:empty", "menu:permissions", "menu:tree"};
        for (String cacheName : cacheNames) {
            try {
                Cache cache = cacheManager.getCache(cacheName);
                if (cache != null) {
                    cache.clear();
                }
            } catch (Exception e) {
                // 缓存清理失败不能回滚已提交的数据库变更，也不能把成功操作变成 500。
                log.error("清空权限缓存失败: cache={}", cacheName, e);
            }
        }
        invalidateAllAccountSnapshotCaches();
        log.debug("已清除全部用户权限缓存");
    }

    // ---------- API Key LoginAccount 快照缓存失效（重要-2 闭环：版本号 + 事务提交后） ----------

    /**
     * 使「全部账号」的 API Key LoginAccount 快照缓存立即失效：递增全局代际版本号
     * {@code apikey:account:gen}（缓存条目里记录写入时的代际，读取时比对不一致即失配）。
     * 旧代际缓存立即失配，无需知道有哪些账号（O(1) 一次 INCR）。
     *
     * <p>若存在活动事务，注册 {@code afterCommit} 执行（提交前不清：提交前读到的仍是旧数据，
     * 提交后让新代际生效）；无事务时立即执行。失败只告警（TTL 60s 仅作失效失败兜底）。</p>
     */
    private void invalidateAllAccountSnapshotCaches() {
        if (redisUtil == null) {
            return;
        }
        runAfterCommit(() -> {
            try {
                redisUtil.incrementOrThrow(ApiKeyAuthenticatorImpl.ACCOUNT_CACHE_GEN_KEY, 1L);
            } catch (RuntimeException e) {
                log.warn("[API Key] 递增账号快照缓存代际失败（忽略，TTL 60s 兜底）", e);
            }
        });
    }

    /**
     * 使「指定账号」的 API Key LoginAccount 快照缓存立即失效：递增该账号的代际版本号
     * {@code apikey:account:gen:{accountId}}（缓存条目记录写入时的账号代际，读取时比对代际不一致即失配）。
     * 在事务提交后执行。
     */
    private void invalidateAccountSnapshotCache(UUID accountId) {
        if (accountId == null || redisUtil == null) {
            return;
        }
        runAfterCommit(() -> {
            try {
                redisUtil.incrementOrThrow(ApiKeyAuthenticatorImpl.ACCOUNT_CACHE_ACCOUNT_GEN_PREFIX + accountId, 1L);
            } catch (RuntimeException e) {
                log.warn("[API Key] 递增账号快照缓存代际失败（忽略，TTL 60s 兜底）: accountId={}", accountId, e);
            }
        });
    }

    /**
     * 在事务提交后执行缓存失效（无事务同步器时立即执行）：消除「清缓存后、事务提交前」的
     * 并发回填竞态（提交前任何请求读到的都是尚未提交前的旧数据，旧代际保持不变）。
     */
    private static void runAfterCommit(Runnable action) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            // 提交后才让新代际生效；异常只告警，不得影响已提交的结果
                            try {
                                action.run();
                            } catch (RuntimeException e) {
                                log.warn("[API Key] 事务提交后失效账号快照缓存异常（忽略，TTL 兜底）", e);
                            }
                        }
                    });
        } else {
            action.run();
        }
    }

}
