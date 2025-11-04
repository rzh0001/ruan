package com.ruanzh.common.util;

public class UserContextUtil {
    public static UserContextUtil INSTANCE = new UserContextUtil();

    private UserContextUtil() {
    }

    public int getLoginUserId() {
        return 1;
    }

}
