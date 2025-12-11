package com.ruanzh.sys;

/**
 * 账户常量
 *
 * @author ruanzh
 * @since 1.0
 */
public class SysAccountConstant {

    public static final int STATUS_BLOCKED = -1;
    public static final int STATUS_INACTIVATE = 0;
    public static final int STATUS_ACTIVATE = 1;

    public static final int ACCOUNT_TYPE_USER = 1;
    // 密码错误次数
    public static final int ACCOUNT_PASSWORD_ERROR = 5;
    public static final int ACCOUNT_BLOCKED_MINUTES = 30;
    // 激活链接有效时间: /天
    public static final int EXPIRED_DAYS = 1;

}
