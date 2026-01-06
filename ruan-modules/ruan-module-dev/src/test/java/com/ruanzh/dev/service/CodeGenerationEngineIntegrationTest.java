package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 代码生成引擎集成测试
 * 测试实际的模板渲染和代码生成功能
 *
 * @author ruanzh
 * @since 1.0
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CodeGenerationEngineIntegrationTest {

    @Autowired
    private DevTableConfigService tableConfigService;

    @Autowired
    private DevColumnConfigService columnConfigService;

    @Autowired
    private CodeGeneratorConfigService configService;

    @Autowired
    private CodeGenerationEngine codeGenerationEngine;

    @Test
    void testGenerateCodeWithRealData() {
        // 创建测试表配置
        DevTableConfig tableConfig = createTestTableConfig();
        DevTableConfig savedTableConfig = tableConfigService.save(tableConfig);
        
        // 创建测试字段配置
        List<DevColumnConfig> columnConfigs = createTestColumnConfigs(savedTableConfig.getId());
        columnConfigService.saveBatch(columnConfigs);
        
        // 执行代码生成
        GenerationOptions options = GenerationOptions.createBackendOnly();
        GenerationResult result = codeGenerationEngine.generateCode(savedTableConfig.getId(), options);
        
        // 验证结果
        assertNotNull(result);
        assertTrue(result.isSuccess(), "代码生成应该成功: " + result.getMessage());
        assertEquals("test_user", result.getTableName());
        assertEquals("test", result.getModuleName());
        assertNotNull(result.getFiles());
        assertTrue(result.getFileCount() > 0, "应该生成至少一个文件");
        
        // 验证生成的文件类型
        assertTrue(result.getJavaFileCount() > 0, "应该生成Java文件");
        
        // 打印生成的文件信息（用于调试）
        System.out.println("生成的文件数量: " + result.getFileCount());
        result.getFiles().forEach(file -> {
            System.out.println("文件: " + file.getFileName() + " (" + file.getFileType() + ")");
        });
    }

    @Test
    void testPreviewCodeWithRealData() {
        // 创建测试表配置
        DevTableConfig tableConfig = createTestTableConfig();
        DevTableConfig savedTableConfig = tableConfigService.save(tableConfig);
        
        // 创建测试字段配置
        List<DevColumnConfig> columnConfigs = createTestColumnConfigs(savedTableConfig.getId());
        columnConfigService.saveBatch(columnConfigs);
        
        // 执行代码预览
        GenerationOptions options = GenerationOptions.createBackendOnly();
        Map<String, String> preview = codeGenerationEngine.previewCode(savedTableConfig.getId(), options);
        
        // 验证结果
        assertNotNull(preview);
        assertFalse(preview.isEmpty(), "预览应该包含代码内容");
        
        // 验证包含实体类
        assertTrue(preview.containsKey("TestUser.java"), "应该包含实体类文件");
        
        // 验证代码内容不为空
        preview.forEach((fileName, content) -> {
            assertNotNull(content, "文件内容不应为空: " + fileName);
            assertFalse(content.trim().isEmpty(), "文件内容不应为空白: " + fileName);
        });
        
        // 打印预览信息（用于调试）
        System.out.println("预览文件数量: " + preview.size());
        preview.keySet().forEach(fileName -> {
            System.out.println("预览文件: " + fileName);
        });
    }

    private DevTableConfig createTestTableConfig() {
        DevTableConfig config = new DevTableConfig();
        config.setTableName("test_user");
        config.setTableComment("测试用户表");
        config.setModuleName("test");
        config.setClassName("TestUser");
        config.setFunctionName("测试用户");
        config.setIsTree(0);
        return config;
    }

    private List<DevColumnConfig> createTestColumnConfigs(Long configId) {
        // ID字段
        DevColumnConfig idColumn = new DevColumnConfig();
        idColumn.setConfigId(configId);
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
        nameColumn.setConfigId(configId);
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
        emailColumn.setConfigId(configId);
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
        statusColumn.setConfigId(configId);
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