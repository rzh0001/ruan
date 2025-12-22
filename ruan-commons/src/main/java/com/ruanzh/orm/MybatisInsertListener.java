package com.ruanzh.orm;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.context.SystemContext;

/**
 * MybatisFlex 插入赋值全局配置
 *
 * @author ruanzh
 * @since 1.0
 */
public class MybatisInsertListener implements InsertListener {
    @Override
    public void onInsert(Object o) {
        if (o instanceof BaseEntity entity) {
                if (SystemContext.isTask()) {
                    // 后台任务使用系统用户ID
                    entity.setCreatedBy(-1L);
                } else {
                    try {
                        // Web请求尝试获取登录用户ID
                        entity.setCreatedBy(StpUtil.getLoginIdAsLong());
                    } catch (Exception e) {
                        // 如果获取失败（如@SaIgnore接口），也使用系统用户ID
                        entity.setCreatedBy(-1L);
                    }
                }
        }
    }
}
