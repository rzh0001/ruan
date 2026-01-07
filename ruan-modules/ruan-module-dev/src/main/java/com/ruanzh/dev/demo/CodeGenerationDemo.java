package com.ruanzh.dev.demo;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.entity.dto.GenerationOptions;

import java.util.Arrays;
import java.util.List;

/**
 * 代码生成引擎演示
 * 展示如何使用代码生成引擎的核心功能
 *
 * @author ruanzh
 * @since 1.0
 */
public class CodeGenerationDemo {

    public static void main(String[] args) {
        System.out.println("=== 代码生成引擎演示 ===");
        
        // 1. 创建表配置
        DevTableConfig tableConfig = createTableConfig();
        System.out.println("1. 表配置创建完成:");
        System.out.println("   表名: " + tableConfig.getTableName());
        System.out.println("   类名: " + tableConfig.getClassName());
        System.out.println("   模块: " + tableConfig.getModuleName());
        
        // 2. 创建字段配置
        List<DevColumnConfig> columnConfigs = createColumnConfigs();
        System.out.println("\n2. 字段配置创建完成:");
        columnConfigs.forEach(column -> {
            System.out.println("   字段: " + column.getColumnName() + 
                             " (" + column.getJavaType() + ") - " + column.getFieldLabel());
        });
        
        // 3. 创建全局配置
        CodeGeneratorConfig globalConfig = CodeGeneratorConfig.createDefault();
        System.out.println("\n3. 全局配置:");
        System.out.println("   作者: " + globalConfig.author());
        System.out.println("   基础包名: " + globalConfig.packageName());
        System.out.println("   后端路径: " + globalConfig.backendRootDir());
        System.out.println("   前端路径: " + globalConfig.frontendRootDir());
        
        // 4. 创建生成选项
        GenerationOptions options = GenerationOptions.createDefault();
        System.out.println("\n4. 生成选项:");
        System.out.println("   生成实体类: " + options.isGenEntity());
        System.out.println("   生成控制器: " + options.isGenController());
        System.out.println("   生成服务层: " + options.isGenService());
        System.out.println("   生成前端: " + options.isGenFrontend());
        
        // 5. 演示不同的生成选项
        System.out.println("\n5. 不同生成选项演示:");
        
        GenerationOptions backendOnly = GenerationOptions.createBackendOnly();
        System.out.println("   仅后端: Entity=" + backendOnly.isGenEntity() + 
                         ", Frontend=" + backendOnly.isGenFrontend());
        
        GenerationOptions frontendOnly = GenerationOptions.createFrontendOnly();
        System.out.println("   仅前端: Entity=" + frontendOnly.isGenEntity() + 
                         ", Frontend=" + frontendOnly.isGenFrontend());
        
        GenerationOptions all = GenerationOptions.createAll();
        System.out.println("   全部: Entity=" + all.isGenEntity() + 
                         ", Frontend=" + all.isGenFrontend());
        
        // 6. 演示字段分类
        System.out.println("\n6. 字段分类演示:");
        long queryFieldCount = columnConfigs.stream()
                .filter(f -> f.getIsQueryField() == 1)
                .count();
        System.out.println("   查询字段数量: " + queryFieldCount);
        
        long requiredFieldCount = columnConfigs.stream()
                .filter(f -> f.getIsRequired() == 1)
                .count();
        System.out.println("   必填字段数量: " + requiredFieldCount);
        
        long listFieldCount = columnConfigs.stream()
                .filter(f -> f.getIsListShow() == 1)
                .count();
        System.out.println("   列表显示字段数量: " + listFieldCount);
        
        System.out.println("\n=== 演示完成 ===");
    }

    private static DevTableConfig createTableConfig() {
        DevTableConfig config = new DevTableConfig();
        config.setId(1L);
        config.setTableName("test_user");
        config.setTableComment("测试用户表");
        config.setModuleName("test");
        config.setClassName("TestUser");
        config.setFunctionName("测试用户");
        config.setIsTree(0);
        return config;
    }

    private static List<DevColumnConfig> createColumnConfigs() {
        // ID字段
        DevColumnConfig idColumn = new DevColumnConfig();
        idColumn.setId(1L);
        idColumn.setConfigId(1L);
        idColumn.setColumnName("id");
        idColumn.setColumnType("BIGINT");
        idColumn.setColumnLength(20);
        idColumn.setIsNullable(0);
        idColumn.setIsPrimaryKey(1);
        idColumn.setJavaFieldName("id");
        idColumn.setJavaType("Long");
        idColumn.setFieldLabel("主键ID");
        idColumn.setIsQueryField(0);
        idColumn.setIsListShow(1);
        idColumn.setIsRequired(1);
        idColumn.setSortOrder(1);
        idColumn.setFormType("input");
        idColumn.setQueryType("eq");

        // 用户名字段
        DevColumnConfig nameColumn = new DevColumnConfig();
        nameColumn.setId(2L);
        nameColumn.setConfigId(1L);
        nameColumn.setColumnName("username");
        nameColumn.setColumnType("VARCHAR");
        nameColumn.setColumnLength(100);
        nameColumn.setIsNullable(0);
        nameColumn.setIsPrimaryKey(0);
        nameColumn.setJavaFieldName("username");
        nameColumn.setJavaType("String");
        nameColumn.setFieldLabel("用户名");
        nameColumn.setIsQueryField(1);
        nameColumn.setIsListShow(1);
        nameColumn.setIsRequired(1);
        nameColumn.setSortOrder(2);
        nameColumn.setFormType("input");
        nameColumn.setQueryType("like");

        // 邮箱字段
        DevColumnConfig emailColumn = new DevColumnConfig();
        emailColumn.setId(3L);
        emailColumn.setConfigId(1L);
        emailColumn.setColumnName("email");
        emailColumn.setColumnType("VARCHAR");
        emailColumn.setColumnLength(200);
        emailColumn.setIsNullable(1);
        emailColumn.setIsPrimaryKey(0);
        emailColumn.setJavaFieldName("email");
        emailColumn.setJavaType("String");
        emailColumn.setFieldLabel("邮箱");
        emailColumn.setIsQueryField(1);
        emailColumn.setIsListShow(1);
        emailColumn.setIsRequired(0);
        emailColumn.setSortOrder(3);
        emailColumn.setFormType("email");
        emailColumn.setQueryType("like");

        // 状态字段
        DevColumnConfig statusColumn = new DevColumnConfig();
        statusColumn.setId(4L);
        statusColumn.setConfigId(1L);
        statusColumn.setColumnName("status");
        statusColumn.setColumnType("TINYINT");
        statusColumn.setColumnLength(1);
        statusColumn.setIsNullable(0);
        statusColumn.setIsPrimaryKey(0);
        statusColumn.setJavaFieldName("status");
        statusColumn.setJavaType("Integer");
        statusColumn.setFieldLabel("状态");
        statusColumn.setIsQueryField(1);
        statusColumn.setIsListShow(1);
        statusColumn.setIsRequired(1);
        statusColumn.setSortOrder(4);
        statusColumn.setFormType("select");
        statusColumn.setQueryType("eq");
        statusColumn.setDictCode("sys_status");

        return Arrays.asList(idColumn, nameColumn, emailColumn, statusColumn);
    }
}