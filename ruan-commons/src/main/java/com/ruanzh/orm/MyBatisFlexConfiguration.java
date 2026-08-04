package com.ruanzh.orm;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.DbType;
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

        // 注册自定义数据权限方言（全量隐式部门数据权限）
        RuanDataPermissionDialect dialect = new RuanDataPermissionDialect();
        DialectFactory.registerDialect(DbType.MYSQL, dialect);
        // 声明参与部门数据权限过滤的业务表
        RuanDataPermissionDialect.registerDeptScopedTable("sys_account", "dept_id");
        // 声明参与「仅本人数据」过滤的业务表（SELF_ONLY 时注入 created_by = 当前用户）
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_account", "created_by");
    }
}
