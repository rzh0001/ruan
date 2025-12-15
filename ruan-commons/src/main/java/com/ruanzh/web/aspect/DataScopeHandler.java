package com.ruanzh.web.aspect;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.annotation.DataScope;
import com.ruanzh.enums.DataScopeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据权限处理器
 * 根据用户权限生成SQL过滤条件
 *
 * @author ruanzh
 * @since 1.0
 */
@Component
@Slf4j
public class DataScopeHandler {

    /**
     * 线程本地变量，存储当前请求的数据权限SQL条件
     */
    private static final ThreadLocal<String> DATA_SCOPE_SQL = new ThreadLocal<>();

    /**
     * 处理数据权限
     *
     * @param loginAccount 登录用户信息
     * @param dataScope    数据权限注解
     */
    public void handleDataScope(LoginAccount loginAccount, DataScope dataScope) {
        // 清除之前的权限条件
        clearDataScope();

        // 获取用户数据权限范围
        Integer dataScopeValue = loginAccount.getDataScope();
        DataScopeEnum dataScopeEnum = DataScopeEnum.valueOf(dataScopeValue);

        if (dataScopeEnum == null) {
            log.warn("用户[{}]数据权限范围未设置", loginAccount.getId());
            return;
        }

        String sqlCondition = generateSqlCondition(loginAccount, dataScope, dataScopeEnum);
        if (sqlCondition != null && !sqlCondition.trim().isEmpty()) {
            DATA_SCOPE_SQL.set(sqlCondition);
            log.debug("用户[{}]数据权限SQL条件: {}", loginAccount.getId(), sqlCondition);
        }
    }

    /**
     * 生成SQL权限条件
     *
     * @param loginAccount  登录用户信息
     * @param dataScope     数据权限注解
     * @param dataScopeEnum 数据权限范围枚举
     * @return SQL条件字符串
     */
    private String generateSqlCondition(LoginAccount loginAccount, DataScope dataScope, DataScopeEnum dataScopeEnum) {
        switch (dataScopeEnum) {
            case ALL:
                // 超级管理员，无需过滤
                return null;

            case DEPT_AND_CHILD:
                // 本部门及下级部门数据
                return generateDeptAndChildCondition(loginAccount, dataScope);

            case DEPT_ONLY:
                // 仅本部门数据
                return generateDeptOnlyCondition(loginAccount, dataScope);

            case SELF_ONLY:
                // 仅本人数据
                return generateSelfOnlyCondition(loginAccount, dataScope);

            case CUSTOM:
                // 自定义权限，需要结合具体的数据权限分配
                return generateCustomCondition(loginAccount, dataScope);

            default:
                log.warn("未知的数据权限范围: {}", dataScopeEnum);
                return generateSelfOnlyCondition(loginAccount, dataScope);
        }
    }

    /**
     * 生成本部门及下级部门权限条件
     */
    private String generateDeptAndChildCondition(LoginAccount loginAccount, DataScope dataScope) {
        List<Long> managedDeptIds = loginAccount.getManagedDeptIds();
        if (managedDeptIds == null || managedDeptIds.isEmpty()) {
            // 如果没有管辖部门，则只能查看自己的数据
            return generateSelfOnlyCondition(loginAccount, dataScope);
        }

        StringBuilder condition = new StringBuilder();
        condition.append("(");
        
        // 部门权限条件
        condition.append(dataScope.deptAlias()).append(" IN (");
        for (int i = 0; i < managedDeptIds.size(); i++) {
            if (i > 0) {
                condition.append(",");
            }
            condition.append(managedDeptIds.get(i));
        }
        condition.append(")");
        
        // 或者是自己创建的数据
        condition.append(" OR ").append(dataScope.userAlias()).append(" = ").append(loginAccount.getId());
        condition.append(")");
        
        return condition.toString();
    }

    /**
     * 生成本部门权限条件
     */
    private String generateDeptOnlyCondition(LoginAccount loginAccount, DataScope dataScope) {
        Long deptId = loginAccount.getDeptId();
        if (deptId == null) {
            // 如果没有部门，则只能查看自己的数据
            return generateSelfOnlyCondition(loginAccount, dataScope);
        }

        return String.format("(%s = %d OR %s = %d)", 
            dataScope.deptAlias(), deptId,
            dataScope.userAlias(), loginAccount.getId());
    }

    /**
     * 生成仅本人权限条件
     */
    private String generateSelfOnlyCondition(LoginAccount loginAccount, DataScope dataScope) {
        return String.format("%s = %d", dataScope.userAlias(), loginAccount.getId());
    }

    /**
     * 生成自定义权限条件
     * 这里需要结合sys_data_permission表中的具体权限分配
     */
    private String generateCustomCondition(LoginAccount loginAccount, DataScope dataScope) {
        // 自定义权限需要查询sys_data_permission表
        // 这里先返回基本的自己数据权限，具体实现可以根据业务需求扩展
        StringBuilder condition = new StringBuilder();
        condition.append("(");
        
        // 基本的自己数据权限
        condition.append(dataScope.userAlias()).append(" = ").append(loginAccount.getId());
        
        // TODO: 这里可以添加查询sys_data_permission表的逻辑
        // 获取用户被分配的特定数据权限
        
        condition.append(")");
        return condition.toString();
    }

    /**
     * 获取当前线程的数据权限SQL条件
     *
     * @return SQL条件字符串
     */
    public static String getDataScopeSql() {
        return DATA_SCOPE_SQL.get();
    }

    /**
     * 清除当前线程的数据权限条件
     */
    public static void clearDataScope() {
        DATA_SCOPE_SQL.remove();
    }

    /**
     * 检查是否有数据权限条件
     *
     * @return 是否有权限条件
     */
    public static boolean hasDataScope() {
        String sql = DATA_SCOPE_SQL.get();
        return sql != null && !sql.trim().isEmpty();
    }

    /**
     * 将数据权限条件应用到SQL中
     *
     * @param originalSql 原始SQL
     * @return 添加权限条件后的SQL
     */
    public static String applySqlCondition(String originalSql) {
        String dataScopeSql = getDataScopeSql();
        if (dataScopeSql == null || dataScopeSql.trim().isEmpty()) {
            return originalSql;
        }

        // 简单的SQL条件追加逻辑
        // 在实际项目中，可能需要更复杂的SQL解析和条件插入逻辑
        if (originalSql.toLowerCase().contains("where")) {
            return originalSql + " AND " + dataScopeSql;
        } else {
            return originalSql + " WHERE " + dataScopeSql;
        }
    }
}