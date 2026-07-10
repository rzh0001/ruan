package com.ruanzh.orm;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.context.SystemContext;
import lombok.extern.slf4j.Slf4j;

/**
 * MybatisFlex 插入赋值全局配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
public class MybatisInsertListener implements InsertListener {
    @Override
    public void onInsert(Object o) {
        if (o instanceof BaseEntity entity) {
            try {
                if (SystemContext.isTask()) {
                    // 后台任务使用系统用户ID
                    entity.setCreatedBy(-1L);
                } else {
                    // Web请求尝试获取登录用户ID
                    entity.setCreatedBy(StpUtil.getLoginIdAsLong());
                }
            } catch (NotLoginException e) {
                // 非 Web 环境或未登录时使用默认值
                entity.setCreatedBy(null);
                log.debug("非登录环境插入数据，createdBy 设置为 null");
            }
        }
    }
}
