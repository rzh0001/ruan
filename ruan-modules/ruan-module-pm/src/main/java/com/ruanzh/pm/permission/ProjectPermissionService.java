package com.ruanzh.pm.permission;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.auth.apikey.ApiKeyAuthException;
import com.ruanzh.auth.apikey.ApiKeyIdentity;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.context.SystemContext;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.pm.constant.PmPermissionCodes;
import com.ruanzh.pm.dao.PmProjectMapper;
import com.ruanzh.pm.dao.PmProjectMemberMapper;
import com.ruanzh.pm.entity.PmProject;
import com.ruanzh.pm.entity.PmProjectMember;
import com.ruanzh.sys.constant.PermissionConstants;
import com.ruanzh.sys.dao.SysPermissionMapper;
import com.ruanzh.sys.dao.SysRoleMapper;
import com.ruanzh.sys.dao.SysRolePermissionMapper;
import com.ruanzh.sys.entity.SysPermission;
import com.ruanzh.sys.entity.SysRole;
import com.ruanzh.sys.entity.SysRolePermission;
import com.ruanzh.web.config.CacheConfig;
import com.ruanzh.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.ruanzh.pm.entity.table.PmProjectMemberTableDef.PM_PROJECT_MEMBER;
import static com.ruanzh.pm.entity.table.PmProjectTableDef.PM_PROJECT;
import static com.ruanzh.sys.entity.table.SysPermissionTableDef.SYS_PERMISSION;
import static com.ruanzh.sys.entity.table.SysRolePermissionTableDef.SYS_ROLE_PERMISSION;
import static com.ruanzh.sys.entity.table.SysRoleTableDef.SYS_ROLE;

