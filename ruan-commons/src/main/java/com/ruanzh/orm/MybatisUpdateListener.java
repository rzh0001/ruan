package com.ruanzh.orm;

import com.mybatisflex.annotation.UpdateListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.util.UserContextUtil;

/**
 * MybatisFlex 更新赋值全局配置
 *
 * @author ruanzh
 * @since 1.0
 */
public class MybatisUpdateListener implements UpdateListener {
    @Override
    public void onUpdate(Object o) {

        if (o instanceof BaseEntity entity) {
            entity.setUpdatedBy(UserContextUtil.INSTANCE.getLoginUserId());
        }
    }
}
