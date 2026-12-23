package com.ruanzh.orm;

import com.mybatisflex.core.dialect.OperateType;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.context.SystemContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 认证上下文（AUTH_CONTEXT）逐表判定（§2 方言改造顺序 + §6 用例 7③/④）：
 * 白名单表跳过、非白名单业务表注入 1=0、JOIN 含业务表 1=0、单条主键路径一致；
 * 白名单含 sys_account_dept（DataScopeMergeService 查它）。
 */
class RuanDataPermissionDialectAuthContextTest {

    private RuanDataPermissionDialect dialect;

    @BeforeEach
    void setUp() {
        dialect = new RuanDataPermissionDialect();
    }

    @AfterEach
    void clear() {
        SystemContext.clear();
    }

    @Test
    void authContext_whitelistTablePasses_andBusinessTableFailClosed() {
        // 单张白名单表：不注入 1=0
        QueryWrapper whitelisted = QueryWrapper.create().from("sys_api_key").where("a = 1");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth(whitelisted, OperateType.SELECT));
        assertFalse(whitelisted.toSQL().contains("1 = 0"), whitelisted.toSQL());

        // sys_account_dept 必须在白名单（DataScopeMergeService 走 QueryWrapper 查它）
        assertTrue(RuanDataPermissionDialect.isAuthMetadataTable("sys_account_dept"));
        QueryWrapper accountDept = QueryWrapper.create().from("sys_account_dept").where("a = 1");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth(accountDept, OperateType.SELECT));
        assertFalse(accountDept.toSQL().contains("1 = 0"), accountDept.toSQL());

        // 非白名单业务表：注入 1=0（fail-closed）
        QueryWrapper business = QueryWrapper.create().from("sys_file").where("a = 1");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth(business, OperateType.SELECT));
        assertTrue(business.toSQL().contains("1 = 0"), business.toSQL());
    }

    @Test
    void authContext_joinWithBusinessTable_failClosed_notTopLevelReturn() {
        // 白名单表 join 业务表：业务表必须被 1=0 拦截（不能因为「有白名单表」就整查询放行）
        QueryWrapper join = QueryWrapper.create()
                .from("sys_account").leftJoin("sys_file").on("sys_account.id = sys_file.created_by")
                .where("sys_account.id = ?", java.util.UUID.randomUUID());
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth(join, OperateType.SELECT));
        assertTrue(join.toSQL().contains("1 = 0"), "JOIN 含业务表必须 1=0: " + join.toSQL());

        // 全部白名单表 join：放行
        QueryWrapper okJoin = QueryWrapper.create()
                .from("sys_account").leftJoin("sys_account_dept").on("sys_account.id = sys_account_dept.account_id")
                .where("sys_account.id = ?", java.util.UUID.randomUUID());
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth(okJoin, OperateType.SELECT));
        assertFalse(okJoin.toSQL().contains("1 = 0"), "全白名单 JOIN 必须放行: " + okJoin.toSQL());
    }

    @Test
    void authContext_singleRowPath_sameWhitelistLogic() {
        StringBuilder allowed = new StringBuilder("id = ?");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth("public", "sys_api_key", allowed, OperateType.SELECT));
        assertEquals("id = ?", allowed.toString(), "白名单表单条操作不注入");

        StringBuilder denied = new StringBuilder("id = ?");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth("public", "sys_file", denied, OperateType.SELECT));
        assertEquals("id = ? AND (1 = 0)", denied.toString(), "非白名单表单条操作 1=0");

        // INSERT 仍早退（任何上下文都不注入）
        StringBuilder insert = new StringBuilder("INSERT INTO sys_file (id) VALUES (?)");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth("public", "sys_file", insert, OperateType.INSERT));
        assertEquals("INSERT INTO sys_file (id) VALUES (?)", insert.toString());
    }

    @Test
    void internalQueryStillShortCircuitsBeforeAuthContext() {
        // 嵌套 internal（如 SysConfigServiceImpl.getConfigValue）：即使当前在认证上下文内也整查询放行
        QueryWrapper nested = QueryWrapper.create().from("sys_file").where("a = 1");
        SystemContext.runAsAuthentication(() -> SystemContext.runAsInternal(
                () -> dialect.prepareAuth(nested, OperateType.SELECT)));
        assertFalse(nested.toSQL().contains("1 = 0"), "内部查询早退必须在认证上下文分支之前生效: " + nested.toSQL());
        // 离开嵌套 internal 后认证上下文仍生效（业务表 1=0）
        QueryWrapper business = QueryWrapper.create().from("sys_file").where("a = 1");
        SystemContext.runAsAuthentication(() -> dialect.prepareAuth(business, OperateType.SELECT));
        assertTrue(business.toSQL().contains("1 = 0"));
    }

    @Test
    void authMetadataTable_caseInsensitiveAndNullFailClosed() {
        assertTrue(RuanDataPermissionDialect.isAuthMetadataTable("SYS_API_KEY"));
        assertTrue(RuanDataPermissionDialect.isAuthMetadataTable(" sys_account "));
        assertFalse(RuanDataPermissionDialect.isAuthMetadataTable(null));
        assertFalse(RuanDataPermissionDialect.isAuthMetadataTable(""));
        assertFalse(RuanDataPermissionDialect.isAuthMetadataTable("sys_file"));
        // 白名单覆盖校验：§2 AUTH_METADATA_TABLES 清单
        for (String table : new String[]{"sys_api_key", "sys_account", "sys_account_dept", "sys_role",
                "sys_role_permission", "sys_permission", "sys_dept", "sys_position"}) {
            assertTrue(RuanDataPermissionDialect.isAuthMetadataTable(table), "白名单缺少: " + table);
        }
    }

    @Test
    void outsideAuthContext_anonymousStillFailClosed() {
        QueryWrapper anonymous = QueryWrapper.create().from("sys_api_key").where("a = 1");
        dialect.prepareAuth(anonymous, OperateType.SELECT);
        assertTrue(anonymous.toSQL().contains("1 = 0"), "非认证上下文匿名仍 1=0");
        assertFalse(SystemContext.isAuthentication());
    }
}
