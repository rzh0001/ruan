package com.ruanzh.dev.service;

import cn.hutool.core.util.StrUtil;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.CodeGeneratorConfig;
import com.ruanzh.dev.service.wrapper.TemplateWrappers;
import com.ruanzh.dev.util.TemplateUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 模板数据服务
 * 负责构建模板渲染所需的数据
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class TemplateDataService {

    /**
     * 构建模板数据
     */
    public Map<String, Object> buildTemplateData(DevTableConfig tableConfig,
                                                 List<DevColumnConfig> columnConfigs,
                                                 CodeGeneratorConfig globalConfig) {
        Map<String, Object> data = new HashMap<>();

        // 基础配置
        buildBasicData(data, tableConfig, columnConfigs, globalConfig);
        
        // 包名和类名信息
        buildPackageAndClassData(data, tableConfig, globalConfig);
        
        // 配置对象
        buildConfigObjects(data, tableConfig, columnConfigs, globalConfig);
        
        // 分类字段
        buildFieldCategories(data, columnConfigs);
        
        // 为前端模板添加字段描述映射
        addFieldDescriptionMapping(data, columnConfigs);
        
        // 生成模式配置（包含树形结构和字典表模式）
        buildGenerationModeData(data, tableConfig, columnConfigs);
        
        // 时间和工具方法
        buildUtilityData(data, globalConfig);

        return data;
    }

    /**
     * 构建基础数据
     */
    private void buildBasicData(Map<String, Object> data, DevTableConfig tableConfig,
                               List<DevColumnConfig> columnConfigs, CodeGeneratorConfig globalConfig) {
        data.put("config", tableConfig);
        data.put("globalConfig", globalConfig);
        data.put("fields", columnConfigs);

        // 表信息
        data.put("tableName", tableConfig.getTableName());
        data.put("tableComment", tableConfig.getTableComment());
        data.put("className", tableConfig.getClassName());
        data.put("moduleName", tableConfig.getModuleName());
        data.put("functionName", tableConfig.getFunctionName());
    }

    /**
     * 构建包名和类名信息
     */
    private void buildPackageAndClassData(Map<String, Object> data, DevTableConfig tableConfig,
                                         CodeGeneratorConfig globalConfig) {
        // 包名信息：优先使用表配置中的包名，如果没有则使用全局配置的包名
        String packageName = tableConfig.getPackageName() != null && !tableConfig.getPackageName().trim().isEmpty()
                ? tableConfig.getPackageName()
                : globalConfig.packageName();
        
        data.put("basePackage", packageName);
        data.put("entityPackage", packageName + ".entity");
        data.put("controllerPackage", packageName + ".controller");
        data.put("servicePackage", packageName + ".service");
        data.put("mapperPackage", packageName + ".dao");
        data.put("dtoPackage", packageName + ".entity.dto");

        // entity.tpl模板需要的包名
        data.put("entityPackageName", packageName + ".entity");

        // 类名信息
        data.put("entityName", StrUtil.lowerFirst(tableConfig.getClassName()));
        data.put("entityClassName", tableConfig.getClassName());  // entity.tpl模板需要
        data.put("controllerName", tableConfig.getClassName() + "Controller");
        data.put("serviceName", tableConfig.getClassName() + "Service");
        data.put("serviceImplName", tableConfig.getClassName() + "ServiceImpl");
        data.put("mapperName", tableConfig.getClassName() + "Mapper");
    }

    /**
     * 构建配置对象
     */
    private void buildConfigObjects(Map<String, Object> data, DevTableConfig tableConfig,
                                   List<DevColumnConfig> columnConfigs, CodeGeneratorConfig globalConfig) {
        data.put("entityConfig", new TemplateWrappers.EntityConfigWrapper());
        data.put("javadocConfig", new TemplateWrappers.JavadocConfigWrapper(globalConfig.author()));
        data.put("table", new TemplateWrappers.TableWrapper(tableConfig, columnConfigs));
        data.put("isBase", false);

        // 其他模板需要的配置对象
        data.put("packageConfig", new TemplateWrappers.PackageConfigWrapper(globalConfig, tableConfig));
        data.put("controllerConfig", new TemplateWrappers.ControllerConfigWrapper());
        data.put("serviceImplConfig", new TemplateWrappers.ServiceImplConfigWrapper());
        data.put("mapperConfig", new TemplateWrappers.MapperConfigWrapper());
    }

    /**
     * 为前端模板添加字段描述映射
     */
    private void addFieldDescriptionMapping(Map<String, Object> data, List<DevColumnConfig> columnConfigs) {
        // 为每个字段添加fieldDescription属性
        for (DevColumnConfig field : columnConfigs) {
            if (field.getColumnComment() != null && !field.getColumnComment().trim().isEmpty()) {
                // 如果没有fieldDescription，使用columnComment
                if (field.getFieldDescription() == null || field.getFieldDescription().trim().isEmpty()) {
                    field.setFieldDescription(field.getColumnComment());
                }
            }
        }
    }

    /**
     * 构建字段分类数据
     */
    private void buildFieldCategories(Map<String, Object> data, List<DevColumnConfig> columnConfigs) {
        List<DevColumnConfig> queryFields = columnConfigs.stream()
                                                         .filter(f -> f.getIsQueryField() == 1)
                                                         .collect(Collectors.toList());
        data.put("queryFields", queryFields);

        List<DevColumnConfig> listFields = columnConfigs.stream()
                                                        .filter(f -> f.getIsListShow() == 1)
                                                        .collect(Collectors.toList());
        data.put("listFields", listFields);

        List<DevColumnConfig> formFields = columnConfigs.stream()
                                                        .filter(f -> !isAuditField(f.getColumnName()))
                                                        .filter(f -> f.getIsPrimaryKey() == null || !f.getIsPrimaryKey().equals(1))
                                                        .collect(Collectors.toList());
        data.put("formFields", formFields);
        
        // 调试信息：记录formFields的数量
        log.debug("构建formFields，总数: {}, 字段列表: {}", 
                formFields.size(), 
                formFields.stream().map(f -> f.getJavaFieldName() + "(" + f.getColumnName() + ")").collect(Collectors.toList()));

        List<DevColumnConfig> requiredFields = columnConfigs.stream()
                                                            .filter(f -> f.getIsRequired() == 1)
                                                            .collect(Collectors.toList());
        data.put("requiredFields", requiredFields);

        List<DevColumnConfig> dictFields = columnConfigs.stream()
                                                        .filter(f -> StrUtil.isNotBlank(f.getDictCode()))
                                                        .collect(Collectors.toList());
        data.put("dictFields", dictFields);
    }

    /**
     * 构建生成模式数据
     */
    private void buildGenerationModeData(Map<String, Object> data, DevTableConfig tableConfig,
                                        List<DevColumnConfig> columnConfigs) {
        // 获取生成模式，默认为普通CRUD
        Integer generationMode = tableConfig.getGenerationMode() != null ? tableConfig.getGenerationMode() : 1;
        
        // 兼容旧的isTree字段
        if (generationMode == 1 && tableConfig.getIsTree() != null && tableConfig.getIsTree() == 1) {
            generationMode = 2; // 树形结构
        }
        
        data.put("generationMode", generationMode);
        data.put("isTreeStructure", generationMode == 2);
        data.put("isParentChildMode", generationMode == 3);
        data.put("isCrudMode", generationMode == 1);
        
        // 树形结构配置
        if (generationMode == 2) {
            buildTreeStructureData(data, tableConfig, columnConfigs);
        }
        
        // 母子表模式配置
        if (generationMode == 3) {
            buildParentChildModeData(data, tableConfig, columnConfigs);
        }
    }

    /**
     * 构建树形结构数据
     */
    private void buildTreeStructureData(Map<String, Object> data, DevTableConfig tableConfig,
                                       List<DevColumnConfig> columnConfigs) {
        // 从列配置中查找对应的Java字段名
        String treeNodeFieldDb = tableConfig.getTreeNodeField();
        String treeNameFieldDb = tableConfig.getTreeNameField();
        String treeCodeFieldDb = tableConfig.getTreeCodeField();
        
        // 查找对应的Java字段名
        String parentIdField = findJavaFieldName(columnConfigs, treeNodeFieldDb);
        String treeNameField = findJavaFieldName(columnConfigs, treeNameFieldDb);
        String treeCodeField = treeCodeFieldDb != null ? findJavaFieldName(columnConfigs, treeCodeFieldDb) : null;
        
        data.put("parentIdField", parentIdField);
        data.put("treeNameField", treeNameField);
        data.put("treeCodeField", treeCodeField);
        data.put("treeSortField", null); // 当前实体类中没有这个字段
    }

    /**
     * 构建母子表模式数据
     */
    private void buildParentChildModeData(Map<String, Object> data, DevTableConfig tableConfig,
                                         List<DevColumnConfig> columnConfigs) {
        data.put("childTable", tableConfig.getChildTable());
        data.put("parentRelationField", tableConfig.getParentRelationField());
        data.put("childRelationField", tableConfig.getChildRelationField());
        
        // 查找母表关联字段的Java字段名
        String parentRelationJavaField = findJavaFieldName(columnConfigs, tableConfig.getParentRelationField());
        data.put("parentRelationJavaField", parentRelationJavaField);
    }

    /**
     * 构建工具方法和时间数据
     */
    private void buildUtilityData(Map<String, Object> data, CodeGeneratorConfig globalConfig) {
        // 时间信息
        data.put("author", globalConfig.author());
        data.put("date", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        data.put("datetime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        // 工具方法
        data.put("StringUtils", new TemplateUtils());
        data.put("hasText", (java.util.function.Function<String, Boolean>) StrUtil::isNotBlank);
        data.put("isEmpty", (java.util.function.Function<String, Boolean>) StrUtil::isBlank);
        data.put("lowerFirst", (java.util.function.Function<String, String>) StrUtil::lowerFirst);
        data.put("upperFirst", (java.util.function.Function<String, String>) StrUtil::upperFirst);
        data.put("firstCharToLowerCase", (java.util.function.Function<String, String>) StrUtil::lowerFirst);
        data.put("firstCharToUpperCase", (java.util.function.Function<String, String>) StrUtil::upperFirst);
        data.put("camelToUnderline", (java.util.function.Function<String, String>) StrUtil::toUnderlineCase);

        // 前端模板专用工具方法
        data.put("mapJavaTypeToTS", (java.util.function.Function<String, String>) TemplateUtils::mapJavaTypeToTS);
        data.put("generateZodValidation", (java.util.function.Function<Object, String>) TemplateUtils::generateZodValidation);
        data.put("getDefaultValue", (java.util.function.Function<Object, String>) TemplateUtils::getDefaultValue);
        data.put("getDisplayField", (java.util.function.Supplier<String>) TemplateUtils::getDisplayField);
        data.put("getSearchFieldType", (java.util.function.Function<Object, String>) TemplateUtils::getSearchFieldType);

        // Controller模板需要的变量
        data.put("withSwagger", false); // 暂时禁用 Swagger
        data.put("enableValidate", true); // 启用验证
        data.put("isTreeType", data.get("isTreeStructure"));
        
        // 确保swaggerVersion对象存在
        data.put("swaggerVersion", new TemplateWrappers.SwaggerVersionWrapper());
    }

    /**
     * 判断是否为审计字段
     */
    private boolean isAuditField(String columnName) {
        return Arrays.asList("created", "created_by", "updated", "updated_by", "version").contains(columnName);
    }

    /**
     * 根据数据库字段名查找对应的Java字段名
     */
    private String findJavaFieldName(List<DevColumnConfig> columnConfigs, String dbFieldName) {
        if (dbFieldName == null || dbFieldName.trim().isEmpty()) {
            return null;
        }
        
        // 先尝试精确匹配数据库字段名
        for (DevColumnConfig config : columnConfigs) {
            if (dbFieldName.equalsIgnoreCase(config.getColumnName())) {
                return config.getJavaFieldName();
            }
        }
        
        // 如果没有精确匹配，尝试模糊匹配（字段名包含指定名称）
        for (DevColumnConfig config : columnConfigs) {
            String columnName = config.getColumnName().toLowerCase();
            String searchName = dbFieldName.toLowerCase();
            
            // 检查是否以指定名称结尾（如menu_name以name结尾）
            if (columnName.endsWith("_" + searchName) || columnName.equals(searchName)) {
                return config.getJavaFieldName();
            }
        }
        
        // 如果还是找不到，直接转换为驼峰命名
        return StrUtil.toCamelCase(dbFieldName);
    }
}