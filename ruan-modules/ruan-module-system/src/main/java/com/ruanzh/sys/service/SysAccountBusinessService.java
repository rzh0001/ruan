package com.ruanzh.sys.service;

import com.ruanzh.enums.DataScopeEnum;
import com.ruanzh.sys.entity.SysAccount;

import java.time.LocalDateTime;

/**
 * 系统账户业务逻辑服务
 * 处理SysAccount相关的业务逻辑，避免在实体类中添加业务方法
 * 
 * @author ruanzh
 * @since 1.0
 */
public interface SysAccountBusinessService {

    /**
     * 判断是否为部门主管
     * @param account 账户实体
     * @return true if 部门主管
     */
    boolean isDeptLeader(SysAccount account);

    /**
     * 设置为部门主管
     * @param account 账户实体
     */
    void setAsDeptLeader(SysAccount account);

    /**
     * 取消部门主管身份
     * @param account 账户实体
     */
    void removeFromDeptLeader(SysAccount account);

    /**
     * 获取数据权限范围枚举
     * @param account 账户实体
     * @return 数据权限范围枚举
     */
    DataScopeEnum getDataScopeEnum(SysAccount account);

    /**
     * 设置数据权限范围
     * @param account 账户实体
     * @param dataScopeEnum 数据权限范围枚举
     */
    void setDataScopeEnum(SysAccount account, DataScopeEnum dataScopeEnum);

    /**
     * 判断账户是否已激活
     * @param account 账户实体
     * @return true if 已激活
     */
    boolean isActivated(SysAccount account);

    /**
     * 判断激活链接是否过期
     * @param account 账户实体
     * @return true if 过期
     */
    boolean isActivationExpired(SysAccount account);
}