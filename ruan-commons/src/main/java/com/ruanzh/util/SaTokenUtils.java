package com.ruanzh.sys.util;

import cn.dev33.satoken.stp.StpUtil;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.constant.Constants;

/**
 * SaTokenUtils TODO: 写注释
 *
 * @author ruanzh
 * @since 1.0
 */
public class SaTokenUtils {

    public static LoginAccount getLoginAccount() {
        return StpUtil.getSession().getModel(Constants.LOGIN_USER_KEY, LoginAccount.class);
    }

}
