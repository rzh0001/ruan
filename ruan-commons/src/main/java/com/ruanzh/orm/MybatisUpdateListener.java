package com.ruanzh.orm;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.UpdateListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.context.SystemContext;
import lombok.extern.slf4j.Slf4j;

/**
 * MybatisFlex 更新赋值全局配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class MybatisUpdateListener implements UpdateListener {
    @Override
    public void onUpdate(Object o) {
        if (o instanceof BaseEntity entity) {
            try {
                if (SystemContext.isTask()) {
                    entity.setUpdatedBy(-1L);
                } else {
                    entity.setUpdatedBy(StpUtil.getLoginIdAsLong());
                }
            } catch (NotLoginException e) {
                // 非 Web 环境或未登录时使用默认值
                entity.setUpdatedBy(null);
                log.debug("非登录环境更新数据，updatedBy 设置为 null");
            }
        }
    }
}
