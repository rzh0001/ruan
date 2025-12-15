package com.ruanzh.orm;

import com.ruanzh.web.aspect.DataScopeHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlSource;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.util.Properties;

/**
 * MyBatis数据权限拦截器
 * 自动在SQL查询中添加数据权限过滤条件
 *
 * @author ruanzh
 * @since 1.0
 */
@Intercepts({
    @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class})
})
@Slf4j
public class DataScopeInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        // 检查是否有数据权限条件
        if (!DataScopeHandler.hasDataScope()) {
            return invocation.proceed();
        }

        try {
            Object[] args = invocation.getArgs();
            MappedStatement ms = (MappedStatement) args[0];
            Object parameter = args[1];
            RowBounds rowBounds = (RowBounds) args[2];
            ResultHandler resultHandler = (ResultHandler) args[3];

            // 获取原始SQL
            BoundSql boundSql = ms.getBoundSql(parameter);
            String originalSql = boundSql.getSql();

            // 应用数据权限条件
            String newSql = DataScopeHandler.applySqlCondition(originalSql);
            
            if (!originalSql.equals(newSql)) {
                log.debug("应用数据权限过滤，原SQL: {}", originalSql);
                log.debug("新SQL: {}", newSql);

                // 创建新的BoundSql
                BoundSql newBoundSql = new BoundSql(ms.getConfiguration(), newSql, 
                    boundSql.getParameterMappings(), parameter);
                
                // 复制额外参数 - 使用反射获取额外参数
                try {
                    java.lang.reflect.Field additionalParametersField = BoundSql.class.getDeclaredField("additionalParameters");
                    additionalParametersField.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> additionalParameters = 
                        (java.util.Map<String, Object>) additionalParametersField.get(boundSql);
                    if (additionalParameters != null) {
                        for (java.util.Map.Entry<String, Object> entry : additionalParameters.entrySet()) {
                            newBoundSql.setAdditionalParameter(entry.getKey(), entry.getValue());
                        }
                    }
                } catch (Exception e) {
                    // 忽略额外参数复制失败
                }

                // 创建新的MappedStatement
                MappedStatement newMs = copyMappedStatement(ms, new BoundSqlSqlSource(newBoundSql));
                args[0] = newMs;
            }

            return invocation.proceed();
        } finally {
            // 清除线程本地变量
            DataScopeHandler.clearDataScope();
        }
    }

    /**
     * 复制MappedStatement
     */
    private MappedStatement copyMappedStatement(MappedStatement ms, SqlSource newSqlSource) {
        MappedStatement.Builder builder = new MappedStatement.Builder(ms.getConfiguration(), ms.getId(), 
            newSqlSource, ms.getSqlCommandType());
        
        builder.resource(ms.getResource());
        builder.fetchSize(ms.getFetchSize());
        builder.statementType(ms.getStatementType());
        builder.keyGenerator(ms.getKeyGenerator());
        if (ms.getKeyProperties() != null && ms.getKeyProperties().length > 0) {
            builder.keyProperty(String.join(",", ms.getKeyProperties()));
        }
        builder.timeout(ms.getTimeout());
        builder.parameterMap(ms.getParameterMap());
        builder.resultMaps(ms.getResultMaps());
        builder.resultSetType(ms.getResultSetType());
        builder.cache(ms.getCache());
        builder.flushCacheRequired(ms.isFlushCacheRequired());
        builder.useCache(ms.isUseCache());
        
        return builder.build();
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // 可以在这里设置拦截器的属性
    }

    /**
     * 自定义SqlSource，用于包装新的BoundSql
     */
    public static class BoundSqlSqlSource implements SqlSource {
        private final BoundSql boundSql;

        public BoundSqlSqlSource(BoundSql boundSql) {
            this.boundSql = boundSql;
        }

        @Override
        public BoundSql getBoundSql(Object parameterObject) {
            return boundSql;
        }
    }
}