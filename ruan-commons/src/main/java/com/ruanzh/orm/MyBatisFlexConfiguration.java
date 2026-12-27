package com.ruanzh.orm;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.core.dialect.DialectFactory;
import com.mybatisflex.core.dialect.DbType;
import com.mybatisflex.core.logicdelete.LogicDeleteProcessor;
import com.ruanzh.base.BaseEntity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatisFlex启动配置
 *
 * @author ruanzh
 * @since 1.0
 */
@Configuration
@org.springframework.context.annotation.Import(ScopeConditionRegistryConfiguration.class)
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
        RuanDataPermissionDialect.registerDeptScopedTable("sys_position", "dept_id");
        RuanDataPermissionDialect.registerDeptScopedTable("sys_account_dept", "dept_id");

        // 声明参与「仅本人数据」过滤的业务表（SELF_ONLY 时注入 ownerColumn = 当前用户）。
        // 未列出的表不参与数据权限过滤，因此业务表新增时必须在此登记，避免 SELF_ONLY 裸奔。
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_account", "id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_account_dept", "account_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_position", "created_by");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_login_log", "account_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_data_permission", "created_by");
        RuanDataPermissionDialect.registerOwnerScopedTable("job_info", "created_by");
        RuanDataPermissionDialect.registerOwnerScopedTable("job_log", "created_by");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_file", "created_by");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_user_file", "user_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_user_file_share", "created_by");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_file_folder", "user_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_password_history", "account_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_file_upload_log", "user_id");
        RuanDataPermissionDialect.registerOwnerScopedTable("sys_notification", "recipient_id");
        // 代码生成器/开发期表：无业务敏感数据，豁免数据权限注入，避免误判为"未注册表"被 1=0 拦截
        for (String devTable : new String[]{
                "gen_table", "gen_table_column", "gen_datasource", "gen_template", "gen_template_group"}) {
            RuanDataPermissionDialect.registerExemptTable(devTable);
        }
    }

    /**
     * 双字段逻辑删除处理器（Spring Bean）：删除 SQL 同时写 deleted = 1 与 delete_time = 毫秒时间戳
     * （BaseEntity.deleted 是 @Column(isLogicDelete=true) 的逻辑删除列；delete_time 是普通列，仅参与唯一键差分）。
     *
     * <p>由 MyBatis-Flex Spring Boot starter 的 {@code MybatisFlexAutoConfiguration.afterPropertiesSet}
     * 通过 {@code ObjectProvider<LogicDeleteProcessor>} 取到后调用
     * {@code LogicDeleteManager.setProcessor(bean)} 自动注册；不在构造器里手动 setProcessor。</p>
     */
    @Bean
    public LogicDeleteProcessor logicDeleteProcessor() {
        return new DeleteTimeLogicDeleteProcessor();
    }
}
