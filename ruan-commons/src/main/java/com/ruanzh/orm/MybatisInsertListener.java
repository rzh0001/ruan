package com.ruanzh.orm;

import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.util.SaTokenUtils;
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
            // 登录用户ID（UUID）；未登录/后台任务/异步线程无上下文时为 null。
            // created_by 列已设计为可空，故无需哨兵值。
            entity.setCreatedBy(SaTokenUtils.getLoginIdAsUuid());
        }
    }
}
