package com.ruanzh.dev;

import com.mybatisflex.codegen.Generator;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.config.PackageConfig;
import com.mybatisflex.codegen.config.StrategyConfig;
import com.mybatisflex.codegen.generator.GeneratorFactory;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.dev.generator.CreateDtoGenerator;
import com.ruanzh.dev.generator.UpdateDtoGenerator;
import com.zaxxer.hikari.HikariDataSource;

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


        // 配置数据源
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:mysql://127.0.0.1:3306/ruan?characterEncoding=utf-8&useInformationSchema=true&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true");
        dataSource.setUsername("root");
        dataSource.setPassword("Rzh.1234");


        // 创建全局配置
        GlobalConfig globalConfig = new GlobalConfig();


        globalConfig.getJavadocConfig()
                .setAuthor("ruanzh")// 开发者
                .setSince("1.0")
        ;

        // 设置包名
        PackageConfig packageConfig = globalConfig.getPackageConfig();

        packageConfig.setSourceDir(targetModulePath.concat("/src/main/java"));
        packageConfig.setBasePackage("com.ruanzh.sys");
//        packageConfig.setEntityPackage("com.ruanzh.sys.entity");
//        packageConfig.setMapperPackage("com.ruanzh.sys.mapper");
//        packageConfig.setServicePackage("com.ruanzh.sys.service");
//        packageConfig.setServiceImplPackage("com.ruanzh.sys.service.impl");
//        packageConfig.setControllerPackage("com.ruanzh.sys.controller");


        // 设置策略配置
        StrategyConfig strategyConfig = globalConfig.getStrategyConfig();
        strategyConfig.setTablePrefix("sys_") // 设置表前缀，生成时会自动去除


        ;
        // strategyConfig.setGenerateTable("tb_user", "tb_order"); // 指定生成的表，不设置则生成所有表

        // 设置表配置
//        TableConfig tableConfig = globalConfig.getTableConfig();
        // tableConfig.setEntitySuperClass("com.mybatisflex.core.model.Model"); // 实体类继承基类（如果需要的话）

        globalConfig.getTemplateConfig()
                .setController("/templates/code/controller.tpl");
        // 暂时没有修改需求
//                .setEntity("/templates/code/entityOrBase.tpl")
//                .setMapper("/templates/code/mapper.tpl")
//                .setService("/templates/code/service.tpl")
//                .setServiceImpl("/templates/code/serviceImpl.tpl");

        // 启用实体类生成，并使用 Lombok
        globalConfig.enableEntity()
                .setWithLombok(true)
                .setJdkVersion(25)
                .setOverwriteEnable(true); // 覆盖已存在的文件
        globalConfig.getEntityConfig().setSuperClass(BaseEntity.class);


        // 启用 Mapper 生成
        globalConfig.enableMapper()
                .setOverwriteEnable(false)
                .setMapperAnnotation(true); // 添加@Mapper注解

        // 启用 Service 生成
        globalConfig.enableService()
                .setOverwriteEnable(false);

        // 启用 ServiceImpl 生成
        globalConfig.enableServiceImpl()
                .setOverwriteEnable(false);

        // 启用 Controller 生成
//        globalConfig.getControllerConfig()
        globalConfig.enableController()
                .setOverwriteEnable(true)
        ;

        GeneratorFactory.registerGenerator("createDto", new CreateDtoGenerator());
        GeneratorFactory.registerGenerator("updateDto", new UpdateDtoGenerator());

        // 创建代码生成器
        Generator generator = new Generator(dataSource, globalConfig);

        // 生成代码
        generator.generate();

        System.out.println("代码生成完成！");
    }
}
