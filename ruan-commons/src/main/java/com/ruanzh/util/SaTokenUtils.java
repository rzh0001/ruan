package com.ruanzh.util;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;

/**
 * SaTokenUtils
 *
 * @author ruanzh
 * @since 1.0
 */
public class SaTokenUtils {

    public static LoginAccount getLoginAccount() {
        return StpUtil.getSession().getModel(Constants.LOGIN_USER_KEY, LoginAccount.class);
    }

    /**
     * 获取登录用户ID,如果未登录则返回系统用户ID
     * 用于后台任务等系统操作场景
     *
     * @return 用户ID或系统用户ID
     */
    public static Long getLoginUserId() {
        return StpUtil.getLoginIdAsLong();
    }

}
