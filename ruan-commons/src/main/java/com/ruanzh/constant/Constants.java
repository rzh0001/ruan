package com.ruanzh.constant;

/**
 * 系统常量定义
 * <p>
 * 存放框架级别的常量值，包括 Session 中登录用户信息的存储 Key、
 * 系统操作默认用户 ID 等。
 * </p>
 *
 * @author ruanzh
 * @since 1.0
 */
public class Constants {

    // 登录账户KEY
    public static String LOGIN_USER_KEY = "loginUser";

    // 首次登录强制改密标记（会话级，改密成功后删除）
    public static final String MUST_CHANGE_PASSWORD_KEY = "mustChangePassword";

    // 系统用户ID(用于后台任务等系统操作)
    public static final Long SYSTEM_USER_ID = 0L;

}
