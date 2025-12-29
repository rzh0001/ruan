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
import com.ruanzh.dev.config.BackendConfig;
import com.ruanzh.dev.generator.DtoCreateGenerator;
import com.ruanzh.dev.generator.DtoUpdateGenerator;
import com.ruanzh.dev.generator.DtoQueryGenerator;
import com.ruanzh.dev.generator.TreeVOGenerator;
import com.ruanzh.dev.generator.FrontendCodeGenerator;
import com.ruanzh.dev.template.TemplateUtils;
import com.ruanzh.dev.template.CustomEnjoyTemplate;

import com.zaxxer.hikari.HikariDataSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

    /**
     * 从后端模块名称推导出前端模块名称
     * 例如：ruan-module-system -> system, ruan-module-dev -> dev
     */
    private static String deriveFrontendModuleName(String backendModuleName) {
        if (backendModuleName.startsWith("ruan-module-")) {
            return backendModuleName.substring("ruan-module-".length());
        }
        return backendModuleName;
    }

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
        GeneratorFactory.registerGenerator(DevConstants.TREE_VO,
                new TreeVOGenerator("/templates/code/treeVO.tpl"));

        // 前端代码生成配置（基础配置，模块名称将在处理每个模块时动态设置）
        FrontendConfig frontendConfig = new FrontendConfig();
        frontendConfig.setFrontendDir("ruan-frontend");
        frontendConfig.setOverwriteEnable(true);
        frontendConfig.setGenerateRoute(true);
        frontendConfig.setGenerateReadme(false);
        // 生成类型将根据表结构自动检测

        // 后端代码生成配置
        BackendConfig backendConfig = new BackendConfig();
        backendConfig.setGenerationType(BackendConfig.BackendGenerationType.CRUD); // 默认CRUD，会根据表结构自动调整
        backendConfig.setOverwriteEnable(true);

        // 注册前端代码生成器
        GeneratorFactory.registerGenerator(DevConstants.FRONTEND_CODE,
                new FrontendCodeGenerator(frontendConfig));


        // 模块配置
        List<Module> list = new ArrayList<>();
        list.add(new Module("ruan-module-system", "com.ruanzh.sys", "sys_", true));
        list.add(new Module("ruan-module-binance", "com.ruanzh.binance", "binance_", true));
        list.add(new Module("ruan-module-job", "com.ruanzh.job", "job_", true));
        list.add(new Module("ruan-module-dev", "com.ruanzh.dev", "dev_", true));

        String author = "ruanzh";
        String version = "1.0";

        // 只生成特定表时的配置
        String targetTable = "dev_column_config";
//        String targetTable = "";

        // 是否生成前端代码
        boolean generateFrontend = true;

        list.forEach((module) -> {
            if (!module.isEnabled()) {
                log.info("跳过禁用的模块: {}", module.getModuleName());
                return;
            }

            log.info("开始处理模块: {} (表前缀: {})", module.getModuleName(), module.getTablePrefix());

            // 为当前模块设置前端模块名称
            String frontendModuleName = deriveFrontendModuleName(module.getModuleName());
            frontendConfig.setModuleName(frontendModuleName);
            log.info("设置前端模块名称: {} -> {}", module.getModuleName(), frontendModuleName);

            List<Table> moduleTables = new ArrayList<>();
            Map<String, Boolean> tableTypeMap = new HashMap<>(); // 存储表类型检测结果
            boolean allGood = true;

            // 获取所有表并进行筛选
            for (Table table : new Generator(dataSource, new GlobalConfig()).getTables()) {
                // 跳过 Quartz 系统表，这些表不应该生成业务代码
                if (table.getName().startsWith("qrtz_")) {
                    log.debug("跳过 Quartz 系统表: {}", table.getName());
                    continue;
                }

                // 检查表是否属于当前模块
                if (!table.getName().startsWith(module.getTablePrefix())) {
                    continue;
                }

                // 如果指定了特定表名，只处理该表
                if (!targetTable.isBlank() && !table.getName().equals(targetTable)) {
                    continue;
                }

                // 找到匹配的表
                moduleTables.add(table);
                log.info("添加表到生成列表: {} -> {}", table.getName(), module.getModuleName());

                // 检查表注释
                if (table.getComment() == null) {
                    log.error("表 {} 没有注释", table.getName());
                    allGood = false;
                }

                // 检查字段注释并检测表类型
                boolean isTreeType = false;
                for (Column column : table.getColumns()) {
                    if (column.getComment() == null) {
                        log.error("表 {} - {} 字段没有注释", table.getName(), column.getName());
                        allGood = false;
                    }
                    
                    // 检测是否为树结构表
                    if (!isTreeType) {
                        String columnName = column.getName().toLowerCase();
                        String propertyName = column.getProperty(); // 保持原始大小写
                        
                        if (columnName.equals("parent_id") || propertyName.equals("parentId") ||
                            columnName.equals("pid") || propertyName.equals("pid") ||
                            columnName.equals("p_id") || propertyName.equals("pId")) {
                            isTreeType = true;
                            log.info("检测到树结构表: {} (字段: {} -> {})", 
                                    table.getName(), column.getName(), column.getProperty());
                        }
                    }
                }
                
                // 将表类型信息存储到Map中
                tableTypeMap.put(table.getName(), isTreeType);
                log.info("表 {} 类型检测结果: {}", table.getName(), isTreeType ? "TREE" : "CRUD");
            }

            if (!allGood) {
                log.error("请根据检查出的问题修改表结构");
                return;
            }

            if (moduleTables.isEmpty()) {
                log.info("模块 {} 没有找到匹配的表，跳过生成", module.getModuleName());
                return;
            }

            log.info("模块 {} 将生成 {} 个表的代码: {}",
                    module.getModuleName(),
                    moduleTables.size(),
                    moduleTables.stream().map(Table::getName).collect(Collectors.joining(", ")));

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

            // 使用自定义模板引擎
            globalConfig.getTemplateConfig()
                        .setTemplate(new CustomEnjoyTemplate())
                        .setController("/templates/code/controller.tpl")
                        .setEntity("/templates/code/entity.tpl")
                        .setService("/templates/code/service.tpl")
                        .setServiceImpl("/templates/code/serviceImpl.tpl")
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
            customConfig.put("backendConfig", backendConfig);
            
            // 为每个表设置isTreeType变量供模板使用
            for (Table table : moduleTables) {
                Boolean isTreeType = tableTypeMap.get(table.getName());
                
                // 在生成代码前设置isTreeType变量
                customConfig.put("isTreeType", Boolean.TRUE.equals(isTreeType));
                
                // 设置前端生成类型
                if (generateFrontend) {
                    if (Boolean.TRUE.equals(isTreeType)) {
                        log.info("设置为树结构前端生成类型: {}", table.getName());
                        frontendConfig.setGenerationType(FrontendConfig.FrontendGenerationType.TREE);
                    } else {
                        log.info("设置为普通CRUD前端生成类型: {}", table.getName());
                        frontendConfig.setGenerationType(FrontendConfig.FrontendGenerationType.CRUD);
                    }
                }
                
                // 创建代码生成器并生成单个表的代码（包括前端代码）
                Generator generator = new Generator(dataSource, globalConfig);
                generator.getGlobalConfig().getStrategyConfig().setGenerateTables(Set.of(table.getName()));
                generator.generate();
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