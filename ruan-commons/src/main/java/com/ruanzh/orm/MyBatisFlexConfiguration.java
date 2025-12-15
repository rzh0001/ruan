package com.ruanzh.orm;

import com.mybatisflex.core.FlexGlobalConfig;
import com.ruanzh.base.BaseEntity;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.util.List;

/**
 * MyBatisFlex启动配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
public class MyBatisFlexConfiguration {

    @Autowired
    private List<SqlSessionFactory> sqlSessionFactoryList;

    public MyBatisFlexConfiguration() {

        MybatisInsertListener mybatisInsertListener = new MybatisInsertListener();
        MybatisUpdateListener mybatisUpdateListener = new MybatisUpdateListener();
        FlexGlobalConfig config = FlexGlobalConfig.getDefaultConfig();

        //设置BaseEntity类启用
        config.registerInsertListener(mybatisInsertListener, BaseEntity.class);
        config.registerUpdateListener(mybatisUpdateListener, BaseEntity.class);
    }

    /**
     * 注册数据权限拦截器
     */
    @PostConstruct
    public void addDataScopeInterceptor() {
        DataScopeInterceptor dataScopeInterceptor = new DataScopeInterceptor();
        for (SqlSessionFactory sqlSessionFactory : sqlSessionFactoryList) {
            sqlSessionFactory.getConfiguration().addInterceptor(dataScopeInterceptor);
        }
    }
}
