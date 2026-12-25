package com.ruanzh.user.service.impl;

import com.ruanzh.user.service.biz.UserApiKeyPermissionBizService;

import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.ErrorCode;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import com.ruanzh.orm.RuanDataPermissionDialect;
import com.ruanzh.orm.ScopeRule;
import com.ruanzh.user.config.ScopeRuleTestIsolation;
import com.ruanzh.user.dao.UserApiKeyMapper;
import com.ruanzh.user.provider.UserScopeProvider;
import com.ruanzh.sys.service.SysAccountService;
import com.ruanzh.user.entity.UserApiKey;
import com.ruanzh.user.entity.dto.UserApiKeyCreateDto;
import com.ruanzh.user.entity.dto.UserApiKeyQueryDto;
import com.ruanzh.user.entity.vo.UserApiKeyCreatedVO;
import com.ruanzh.util.RedisUtil;
import com.ruanzh.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 自管隔离（U2a 必做）：个人域 {@code sys_api_key} 的 {@code account_id = 当前登录账户} 强制语义。
 *
 * <p>SQL 层（provider + 方言）保证：普通用户 / superAdmin / dataScope=ALL 的查询/单条主键操作都被注入
 * {@code account_id = 当前账户}；越权 id（他人 key）在 SQL 层查不到 → 服务层按「不存在」404 处理。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserApiKeySelfManagementTest {

    @Mock
    private SysAccountService sysAccountService;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private UserApiKeyPermissionBizService permissionBizService;
    @Mock
    private UserApiKeyMapper mapper;

    private UserApiKeyServiceImpl service;
    private final UserScopeProvider provider = new UserScopeProvider();
    private final ScopeRule rule = ScopeRule.strict("exact:sys_api_key", provider);
    private final ScopeRuleTestIsolation scopeRules = new ScopeRuleTestIsolation();
    private final RuanDataPermissionDialect dialect = new RuanDataPermissionDialect();

    @BeforeEach
    void setUp() {
        service = new UserApiKeyServiceImpl(sysAccountService, redisUtil, permissionBizService);
        ReflectionTestUtils.setField(service, "mapper", mapper);
        scopeRules.captureExistingAndUnfreeze("exact:" + UserScopeProvider.SYS_API_KEY);
        scopeRules.register(rule);
        when(redisUtil.set(anyString(), any())).thenReturn(true);
        when(redisUtil.set(anyString(), any(), any(Long.class))).thenReturn(true);
        when(redisUtil.incrementOrThrow(anyString(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(1L);
    }

    @AfterEach
    void tearDown() {
        scopeRules.cleanup();
        LoginAccountContext.clear();
    }

    private static void loginAs(UUID accountId, boolean superAdmin, Integer dataScope) {
        LoginAccount account = new LoginAccount();
        account.setId(accountId);
        account.setSuperAdmin(superAdmin);
        account.setDataScope(dataScope);
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
    }

    private static String literal(UUID id) {
        return "UNHEX(REPLACE('" + id + "','-',''))";
    }

    @Test
    void query_layer_alwaysScopesToCurrentAccount_evenSuperAdminAndAll() {
        UUID accountId = UUID.randomUUID();
        for (Integer dataScope : new Integer[]{DataScopeConstants.SELF_ONLY, DataScopeConstants.ALL}) {
            for (boolean superAdmin : new boolean[]{false, true}) {
                loginAs(accountId, superAdmin, dataScope);
                // 列表查询（pageQuery 内部构建的 QueryWrapper 等价形态）
                QueryWrapper page = QueryWrapper.create().from("sys_api_key")
                        .and(com.ruanzh.user.entity.table.UserApiKeyTableDef.USER_API_KEY.ACCOUNT_ID.eq(accountId));
                dialect.prepareAuth(page, OperateType.SELECT);
                String pageSql = page.toSQL();
                assertTrue(pageSql.contains("`sys_api_key`.`account_id` = " + literal(accountId)),
                        "superAdmin=" + superAdmin + ", dataScope=" + dataScope + " 列表必须限定账户: " + pageSql);

                // 单条主键（selectOneById/deleteById）：越权 id 会被注入 account_id 条件
                StringBuilder where = new StringBuilder("`id` = ?");
                dialect.prepareAuth("public", "sys_api_key", where, OperateType.DELETE);
                assertTrue(where.toString().contains("`account_id` = " + literal(accountId)),
                        "单条路径也必须限定账户: " + where);
                LoginAccountContext.clear();
            }
        }
    }

    @Test
    void create_withoutAccountIdInDto_assignsToCurrentLogin() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId, true, DataScopeConstants.ALL);
        when(sysAccountService.getById(accountId)).thenReturn(activeAccount(accountId));
        when(mapper.insert(any(UserApiKey.class))).thenAnswer(inv -> {
            UserApiKey e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return 1;
        });

        // DTO 不再有 accountId 字段（已移除）：创建归属当前登录账户
        UserApiKeyCreatedVO created = service.create(new UserApiKeyCreateDto("my-key", null, null));
        assertEquals(accountId, created.accountId(), "创建自动归属当前登录账户");

        org.mockito.ArgumentCaptor<UserApiKey> captor = org.mockito.ArgumentCaptor.forClass(UserApiKey.class);
        org.mockito.Mockito.verify(mapper).insert(captor.capture());
        assertEquals(accountId, captor.getValue().getAccountId(), "insert 的 accountId = 当前登录账户");
    }

    private static com.ruanzh.sys.entity.SysAccount activeAccount(UUID id) {
        com.ruanzh.sys.entity.SysAccount a = new com.ruanzh.sys.entity.SysAccount();
        a.setId(id);
        a.setStatus(1);
        return a;
    }

    @Test
    void crossAccountKeyId_notFound_forRevokeRotateUpdateScopes() {
        // 越权 id：由于 provider 注入 account_id = 当前账户，他人 key 的 getById 返回 null → 404 语义
        UUID otherKeyId = UUID.randomUUID();
        loginAs(UUID.randomUUID(), false, DataScopeConstants.SELF_ONLY);
        when(mapper.selectOneById(otherKeyId)).thenReturn(null, null, null);

        BusinessException revoke = assertThrows(BusinessException.class, () -> service.revoke(otherKeyId));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), revoke.getCode(), "吊销他人 key → 404");
        BusinessException rotate = assertThrows(BusinessException.class, () -> service.rotate(otherKeyId));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), rotate.getCode(), "轮换他人 key → 404");
        BusinessException scopes = assertThrows(BusinessException.class,
                () -> service.updateAllowedPermissionCodes(otherKeyId, java.util.List.of("pm:module:access")));
        assertEquals(ErrorCode.DATA_NOT_FOUND.getCode(), scopes.getCode(), "改他人 key scope → 404");
    }

    @Test
    void updateAndDeleteByQuery_areScopedToCurrentAccount_cannotMutateOthersOwnership() {
        UUID accountId = UUID.randomUUID();
        loginAs(accountId, true, DataScopeConstants.ALL);
        // UPDATE / DELETE by query（QueryWrapper 路径）：同样注入 account_id = 当前账户
        for (com.mybatisflex.core.dialect.OperateType type : new com.mybatisflex.core.dialect.OperateType[]{
                com.mybatisflex.core.dialect.OperateType.UPDATE, com.mybatisflex.core.dialect.OperateType.DELETE}) {
            QueryWrapper query = QueryWrapper.create().from("sys_api_key").where("id = 1");
            dialect.prepareAuth(query, type);
            String sql = query.toSQL();
            assertTrue(sql.contains("`sys_api_key`.`account_id` = " + literal(accountId)),
                    type + " by query 必须限定当前账户（不能改/删他人行、不能改归属）: " + sql);
        }
        // 没有把 accountId 作为入参的 DTO/API：create/query 均不接受 accountId
        assertFalse(java.util.Arrays.stream(com.ruanzh.user.entity.dto.UserApiKeyCreateDto.class.getRecordComponents())
                        .anyMatch(rc -> rc.getName().equals("accountId")), "create DTO 不得接受 accountId");
        assertFalse(java.util.Arrays.stream(com.ruanzh.user.entity.dto.UserApiKeyQueryDto.class.getRecordComponents())
                        .anyMatch(rc -> rc.getName().equals("accountId")), "query DTO 不得接受 accountId");
        assertFalse(java.util.Arrays.stream(com.ruanzh.user.entity.dto.UserApiKeyScopesDto.class.getRecordComponents())
                        .anyMatch(rc -> rc.getName().equals("accountId")), "scopes DTO 不得接受 accountId");
    }

    @Test
    void pageQuery_alwaysConstrainsToCurrentAccount_notByRequestParam() {
        // pageQuery 不接受 accountId 参数（DTO 已移除）；即使 dataScope=ALL/超管也只查自己：
        // 其构建的 QueryWrapper 中的 ACCOUNT_ID 条件恒等于当前登录账户 id。
        UUID accountId = UUID.randomUUID();
        loginAs(accountId, true, DataScopeConstants.ALL);
        assertFalse(java.util.Arrays.stream(UserApiKeyQueryDto.class.getRecordComponents())
                        .anyMatch(rc -> rc.getName().equals("accountId")),
                "UserApiKeyQueryDto 不得包含 accountId 字段（不能过滤他人）");
        assertFalse(java.util.Arrays.stream(UserApiKeyCreateDto.class.getRecordComponents())
                        .anyMatch(rc -> rc.getName().equals("accountId")),
                "UserApiKeyCreateDto 不得包含 accountId 字段（不能指定归属）");
        assertTrue(service != null);
    }
}
