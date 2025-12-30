package com.ruanzh.dev.service.biz;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.dev.config.CodeGenConstants;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.dto.*;
import com.ruanzh.dev.service.DevColumnConfigService;
import com.ruanzh.dev.service.DevGlobalConfigService;
import com.ruanzh.dev.service.DevTableConfigService;
import com.ruanzh.dev.service.DatabaseMetadataService;
import com.ruanzh.web.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 代码生成配置管理业务服务
 * 处理复杂的配置生成和管理业务逻辑
 */
@Service
@Transactional
public class CodeGenConfigBizService {
    
    private static final Logger log = LoggerFactory.getLogger(CodeGenConfigBizService.class);
    
    private final DevTableConfigService configService;
    private final DevColumnConfigService fieldConfigService;
    private final DatabaseMetadataService metadataService;
    private final DevGlobalConfigService globalConfigService;
    
    public CodeGenConfigBizService(DevTableConfigService configService,
                                  DevColumnConfigService fieldConfigService,
                                  DatabaseMetadataService metadataService,
                                  DevGlobalConfigService globalConfigService) {
        this.configService = configService;
        this.fieldConfigService = fieldConfigService;
        this.metadataService = metadataService;
        this.globalConfigService = globalConfigService;
    }
    
    /**
     * 创建表配置（包含默认字段配置）
     * @param tableName 表名
     * @return 配置信息
     */
    public CodeGenConfigVO createTableConfig(String tableName) {
        log.info("开始为表 {} 创建配置", tableName);
        
        // 1. 检查表是否已存在配置
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where("table_name = ?", tableName);
        if (configService.exists(queryWrapper)) {
            throw new BusinessException("表 " + tableName + " 的配置已存在");
        }
        
        // 2. 读取表结构
        TableStructure structure = metadataService.getTableStructure(tableName);
        
        // 3. 生成默认配置
        DevTableConfig config = generateDefaultConfig(structure);
        
        // 4. 保存配置
        DevTableConfig savedConfig = configService.save(config);
        
        // 5. 生成默认字段配置
        List<DevColumnConfig> fieldConfigs = generateDefaultFieldConfigs(structure, savedConfig.getId());
        fieldConfigService.saveBatch(fieldConfigs);
        
        log.info("成功为表 {} 创建配置，包含 {} 个字段", tableName, fieldConfigs.size());
        
        return new CodeGenConfigVO(savedConfig, fieldConfigs);
    }
    
    /**
     * 获取表配置
     * @param tableName 表名
     * @return 配置信息
     */
    public CodeGenConfigVO getTableConfig(String tableName) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where("table_name = ?", tableName);
        DevTableConfig config = configService.getOne(queryWrapper);
        
        if (config == null) {
            throw new BusinessException("表 " + tableName + " 的配置不存在");
        }
        
        QueryWrapper fieldQueryWrapper = QueryWrapper.create()
                .where("config_id = ?", config.getId())
                .orderBy("sort_order ASC");
        List<DevColumnConfig> fieldConfigs = fieldConfigService.list(fieldQueryWrapper);
        
