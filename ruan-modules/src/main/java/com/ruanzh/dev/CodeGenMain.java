package com.ruanzh.dev;

import com.mybatisflex.codegen.Generator;
import com.mybatisflex.codegen.config.EntityConfig;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.generator.GeneratorFactory;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.dev.config.DtoConfig;
import com.ruanzh.dev.generator.DtoCreateGenerator;
import com.ruanzh.dev.generator.DtoUpdateGenerator;
import com.zaxxer.hikari.HikariDataSource;

import java.util.Map;

/**
 * MyBatis-Flex 代码生成器
 * <p>
 * 使用方法：
 * 1. 确保数据库连接配置正确
 * 2. 修改下面的配置参数
 * 3. 运行 main 方法
 * 4. 生成的代码将出现在 src/main/java 目录下
 */
public class CodeGenMain {

    static void main(String[] args) {

        String targetModulePath = "ruan-modules";
        String author = "ruanzh";
        String version = "1.0";
        String basePackage = "com.ruanzh.sys";


        // 配置数据源
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:mysql://127.0.0.1:3306/ruan?characterEncoding=utf-8&useInformationSchema=true&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true");
        dataSource.setUsername("root");
        dataSource.setPassword("Rzh.1234");


        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.getJavadocConfig()
                .setAuthor(author)
                .setSince(version)
        ;
        globalConfig.getPackageConfig()
                .setSourceDir(targetModulePath.concat("/src/main/java"))
                .setBasePackage(basePackage)
                .setMapperPackage(basePackage.concat(".dao"))
        ;

        // 生成范围
        globalConfig.getStrategyConfig()
                .setTablePrefix("sys_")

        ;

        // 原生成器使用自定义模板
        globalConfig.getTemplateConfig()
                .setController("/templates/code/controller.tpl")
                .setEntity("/templates/code/entity.tpl")
        ;

        globalConfig.enableEntity()
                .setWithLombok(true)
                .setJdkVersion(25)
                .setOverwriteEnable(true)
                .setWithSwagger(true)
                .setSwaggerVersion(EntityConfig.SwaggerVersion.DOC)
        ;
        globalConfig.getEntityConfig()
                .setSuperClass(BaseEntity.class)
        ;
        // 启用 Mapper 生成
        globalConfig.enableMapper()
                .setOverwriteEnable(false)
                .setMapperAnnotation(true) // 添加@Mapper注解
        ;

        // 启用 Service 生成
        globalConfig.enableService()
                .setOverwriteEnable(false);

        // 启用 ServiceImpl 生成
        globalConfig.enableServiceImpl()
                .setOverwriteEnable(false);

        // 启用 Controller 生成
        globalConfig.enableController()
                .setOverwriteEnable(true)
                .setRequestMappingPrefix("/api")
        ;

        // 使用自定义map
        Map<String, Object> customConfig = globalConfig.getCustomConfig();
        DtoConfig dtoConfig = new DtoConfig();
        dtoConfig.setOverwriteEnable(false);
        dtoConfig.setSourceDir(globalConfig.getEntityPackage().concat(".dto"));

        customConfig.put("enableDto", true);
        customConfig.put("dtoConfig", dtoConfig);
        customConfig.put("enableValidate", true);

        // 注册自定义生成器
        GeneratorFactory.registerGenerator(DevContants.CREATE_DTO, new DtoCreateGenerator("/templates/code/createDto.tpl"));
        GeneratorFactory.registerGenerator(DevContants.UPDATE_DTO, new DtoUpdateGenerator("/templates/code/updateDto.tpl"));

        // 创建代码生成器
        Generator generator2 = new Generator(dataSource, globalConfig);

        // 生成代码
        generator2.generate();

        System.out.println("代码生成完成！");
    }
}
