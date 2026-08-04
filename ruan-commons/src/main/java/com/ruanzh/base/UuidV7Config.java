package com.ruanzh.base;
import java.util.UUID;

import com.mybatisflex.core.keygen.KeyGeneratorFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.context.annotation.Configuration;


/**
 * UUID v7 基础设施装配：
 * <ol>
 *   <li>把 {@link UuidV7Generator} 注册为 MyBatis-Flex 的 {@code "uuidV7"} 主键生成器；</li>
 *   <li>把 {@link UuidBinaryTypeHandler} 注册为全局 {@link UUID} 类型处理器，
 *       使所有 id / 外键引用列以 {@code BINARY(16)} 存储。</li>
 * </ol>
 */
@Configuration
public class UuidV7Config {

    @Resource
    private SqlSessionFactory sqlSessionFactory;

    @PostConstruct
    public void init() {
        KeyGeneratorFactory.register("uuidV7", new UuidV7Generator());
        sqlSessionFactory.getConfiguration()
                .getTypeHandlerRegistry()
                .register(UUID.class, UuidBinaryTypeHandler.class);
    }
}
