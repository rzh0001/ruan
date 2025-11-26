package com.ruanzh.orm;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.InsertListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.util.SaTokenUtils;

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
            if (StpUtil.isLogin()) {
                LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
                entity.setCreatedBy(loginAccount.getId());
            } else {
                // 未登录用户默认填0
                entity.setCreatedBy(0L);
            }
        }
    }
}
