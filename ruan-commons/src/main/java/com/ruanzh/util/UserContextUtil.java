package com.ruanzh.util;

public class UserContextUtil {
    public static UserContextUtil INSTANCE = new UserContextUtil();

    private UserContextUtil() {
    }

    public Long getLoginUserId() {
        return 1L;
    }

}
