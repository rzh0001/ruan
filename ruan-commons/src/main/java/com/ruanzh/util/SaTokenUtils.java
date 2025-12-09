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

    public static Long getLoginUserId() {
        try {
            return StpUtil.getLoginIdAsLong();
        } catch (Exception e) {
            // SaToken 上下文未初始化，返回系统用户 ID
            return -1L;
        }
    }

}
