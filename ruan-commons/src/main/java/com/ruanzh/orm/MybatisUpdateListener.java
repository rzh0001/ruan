package com.ruanzh.orm;

import com.mybatisflex.annotation.UpdateListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.context.SystemContext;

import static com.ruanzh.util.SaTokenUtils.getLoginUserId;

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
            if (SystemContext.isTask()) {
                entity.setUpdatedBy(-1L);
            } else {
                entity.setUpdatedBy(getLoginUserId());
            }
        }
    }
}