/**
 * 项目域动态权限服务（方案 A：系统角色 + 项目角色串联，项目权限动态查）。
 *
 * <p><b>判定链路</b>：以 {@code (accountId, projectId)} 查 {@code pm_project_member}（当前有效成员）
 * 拿 {@code role_id} → 查 {@code sys_role}（必须 {@code scope=project}、{@code status=1}，否则无权限）
 * → 查 {@code sys_role_permission} → {@code sys_permission} 得该角色权限码集合。元数据表
 * {@code sys_role} / {@code sys_role_permission} / {@code sys_permission} 已在方言 {@code EXEMPT_TABLES}
 * 豁免，全部走 QueryWrapper + TableDef（不新增原生 {@code @Select}，不撞 NativeSelectGuard 门禁），
 * 也不使用 {@code runAsInternal}（PRD §5.8.2(3)）。</p>
 *
 * <p><b>缓存</b>：{@code (accountId, projectId) → Set<权限码>} 存 Redis {@code pm:project:permissions}
 * 缓存（TTL 60 秒 + 抖动，见 {@link CacheConfig#CACHE_PM_PROJECT_PERMISSIONS}）。清缓存触发点：
 * 成员角色变更/移出、项目删除、角色权限码变更、角色启停、账号停用——经 {@link #evict} /
 * {@link #evictByRole} / {@link #evictByAccount} 在<b>事务提交后</b>（afterCommit）显式 evict；
 * Redis 故障 fail-closed（不可用时拒绝，不返回可能过期的权限）。60 秒 TTL 是清缓存失败时的最大陈旧窗口。</p>
 *
 * <p><b>错误语义</b>：无成员记录或项目不存在/已逻辑删 → 404（{@code ErrorCode.NOT_FOUND}）；
 * 是成员但没有所需权限码（含角色停用/删除、权限码停用）→ 403（{@code ErrorCode.FORBIDDEN}）；
 * 未登录/缺登录账户快照 → 401；缓存/权限数据不可用 → 503（fail-closed）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class ProjectPermissionService {

    /** 缓存名：{@code (accountId, projectId) → Set<权限码>}。 */
    public static final String PERMISSION_CACHE_NAME = CacheConfig.CACHE_PM_PROJECT_PERMISSIONS;

    /** 未登录/缺登录账户快照提示。 */
    private static final String MSG_UNAUTHENTICATED = "未登录或缺少登录账户快照";

    private final PmProjectMapper pmProjectMapper;
    private final PmProjectMemberMapper pmProjectMemberMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final CacheManager cacheManager;

    public ProjectPermissionService(PmProjectMapper pmProjectMapper,
                                    PmProjectMemberMapper pmProjectMemberMapper,
                                    SysRoleMapper sysRoleMapper,
                                    SysRolePermissionMapper sysRolePermissionMapper,
                                    SysPermissionMapper sysPermissionMapper,
                                    CacheManager cacheManager) {
        this.pmProjectMapper = pmProjectMapper;
        this.pmProjectMemberMapper = pmProjectMemberMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysRolePermissionMapper = sysRolePermissionMapper;
        this.sysPermissionMapper = sysPermissionMapper;
        this.cacheManager = cacheManager;
    }

    // ======================= 动态查项目权限 =======================

    /**
     * 判断指定账户在指定项目上是否拥有某项目域权限码（动态查）。
     *
     * @param accountId 账户 ID
     * @param projectId 项目 ID
     * @param code      项目域权限码（如 {@code pm:task:create}）
     * @return true=是有效成员且角色权限码集合包含该码
     */
    public boolean hasPermission(UUID accountId, UUID projectId, String code) {
        if (accountId == null || projectId == null || code == null || code.isBlank()) {
            return false;
        }
        // API Key 请求：先判 code ∈ key.allowedPermissionCodes，且缺快照/身份一律 403 fail-closed
        if (ApiKeyIdentity.isApiKeyRequest()) {
            requireApiKeySnapshotAndPermission(code);
        }
        try {
            Set<String> codes = permissionsOf(accountId, projectId);
            return codes != null && codes.contains(code);
        } catch (BusinessException e) {
            // 404（非成员/项目不存在）或 503（缓存不可用，fail-closed）一律视为无权限
            return false;
        }
    }

    /**
     * 断言当前登录账户在指定项目上拥有某项目域权限码。
     *
     * <p>无成员记录或项目已逻辑删 → 404；是成员但无权限码 → 403；缺登录快照 → 401；
     * 缓存/权限数据不可用 → 503（fail-closed）。</p>
     *
     * @param projectId 项目 ID
     * @param code      项目域权限码
     * @throws BusinessException 鉴权失败
     */
    public void require(UUID projectId, String code) {
        // API Key 请求：先判快照与 code ∈ key.allowedPermissionCodes（缺任一一律 403 fail-closed）
        if (ApiKeyIdentity.isApiKeyRequest()) {
            requireApiKeySnapshotAndPermission(code);
        }
        UUID accountId = currentAccountId();
        if (accountId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, MSG_UNAUTHENTICATED);
        }
        if (projectId == null || code == null || code.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "项目ID与权限码不能为空");
        }
        Set<String> codes = permissionsOf(accountId, projectId);
        if (codes == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员");
        }
        if (!codes.contains(code)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无项目权限: " + code);
        }
    }

    /**
     * 断言当前登录账户可"读"指定项目：项目成员 / superAdmin / {@code pm:project:manage} 持有者
     * （读操作规则：项目内任一角色可读；系统管理员/全局管理码按数据权限方言放行可读任意项目）。
     *
     * <p>判定通过数据权限过滤后的 {@code pm_project} 查询实现（{@code PmProjectScopeProvider}）：
     * 项目成员 → {@code id IN (成员项目)}；superAdmin / {@code pm:project:manage} → {@code 1=1}；
     * 其余非成员 → 过滤为空。项目不存在/已逻辑删/不可见 → 404。</p>
     *
     * @param projectId 项目 ID
     * @return 可见的项目实体
     * @throws BusinessException 401 未登录/缺登录快照；400 项目ID为空；404 项目不存在或不可见
     */
    public PmProject requireVisibleProject(UUID projectId) {
        UUID accountId = currentAccountId();
        if (accountId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, MSG_UNAUTHENTICATED);
        }
        if (projectId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "项目ID不能为空");
        }
        PmProject project = pmProjectMapper == null ? null
                : pmProjectMapper.selectOneByQuery(QueryWrapper.create().where(PM_PROJECT.ID.eq(projectId)));
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或不可见");
        }
        return project;
    }

    /**
     * 当前登录账户是否持有指定系统域权限码（含 superAdmin / 通配 {@code *}）：
     * 读请求级 {@code LoginAccountContext} 快照的 {@code LoginAccount.permissions}（web 与 API Key 同一口径，
     * 与 {@code @RequirePermission} 判定一致）。
     *
     * <p>用于"项目域权限码 <b>或</b> 系统域码"的端点判权（如 {@code pm:project:update} 或
     * {@code pm:project:manage}）；项目域码仍统一经 {@link #require(UUID, String)} 按 projectId 动态查。</p>
     *
     * @param code 系统域权限码（如 {@code pm:project:manage}）
     * @return true=持有（或 superAdmin/通配）
     */
    public boolean hasSystemPermission(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        // API Key 请求：系统域绕过码也须在 key.allowedPermissionCodes 内，超管 "*" 不穿透
        if (ApiKeyIdentity.isApiKeyRequest()) {
            ApiKeyIdentity identity = ApiKeyIdentity.current();
            if (identity == null || !identity.allows(code)) {
                return false;
            }
        }
        LoginAccount account = currentAccountOrNull();
        if (account == null) {
            return false;
        }
        if (Boolean.TRUE.equals(account.getSuperAdmin())) {
            return true;
        }
        Set<String> permissions = account.getPermissions();
        return permissions != null && (permissions.contains(code) || permissions.contains("*"));
    }

    /**
     * API Key 请求的功能权限码上限校验（web 请求直接放行）：
     * 先判 {@code code ∈ key.allowedPermissionCodes}，严格字面量（超管 {@code "*"} 不穿透、空集 fail-closed）。
     *
     * @throws ApiKeyAuthException 403：身份缺失或不在 key 允许集合内
     */
    public void requireApiKeyPermission(String code) {
        if (!ApiKeyIdentity.isApiKeyRequest()) {
            return;
        }
        ApiKeyIdentity identity = ApiKeyIdentity.current();
        if (identity == null) {
            throw ApiKeyAuthException.forbidden("API Key 身份缺失");
        }
        if (!identity.allows(code)) {
            throw ApiKeyAuthException.forbidden("API Key 无此接口权限码: " + code);
        }
    }

    /**
     * API Key 请求的多个候选权限码「任一命中」校验（web 请求直接放行）：
     * 用于非成员也可调用的写端点（如申请加入），申请人尚无目标项目角色，只判 {@code key.allowedPermissionCodes}
     * 是否包含任一指定写码（严格字面量，超管 {@code "*"} 不穿透）；全部不含或身份缺失 → 403。
     *
     * @param codes 候选权限码
     * @throws ApiKeyAuthException 403：身份缺失或候选权限码均不在 key 允许集合内
     */
    public void requireAnyApiKeyPermission(String... codes) {
        if (!ApiKeyIdentity.isApiKeyRequest()) {
            return;
        }
        ApiKeyIdentity identity = ApiKeyIdentity.current();
        if (identity == null) {
            throw ApiKeyAuthException.forbidden("API Key 身份缺失");
        }
        if (codes != null) {
            for (String code : codes) {
                if (identity.allows(code)) {
                    return;
                }
            }
        }
        throw ApiKeyAuthException.forbidden("API Key 无此操作所需的写权限码");
    }

    /**
     * API Key 请求的细粒度读码校验（web 请求直接放行，维持既有数据权限过滤行为）。
     *
     * <p>API Key 读接口必须显式指定 {@code projectId}，先判 {@code code ∈ key.allowedPermissionCodes}
     * （超管 {@code "*"} 不穿透、缺身份 403），再按 {@code (accountId, projectId)} 判目标项目角色权限码；
     * 不传 {@code projectId} 一律 403（禁止 API Key 以空筛选跨项目读取）。</p>
     *
     * @param projectId 目标项目 ID（API Key 请求必填）
     * @param code      项目域细粒度读码（如 {@code pm:badcase:read}）
     * @throws ApiKeyAuthException 403：API Key 身份缺失、未传 projectId 或 key 未允许该读码
     * @throws BusinessException   404 非成员/项目不存在；403 项目角色无该读码
     */
    public void requireApiKeyProjectRead(UUID projectId, String code) {
        if (!ApiKeyIdentity.isApiKeyRequest()) {
            return;
        }
        if (ApiKeyIdentity.current() == null) {
            throw ApiKeyAuthException.forbidden("API Key 身份缺失");
        }
        if (projectId == null) {
            throw ApiKeyAuthException.forbidden("API Key 读取必须指定 projectId");
        }
        require(projectId, code);
    }

    /** API Key 请求：先判身份与登录账户快照，任一缺失一律 403 fail-closed（web 请求直接放行）。 */
    public void requireApiKeySnapshot() {
        if (!ApiKeyIdentity.isApiKeyRequest()) {
            return;
        }
        if (ApiKeyIdentity.current() == null || currentAccountOrNull() == null) {
            throw ApiKeyAuthException.forbidden("API Key 身份或登录账户快照缺失");
        }
    }

    /** API Key 请求：同时校验登录快照与 key 权限码上限，任一缺失一律 403 fail-closed。 */
    private void requireApiKeySnapshotAndPermission(String code) {
        requireApiKeySnapshot();
        requireApiKeyPermission(code);
    }

    /**
     * 当前登录账户快照（优先 {@code LoginAccountContext}；无快照/未登录返回 null）。
     */
    public LoginAccount currentAccountOrNull() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot == null || !snapshot.loggedIn() || snapshot.loginAccount() == null) {
            return null;
        }
        return snapshot.loginAccount();
    }

    /**
     * 当前登录账户 ID；无快照/未登录/账户缺 ID → 401（fail-closed）。
     *
     * @return 当前登录账户 UUID
     * @throws BusinessException 401 未登录或缺少登录账户快照
     */
    public UUID requireCurrentAccountId() {
        LoginAccount account = currentAccountOrNull();
        if (account == null || account.getId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, MSG_UNAUTHENTICATED);
        }
        return account.getId();
    }

    /**
     * 获取指定账户在指定项目上的项目域权限码集合（带 Redis 缓存）。
     *
     * @return 权限码集合（成员有效时非 null，可能为空集）；{@code null} 表示无成员记录或项目不存在/已删
     * @throws BusinessException 503：缓存或权限数据不可用（fail-closed）
     */
    public Set<String> permissionsOf(UUID accountId, UUID projectId) {
        if (accountId == null || projectId == null) {
            return null;
        }
        String cacheKey = cacheKey(accountId, projectId);
        Cache cache = requireCache();
        Set<String> cached = readCache(cache, cacheKey);
        if (cached != null) {
            return cached;
        }
        Set<String> loaded = loadFromDatabase(accountId, projectId);
        if (loaded != null) {
            writeCache(cache, cacheKey, loaded);
        }
        return loaded;
    }

    /**
     * 当前登录账户在指定项目上的项目域权限码集合（等价于 {@code permissionsOf(currentAccountId, projectId)}）。
     *
     * @param projectId 项目 ID
     * @return 权限码集合；null 表示无成员/项目不存在或已删/未登录
     */
    public Set<String> currentPermissionsOf(UUID projectId) {
        UUID accountId = currentAccountId();
        if (accountId == null) {
            return null;
        }
        return permissionsOf(accountId, projectId);
    }

    /**
     * 判断当前登录账户是否是指定项目的 owner（{@code role_code=project_owner}）。
     *
     * <p>owner 专属动作（删本项目、转让 owner）必须校验成员角色编码 = {@code project_owner}，
     * 不能只凭项目权限码（{@code pm:project:manage} 不自动获得项目角色；{@code project_admin} 也有
     * {@code pm:member:update}）。无成员/项目不存在/已删 → 返回 false。</p>
     *
     * @param accountId 账户 ID
     * @param projectId 项目 ID
     * @return true=该账户是项目 owner
     */
    public boolean isProjectOwner(UUID accountId, UUID projectId) {
        String roleCode = roleCodeOf(accountId, projectId);
        return PmPermissionCodes.ROLE_PROJECT_OWNER.equals(roleCode);
    }

    /**
     * 断言当前登录账户是指定项目的 owner（owner 专属动作：删本项目、转让 owner）。
     *
     * <p><b>API Key 契约锁定</b>：API Key 请求除保留 {@code role_code=project_owner} 外，
     * 还必须要求 {@code pm:project:update} 在 {@code key.allowedPermissionCodes} 内，否则 403
     * （owner 角色本身持有 {@code pm:project:update}；系统域 {@code pm:project:manage} 明确不含删项目）。
     * 缺 {@code LoginAccountContext.Snapshot} 或 {@code ApiKeyIdentity} 一律 403 fail-closed。</p>
     *
     * @param projectId 项目 ID
     * @throws ApiKeyAuthException 403：API Key 无此接口权限码或身份缺失
     * @throws BusinessException 404 无成员/项目不存在；403 非 owner
     */
    public void requireProjectOwner(UUID projectId) {
        // API Key 请求：先判快照与契约锁定码 pm:project:update ∈ key.allowedPermissionCodes
        if (ApiKeyIdentity.isApiKeyRequest()) {
            requireApiKeySnapshotAndPermission(PmPermissionCodes.PROJECT_UPDATE);
        }
        UUID accountId = currentAccountId();
        if (accountId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, MSG_UNAUTHENTICATED);
        }
        if (projectId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "项目ID不能为空");
        }
        PmProjectMember member = findMember(accountId, projectId);
        if (member == null || !projectExists(projectId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "项目不存在或你不是项目成员");
        }
        SysRole role = sysRoleMapper == null ? null : sysRoleMapper.selectOneById(member.getRoleId());
        if (role == null || !isEffectiveProjectRole(role)
                || !PmPermissionCodes.ROLE_PROJECT_OWNER.equals(role.getRoleCode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅项目负责人可执行该操作");
        }
    }

    /**
     * 指定账户在指定项目上的成员角色编码（{@code project_owner/project_admin/project_member} 或自定义角色
     * 的 {@code role_code}）；无成员/项目不存在/角色失效返回 null。
     *
     * @param accountId 账户 ID
     * @param projectId 项目 ID
     * @return 角色编码或 null
     */
    public String roleCodeOf(UUID accountId, UUID projectId) {
        if (accountId == null || projectId == null) {
            return null;
        }
        PmProjectMember member = findMember(accountId, projectId);
        if (member == null || !projectExists(projectId)) {
            return null;
        }
        SysRole role = sysRoleMapper == null ? null : sysRoleMapper.selectOneById(member.getRoleId());
        if (role == null || !isEffectiveProjectRole(role)) {
            return null;
        }
        return role.getRoleCode();
    }

    // ======================= 缓存失效（afterCommit） =======================

    /**
     * 失效单个 {@code (accountId, projectId)} 的权限缓存（事务提交后执行）。
     * 触发点：成员角色变更、移出成员、成员审批通过等。
     */
    public void evict(UUID accountId, UUID projectId) {
        if (accountId == null || projectId == null) {
            return;
        }
        String cacheKey = cacheKey(accountId, projectId);
        runAfterCommit(() -> evictKey(cacheKey));
    }

    /**
     * 按角色失效其全部成员的权限缓存（事务提交后执行）：按 {@code role_id} 反查
     * {@code pm_project_member} 受影响成员，逐个 evict {@code (account_id, project_id)}。
     * 触发点：角色权限码变更、角色停用/删除。
     */
    public void evictByRole(UUID roleId) {
        if (roleId == null) {
            return;
        }
        runAfterCommit(() -> {
            List<PmProjectMember> members = listMembersByRole(roleId);
            for (PmProjectMember member : members) {
                if (member.getAccountId() != null && member.getProjectId() != null) {
                    evictKey(cacheKey(member.getAccountId(), member.getProjectId()));
                }
            }
        });
    }

    /**
     * 按项目失效其全部成员的权限缓存（事务提交后执行）。
     * 触发点：项目逻辑删。
     */
    public void evictByProject(UUID projectId) {
        if (projectId == null) {
            return;
        }
        runAfterCommit(() -> {
            List<PmProjectMember> members = listMembersByProject(projectId);
            for (PmProjectMember member : members) {
                if (member.getAccountId() != null) {
                    evictKey(cacheKey(member.getAccountId(), projectId));
                }
            }
        });
    }

    /**
     * 按账户失效其所有项目的权限缓存（事务提交后执行）。
     * 触发点：账号停用、账号角色变更。
     */
    public void evictByAccount(UUID accountId) {
        if (accountId == null) {
            return;
        }
        runAfterCommit(() -> {
            List<PmProjectMember> members = listMembersByAccount(accountId);
            for (PmProjectMember member : members) {
                if (member.getProjectId() != null) {
                    evictKey(cacheKey(accountId, member.getProjectId()));
                }
            }
        });
    }

    /**
     * 失效全部项目权限缓存（事务提交后执行）：全量成员对 + 当前项目对逐个 evict。
     * 触发点：权限码全局变更（谨慎使用，成员量大时优先 {@link #evictByRole}）。
     */
    public void evictAll() {
        runAfterCommit(() -> {
            List<PmProjectMember> members = listAllMembers();
            for (PmProjectMember member : members) {
                if (member.getAccountId() != null && member.getProjectId() != null) {
                    evictKey(cacheKey(member.getAccountId(), member.getProjectId()));
                }
            }
        });
    }

    // ======================= 内部：数据查询（QueryWrapper + TableDef） =======================

    /**
     * 从数据库加载权限码集合：成员记录 → 项目有效 → 角色有效（scope=project & status=1）→ 角色权限码集合。
     *
     * @return null = 非成员或项目不存在/已逻辑删；否则返回权限码集合（可能为空集）
     */
    private Set<String> loadFromDatabase(UUID accountId, UUID projectId) {
        PmProjectMember member = findMember(accountId, projectId);
        if (member == null || !projectExists(projectId)) {
            return null;
        }
        SysRole role = sysRoleMapper == null ? null : sysRoleMapper.selectOneById(member.getRoleId());
        if (role == null || !isEffectiveProjectRole(role)) {
            // 角色已删除/停用/非项目角色：成员存在但无任何项目权限码（require → 403；fail-closed）
            return Collections.emptySet();
        }
        List<SysRolePermission> rolePermissions = sysRolePermissionMapper == null ? null
                : sysRolePermissionMapper.selectListByQuery(QueryWrapper.create()
                        .where(SYS_ROLE_PERMISSION.ROLE_ID.eq(role.getId())));
        if (rolePermissions == null || rolePermissions.isEmpty()) {
            return Collections.emptySet();
        }
        Set<UUID> permissionIds = new LinkedHashSet<>();
        for (SysRolePermission rp : rolePermissions) {
            if (rp != null && rp.getPermissionId() != null) {
                permissionIds.add(rp.getPermissionId());
            }
        }
        if (permissionIds.isEmpty()) {
            return Collections.emptySet();
        }
        List<SysPermission> permissions = sysPermissionMapper == null ? null
                : sysPermissionMapper.selectListByQuery(QueryWrapper.create()
                        .where(SYS_PERMISSION.ID.in(permissionIds))
                        .and(SYS_PERMISSION.STATUS.eq(1)));
        Set<String> codes = new LinkedHashSet<>();
        if (permissions != null) {
            for (SysPermission permission : permissions) {
                if (permission != null && permission.getPermissionCode() != null
                        && !permission.getPermissionCode().isBlank()) {
                    codes.add(permission.getPermissionCode());
                }
            }
        }
        return codes;
    }

    /** 查当前有效成员记录（{@code account_id + project_id}；逻辑删自动过滤 deleted=0）。 */
    private PmProjectMember findMember(UUID accountId, UUID projectId) {
        if (pmProjectMemberMapper == null) {
            return null;
        }
        return pmProjectMemberMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(accountId))
                .and(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId)));
    }

    /** 项目是否存在且未逻辑删（逻辑删自动过滤 deleted=0）。 */
    private boolean projectExists(UUID projectId) {
        if (pmProjectMapper == null) {
            return false;
        }
        return pmProjectMapper.selectOneByQuery(QueryWrapper.create()
                .where(PM_PROJECT.ID.eq(projectId))) != null;
    }

    /** 角色是否有效项目角色：{@code scope=project} 且 {@code status=1}（停用/删除 fail-closed）。 */
    static boolean isEffectiveProjectRole(SysRole role) {
        return role != null
                && PermissionConstants.RoleScope.PROJECT.equals(role.getScope())
                && Integer.valueOf(1).equals(role.getStatus());
    }

    private List<PmProjectMember> listMembersByRole(UUID roleId) {
        if (pmProjectMemberMapper == null) {
            return List.of();
        }
        List<PmProjectMember> list = listMembersInternal(() -> pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ROLE_ID.eq(roleId))));
        return list == null ? List.of() : list;
    }

    private List<PmProjectMember> listMembersByProject(UUID projectId) {
        if (pmProjectMemberMapper == null) {
            return List.of();
        }
        List<PmProjectMember> list = listMembersInternal(() -> pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.PROJECT_ID.eq(projectId))));
        return list == null ? List.of() : list;
    }

    private List<PmProjectMember> listMembersByAccount(UUID accountId) {
        if (pmProjectMemberMapper == null) {
            return List.of();
        }
        List<PmProjectMember> list = listMembersInternal(() -> pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()
                .where(PM_PROJECT_MEMBER.ACCOUNT_ID.eq(accountId))));
        return list == null ? List.of() : list;
    }

    private List<PmProjectMember> listAllMembers() {
        if (pmProjectMemberMapper == null) {
            return List.of();
        }
        List<PmProjectMember> list = listMembersInternal(() -> pmProjectMemberMapper.selectListByQuery(QueryWrapper.create()));
        return list == null ? List.of() : list;
    }

    // ======================= 内部：缓存读写（fail-closed） =======================

    /** 缓存 key：{@code accountId:projectId}（accountId 可为 null 表示项目维度占位）。 */
    static String cacheKey(UUID accountId, UUID projectId) {
        return (accountId == null ? "-" : accountId.toString()) + ":" + (projectId == null ? "-" : projectId.toString());
    }

    /** 取权限缓存；CacheManager/Cache 不可用 → 503 fail-closed（绝不静默跳过缓存）。 */
    private Cache requireCache() {
        if (cacheManager == null) {
            throw new BusinessException(503, "项目权限缓存不可用，请稍后重试");
        }
        Cache cache;
        try {
            cache = cacheManager.getCache(PERMISSION_CACHE_NAME);
        } catch (RuntimeException e) {
            log.warn("[PM 项目权限] 获取权限缓存失败（fail-closed）", e);
            throw new BusinessException(503, "项目权限缓存不可用，请稍后重试");
        }
        if (cache == null) {
            log.warn("[PM 项目权限] 未配置权限缓存 {}（fail-closed）", PERMISSION_CACHE_NAME);
            throw new BusinessException(503, "项目权限缓存不可用，请稍后重试");
        }
        return cache;
    }

    /** 读缓存；Redis 异常 → 503 fail-closed；类型不符按未命中处理。 */
    @SuppressWarnings("unchecked")
    private Set<String> readCache(Cache cache, String key) {
        try {
            Cache.ValueWrapper wrapper = cache.get(key);
            if (wrapper == null) {
                return null;
            }
            Object value = wrapper.get();
            if (value instanceof Set<?> set) {
                Set<String> result = new LinkedHashSet<>();
                for (Object item : set) {
                    if (item != null) {
                        result.add(String.valueOf(item));
                    }
                }
                return result;
            }
            return null;
        } catch (RuntimeException e) {
            log.warn("[PM 项目权限] 读取权限缓存失败（fail-closed）: key={}", key, e);
            throw new BusinessException(503, "项目权限缓存不可用，请稍后重试");
        }
    }

    /** 写缓存；Redis 异常 → 503 fail-closed（已查到的结果也按不可用处理，不返回可能过期数据）。 */
    private void writeCache(Cache cache, String key, Set<String> codes) {
        try {
            cache.put(key, new LinkedHashSet<>(codes));
        } catch (RuntimeException e) {
            log.warn("[PM 项目权限] 写入权限缓存失败（fail-closed）: key={}", key, e);
            throw new BusinessException(503, "项目权限缓存不可用，请稍后重试");
        }
    }

    /** evict 单个缓存 key；失败只告警（60s TTL 兜底）。 */
    private void evictKey(String key) {
        try {
            if (cacheManager == null) {
                return;
            }
            Cache cache = cacheManager.getCache(PERMISSION_CACHE_NAME);
            if (cache != null) {
                cache.evict(key);
            }
        } catch (RuntimeException e) {
            log.warn("[PM 项目权限] 清除权限缓存失败（忽略，TTL 60s 兜底）: key={}", key, e);
        }
    }

    /** 当前登录账户 ID：优先请求级快照（web/API Key 统一），缺快照/未登录返回 null（fail-closed）。 */
    private static UUID currentAccountId() {
        LoginAccountContext.Snapshot snapshot = LoginAccountContext.get();
        if (snapshot == null || !snapshot.loggedIn() || snapshot.loginAccount() == null) {
            return null;
        }
        LoginAccount account = snapshot.loginAccount();
        return account.getId();
    }

    /**
     * 事务提交后执行（无活动事务时立即执行）：消除「清缓存后、事务提交前」并发回填旧数据的竞态；
     * 异常只告警，不得影响已提交的业务结果（60s TTL 兜底）。
     */
    private static void runAfterCommit(Runnable action) {
        Runnable safe = () -> {
            try {
                action.run();
            } catch (RuntimeException e) {
                log.warn("[PM 项目权限] 事务提交后清权限缓存异常（忽略，TTL 60s 兜底）", e);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safe.run();
                }
            });
        } else {
            safe.run();
        }
    }

    /**
     * 内部身份读取成员表（仅用于缓存失效枚举 {@code (account_id, project_id)} 对，不返回用户数据）：
     * 成员表受项目维度数据过滤（非超管只能看到自己相关行），按 role_id/全量反查受影响成员需
     * 系统内部身份才能枚举全量，与「删除主表时清理关联行」的 internal 语义一致。
     */
    private List<PmProjectMember> listMembersInternal(java.util.function.Supplier<List<PmProjectMember>> supplier) {
        return SystemContext.callAsInternal(supplier);
    }
}
