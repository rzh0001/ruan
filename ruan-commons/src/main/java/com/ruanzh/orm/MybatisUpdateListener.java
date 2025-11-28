package com.ruanzh.orm;

import cn.dev33.satoken.stp.StpUtil;
import com.mybatisflex.annotation.UpdateListener;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.common.LoginAccount;
import com.ruanzh.util.SaTokenUtils;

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
            if (StpUtil.isLogin()) {
                LoginAccount loginAccount = SaTokenUtils.getLoginAccount();
                entity.setUpdatedBy(loginAccount.getId());
            } else {
                // 未登录用户默认填0
                entity.setUpdatedBy(0L);
            }
        }
    }
}
