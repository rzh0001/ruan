package com.ruanzh.orm;

import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.base.BaseEntity;

import static com.ruanzh.util.SaTokenUtils.getLoginUserId;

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
            entity.setCreatedBy(getLoginUserId());
        }
    }
}
