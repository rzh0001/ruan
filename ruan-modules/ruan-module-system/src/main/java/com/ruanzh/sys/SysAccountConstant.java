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

    /**
     * 账户类型（与字典 sys_account_account_type 对齐）：
     * 1 管理员（V1 种子 admin）/ 2 普通用户 / 3 部门管理员 / 4 审计员 / 5 访客。
     * 新注册用户固定为「普通用户=2」，不再与种子管理员共用 1。
     * 注意：超管身份的唯一权威来源是角色列表包含 admin（见 PermissionLoadServiceImpl），
     * 与 accountType 无关；此处仅用于展示分类。
     */
    public static final int ACCOUNT_TYPE_ADMIN = 1;
    public static final int ACCOUNT_TYPE_USER = 2;
    // 激活链接有效期（天）
    public static final int EXPIRED_DAYS = 1;

}
