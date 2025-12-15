package com.ruanzh.util;

import com.ruanzh.common.LoginAccount;
import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.web.aspect.DataScopeHandler;

import java.util.List;

/**
 * 数据权限工具类
 * 提供便捷的数据权限操作方法
 *
 * @author ruanzh
 * @since 1.0
 */
public class DataScopeUtils {

    /**
     * 检查当前用户是否可以访问指定数据
     *
     * @param dataCreatorId 数据创建者ID
     * @param dataDeptId    数据所属部门ID
     * @return 是否可以访问
     */
    public static boolean canAccessData(Long dataCreatorId, Long dataDeptId) {
        LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
        if (loginAccount == null) {
            return false;
        }

        return canAccessData(loginAccount, dataCreatorId, dataDeptId);
    }

    /**
     * 检查指定用户是否可以访问指定数据
     *
     * @param loginAccount  登录用户信息
     * @param dataCreatorId 数据创建者ID
     * @param dataDeptId    数据所属部门ID
     * @return 是否可以访问
     */
    public static boolean canAccessData(LoginAccount loginAccount, Long dataCreatorId, Long dataDeptId) {
        if (loginAccount == null) {
            return false;
        }

        Integer dataScopeValue = loginAccount.getDataScope();
        DataScopeEnum dataScopeEnum = DataScopeEnum.valueOf(dataScopeValue);

        if (dataScopeEnum == null) {
            return false;
        }

        switch (dataScopeEnum) {
            case ALL:
                // 超级管理员可以访问所有数据
                return true;

            case DEPT_AND_CHILD:
                // 部门主管可以访问本部门及下级部门数据，或自己创建的数据
                List<Long> managedDeptIds = loginAccount.getManagedDeptIds();
                return loginAccount.getId().equals(dataCreatorId) ||
                       (managedDeptIds != null && dataDeptId != null && managedDeptIds.contains(dataDeptId));

            case DEPT_ONLY:
                // 部门员工可以访问本部门数据，或自己创建的数据
                return loginAccount.getId().equals(dataCreatorId) ||
                       (loginAccount.getDeptId() != null && loginAccount.getDeptId().equals(dataDeptId));

            case SELF_ONLY:
                // 普通员工只能访问自己创建的数据
                return loginAccount.getId().equals(dataCreatorId);

            case CUSTOM:
                // 自定义权限，需要结合具体的数据权限分配
                // 这里先返回基本的自己数据权限，具体实现可以根据业务需求扩展
                return loginAccount.getId().equals(dataCreatorId);

            default:
                return false;
        }
    }

    /**
     * 获取当前用户的数据权限范围描述
     *
     * @return 权限范围描述
     */
    public static String getDataScopeDescription() {
        LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
        if (loginAccount == null) {
            return "未登录";
        }

        Integer dataScopeValue = loginAccount.getDataScope();
        DataScopeEnum dataScopeEnum = DataScopeEnum.valueOf(dataScopeValue);

        return dataScopeEnum != null ? dataScopeEnum.getDescription() : "未设置";
    }

    /**
     * 检查当前用户是否为超级管理员
     *
     * @return 是否为超级管理员
     */
    public static boolean isSuperAdmin() {
        LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
        if (loginAccount == null) {
            return false;
        }

        return DataScopeEnum.ALL.getValue().equals(loginAccount.getDataScope());
    }

    /**
     * 检查当前用户是否为部门主管
     *
     * @return 是否为部门主管
     */
    public static boolean isDeptManager() {
        LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
        if (loginAccount == null) {
            return false;
        }

        return DataScopeEnum.DEPT_AND_CHILD.getValue().equals(loginAccount.getDataScope()) ||
               Boolean.TRUE.equals(loginAccount.getIsDeptLeader());
    }

    /**
     * 获取当前用户可访问的部门ID列表
     *
     * @return 部门ID列表
     */
    public static List<Long> getAccessibleDeptIds() {
        return SaTokenUtils.getAccessibleDeptIds();
    }

    /**
     * 手动设置数据权限SQL条件（用于特殊场景）
     *
     * @param sqlCondition SQL条件
     */
    public static void setDataScopeCondition(String sqlCondition) {
        // 这个方法需要通过反射或其他方式访问DataScopeHandler的私有方法
        // 暂时不实现，如果需要可以扩展DataScopeHandler提供公共方法
    }

    /**
     * 清除当前线程的数据权限条件
     */
    public static void clearDataScope() {
        DataScopeHandler.clearDataScope();
    }

    /**
     * 检查是否有数据权限条件
     *
     * @return 是否有权限条件
     */
    public static boolean hasDataScope() {
        return DataScopeHandler.hasDataScope();
    }

    /**
     * 获取当前的数据权限SQL条件
     *
     * @return SQL条件字符串
     */
    public static String getDataScopeSql() {
        return DataScopeHandler.getDataScopeSql();
    }
}