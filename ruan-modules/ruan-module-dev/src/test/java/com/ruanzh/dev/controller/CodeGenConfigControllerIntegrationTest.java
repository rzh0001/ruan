package com.ruanzh.dev.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGenConfigVO;
import com.ruanzh.dev.entity.dto.GlobalConfigUpdateDto;
import com.ruanzh.dev.entity.dto.SaveConfigDto;
import com.ruanzh.dev.service.DevColumnConfigService;
import com.ruanzh.dev.service.DevGlobalConfigService;
import com.ruanzh.dev.service.DevTableConfigService;
import com.ruanzh.web.domain.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 代码生成配置管理控制器集成测试
 * 测试配置创建、保存、查询功能
 *
 * @author ruanzh
 * @since 1.0
 */
@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("代码生成配置管理API集成测试")
public class CodeGenConfigControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DevTableConfigService tableConfigService;

    @Autowired
    private DevColumnConfigService columnConfigService;

    @Autowired
    private DevGlobalConfigService globalConfigService;

    private static final String BASE_URL = "/api/codegen/config";
    private static final String TEST_TABLE_NAME = "test_user";

    @BeforeEach
    void setUp() {
        // 清理测试数据
        cleanupTestData();
        
        // 初始化全局配置
        initializeGlobalConfig();
    }

    /**
     * 测试配置创建功能
     * 验证需求 4.1：创建表配置接口
     */
    @Test
    @DisplayName("测试创建表配置 - 成功场景")
    void testCreateTableConfig_Success() throws Exception {
        // 执行创建配置请求
        MvcResult result = mockMvc.perform(post(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("操作成功"))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.config").exists())
                .andExpect(jsonPath("$.data.fieldConfigs").exists())
                .andReturn();

        // 验证响应数据
        String responseContent = result.getResponse().getContentAsString();
        Result<CodeGenConfigVO> response = objectMapper.readValue(responseContent, 
                objectMapper.getTypeFactory().constructParametricType(Result.class, CodeGenConfigVO.class));
        
        assertNotNull(response.getData());
        CodeGenConfigVO configVO = response.getData();
        
        // 验证表配置
        DevTableConfig config = configVO.config();
        assertNotNull(config);
        assertEquals(TEST_TABLE_NAME, config.getTableName());
        assertNotNull(config.getClassName());
        assertNotNull(config.getModuleName());
        assertNotNull(config.getFunctionName());
        assertEquals(Integer.valueOf(0), config.getConfigStatus()); // 草稿状态
        
        // 验证字段配置
        List<DevColumnConfig> fieldConfigs = configVO.fieldConfigs();
        assertNotNull(fieldConfigs);
        assertFalse(fieldConfigs.isEmpty());
        
        // 验证字段配置的基本属性
        DevColumnConfig firstField = fieldConfigs.get(0);
        assertNotNull(firstField.getColumnName());
        assertNotNull(firstField.getJavaFieldName());
        assertNotNull(firstField.getJavaType());
        assertNotNull(firstField.getFieldLabel());
        assertNotNull(firstField.getFormType());
        
        // 验证数据库中的数据
        DevTableConfig savedConfig = tableConfigService.getById(config.getId());
        assertNotNull(savedConfig);
        assertEquals(TEST_TABLE_NAME, savedConfig.getTableName());
    }

    /**
     * 测试创建已存在配置的表 - 失败场景
     */
    @Test
    @DisplayName("测试创建表配置 - 表配置已存在")
    void testCreateTableConfig_AlreadyExists() throws Exception {
        // 先创建一个配置
        createTestTableConfig();

        // 再次创建相同表的配置，应该失败
        mockMvc.perform(post(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("创建表配置失败: 表 " + TEST_TABLE_NAME + " 的配置已存在"));
    }

    /**
     * 测试配置查询功能
     * 验证需求 4.2：获取表配置接口
     */
    @Test
    @DisplayName("测试获取表配置 - 成功场景")
    void testGetTableConfig_Success() throws Exception {
        // 先创建配置
        CodeGenConfigVO createdConfig = createTestTableConfig();

        // 查询配置
        MvcResult result = mockMvc.perform(get(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.config.tableName").value(TEST_TABLE_NAME))
                .andExpect(jsonPath("$.data.fieldConfigs").isArray())
                .andReturn();

        // 验证响应数据
        String responseContent = result.getResponse().getContentAsString();
        Result<CodeGenConfigVO> response = objectMapper.readValue(responseContent, 
                objectMapper.getTypeFactory().constructParametricType(Result.class, CodeGenConfigVO.class));
        
        CodeGenConfigVO configVO = response.getData();
        assertNotNull(configVO);
        assertEquals(TEST_TABLE_NAME, configVO.config().getTableName());
        assertEquals(createdConfig.config().getId(), configVO.config().getId());
        assertEquals(createdConfig.fieldConfigs().size(), configVO.fieldConfigs().size());
    }

    /**
     * 测试查询不存在的配置 - 失败场景
     */
    @Test
    @DisplayName("测试获取表配置 - 配置不存在")
    void testGetTableConfig_NotExists() throws Exception {
        String nonExistentTable = "non_existent_table";

        mockMvc.perform(get(BASE_URL + "/tables/{tableName}", nonExistentTable)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("获取表配置失败: 表 " + nonExistentTable + " 的配置不存在"));
    }

    /**
     * 测试配置保存功能
     * 验证需求 4.3：保存配置接口
     */
    @Test
    @DisplayName("测试保存配置 - 成功场景")
    void testSaveConfig_Success() throws Exception {
        // 先创建配置
        CodeGenConfigVO originalConfig = createTestTableConfig();

        // 修改配置
        DevTableConfig modifiedTableConfig = originalConfig.config();
        modifiedTableConfig.setFunctionName("修改后的功能名称");
        modifiedTableConfig.setConfigStatus(1); // 设置为已完成状态

        // 修改字段配置
        List<DevColumnConfig> modifiedFieldConfigs = originalConfig.fieldConfigs();
        if (!modifiedFieldConfigs.isEmpty()) {
            DevColumnConfig firstField = modifiedFieldConfigs.get(0);
            firstField.setFieldLabel("修改后的字段标签");
            firstField.setIsRequired(1);
            firstField.setPlaceholder("修改后的占位符");
        }

        SaveConfigDto saveConfigDto = new SaveConfigDto(modifiedTableConfig, modifiedFieldConfigs);

        // 执行保存请求
        MvcResult result = mockMvc.perform(put(BASE_URL + "/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(saveConfigDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.config.functionName").value("修改后的功能名称"))
                .andExpect(jsonPath("$.data.config.configStatus").value(1))
                .andReturn();

        // 验证响应数据
        String responseContent = result.getResponse().getContentAsString();
        Result<CodeGenConfigVO> response = objectMapper.readValue(responseContent, 
                objectMapper.getTypeFactory().constructParametricType(Result.class, CodeGenConfigVO.class));
        
        CodeGenConfigVO savedConfig = response.getData();
        assertNotNull(savedConfig);
        assertEquals("修改后的功能名称", savedConfig.config().getFunctionName());
        assertEquals(Integer.valueOf(1), savedConfig.config().getConfigStatus());

        // 验证字段配置的修改
        if (!savedConfig.fieldConfigs().isEmpty()) {
            DevColumnConfig firstField = savedConfig.fieldConfigs().get(0);
            assertEquals("修改后的字段标签", firstField.getFieldLabel());
            assertEquals(Integer.valueOf(1), firstField.getIsRequired());
            assertEquals("修改后的占位符", firstField.getPlaceholder());
        }

        // 验证数据库中的数据
        DevTableConfig dbConfig = tableConfigService.getById(savedConfig.config().getId());
        assertEquals("修改后的功能名称", dbConfig.getFunctionName());
        assertEquals(Integer.valueOf(1), dbConfig.getConfigStatus());
    }

    /**
     * 测试保存配置 - 验证失败场景
     */
    @Test
    @DisplayName("测试保存配置 - 参数验证失败")
    void testSaveConfig_ValidationFailure() throws Exception {
        // 创建无效的保存请求（config为null）
        SaveConfigDto invalidSaveDto = new SaveConfigDto(null, Arrays.asList());

        mockMvc.perform(put(BASE_URL + "/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidSaveDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    /**
     * 测试配置删除功能
     */
    @Test
    @DisplayName("测试删除配置 - 成功场景")
    void testDeleteConfig_Success() throws Exception {
        // 先创建配置
        CodeGenConfigVO createdConfig = createTestTableConfig();

        // 删除配置
        mockMvc.perform(delete(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));

        // 验证配置已被删除
        DevTableConfig deletedConfig = tableConfigService.getById(createdConfig.config().getId());
        assertNull(deletedConfig);
    }

    /**
     * 测试删除不存在的配置
     */
    @Test
    @DisplayName("测试删除配置 - 配置不存在")
    void testDeleteConfig_NotExists() throws Exception {
        String nonExistentTable = "non_existent_table";

        mockMvc.perform(delete(BASE_URL + "/tables/{tableName}", nonExistentTable)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("删除配置失败: 表 " + nonExistentTable + " 的配置不存在"));
    }

    /**
     * 测试检查配置是否存在
     */
    @Test
    @DisplayName("测试检查配置是否存在")
    void testCheckConfigExists() throws Exception {
        // 测试不存在的配置
        mockMvc.perform(get(BASE_URL + "/tables/{tableName}/exists", "non_existent_table")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(false));

        // 创建配置
        createTestTableConfig();

        // 测试存在的配置
        mockMvc.perform(get(BASE_URL + "/tables/{tableName}/exists", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));
    }

    /**
     * 测试获取全局配置
     */
    @Test
    @DisplayName("测试获取全局配置")
    void testGetGlobalConfig() throws Exception {
        mockMvc.perform(get(BASE_URL + "/global")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.defaultAuthor").value("ruanzh"))
                .andExpect(jsonPath("$.data.backendBasePackage").value("com.ruanzh"));
    }

    /**
     * 测试更新全局配置
     */
    @Test
    @DisplayName("测试更新全局配置")
    void testUpdateGlobalConfig() throws Exception {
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

        MvcResult result = mockMvc.perform(put(BASE_URL + "/global")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.defaultAuthor").value("updated_author"))
                .andExpect(jsonPath("$.data.backendBasePackage").value("com.updated"))
                .andReturn();

        // 验证更新结果
        String responseContent = result.getResponse().getContentAsString();
        Result<DevGlobalConfig> response = objectMapper.readValue(responseContent, 
                objectMapper.getTypeFactory().constructParametricType(Result.class, DevGlobalConfig.class));
        
        DevGlobalConfig updatedConfig = response.getData();
        assertNotNull(updatedConfig);
        assertEquals("updated_author", updatedConfig.getDefaultAuthor());
        assertEquals("com.updated", updatedConfig.getBackendBasePackage());
        assertEquals("2.0", updatedConfig.getDefaultVersion());
    }

    /**
     * 测试更新全局配置 - 验证失败
     */
    @Test
    @DisplayName("测试更新全局配置 - 参数验证失败")
    void testUpdateGlobalConfig_ValidationFailure() throws Exception {
        // 创建无效的更新请求（必填字段为空）
        GlobalConfigUpdateDto invalidUpdateDto = new GlobalConfigUpdateDto(
                "", // 空的作者名
                "",
                "",
                null,
                null,
                null,
                null, // 空的启用标志
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        mockMvc.perform(put(BASE_URL + "/global")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidUpdateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    /**
     * 创建测试用的表配置
     */
    private CodeGenConfigVO createTestTableConfig() {
        // 创建表配置
        DevTableConfig tableConfig = DevTableConfig.builder()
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

        DevTableConfig savedTableConfig = tableConfigService.save(tableConfig);

        // 创建字段配置
        List<DevColumnConfig> fieldConfigs = Arrays.asList(
                createTestColumnConfig(savedTableConfig.getId(), "id", "bigint", true, "主键ID"),
                createTestColumnConfig(savedTableConfig.getId(), "username", "varchar", false, "用户名"),
                createTestColumnConfig(savedTableConfig.getId(), "email", "varchar", false, "邮箱"),
                createTestColumnConfig(savedTableConfig.getId(), "status", "tinyint", false, "状态")
        );

        columnConfigService.saveBatch(fieldConfigs);

        return new CodeGenConfigVO(savedTableConfig, fieldConfigs);
    }

    /**
     * 创建测试用的字段配置
     */
    private DevColumnConfig createTestColumnConfig(Long configId, String columnName, String columnType, 
                                                  boolean isPrimaryKey, String comment) {
        return DevColumnConfig.builder()
                .configId(configId)
                .columnName(columnName)
                .columnType(columnType)
                .columnLength(columnType.equals("varchar") ? 100 : null)
                .isNullable(isPrimaryKey ? 0 : 1)
                .columnComment(comment)
                .isPrimaryKey(isPrimaryKey ? 1 : 0)
                .javaFieldName(convertToJavaFieldName(columnName))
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
     * 字段名转换为Java字段名
     */
    private String convertToJavaFieldName(String columnName) {
        if (columnName.equals("id")) return "id";
        if (columnName.equals("username")) return "username";
        if (columnName.equals("email")) return "email";
        if (columnName.equals("status")) return "status";
        return columnName;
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

    /**
     * 初始化全局配置
     */
    private void initializeGlobalConfig() {
        DevGlobalConfig globalConfig = DevGlobalConfig.builder()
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

        globalConfigService.updateGlobalConfig(globalConfig);
    }

    /**
     * 清理测试数据
     */
    private void cleanupTestData() {
        // 由于使用@Transactional，测试结束后会自动回滚，不需要手动清理
    }
}