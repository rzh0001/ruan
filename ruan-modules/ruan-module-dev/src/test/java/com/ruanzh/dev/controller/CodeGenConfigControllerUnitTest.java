package com.ruanzh.dev.controller;

import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGenConfigVO;
import com.ruanzh.dev.entity.dto.GlobalConfigUpdateDto;
import com.ruanzh.dev.entity.dto.SaveConfigDto;
import com.ruanzh.dev.service.biz.CodeGenConfigBizService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 代码生成配置管理控制器单元测试
 * 测试配置创建、保存、查询功能
 *
 * @author ruanzh
 * @since 1.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("代码生成配置管理API单元测试")
public class CodeGenConfigControllerUnitTest {

    @Mock
    private CodeGenConfigBizService codeGenConfigBizService;

    @InjectMocks
    private CodeGenConfigController codeGenConfigController;

    private static final String TEST_TABLE_NAME = "test_user";

    private CodeGenConfigVO mockConfigVO;
    private DevGlobalConfig mockGlobalConfig;

    @BeforeEach
    void setUp() {
        mockConfigVO = createMockConfigVO();
        mockGlobalConfig = createMockGlobalConfig();
    }

    /**
     * 测试配置创建功能 - 成功场景
     * 验证需求 4.1：创建表配置接口
     */
    @Test
    @DisplayName("测试创建表配置 - 成功场景")
    void testCreateTableConfig_Success() {
        // 准备测试数据
        when(codeGenConfigBizService.createTableConfig(TEST_TABLE_NAME))
                .thenReturn(mockConfigVO);

        // 执行测试
        Result<CodeGenConfigVO> result = codeGenConfigController.createTableConfig(TEST_TABLE_NAME);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertNotNull(result.getData());
        assertEquals(TEST_TABLE_NAME, result.getData().config().getTableName());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).createTableConfig(TEST_TABLE_NAME);
    }

    /**
     * 测试创建已存在配置的表 - 失败场景
     */
    @Test
    @DisplayName("测试创建表配置 - 表配置已存在")
    void testCreateTableConfig_AlreadyExists() {
        // 准备测试数据 - 模拟业务异常
        when(codeGenConfigBizService.createTableConfig(TEST_TABLE_NAME))
                .thenThrow(new RuntimeException("表 " + TEST_TABLE_NAME + " 的配置已存在"));

        // 执行测试
        Result<CodeGenConfigVO> result = codeGenConfigController.createTableConfig(TEST_TABLE_NAME);

        // 验证结果
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("创建表配置失败"));
        assertTrue(result.getMessage().contains("表 " + TEST_TABLE_NAME + " 的配置已存在"));
        assertNull(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).createTableConfig(TEST_TABLE_NAME);
    }

    /**
     * 测试配置查询功能 - 成功场景
     * 验证需求 4.2：获取表配置接口
     */
    @Test
    @DisplayName("测试获取表配置 - 成功场景")
    void testGetTableConfig_Success() {
        // 准备测试数据
        when(codeGenConfigBizService.getTableConfig(TEST_TABLE_NAME))
                .thenReturn(mockConfigVO);

        // 执行测试
        Result<CodeGenConfigVO> result = codeGenConfigController.getTableConfig(TEST_TABLE_NAME);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertNotNull(result.getData());
        assertEquals(TEST_TABLE_NAME, result.getData().config().getTableName());
        assertFalse(result.getData().fieldConfigs().isEmpty());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).getTableConfig(TEST_TABLE_NAME);
    }

    /**
     * 测试查询不存在的配置 - 失败场景
     */
    @Test
    @DisplayName("测试获取表配置 - 配置不存在")
    void testGetTableConfig_NotExists() {
        String nonExistentTable = "non_existent_table";

        // 准备测试数据 - 模拟业务异常
        when(codeGenConfigBizService.getTableConfig(nonExistentTable))
                .thenThrow(new RuntimeException("表 " + nonExistentTable + " 的配置不存在"));

        // 执行测试
        Result<CodeGenConfigVO> result = codeGenConfigController.getTableConfig(nonExistentTable);

        // 验证结果
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("获取表配置失败"));
        assertTrue(result.getMessage().contains("表 " + nonExistentTable + " 的配置不存在"));
        assertNull(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).getTableConfig(nonExistentTable);
    }

    /**
     * 测试配置保存功能 - 成功场景
     * 验证需求 4.3：保存配置接口
     */
    @Test
    @DisplayName("测试保存配置 - 成功场景")
    void testSaveConfig_Success() {
        // 准备测试数据
        mockConfigVO.config().setFunctionName("修改后的功能名称");
        mockConfigVO.config().setConfigStatus(1);

        SaveConfigDto saveConfigDto = new SaveConfigDto(mockConfigVO.config(), mockConfigVO.fieldConfigs());
        
        when(codeGenConfigBizService.saveConfig(any(SaveConfigDto.class)))
                .thenReturn(mockConfigVO);

        // 执行测试
        Result<CodeGenConfigVO> result = codeGenConfigController.saveConfig(saveConfigDto);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertNotNull(result.getData());
        assertEquals("修改后的功能名称", result.getData().config().getFunctionName());
        assertEquals(Integer.valueOf(1), result.getData().config().getConfigStatus());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).saveConfig(any(SaveConfigDto.class));
    }

    /**
     * 测试保存配置 - 业务异常场景
     */
    @Test
    @DisplayName("测试保存配置 - 业务异常")
    void testSaveConfig_BusinessException() {
        // 准备测试数据
        SaveConfigDto saveConfigDto = new SaveConfigDto(mockConfigVO.config(), mockConfigVO.fieldConfigs());
        
        when(codeGenConfigBizService.saveConfig(any(SaveConfigDto.class)))
                .thenThrow(new RuntimeException("保存配置时发生错误"));

        // 执行测试
        Result<CodeGenConfigVO> result = codeGenConfigController.saveConfig(saveConfigDto);

        // 验证结果
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("保存配置失败"));
        assertTrue(result.getMessage().contains("保存配置时发生错误"));
        assertNull(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).saveConfig(any(SaveConfigDto.class));
    }

    /**
     * 测试配置删除功能
     */
    @Test
    @DisplayName("测试删除配置 - 成功场景")
    void testDeleteConfig_Success() {
        // 准备测试数据
        when(codeGenConfigBizService.deleteConfig(TEST_TABLE_NAME))
                .thenReturn(true);

        // 执行测试
        Result<Boolean> result = codeGenConfigController.deleteConfig(TEST_TABLE_NAME);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertTrue(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).deleteConfig(TEST_TABLE_NAME);
    }

    /**
     * 测试删除不存在的配置
     */
    @Test
    @DisplayName("测试删除配置 - 配置不存在")
    void testDeleteConfig_NotExists() {
        String nonExistentTable = "non_existent_table";

        // 准备测试数据 - 模拟业务异常
        when(codeGenConfigBizService.deleteConfig(nonExistentTable))
                .thenThrow(new RuntimeException("表 " + nonExistentTable + " 的配置不存在"));

        // 执行测试
        Result<Boolean> result = codeGenConfigController.deleteConfig(nonExistentTable);

        // 验证结果
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("删除配置失败"));
        assertTrue(result.getMessage().contains("表 " + nonExistentTable + " 的配置不存在"));
        assertNull(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).deleteConfig(nonExistentTable);
    }

    /**
     * 测试检查配置是否存在 - 存在场景
     */
    @Test
    @DisplayName("测试检查配置是否存在 - 配置存在")
    void testCheckConfigExists_Exists() {
        // 准备测试数据
        when(codeGenConfigBizService.getTableConfig(TEST_TABLE_NAME))
                .thenReturn(mockConfigVO);

        // 执行测试
        Result<Boolean> result = codeGenConfigController.checkConfigExists(TEST_TABLE_NAME);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertTrue(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).getTableConfig(TEST_TABLE_NAME);
    }

    /**
     * 测试检查配置是否存在 - 不存在场景
     */
    @Test
    @DisplayName("测试检查配置是否存在 - 配置不存在")
    void testCheckConfigExists_NotExists() {
        String nonExistentTable = "non_existent_table";

        // 准备测试数据 - 模拟业务异常
        when(codeGenConfigBizService.getTableConfig(nonExistentTable))
                .thenThrow(new RuntimeException("配置不存在"));

        // 执行测试
        Result<Boolean> result = codeGenConfigController.checkConfigExists(nonExistentTable);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertFalse(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).getTableConfig(nonExistentTable);
    }

    /**
     * 测试获取全局配置
     */
    @Test
    @DisplayName("测试获取全局配置")
    void testGetGlobalConfig() {
        // 准备测试数据
        when(codeGenConfigBizService.getGlobalConfig())
                .thenReturn(mockGlobalConfig);

        // 执行测试
        Result<DevGlobalConfig> result = codeGenConfigController.getGlobalConfig();

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertNotNull(result.getData());
        assertEquals("ruanzh", result.getData().getDefaultAuthor());
        assertEquals("com.ruanzh", result.getData().getBackendBasePackage());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).getGlobalConfig();
    }

    /**
     * 测试更新全局配置
     */
    @Test
    @DisplayName("测试更新全局配置")
    void testUpdateGlobalConfig() {
        // 准备测试数据
        GlobalConfigUpdateDto updateDto = new GlobalConfigUpdateDto(
                "updated_author",
                "2.0",
                "com.updated",
                "com.ruanzh.base.BaseEntity",
                "com.ruanzh.base.BaseController",
                "com.ruanzh.base.BaseService",
                1,
                1,
                1,
                1,
                1,
                "updated-modules",
                1,
                "updated-frontend",
                "id,created,updated"
        );

        DevGlobalConfig updatedConfig = createMockGlobalConfig();
        updatedConfig.setDefaultAuthor("updated_author");
        updatedConfig.setBackendBasePackage("com.updated");
        updatedConfig.setDefaultVersion("2.0");
        
        when(codeGenConfigBizService.updateGlobalConfig(any(GlobalConfigUpdateDto.class)))
                .thenReturn(updatedConfig);

        // 执行测试
        Result<DevGlobalConfig> result = codeGenConfigController.updateGlobalConfig(updateDto);

        // 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertNotNull(result.getData());
        assertEquals("updated_author", result.getData().getDefaultAuthor());
        assertEquals("com.updated", result.getData().getBackendBasePackage());
        assertEquals("2.0", result.getData().getDefaultVersion());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).updateGlobalConfig(any(GlobalConfigUpdateDto.class));
    }

    /**
     * 测试更新全局配置 - 业务异常
     */
    @Test
    @DisplayName("测试更新全局配置 - 业务异常")
    void testUpdateGlobalConfig_BusinessException() {
        // 准备测试数据
        GlobalConfigUpdateDto updateDto = new GlobalConfigUpdateDto(
                "updated_author",
                "2.0",
                "com.updated",
                null,
                null,
                null,
                1,
                1,
                1,
                1,
                1,
                "updated-modules",
                1,
                "updated-frontend",
                "id,created,updated"
        );
        
        when(codeGenConfigBizService.updateGlobalConfig(any(GlobalConfigUpdateDto.class)))
                .thenThrow(new RuntimeException("更新全局配置时发生错误"));

        // 执行测试
        Result<DevGlobalConfig> result = codeGenConfigController.updateGlobalConfig(updateDto);

        // 验证结果
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertTrue(result.getMessage().contains("更新全局配置失败"));
        assertTrue(result.getMessage().contains("更新全局配置时发生错误"));
        assertNull(result.getData());

        // 验证方法调用
        verify(codeGenConfigBizService, times(1)).updateGlobalConfig(any(GlobalConfigUpdateDto.class));
    }

    /**
     * 创建Mock配置VO
     */
    private CodeGenConfigVO createMockConfigVO() {
        DevTableConfig tableConfig = DevTableConfig.builder()
                .id(1L)
                .tableName(TEST_TABLE_NAME)
                .tableComment("测试用户表")
                .moduleName("test")
                .packageName("com.ruanzh.test")
                .className("TestUser")
                .functionName("测试用户管理")
                .author("ruanzh")
                .genEntity(1)
                .genController(1)
                .genService(1)
                .genMapper(1)
                .genDto(1)
                .genVo(1)
                .genFrontend(1)
                .backendPath("ruan-modules/ruan-module-test")
                .frontendPath("ruan-frontend/src/modules/test")
                .isTreeStructure(0)
                .configStatus(0)
                .build();

        List<DevColumnConfig> fieldConfigs = Arrays.asList(
                createMockColumnConfig(1L, "id", "bigint", true, "主键ID"),
                createMockColumnConfig(1L, "username", "varchar", false, "用户名"),
                createMockColumnConfig(1L, "email", "varchar", false, "邮箱"),
                createMockColumnConfig(1L, "status", "tinyint", false, "状态")
        );

        return new CodeGenConfigVO(tableConfig, fieldConfigs);
    }

    /**
     * 创建Mock字段配置
     */
    private DevColumnConfig createMockColumnConfig(Long configId, String columnName, String columnType, 
                                                  boolean isPrimaryKey, String comment) {
        return DevColumnConfig.builder()
                .id(1L)
                .configId(configId)
                .columnName(columnName)
                .columnType(columnType)
                .columnLength(columnType.equals("varchar") ? 100 : null)
                .isNullable(isPrimaryKey ? 0 : 1)
                .columnComment(comment)
                .isPrimaryKey(isPrimaryKey ? 1 : 0)
                .javaFieldName(columnName)
                .javaType(mapToJavaType(columnType))
                .fieldLabel(comment)
                .fieldDescription(comment)
                .sortOrder(1)
                .formType(inferFormType(columnName, columnType))
                .isRequired(isPrimaryKey ? 0 : 1)
                .isReadonly(0)
                .placeholder("请输入" + comment)
                .isQueryField(isPrimaryKey ? 0 : 1)
                .queryType("eq")
                .isListShow(1)
                .isSortable(0)
                .dictCode(columnName.equals("status") ? "sys_status" : null)
                .build();
    }

    /**
     * 创建Mock全局配置
     */
    private DevGlobalConfig createMockGlobalConfig() {
        return DevGlobalConfig.builder()
                .id(1L)
                .defaultAuthor("ruanzh")
                .defaultVersion("1.0")
                .backendBasePackage("com.ruanzh")
                .backendBaseEntity("com.ruanzh.base.BaseEntity")
                .backendBaseController("com.ruanzh.base.BaseController")
                .backendBaseService("com.ruanzh.base.BaseService")
                .backendEnable(1)
                .backendUseLombok(1)
                .backendUseSwagger(1)
                .backendUseValidation(1)
                .backendUseRecordDto(1)
                .backendModulesPath("ruan-modules")
                .frontendEnable(1)
                .frontendModulesPath("ruan-frontend/src/modules")
                .frontendExcludeColumns("id,created,created_by,updated,updated_by,version")
                .build();
    }

    /**
     * 数据库类型映射到Java类型
     */
    private String mapToJavaType(String columnType) {
        if (columnType.equals("bigint")) return "Long";
        if (columnType.equals("varchar")) return "String";
        if (columnType.equals("tinyint")) return "Integer";
        return "String";
    }

    /**
     * 推断表单类型
     */
    private String inferFormType(String columnName, String columnType) {
        if (columnName.equals("email")) return "email";
        if (columnName.equals("status")) return "select";
        if (columnType.equals("tinyint")) return "number";
        return "input";
    }
}