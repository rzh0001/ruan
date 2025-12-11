package com.ruanzh.orm;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.UpdateListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.context.SystemContext;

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
                entity.setUpdatedBy(StpUtil.getLoginIdAsLong());
            }
        }
    }
}
