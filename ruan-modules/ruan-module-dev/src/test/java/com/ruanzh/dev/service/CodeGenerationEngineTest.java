package com.ruanzh.dev.service;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.entity.dto.GenerationOptions;
import com.ruanzh.dev.entity.dto.GenerationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 代码生成引擎测试
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
class CodeGenerationEngineTest {

    @Mock
    private DevTableConfigService tableConfigService;

    @Mock
    private DevColumnConfigService columnConfigService;

    @Mock
    private CodeGeneratorConfigService configService;

    @InjectMocks
    private CodeGenerationEngine codeGenerationEngine;

    private DevTableConfig testTableConfig;
    private List<DevColumnConfig> testColumnConfigs;
    private CodeGeneratorConfig testGlobalConfig;

    @BeforeEach
    void setUp() {
        // 创建测试用的表配置
        testTableConfig = new DevTableConfig();
        testTableConfig.setId(1L);
        testTableConfig.setTableName("test_user");
        testTableConfig.setTableComment("测试用户表");
        testTableConfig.setModuleName("test");
        testTableConfig.setClassName("TestUser");
        testTableConfig.setFunctionName("测试用户");
        testTableConfig.setIsTree(0);

        // 创建测试用的字段配置
        DevColumnConfig idColumn = new DevColumnConfig();
        idColumn.setId(1L);
        idColumn.setConfigId(1L);
        idColumn.setColumnName("id");
        idColumn.setColumnType("BIGINT");
        idColumn.setJavaFieldName("id");
        idColumn.setJavaType("Long");
        idColumn.setFieldLabel("主键ID");
        idColumn.setIsPrimaryKey(1);
        idColumn.setIsQueryField(0);
        idColumn.setIsListShow(1);
        idColumn.setIsRequired(1);
        idColumn.setSortOrder(1);

        DevColumnConfig nameColumn = new DevColumnConfig();
        nameColumn.setId(2L);
        nameColumn.setConfigId(1L);
        nameColumn.setColumnName("name");
        nameColumn.setColumnType("VARCHAR");
        nameColumn.setColumnLength(100);
        nameColumn.setJavaFieldName("name");
        nameColumn.setJavaType("String");
        nameColumn.setFieldLabel("用户名");
        nameColumn.setIsPrimaryKey(0);
        nameColumn.setIsQueryField(1);
        nameColumn.setIsListShow(1);
        nameColumn.setIsRequired(1);
        nameColumn.setFormType("input");
        nameColumn.setQueryType("like");
        nameColumn.setSortOrder(2);

        testColumnConfigs = Arrays.asList(idColumn, nameColumn);

        // 创建测试用的全局配置
        testGlobalConfig = CodeGeneratorConfig.createDefault();
    }

    @Test
    void testGenerateCodeSuccess() {
        // 准备测试数据
        when(tableConfigService.getEntityById(1L)).thenReturn(testTableConfig);
        when(columnConfigService.getByConfigId(1L)).thenReturn(testColumnConfigs);
        when(configService.getConfig()).thenReturn(testGlobalConfig);

        // 执行测试
        GenerationOptions options = GenerationOptions.createDefault();
        GenerationResult result = codeGenerationEngine.generateCode(1L, options);

        // 验证结果
        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertEquals("test_user", result.getTableName());
        assertEquals("test", result.getModuleName());
        assertNotNull(result.getFiles());
        assertTrue(result.getFileCount() > 0);
        assertNotNull(result.getGeneratedAt());
    }

    @Test
    void testGenerateCodeWithInvalidConfigId() {
        // 准备测试数据
        when(tableConfigService.getEntityById(999L)).thenReturn(null);

        // 执行测试
        GenerationOptions options = GenerationOptions.createDefault();
        GenerationResult result = codeGenerationEngine.generateCode(999L, options);

        // 验证结果
        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("表配置不存在"));
    }

    @Test
    void testPreviewCodeSuccess() {
        // 准备测试数据
        when(tableConfigService.getEntityById(1L)).thenReturn(testTableConfig);
        when(columnConfigService.getByConfigId(1L)).thenReturn(testColumnConfigs);
        when(configService.getConfig()).thenReturn(testGlobalConfig);

        // 执行测试
        GenerationOptions options = GenerationOptions.createBackendOnly();
        var preview = codeGenerationEngine.previewCode(1L, options);

        // 验证结果
        assertNotNull(preview);
        assertFalse(preview.isEmpty());
    }

    @Test
    void testGenerationOptionsCreateDefault() {
        GenerationOptions options = GenerationOptions.createDefault();
        
        assertTrue(options.isGenEntity());
        assertTrue(options.isGenController());
        assertTrue(options.isGenService());
        assertTrue(options.isGenMapper());
        assertTrue(options.isGenDto());
        assertFalse(options.isGenFrontend());
    }

    @Test
    void testGenerationOptionsCreateAll() {
        GenerationOptions options = GenerationOptions.createAll();
        
        assertTrue(options.isGenEntity());
        assertTrue(options.isGenController());
        assertTrue(options.isGenService());
        assertTrue(options.isGenMapper());
        assertTrue(options.isGenDto());
        assertTrue(options.isGenFrontend());
    }

    @Test
    void testGenerationOptionsCreateFrontendOnly() {
        GenerationOptions options = GenerationOptions.createFrontendOnly();
        
        assertFalse(options.isGenEntity());
        assertFalse(options.isGenController());
        assertFalse(options.isGenService());
        assertFalse(options.isGenMapper());
        assertFalse(options.isGenDto());
        assertTrue(options.isGenFrontend());
    }
}