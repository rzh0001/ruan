package com.ruanzh.dev;

import cn.hutool.core.util.StrUtil;
import com.mybatisflex.codegen.Generator;
import com.mybatisflex.codegen.config.EntityConfig;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.mybatisflex.codegen.entity.Column;
import com.mybatisflex.codegen.entity.Table;
import com.mybatisflex.codegen.generator.GeneratorFactory;
import com.ruanzh.base.BaseEntity;
import com.ruanzh.dev.config.DtoConfig;
import com.ruanzh.dev.config.FrontendConfig;
import com.ruanzh.dev.generator.DtoCreateGenerator;
import com.ruanzh.dev.generator.DtoUpdateGenerator;
import com.ruanzh.dev.generator.DtoQueryGenerator;
import com.ruanzh.dev.generator.FrontendCodeGenerator;

import com.zaxxer.hikari.HikariDataSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * MyBatis-Flex 代码生成器
 * <p>
 * 使用方法：
 * 1. 确保数据库连接配置正确
 * 2. 修改下面的配置参数
 * 3. 运行 main 方法
 * 4. 生成的代码将出现在 src/main/java 目录下
 */
@Slf4j
public class CodeGenMain {

    static void main(String[] args) {

        // 配置数据源
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(
                "jdbc:mysql://127.0.0.1:3306/ruan?characterEncoding=utf-8&useInformationSchema=true&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true");
        dataSource.setUsername("root");
        dataSource.setPassword("Rzh.1234");

        // 注册自定义生成器
        GeneratorFactory.registerGenerator(DevConstants.CREATE_DTO,
                new DtoCreateGenerator("/templates/code/createDto.tpl"));
        GeneratorFactory.registerGenerator(DevConstants.UPDATE_DTO,
                new DtoUpdateGenerator("/templates/code/updateDto.tpl"));
        GeneratorFactory.registerGenerator(DevConstants.QUERY_DTO,
                new DtoQueryGenerator("/templates/code/queryDto.tpl"));

        // 前端代码生成配置
        FrontendConfig frontendConfig = new FrontendConfig();
        frontendConfig.setFrontendDir("ruan-frontend");
        frontendConfig.setModuleName("system");
        frontendConfig.setOverwriteEnable(true);
        frontendConfig.setGenerateRoute(true);
        frontendConfig.setGenerateReadme(false);

        // 注册前端代码生成器
        GeneratorFactory.registerGenerator(DevConstants.FRONTEND_CODE,
                new FrontendCodeGenerator(frontendConfig));


        // 模块配置
        List<Module> list = new ArrayList<>();
        list.add(new Module("ruan-module-system", "com.ruanzh.sys", "sys_", true));
        list.add(new Module("ruan-module-binance", "com.ruanzh.binance", "binance_", true));
        list.add(new Module("ruan-module-job", "com.ruanzh.job", "job_", true));

        String author = "ruanzh";
        String version = "1.0";

        // 只生成特定表时的配置
        String targetTable = "sys_role";
//        String targetTable = "";

        // 是否生成前端代码
        boolean generateFrontend = true;

        list.forEach((module) -> {
            if (!module.isEnabled()) {
                return;
            }

            List<Table> moduleTables = new ArrayList<>();
            boolean allGood = true;
            // 必要的检查
            for (Table table : new Generator(dataSource, new GlobalConfig()).getTables()) {
                if (!table.getName().startsWith(module.getTablePrefix())) {
                    continue;
                }

                if (targetTable.isBlank()) {
                    moduleTables.add(table);
                } else {
                    if (table.getName().equals(targetTable)) {
                        moduleTables.add(table);
                    }
                }

                // 检查表名
                if (table.getComment() == null) {
                    log.error("表 {} 没有注释", table.getName());
                    allGood = false;
                }
                // 检查字段名
                for (Column column : table.getColumns()) {
                    if (column.getComment() == null) {
                        log.error("表 {} - {} 字段没有注释", table.getName(), column.getName());
                        allGood = false;
                    }
                }
            }

            if (!allGood) {
                log.error("请根据检查出的问题修改表结构");
                return;
            }

            GlobalConfig globalConfig = new GlobalConfig();
            globalConfig.getJavadocConfig()
                        .setAuthor(author)
                        .setSince(version)
            ;

            globalConfig.getPackageConfig()
                        .setSourceDir(module.getSourceDir())
                        .setBasePackage(module.getBasePackage())
                        .setMapperPackage(module.getBasePackage().concat(".dao"))
            ;

            // 生成范围
            globalConfig.getStrategyConfig()
                        .setGenerateTables(moduleTables.stream().map(Table::getName).collect(Collectors.toSet()));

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
                        .setSuperClass(BaseEntity.class);

            // 启用 Mapper 生成
            globalConfig.enableMapper()
                        .setOverwriteEnable(false)
                        .setMapperAnnotation(true)
            ;

            // 启用 Service 生成
            globalConfig.enableService()
                        .setOverwriteEnable(true);

            // 启用 ServiceImpl 生成
            globalConfig.enableServiceImpl()
                        .setOverwriteEnable(true);

            // 启用 Controller 生成
            globalConfig.enableController()
                        .setOverwriteEnable(true)
                        .setRequestMappingPrefix("/api")
            ;

            // 使用自定义map
            Map<String, Object> customConfig = globalConfig.getCustomConfig();
            DtoConfig dtoConfig = new DtoConfig();
            dtoConfig.setOverwriteEnable(true);
            dtoConfig.setSourceDir(globalConfig.getEntityPackage().concat(".dto"));

            customConfig.put("enableDto", true);
            customConfig.put("dtoConfig", dtoConfig);
            customConfig.put("enableValidate", true);
            customConfig.put("generateFrontend", generateFrontend);

            // 创建代码生成器
            Generator generator = new Generator(dataSource, globalConfig);
            // 生成代码
            generator.generate();
            
            // 生成前端代码
            if (generateFrontend) {
                log.info("开始生成前端代码...");
                FrontendCodeGenerator frontendGenerator = new FrontendCodeGenerator(frontendConfig);
                for (Table table : moduleTables) {
                    frontendGenerator.generate(table, globalConfig);
                }
                log.info("前端代码生成完成！");
            }
            
            log.info("模块[ {} ]代码生成完成！", module.getModuleName());
        });

        dataSource.close();
    }

    @Data
    static class Module {
        private String parentModule = "ruan-modules";
        private String moduleName;
        private String basePackage;
        private String tablePrefix;
        private boolean enabled;

        public Module(String parentModule,
                      String moduleName,
                      String basePackage,
                      String tablePrefix,
                      boolean enabled) {
            this.parentModule = parentModule;
            this.moduleName = moduleName;
            this.basePackage = basePackage;
            this.tablePrefix = tablePrefix;
            this.enabled = enabled;
        }

        public Module(String moduleName,
                      String basePackage,
                      String tablePrefix,
                      boolean enabled) {

            this.moduleName = moduleName;
            this.basePackage = basePackage;
            this.tablePrefix = tablePrefix;
            this.enabled = enabled;
        }

        public String getSourceDir() {
            return StrUtil.format("{}/{}/{}", parentModule, moduleName, "src/main/java");
        }
    }
}
