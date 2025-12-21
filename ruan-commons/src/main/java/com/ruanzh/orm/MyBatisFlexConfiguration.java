package com.ruanzh.orm;

import com.mybatisflex.core.FlexGlobalConfig;
import com.ruanzh.base.BaseEntity;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatisFlex启动配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class MyBatisFlexConfiguration {

    public MyBatisFlexConfiguration() {

        MybatisInsertListener mybatisInsertListener = new MybatisInsertListener();
        MybatisUpdateListener mybatisUpdateListener = new MybatisUpdateListener();
        FlexGlobalConfig config = FlexGlobalConfig.getDefaultConfig();

        //设置BaseEntity类启用
        config.registerInsertListener(mybatisInsertListener, BaseEntity.class);
        config.registerUpdateListener(mybatisUpdateListener, BaseEntity.class);
    }
}
