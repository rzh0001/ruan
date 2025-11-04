package com.ruanzh.web.config;

import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.common.util.UserContextUtil;

public class MybatisInsertListener implements InsertListener {
    @Override
    public void onInsert(Object o) {
        if (o instanceof BaseEntity entity) {
            entity.setCreatedBy(UserContextUtil.INSTANCE.getLoginUserId());
        }
    }
}
