package com.ruanzh.orm;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.DataScopeConstants;
import com.ruanzh.context.LoginAccountContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 数据权限方言对请求级 {@link LoginAccountContext} 快照的读取：
 * 命中快照后不再逐条 SQL 调 Sa-Token（消除 Redis 往返）；缓存缺失/未登录/已登录无账户的失败关闭不变。
 */
class RuanDataPermissionDialectCacheTest {

    private RuanDataPermissionDialect dialect;

    @BeforeEach
    void setUp() {
        dialect = new RuanDataPermissionDialect();
        dialect.registerDeptScopedTable("sys_account", "dept_id");
        dialect.registerOwnerScopedTable("sys_account", "id");
    }

    @AfterEach
    void clear() {
        LoginAccountContext.clear();
    }

    private static LoginAccount deptScopedAccount() {
        LoginAccount account = new LoginAccount();
        account.setId(UUID.randomUUID());
        account.setDataScope(DataScopeConstants.DEPT_ONLY);
        account.setManagedDeptIds(Collections.singletonList(UUID.randomUUID()));
        return account;
    }

    @Test
    void cachedLoggedInSnapshot_injectsDeptConditionWithoutCallingSaTokenPerSql() {
        LoginAccount account = deptScopedAccount();
        // 直接绑定快照（不经过 StpUtil），模拟请求入口拦截器已解析
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            for (int i = 0; i < 5; i++) {
                QueryWrapper query = QueryWrapper.create().from("sys_account").where("a = 1");
                dialect.prepareAuth(query, OperateType.SELECT);
                String sql = query.toSQL();
                assertTrue(sql.contains("dept_id"), "应注入部门过滤: " + sql);
                assertTrue(sql.contains(account.getManagedDeptIds().get(0).toString()),
                        "应注入当前会话的受管部门: " + sql);
            }
            // 5 条 SQL 均从请求缓存读取，不触发任何 Sa-Token/Redis 调用
            stp.verify(StpUtil::isLogin, never());
            stp.verify(StpUtil::getSession, never());
        }
    }

    @Test
    void resolveOnceThenManySqls_StpUtilCalledExactlyOnce() {
        // 模拟请求入口：resolveAndBind() 解析一次，随后 5 条 SQL 全部命中快照
        UUID userId = UUID.randomUUID();
        LoginAccount account = deptScopedAccount();
        account.setId(userId);
        SaSession session = mock(SaSession.class);
        when(session.getModel(com.ruanzh.constant.Constants.LOGIN_USER_KEY, LoginAccount.class))
                .thenReturn(account);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            LoginAccountContext.resolveAndBind();
            for (int i = 0; i < 5; i++) {
                QueryWrapper query = QueryWrapper.create().from("sys_account").where("a = 1");
                dialect.prepareAuth(query, OperateType.SELECT);
                assertTrue(query.toSQL().contains("dept_id"), query.toSQL());
            }

            // 5 条 SQL 合计：登录校验 1 次、会话读取 1 次，而不是逐条 5 次
            stp.verify(StpUtil::isLogin, org.mockito.Mockito.times(1));
            stp.verify(StpUtil::getSession, org.mockito.Mockito.times(1));
        } finally {
            LoginAccountContext.clear();
        }
    }

    @Test
    void cachedLoggedInButNullAccount_failClosedWithOneEqualsZero() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, null));
        QueryWrapper query = QueryWrapper.create().from("sys_account").where("a = 1");

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            dialect.prepareAuth(query, OperateType.SELECT);

            assertTrue(query.toSQL().contains("1 = 0"), query.toSQL());
            stp.verify(StpUtil::isLogin, never());
            stp.verify(StpUtil::getSession, never());
        }
    }

    @Test
    void cachedAnonymousSnapshot_failClosedWithOneEqualsZero() {
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(false, null));
        QueryWrapper query = QueryWrapper.create().from("sys_account").where("a = 1");

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            dialect.prepareAuth(query, OperateType.SELECT);

            assertTrue(query.toSQL().contains("1 = 0"), query.toSQL());
            stp.verify(StpUtil::isLogin, never());
        }
    }

    @Test
    void cachedLoggedInSnapshot_alsoAppliesToSingleRowStringBuilderPath() {
        LoginAccount account = deptScopedAccount();
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        StringBuilder where = new StringBuilder("id = ?");

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            dialect.prepareAuth("public", "sys_account", where, OperateType.SELECT);
            assertTrue(where.toString().contains("dept_id"), where.toString());
            stp.verify(StpUtil::isLogin, never());
            stp.verify(StpUtil::getSession, never());
        }
    }

    @Test
    void noSnapshot_fallsBackToPerCallSaTokenLookup() {
        // 无请求快照（定时任务/@Async/单测）：沿用原逻辑，每 SQL 调 StpUtil
        SaSession session = mock(SaSession.class);
        LoginAccount account = deptScopedAccount();
        when(session.getModel(com.ruanzh.constant.Constants.LOGIN_USER_KEY, LoginAccount.class)).thenReturn(account);

        try (MockedStatic<StpUtil> stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getSession).thenReturn(session);

            QueryWrapper query = QueryWrapper.create().from("sys_account").where("a = 1");
            dialect.prepareAuth(query, OperateType.SELECT);
            assertTrue(query.toSQL().contains("dept_id"), query.toSQL());

            stp.verify(StpUtil::isLogin);
            stp.verify(StpUtil::getSession);
        }
    }

    @Test
    void snapshotValueEqualsExpectedDeptCondition() {
        LoginAccount account = deptScopedAccount();
        LoginAccountContext.bind(new LoginAccountContext.Snapshot(true, account));
        StringBuilder where = new StringBuilder("id = ?");

        dialect.prepareAuth("public", "sys_account", where, OperateType.SELECT);
        UUID deptId = account.getManagedDeptIds().get(0);
        assertEquals("id = ? AND (`dept_id` IN (UNHEX(REPLACE('" + deptId + "','-',''))))", where.toString());
    }
}
