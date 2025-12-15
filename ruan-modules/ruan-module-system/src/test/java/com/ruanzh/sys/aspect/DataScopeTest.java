package com.ruanzh.sys.aspect;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.annotation.DataScope;
import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.web.aspect.DataScopeHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据权限测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class DataScopeTest {

    private DataScopeHandler dataScopeHandler;

    @Mock
    private DataScope dataScope;

    @BeforeEach
    void setUp() {
        dataScopeHandler = new DataScopeHandler();
    }

    @Test
    void testSuperAdminDataScope() {
        // 创建超级管理员用户
        LoginAccount superAdmin = createLoginAccount(1L, DataScopeEnum.ALL.getValue(), null, null);
        
        // 创建数据权限注解
        DataScope annotation = createDataScopeAnnotation("create_by", "dept_id");
        
        // 处理数据权限
        dataScopeHandler.handleDataScope(superAdmin, annotation);
        
        // 超级管理员应该没有SQL条件限制
        String sql = DataScopeHandler.getDataScopeSql();
        assertNull(sql, "超级管理员不应该有数据权限限制");
    }

    @Test
    void testDeptManagerDataScope() {
        // 创建部门主管用户
        List<Long> managedDeptIds = Arrays.asList(1L, 2L, 3L);
        LoginAccount deptManager = createLoginAccount(2L, DataScopeEnum.DEPT_AND_CHILD.getValue(), 1L, managedDeptIds);
        
        // 创建数据权限注解
        DataScope annotation = createDataScopeAnnotation("create_by", "dept_id");
        
        // 处理数据权限
        dataScopeHandler.handleDataScope(deptManager, annotation);
        
        // 部门主管应该有部门权限条件
        String sql = DataScopeHandler.getDataScopeSql();
        assertNotNull(sql, "部门主管应该有数据权限限制");
        assertTrue(sql.contains("dept_id IN (1,2,3)"), "应该包含管辖部门条件");
        assertTrue(sql.contains("create_by = 2"), "应该包含自己创建的数据条件");
    }

    @Test
    void testDeptEmployeeDataScope() {
        // 创建部门员工用户
        LoginAccount deptEmployee = createLoginAccount(3L, DataScopeEnum.DEPT_ONLY.getValue(), 1L, null);
        
        // 创建数据权限注解
        DataScope annotation = createDataScopeAnnotation("create_by", "dept_id");
        
        // 处理数据权限
        dataScopeHandler.handleDataScope(deptEmployee, annotation);
        
        // 部门员工应该有本部门权限条件
        String sql = DataScopeHandler.getDataScopeSql();
        assertNotNull(sql, "部门员工应该有数据权限限制");
        assertTrue(sql.contains("dept_id = 1"), "应该包含本部门条件");
        assertTrue(sql.contains("create_by = 3"), "应该包含自己创建的数据条件");
    }

    @Test
    void testRegularEmployeeDataScope() {
        // 创建普通员工用户
        LoginAccount regularEmployee = createLoginAccount(4L, DataScopeEnum.SELF_ONLY.getValue(), 1L, null);
        
        // 创建数据权限注解
        DataScope annotation = createDataScopeAnnotation("create_by", "dept_id");
        
        // 处理数据权限
        dataScopeHandler.handleDataScope(regularEmployee, annotation);
        
        // 普通员工只能查看自己的数据
        String sql = DataScopeHandler.getDataScopeSql();
        assertNotNull(sql, "普通员工应该有数据权限限制");
        assertEquals("create_by = 4", sql, "应该只能查看自己创建的数据");
    }

    @Test
    void testApplySqlCondition() {
        // 测试SQL条件应用
        String originalSql = "SELECT * FROM sys_account";
        String expectedSql = "SELECT * FROM sys_account WHERE create_by = 1";
        
        // 手动设置数据权限条件
        DataScopeHandler.clearDataScope();
        
        // 创建普通员工并处理权限
        LoginAccount user = createLoginAccount(1L, DataScopeEnum.SELF_ONLY.getValue(), 1L, null);
        DataScope annotation = createDataScopeAnnotation("create_by", "dept_id");
        dataScopeHandler.handleDataScope(user, annotation);
        
        // 应用SQL条件
        String resultSql = DataScopeHandler.applySqlCondition(originalSql);
        assertEquals(expectedSql, resultSql, "SQL条件应用不正确");
    }

    @Test
    void testClearDataScope() {
        // 设置数据权限条件
        LoginAccount user = createLoginAccount(1L, DataScopeEnum.SELF_ONLY.getValue(), 1L, null);
        DataScope annotation = createDataScopeAnnotation("create_by", "dept_id");
        dataScopeHandler.handleDataScope(user, annotation);
        
        // 验证条件存在
        assertTrue(DataScopeHandler.hasDataScope(), "应该有数据权限条件");
        
        // 清除条件
        DataScopeHandler.clearDataScope();
        
        // 验证条件已清除
        assertFalse(DataScopeHandler.hasDataScope(), "数据权限条件应该已清除");
    }

    /**
     * 创建登录账户
     */
    private LoginAccount createLoginAccount(Long userId, Integer dataScope, Long deptId, List<Long> managedDeptIds) {
        LoginAccount account = new LoginAccount();
        account.setId(userId);
        account.setDataScope(dataScope);
        account.setDeptId(deptId);
        account.setManagedDeptIds(managedDeptIds);
        return account;
    }

    /**
     * 创建数据权限注解
     */
    private DataScope createDataScopeAnnotation(String userAlias, String deptAlias) {
        return new DataScope() {
            @Override
            public String value() {
                return userAlias;
            }

            @Override
            public String deptAlias() {
                return deptAlias;
            }

            @Override
            public String userAlias() {
                return userAlias;
            }

            @Override
            public boolean enabled() {
                return true;
            }

            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return DataScope.class;
            }
        };
    }
}