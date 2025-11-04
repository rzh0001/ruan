package com.ruanzh.web.config;

import com.mybatisflex.annotation.UpdateListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.common.util.UserContextUtil;

public class MybatisUpdateListener implements UpdateListener {
    @Override
    public void onUpdate(Object o) {

        if (o instanceof BaseEntity entity) {
            entity.setUpdatedBy(UserContextUtil.INSTANCE.getLoginUserId());
        }
    }
}