        return new CodeGenConfigVO(config, fieldConfigs);
    }
    
    /**
     * 保存配置
     * @param saveConfigDto 保存配置参数
     * @return 保存后的配置信息
     */
    public CodeGenConfigVO saveConfig(SaveConfigDto saveConfigDto) {
        log.info("开始保存表 {} 的配置", saveConfigDto.config().getTableName());
        
        // 1. 保存表配置
        DevTableConfig config = saveConfigDto.config();
        DevTableConfig savedConfig;
        if (config.getId() != null) {
            // 更新现有配置
            savedConfig = configService.updateById(config);
        } else {
            // 创建新配置
            savedConfig = configService.save(config);
        }
        
        // 2. 删除原有字段配置
        QueryWrapper deleteWrapper = QueryWrapper.create()
                .where("config_id = ?", savedConfig.getId());
        List<DevColumnConfig> existingConfigs = fieldConfigService.list(deleteWrapper);
        if (!existingConfigs.isEmpty()) {
            List<Long> configIds = existingConfigs.stream()
                    .map(DevColumnConfig::getId)
                    .collect(Collectors.toList());
            fieldConfigService.removeByIds(configIds);
        }
        
        // 3. 保存新的字段配置
        List<DevColumnConfig> fieldConfigs = saveConfigDto.fieldConfigs();
        fieldConfigs.forEach(fieldConfig -> fieldConfig.setConfigId(savedConfig.getId()));
        fieldConfigService.saveBatch(fieldConfigs);
        
        log.info("成功保存表 {} 的配置，包含 {} 个字段", savedConfig.getTableName(), fieldConfigs.size());
        
        return new CodeGenConfigVO(savedConfig, fieldConfigs);
    }
    
    /**
     * 删除配置
     * @param tableName 表名
     * @return 删除结果
     */
    public boolean deleteConfig(String tableName) {
        log.info("开始删除表 {} 的配置", tableName);
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where("table_name = ?", tableName);
        DevTableConfig config = configService.getOne(queryWrapper);
        
        if (config == null) {
            throw new BusinessException("表 " + tableName + " 的配置不存在");
        }
        
        // 1. 删除字段配置
        QueryWrapper fieldDeleteWrapper = QueryWrapper.create()
                .where("config_id = ?", config.getId());
        List<DevColumnConfig> fieldConfigs = fieldConfigService.list(fieldDeleteWrapper);
        if (!fieldConfigs.isEmpty()) {
            List<Long> fieldConfigIds = fieldConfigs.stream()
                    .map(DevColumnConfig::getId)
                    .collect(Collectors.toList());
            fieldConfigService.removeByIds(fieldConfigIds);
        }
        
        // 2. 删除表配置
        boolean result = configService.removeById(config.getId());
        
        log.info("成功删除表 {} 的配置", tableName);
        
        return result;
    }
    
    /**
     * 获取全局配置
     * @return 全局配置
     */
    public DevGlobalConfig getGlobalConfig() {
        return globalConfigService.getGlobalConfig();
    }
    
    /**
     * 更新全局配置
     * @param updateDto 更新参数
     * @return 更新后的配置
     */
    public DevGlobalConfig updateGlobalConfig(GlobalConfigUpdateDto updateDto) {
        DevGlobalConfig config = new DevGlobalConfig();
        
        // 复制属性
        config.setDefaultAuthor(updateDto.defaultAuthor());
        config.setDefaultVersion(updateDto.defaultVersion());
        config.setBackendBasePackage(updateDto.backendBasePackage());
        config.setBackendBaseEntity(updateDto.backendBaseEntity());
        config.setBackendBaseController(updateDto.backendBaseController());
        config.setBackendBaseService(updateDto.backendBaseService());
        config.setBackendEnable(updateDto.backendEnable());
        config.setBackendUseLombok(updateDto.backendUseLombok());
        config.setBackendUseSwagger(updateDto.backendUseSwagger());
        config.setBackendUseValidation(updateDto.backendUseValidation());
        config.setBackendUseRecordDto(updateDto.backendUseRecordDto());
        config.setBackendModulesPath(updateDto.backendModulesPath());
        config.setFrontendEnable(updateDto.frontendEnable());
        config.setFrontendModulesPath(updateDto.frontendModulesPath());
        config.setFrontendExcludeColumns(updateDto.frontendExcludeColumns());
        
        return globalConfigService.updateGlobalConfig(config);
    }

    /**
     * 更新全局配置（简化版）
     * @param config 全局配置
     * @return 更新后的配置
     */
    public DevGlobalConfig updateGlobalConfig(DevGlobalConfig config) {
        return globalConfigService.updateGlobalConfig(config);
    }

    /**
     * 获取所有表配置
     * @return 表配置列表
     */
    public List<DevTableConfigVO> getAllTableConfigs() {
        List<DevTableConfig> configs = configService.list();
        return configs.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 创建表配置（简化版）
     * @param createDto 创建参数
     */
    public void createTableConfig(DevTableConfigCreateDto createDto) {
        log.info("开始创建表配置: {}", createDto.tableName());
        
        // 1. 检查表是否已存在配置
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where("table_name = ?", createDto.tableName());
        if (configService.exists(queryWrapper)) {
            throw new BusinessException("表 " + createDto.tableName() + " 的配置已存在");
        }
        
        // 2. 创建表配置
        DevTableConfig config = convertFromCreateDto(createDto);
        DevTableConfig savedConfig = configService.save(config);
        
        // 3. 创建字段配置
        if (createDto.columnConfigs() != null && !createDto.columnConfigs().isEmpty()) {
            List<DevColumnConfig> fieldConfigs = createDto.columnConfigs().stream()
                    .map(dto -> convertFromColumnCreateDto(dto, savedConfig.getId()))
                    .collect(Collectors.toList());
            fieldConfigService.saveBatch(fieldConfigs);
        }
        
        log.info("成功创建表配置: {}", createDto.tableName());
    }

    /**
     * 更新表配置（简化版）
     * @param updateDto 更新参数
     */
    public void updateTableConfig(DevTableConfigUpdateDto updateDto) {
        log.info("开始更新表配置: {}", updateDto.tableName());
        
        // 1. 检查配置是否存在
        DevTableConfig existingConfig = configService.getById(updateDto.id());
        if (existingConfig == null) {
            throw new BusinessException("配置不存在");
        }
        
        // 2. 更新表配置
        DevTableConfig config = convertFromUpdateDto(updateDto);
        configService.updateById(config);
        
        // 3. 删除原有字段配置
        fieldConfigService.remove(QueryWrapper.create()
                .where("config_id = ?", updateDto.id()));
        
        // 4. 创建新的字段配置
        if (updateDto.columnConfigs() != null && !updateDto.columnConfigs().isEmpty()) {
            List<DevColumnConfig> fieldConfigs = updateDto.columnConfigs().stream()
                    .map(dto -> convertFromColumnCreateDto(dto, updateDto.id()))
                    .collect(Collectors.toList());
            fieldConfigService.saveBatch(fieldConfigs);
        }
        
        log.info("成功更新表配置: {}", updateDto.tableName());
    }

    /**
     * 删除表配置（简化版）
     * @param id 配置ID
     */
    public void deleteTableConfig(Long id) {
        log.info("开始删除表配置: {}", id);
        
        DevTableConfig config = configService.getById(id);
        if (config == null) {
            throw new BusinessException("配置不存在");
        }
        
        // 1. 删除字段配置
        fieldConfigService.remove(QueryWrapper.create()
                .where("config_id = ?", id));
        
        // 2. 删除表配置
        configService.removeById(id);
        
        log.info("成功删除表配置: {}", id);
    }

    /**
     * 生成代码
     * @param tableId 表配置ID
     */
    public void generateCode(Long tableId) {
        log.info("开始生成代码: {}", tableId);
        
        DevTableConfig config = configService.getById(tableId);
        if (config == null) {
            throw new BusinessException("配置不存在");
        }
        
        // TODO: 实现代码生成逻辑
        log.info("代码生成功能待实现");
    }

    /**
     * 转换为VO
     * @param config 表配置
     * @return VO
     */
    private DevTableConfigVO convertToVO(DevTableConfig config) {
        return new DevTableConfigVO(
                config.getId(),
                config.getTableName(),
                config.getTableComment(),
                config.getModuleName(),
                config.getPackageName(),
                config.getClassName(),
                config.getFunctionName(),
                config.getAuthor(),
                config.getGenEntity(),
                config.getGenController(),
                config.getGenService(),
                config.getGenMapper(),
                config.getGenDto(),
                config.getGenVo(),
                config.getGenFrontend(),
                config.getBackendPath(),
                config.getFrontendPath(),
                config.getIsTreeStructure(),
                config.getParentIdField(),
                config.getTreeNameField(),
                config.getTreeCodeField(),
                config.getTreeSortField(),
                config.getTreeLevelField(),
                config.getTreePathField(),
                config.getConfigStatus(),
                config.getCreated(),
                config.getCreatedBy(),
                config.getUpdated(),
                config.getUpdatedBy(),
                config.getVersion()
        );
    }

    /**
     * 从创建DTO转换为实体
     * @param createDto 创建DTO
     * @return 实体
     */
    private DevTableConfig convertFromCreateDto(DevTableConfigCreateDto createDto) {
        DevGlobalConfig globalConfig = globalConfigService.getGlobalConfig();
        
        DevTableConfig config = new DevTableConfig();
        config.setTableName(createDto.tableName());
        config.setTableComment(createDto.tableComment());
        config.setModuleName(createDto.moduleName());
        config.setPackageName(createDto.packageName());
        config.setClassName(createDto.className());
        config.setFunctionName(createDto.functionName());
        config.setAuthor(globalConfig.getDefaultAuthor());
        
        // 设置树形结构
        config.setIsTreeStructure(createDto.isTree() != null && createDto.isTree() ? 1 : 0);
        config.setParentIdField(createDto.treeNodeField());
        config.setTreeNameField(createDto.treeNameField());
        config.setTreeCodeField(createDto.treeCodeField());
        
        // 使用全局配置设置生成选项
        config.setGenEntity(globalConfig.getBackendEnable());
        config.setGenController(globalConfig.getBackendEnable());
        config.setGenService(globalConfig.getBackendEnable());
        config.setGenMapper(globalConfig.getBackendEnable());
        config.setGenDto(globalConfig.getBackendEnable());
        config.setGenVo(globalConfig.getBackendEnable());
        config.setGenFrontend(globalConfig.getFrontendEnable());
        
        // 设置路径
        config.setBackendPath(globalConfig.getBackendModulesPath() + "/ruan-module-" + createDto.moduleName());
        config.setFrontendPath(globalConfig.getFrontendModulesPath() + "/" + createDto.moduleName());
        
        config.setConfigStatus(0); // 草稿状态
        
        return config;
    }

    /**
     * 从更新DTO转换为实体
     * @param updateDto 更新DTO
     * @return 实体
     */
    private DevTableConfig convertFromUpdateDto(DevTableConfigUpdateDto updateDto) {
        DevGlobalConfig globalConfig = globalConfigService.getGlobalConfig();
        
        DevTableConfig config = new DevTableConfig();
        config.setId(updateDto.id());
        config.setTableName(updateDto.tableName());
        config.setTableComment(updateDto.tableComment());
        config.setModuleName(updateDto.moduleName());
        config.setPackageName(updateDto.packageName());
        config.setClassName(updateDto.className());
        config.setFunctionName(updateDto.functionName());
        config.setAuthor(globalConfig.getDefaultAuthor());
        
        // 设置树形结构
        config.setIsTreeStructure(updateDto.isTree() != null && updateDto.isTree() ? 1 : 0);
        config.setParentIdField(updateDto.treeNodeField());
        config.setTreeNameField(updateDto.treeNameField());
        config.setTreeCodeField(updateDto.treeCodeField());
        
        // 使用全局配置设置生成选项
        config.setGenEntity(globalConfig.getBackendEnable());
        config.setGenController(globalConfig.getBackendEnable());
        config.setGenService(globalConfig.getBackendEnable());
        config.setGenMapper(globalConfig.getBackendEnable());
        config.setGenDto(globalConfig.getBackendEnable());
        config.setGenVo(globalConfig.getBackendEnable());
        config.setGenFrontend(globalConfig.getFrontendEnable());
        
        // 设置路径
        config.setBackendPath(globalConfig.getBackendModulesPath() + "/ruan-module-" + updateDto.moduleName());
        config.setFrontendPath(globalConfig.getFrontendModulesPath() + "/" + updateDto.moduleName());
        
        config.setConfigStatus(1); // 已完成状态
        
        return config;
    }

    /**
     * 从字段创建DTO转换为实体
     * @param createDto 字段创建DTO
     * @param configId 配置ID
     * @return 字段实体
     */
    private DevColumnConfig convertFromColumnCreateDto(DevColumnConfigCreateDto createDto, Long configId) {
        DevColumnConfig fieldConfig = new DevColumnConfig();
        fieldConfig.setConfigId(configId);
        fieldConfig.setColumnName(createDto.columnName());
        fieldConfig.setColumnType(createDto.columnType());
        fieldConfig.setColumnLength(createDto.columnLength());
        fieldConfig.setIsNullable(createDto.isNullable() ? 1 : 0);
        fieldConfig.setColumnDefault(createDto.columnDefault());
        fieldConfig.setColumnComment(createDto.columnComment());
        fieldConfig.setIsPrimaryKey(createDto.isPrimaryKey() ? 1 : 0);
        fieldConfig.setJavaFieldName(createDto.javaFieldName());
        fieldConfig.setJavaType(createDto.javaType());
        fieldConfig.setFieldLabel(createDto.fieldLabel());
        fieldConfig.setFieldDescription(createDto.fieldDescription());
        fieldConfig.setSortOrder(createDto.sortOrder());
        fieldConfig.setFormType(createDto.formType());
        fieldConfig.setIsRequired(createDto.isRequired() ? 1 : 0);
        fieldConfig.setIsReadonly(createDto.isReadonly() ? 1 : 0);
        fieldConfig.setMinLength(createDto.minLength());
        fieldConfig.setMaxLength(createDto.maxLength());
        fieldConfig.setMinValue(createDto.minValue());
        fieldConfig.setMaxValue(createDto.maxValue());
        fieldConfig.setRegexPattern(createDto.regexPattern());
        fieldConfig.setValidationMessage(createDto.validationMessage());
        fieldConfig.setIsQueryField(createDto.isQueryField() ? 1 : 0);
        fieldConfig.setQueryType(createDto.queryType());
        fieldConfig.setIsListShow(createDto.isListShow() ? 1 : 0);
        fieldConfig.setListWidth(createDto.listWidth());
        fieldConfig.setIsSortable(createDto.isSortable() ? 1 : 0);
        fieldConfig.setDictCode(createDto.dictCode());
        fieldConfig.setCustomOptions(createDto.customOptions());
        fieldConfig.setOptionsApiUrl(createDto.optionsApiUrl());
        fieldConfig.setOptionLabelField(createDto.optionLabelField());
        fieldConfig.setOptionValueField(createDto.optionValueField());
        fieldConfig.setIsIgnored(createDto.isIgnored() ? 1 : 0);
        
        return fieldConfig;
    }
    
    /**
     * 生成默认配置
     * @param structure 表结构
     * @return 默认配置
     */
    private DevTableConfig generateDefaultConfig(TableStructure structure) {
        // 获取全局配置
        DevGlobalConfig globalConfig = globalConfigService.getGlobalConfig();
        
        DevTableConfig config = new DevTableConfig();
        config.setTableName(structure.tableName());
        config.setTableComment(structure.tableComment());
        
        // 根据表名推断模块名和类名
        String className = convertToClassName(structure.tableName());
        config.setClassName(className);
        config.setModuleName(inferModuleName(structure.tableName()));
        config.setFunctionName(inferFunctionName(structure.tableComment()));
        config.setPackageName(globalConfig.getBackendBasePackage() + "." + config.getModuleName());
        config.setAuthor(globalConfig.getDefaultAuthor());
        
        // 使用全局配置设置生成选项（后端生成统一控制）
        config.setGenEntity(globalConfig.getBackendEnable());
        config.setGenController(globalConfig.getBackendEnable());
        config.setGenService(globalConfig.getBackendEnable());
        config.setGenMapper(globalConfig.getBackendEnable());
        config.setGenDto(globalConfig.getBackendEnable());
        config.setGenVo(globalConfig.getBackendEnable());
        config.setGenFrontend(globalConfig.getFrontendEnable());
        
        // 设置路径（使用全局配置）
        config.setBackendPath(globalConfig.getBackendModulesPath() + "/ruan-module-" + config.getModuleName());
        config.setFrontendPath(globalConfig.getFrontendModulesPath() + "/" + config.getModuleName());
        
        // 检查是否为树形结构
        boolean isTreeStructure = detectTreeStructure(structure.columns());
        config.setIsTreeStructure(isTreeStructure ? 1 : 0);
        
        if (isTreeStructure) {
            // 设置树形结构字段
            config.setParentIdField("parentId");
            config.setTreeNameField("name");
            config.setTreeCodeField("code");
            config.setTreeSortField("sortOrder");
            config.setTreeLevelField("level");
            config.setTreePathField("levelPath");
        }
        
        config.setConfigStatus(0); // 草稿状态
        
        return config;
    }
    
    /**
     * 生成默认字段配置
     * @param structure 表结构
     * @param configId 配置ID
     * @return 字段配置列表
     */
    private List<DevColumnConfig> generateDefaultFieldConfigs(TableStructure structure, Long configId) {
        return structure.columns().stream()
                .map(column -> generateDefaultFieldConfig(column, configId))
                .collect(Collectors.toList());
    }
    
    /**
     * 生成单个字段的默认配置
     * @param column 字段信息
     * @param configId 配置ID
     * @return 字段配置
     */
    private DevColumnConfig generateDefaultFieldConfig(ColumnInfo column, Long configId) {
        DevColumnConfig fieldConfig = new DevColumnConfig();
        fieldConfig.setConfigId(configId);
        fieldConfig.setColumnName(column.columnName());
        fieldConfig.setColumnType(column.columnType());
        fieldConfig.setColumnLength(column.columnLength());
        fieldConfig.setIsNullable(column.nullable() ? 1 : 0);
        fieldConfig.setColumnDefault(column.columnDefault());
        fieldConfig.setColumnComment(column.columnComment());
        fieldConfig.setIsPrimaryKey(column.primaryKey() ? 1 : 0);
        
        // 生成Java字段信息
        fieldConfig.setJavaFieldName(convertToJavaFieldName(column.columnName()));
        fieldConfig.setJavaType(mapToJavaType(column.columnType()));
        
        // 生成显示配置
        fieldConfig.setFieldLabel(generateFieldLabel(column));
        fieldConfig.setFieldDescription(column.columnComment());
        fieldConfig.setSortOrder(column.ordinalPosition());
        
        // 生成表单配置
        fieldConfig.setFormType(inferFormType(column));
        fieldConfig.setIsRequired(column.nullable() ? 0 : 1);
        fieldConfig.setIsReadonly(0);
        fieldConfig.setPlaceholder(generatePlaceholder(column));
        
        // 生成验证规则
        generateValidationRules(fieldConfig, column);
        
        // 生成查询配置
        fieldConfig.setIsQueryField(isQueryField(column) ? 1 : 0);
        fieldConfig.setQueryType(inferQueryType(column));
        
        // 生成列表显示配置
        fieldConfig.setIsListShow(isListShow(column) ? 1 : 0);
        fieldConfig.setIsSortable(0);
        
        // 推断数据字典配置
        String dictCode = inferDictCode(column.columnName());
        if (dictCode != null) {
            fieldConfig.setDictCode(dictCode);
            fieldConfig.setFormType("select");
        }
        
        return fieldConfig;
    }
    
    /**
     * 表名转换为类名
     * @param tableName 表名
     * @return 类名
     */
    private String convertToClassName(String tableName) {
        // 转换为驼峰命名
        String[] parts = tableName.split("_");
        StringBuilder className = new StringBuilder();
        
        for (String part : parts) {
            if (!part.isEmpty()) {
                className.append(Character.toUpperCase(part.charAt(0)))
                         .append(part.substring(1).toLowerCase());
            }
        }
        
        return className.toString();
    }
    
    /**
     * 推断模块名
     * @param tableName 表名
     * @return 模块名
     */
    private String inferModuleName(String tableName) {
        if (tableName.startsWith("sys_")) {
            return "system";
        } else if (tableName.startsWith("dev_")) {
            return "dev";
        } else if (tableName.startsWith("job_")) {
            return "job";
        } else {
            // 默认使用第一个下划线前的部分
            int index = tableName.indexOf('_');
            if (index > 0) {
                return tableName.substring(0, index);
            }
            return "common";
        }
    }
    
    /**
     * 推断功能名称
     * @param tableComment 表注释
     * @return 功能名称
     */
    private String inferFunctionName(String tableComment) {
        if (tableComment == null || tableComment.trim().isEmpty()) {
            return "数据管理";
        }
        
        // 移除常见的后缀
        String functionName = tableComment.trim();
        functionName = functionName.replaceAll("表$", "");
        functionName = functionName.replaceAll("信息$", "");
        
        return functionName + "管理";
    }
    
    /**
     * 字段名转换为Java字段名
     * @param columnName 字段名
     * @return Java字段名
     */
    private String convertToJavaFieldName(String columnName) {
        String[] parts = columnName.split("_");
        StringBuilder fieldName = new StringBuilder(parts[0].toLowerCase());
        
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                fieldName.append(Character.toUpperCase(parts[i].charAt(0)))
                         .append(parts[i].substring(1).toLowerCase());
            }
        }
        
        return fieldName.toString();
    }
    
    /**
     * 数据库类型映射到Java类型
     * @param columnType 数据库字段类型
     * @return Java类型
     */
    private String mapToJavaType(String columnType) {
        String lowerType = columnType.toLowerCase();
        
        if (lowerType.contains(CodeGenConstants.DatabaseType.VARCHAR) || 
            lowerType.contains(CodeGenConstants.DatabaseType.CHAR) || 
            lowerType.contains(CodeGenConstants.DatabaseType.TEXT) || 
            lowerType.contains(CodeGenConstants.DatabaseType.LONGTEXT)) {
            return CodeGenConstants.JavaType.STRING;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.BIGINT)) {
            return CodeGenConstants.JavaType.LONG;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.INT)) {
            return CodeGenConstants.JavaType.INTEGER;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.DECIMAL) || lowerType.contains("numeric")) {
            return CodeGenConstants.JavaType.BIG_DECIMAL;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.DOUBLE)) {
            return CodeGenConstants.JavaType.DOUBLE;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.FLOAT)) {
            return CodeGenConstants.JavaType.FLOAT;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.DATETIME) || 
                  lowerType.contains(CodeGenConstants.DatabaseType.TIMESTAMP)) {
            return CodeGenConstants.JavaType.LOCAL_DATE_TIME;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.DATE)) {
            return CodeGenConstants.JavaType.LOCAL_DATE;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.TIME)) {
            return CodeGenConstants.JavaType.LOCAL_TIME;
        } else if (lowerType.contains(CodeGenConstants.DatabaseType.TINYINT)) {
            return CodeGenConstants.JavaType.INTEGER;
        } else {
            return CodeGenConstants.JavaType.STRING;
        }
    }
    
    /**
     * 生成字段标签
     * @param column 字段信息
     * @return 字段标签
     */
    private String generateFieldLabel(ColumnInfo column) {
        if (column.columnComment() != null && !column.columnComment().trim().isEmpty()) {
            // 移除注释中的冒号后面的内容
            String comment = column.columnComment().trim();
            int colonIndex = comment.indexOf('：');
            if (colonIndex == -1) {
                colonIndex = comment.indexOf(':');
            }
            if (colonIndex > 0) {
                comment = comment.substring(0, colonIndex);
            }
            return comment;
        }
        
        // 根据字段名生成标签
        return convertToJavaFieldName(column.columnName());
    }
    
    /**
     * 推断表单控件类型
     * @param column 字段信息
     * @return 表单控件类型
     */
    private String inferFormType(ColumnInfo column) {
        String columnType = column.columnType().toLowerCase();
        String columnName = column.columnName().toLowerCase();
        
        // 根据字段类型推断
        if (columnType.contains(CodeGenConstants.DatabaseType.TEXT) || 
            columnType.contains(CodeGenConstants.DatabaseType.LONGTEXT)) {
            return CodeGenConstants.FormType.TEXTAREA;
        } else if (columnType.contains(CodeGenConstants.DatabaseType.DATE)) {
            return CodeGenConstants.FormType.DATE;
        } else if (columnType.contains(CodeGenConstants.DatabaseType.DATETIME) || 
                  columnType.contains(CodeGenConstants.DatabaseType.TIMESTAMP)) {
            return CodeGenConstants.FormType.DATETIME;
        } else if (columnType.contains(CodeGenConstants.DatabaseType.INT) || 
                  columnType.contains(CodeGenConstants.DatabaseType.DECIMAL)) {
            return CodeGenConstants.FormType.NUMBER;
        } else if (columnType.contains(CodeGenConstants.DatabaseType.TINYINT) && 
                  column.columnLength() != null && column.columnLength() == 1) {
            return CodeGenConstants.FormType.SWITCH;
        }
        
        // 根据字段名推断
        if (columnName.contains("password")) {
            return CodeGenConstants.FormType.PASSWORD;
        } else if (columnName.contains("email")) {
            return CodeGenConstants.FormType.EMAIL;
        } else if (columnName.contains("phone") || columnName.contains("mobile")) {
            return CodeGenConstants.FormType.TEL;
        } else if (columnName.contains("url")) {
            return CodeGenConstants.FormType.URL;
        } else if (columnName.contains("description") || columnName.contains("remark") || 
                  columnName.contains("content") || columnName.contains("note")) {
            return CodeGenConstants.FormType.TEXTAREA;
        }
        
        return CodeGenConstants.FormType.INPUT;
    }
    
    /**
     * 生成占位符
     * @param column 字段信息
     * @return 占位符
     */
    private String generatePlaceholder(ColumnInfo column) {
        String fieldLabel = generateFieldLabel(column);
        String formType = inferFormType(column);
        
        switch (formType) {
            case "input":
            case "email":
            case "tel":
            case "url":
                return "请输入" + fieldLabel;
            case "textarea":
                return "请输入" + fieldLabel;
            case "select":
                return "请选择" + fieldLabel;
            case "date":
                return "请选择日期";
            case "datetime":
                return "请选择日期时间";
            case "number":
                return "请输入数字";
            default:
                return "请输入" + fieldLabel;
        }
    }
    
    /**
     * 生成验证规则
     * @param fieldConfig 字段配置
     * @param column 字段信息
     */
    private void generateValidationRules(DevColumnConfig fieldConfig, ColumnInfo column) {
        String columnType = column.columnType().toLowerCase();
        String columnName = column.columnName().toLowerCase();
        
        // 设置长度限制
        if (columnType.contains("varchar") || columnType.contains("char")) {
            if (column.columnLength() != null) {
                fieldConfig.setMaxLength(column.columnLength());
                if (column.columnLength() <= 50) {
                    fieldConfig.setMinLength(1);
                }
            }
        }
        
        // 设置数值范围
        if (columnType.contains("tinyint")) {
            fieldConfig.setMinValue(java.math.BigDecimal.ZERO);
            fieldConfig.setMaxValue(java.math.BigDecimal.valueOf(255));
        } else if (columnType.contains("int")) {
            fieldConfig.setMinValue(java.math.BigDecimal.ZERO);
        }
        
        // 设置正则表达式
        if (columnName.contains("email")) {
            fieldConfig.setRegexPattern("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
            fieldConfig.setValidationMessage("请输入有效的邮箱地址");
        } else if (columnName.contains("phone") || columnName.contains("mobile")) {
            fieldConfig.setRegexPattern("^1[3-9]\\d{9}$");
            fieldConfig.setValidationMessage("请输入有效的手机号码");
        }
    }
    
    /**
     * 判断是否为查询字段
     * @param column 字段信息
     * @return 是否为查询字段
     */
    private boolean isQueryField(ColumnInfo column) {
        String columnName = column.columnName().toLowerCase();
        String columnType = column.columnType().toLowerCase();
        
        // 主键不作为查询字段
        if (column.primaryKey()) {
            return false;
        }
        
        // 审计字段不作为查询字段
        if (isAuditField(columnName)) {
            return false;
        }
        
        // 文本类型且长度适中的字段作为查询字段
        if (columnType.contains("varchar") && column.columnLength() != null && column.columnLength() <= 200) {
            return true;
        }
        
        // 状态、类型等枚举字段作为查询字段
        if (columnName.contains("status") || columnName.contains("type") || columnName.contains("level")) {
            return true;
        }
        
        // 外键字段作为查询字段
        if (columnName.endsWith("_id") && !columnName.equals("id")) {
            return true;
        }
        
        return false;
    }
    
    /**
     * 推断查询类型
     * @param column 字段信息
     * @return 查询类型
     */
    private String inferQueryType(ColumnInfo column) {
        String columnType = column.columnType().toLowerCase();
        String columnName = column.columnName().toLowerCase();
        
        // 文本字段使用模糊查询
        if (columnType.contains(CodeGenConstants.DatabaseType.VARCHAR) || 
            columnType.contains(CodeGenConstants.DatabaseType.TEXT)) {
            return CodeGenConstants.QueryType.LIKE;
        }
        
        // 状态、类型等使用精确查询
        if (columnName.contains("status") || columnName.contains("type")) {
            return CodeGenConstants.QueryType.EQ;
        }
        
        // 日期字段使用范围查询
        if (columnType.contains(CodeGenConstants.DatabaseType.DATE) || 
            columnType.contains(CodeGenConstants.DatabaseType.TIME)) {
            return CodeGenConstants.QueryType.BETWEEN;
        }
        
        // 数值字段使用精确查询
        if (columnType.contains(CodeGenConstants.DatabaseType.INT) || 
            columnType.contains(CodeGenConstants.DatabaseType.DECIMAL)) {
            return CodeGenConstants.QueryType.EQ;
        }
        
        return CodeGenConstants.QueryType.EQ;
    }
    
    /**
     * 判断是否在列表中显示
     * @param column 字段信息
     * @return 是否在列表中显示
     */
    private boolean isListShow(ColumnInfo column) {
        String columnName = column.columnName().toLowerCase();
        String columnType = column.columnType().toLowerCase();
        
        // 主键显示
        if (column.primaryKey()) {
            return true;
        }
        
        // 审计字段中的创建时间和更新时间显示
        if (columnName.equals("created") || columnName.equals("updated")) {
            return true;
        }
        
        // 其他审计字段不显示
        if (isAuditField(columnName)) {
            return false;
        }
        
        // 密码字段不显示
        if (columnName.contains("password")) {
            return false;
        }
        
        // 长文本字段不显示
        if (columnType.contains("text") || columnType.contains("longtext")) {
            return false;
        }
        
        // 其他字段默认显示
        return true;
    }
    
    /**
     * 推断数据字典编码
     * @param columnName 字段名
     * @return 数据字典编码
     */
    private String inferDictCode(String columnName) {
        String lowerColumnName = columnName.toLowerCase();
        
        // 根据字段名推断字典编码
        if (lowerColumnName.equals("status")) {
            return CodeGenConstants.DictMapping.STATUS;
        } else if (lowerColumnName.equals("gender")) {
            return CodeGenConstants.DictMapping.GENDER;
        } else if (lowerColumnName.equals("type")) {
            return CodeGenConstants.DictMapping.TYPE;
        } else if (lowerColumnName.endsWith("_type")) {
            return "sys_" + lowerColumnName;
        } else if (lowerColumnName.endsWith("_status")) {
            return "sys_" + lowerColumnName;
        } else if (lowerColumnName.equals("data_scope")) {
            return CodeGenConstants.DictMapping.DATA_SCOPE;
        }
        
        return null;
    }
    
    /**
     * 判断是否为审计字段
     * @param columnName 字段名
     * @return 是否为审计字段
     */
    private boolean isAuditField(String columnName) {
        return Arrays.asList(CodeGenConstants.AUDIT_FIELDS).contains(columnName);
    }
    
    /**
     * 检测是否为树形结构
     * @param columns 字段列表
     * @return 是否为树形结构
     */
    private boolean detectTreeStructure(List<ColumnInfo> columns) {
        // 检查是否包含parent_id字段
        return columns.stream()
                .anyMatch(column -> CodeGenConstants.TreeFields.PARENT_ID.equals(column.columnName().toLowerCase()) ||
                                  CodeGenConstants.TreeFields.PARENT_ID_CAMEL.equals(column.columnName().toLowerCase()));
    }
}