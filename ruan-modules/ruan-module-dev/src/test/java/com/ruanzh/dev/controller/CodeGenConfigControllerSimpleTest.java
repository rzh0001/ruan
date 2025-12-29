package com.ruanzh.dev.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGenConfigVO;
import com.ruanzh.dev.entity.dto.GlobalConfigUpdateDto;
import com.ruanzh.dev.entity.dto.SaveConfigDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 代码生成配置管理控制器简化测试
 * 使用Mock测试配置创建、保存、查询功能
 *
 * @author ruanzh
 * @since 1.0
 */
@WebMvcTest(CodeGenConfigController.class)
@DisplayName("代码生成配置管理API简化测试")
public class CodeGenConfigControllerSimpleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private com.ruanzh.dev.service.biz.CodeGenConfigBizService codeGenConfigBizService;

    private static final String BASE_URL = "/api/codegen/config";
    private static final String TEST_TABLE_NAME = "test_user";

    /**
     * 测试配置创建功能 - 成功场景
     * 验证需求 4.1：创建表配置接口
     */
    @Test
    @DisplayName("测试创建表配置 - 成功场景")
    void testCreateTableConfig_Success() throws Exception {
        // 准备测试数据
        CodeGenConfigVO mockConfigVO = createMockConfigVO();
        
        // 配置Mock行为
        when(codeGenConfigBizService.createTableConfig(TEST_TABLE_NAME))
                .thenReturn(mockConfigVO);

        // 执行测试
        mockMvc.perform(post(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("操作成功"))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.config").exists())
                .andExpect(jsonPath("$.data.fieldConfigs").exists())
                .andExpect(jsonPath("$.data.config.tableName").value(TEST_TABLE_NAME));
    }

    /**
     * 测试创建已存在配置的表 - 失败场景
     */
    @Test
    @DisplayName("测试创建表配置 - 表配置已存在")
    void testCreateTableConfig_AlreadyExists() throws Exception {
        // 配置Mock行为 - 抛出业务异常
        when(codeGenConfigBizService.createTableConfig(TEST_TABLE_NAME))
                .thenThrow(new RuntimeException("表 " + TEST_TABLE_NAME + " 的配置已存在"));

        // 执行测试
        mockMvc.perform(post(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("创建表配置失败: 表 " + TEST_TABLE_NAME + " 的配置已存在"));
    }

    /**
     * 测试配置查询功能 - 成功场景
     * 验证需求 4.2：获取表配置接口
     */
    @Test
    @DisplayName("测试获取表配置 - 成功场景")
    void testGetTableConfig_Success() throws Exception {
        // 准备测试数据
        CodeGenConfigVO mockConfigVO = createMockConfigVO();
        
        // 配置Mock行为
        when(codeGenConfigBizService.getTableConfig(TEST_TABLE_NAME))
                .thenReturn(mockConfigVO);

        // 执行测试
        mockMvc.perform(get(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.config.tableName").value(TEST_TABLE_NAME))
                .andExpect(jsonPath("$.data.fieldConfigs").isArray());
    }

    /**
     * 测试查询不存在的配置 - 失败场景
     */
    @Test
    @DisplayName("测试获取表配置 - 配置不存在")
    void testGetTableConfig_NotExists() throws Exception {
        String nonExistentTable = "non_existent_table";

        // 配置Mock行为 - 抛出业务异常
        when(codeGenConfigBizService.getTableConfig(nonExistentTable))
                .thenThrow(new RuntimeException("表 " + nonExistentTable + " 的配置不存在"));

        // 执行测试
        mockMvc.perform(get(BASE_URL + "/tables/{tableName}", nonExistentTable)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("获取表配置失败: 表 " + nonExistentTable + " 的配置不存在"));
    }

    /**
     * 测试配置保存功能 - 成功场景
     * 验证需求 4.3：保存配置接口
     */
    @Test
    @DisplayName("测试保存配置 - 成功场景")
    void testSaveConfig_Success() throws Exception {
        // 准备测试数据
        CodeGenConfigVO mockConfigVO = createMockConfigVO();
        mockConfigVO.config().setFunctionName("修改后的功能名称");
        mockConfigVO.config().setConfigStatus(1);

        SaveConfigDto saveConfigDto = new SaveConfigDto(mockConfigVO.config(), mockConfigVO.fieldConfigs());
        
        // 配置Mock行为
        when(codeGenConfigBizService.saveConfig(any(SaveConfigDto.class)))
                .thenReturn(mockConfigVO);

        // 执行测试
        mockMvc.perform(put(BASE_URL + "/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(saveConfigDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.config.functionName").value("修改后的功能名称"))
                .andExpect(jsonPath("$.data.config.configStatus").value(1));
    }

    /**
     * 测试保存配置 - 验证失败场景
     */
    @Test
    @DisplayName("测试保存配置 - 参数验证失败")
    void testSaveConfig_ValidationFailure() throws Exception {
        // 创建无效的保存请求（config为null）
        SaveConfigDto invalidSaveDto = new SaveConfigDto(null, Arrays.asList());

        // 执行测试
        mockMvc.perform(put(BASE_URL + "/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidSaveDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    /**
     * 测试配置删除功能
     */
    @Test
    @DisplayName("测试删除配置 - 成功场景")
    void testDeleteConfig_Success() throws Exception {
        // 配置Mock行为
        when(codeGenConfigBizService.deleteConfig(TEST_TABLE_NAME))
                .thenReturn(true);

        // 执行测试
        mockMvc.perform(delete(BASE_URL + "/tables/{tableName}", TEST_TABLE_NAME)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));
    }

    /**
     * 测试删除不存在的配置
     */
    @Test
    @DisplayName("测试删除配置 - 配置不存在")
    void testDeleteConfig_NotExists() throws Exception {
        String nonExistentTable = "non_existent_table";

        // 配置Mock行为 - 抛出业务异常
        when(codeGenConfigBizService.deleteConfig(nonExistentTable))
                .thenThrow(new RuntimeException("表 " + nonExistentTable + " 的配置不存在"));

        // 执行测试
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
        when(codeGenConfigBizService.getTableConfig("non_existent_table"))
                .thenThrow(new RuntimeException("配置不存在"));

        mockMvc.perform(get(BASE_URL + "/tables/{tableName}/exists", "non_existent_table")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(false));

        // 测试存在的配置
        when(codeGenConfigBizService.getTableConfig(TEST_TABLE_NAME))
                .thenReturn(createMockConfigVO());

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
        // 准备测试数据
        DevGlobalConfig mockGlobalConfig = createMockGlobalConfig();
        
        // 配置Mock行为
        when(codeGenConfigBizService.getGlobalConfig())
                .thenReturn(mockGlobalConfig);

        // 执行测试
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

        DevGlobalConfig mockUpdatedConfig = createMockGlobalConfig();
        mockUpdatedConfig.setDefaultAuthor("updated_author");
        mockUpdatedConfig.setBackendBasePackage("com.updated");
        mockUpdatedConfig.setDefaultVersion("2.0");
        
        // 配置Mock行为
        when(codeGenConfigBizService.updateGlobalConfig(any(GlobalConfigUpdateDto.class)))
                .thenReturn(mockUpdatedConfig);

        // 执行测试
        mockMvc.perform(put(BASE_URL + "/global")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.defaultAuthor").value("updated_author"))
                .andExpect(jsonPath("$.data.backendBasePackage").value("com.updated"));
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

        // 执行测试
        mockMvc.perform(put(BASE_URL + "/global")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidUpdateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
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