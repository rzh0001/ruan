package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.ruanzh.dev.dao.DevTableConfigMapper;
import com.ruanzh.dev.entity.DevTableConfig;
import com.ruanzh.dev.entity.DevColumnConfig;
import com.ruanzh.dev.entity.dto.TableStructure;
import com.ruanzh.dev.entity.dto.ColumnInfo;
import com.ruanzh.dev.service.DevTableConfigService;
import com.ruanzh.dev.service.DevColumnConfigService;
import com.ruanzh.dev.service.DatabaseMetadataService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 开发工具表配置表 服务实现层
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevTableConfigServiceImpl implements DevTableConfigService {

    private final DevTableConfigMapper devTableConfigMapper;
    private final DatabaseMetadataService databaseMetadataService;
    private final DevColumnConfigService devColumnConfigService;

    @Override
    public BaseMapper<DevTableConfig> getMapper() {
        return devTableConfigMapper;
    }

    @Override
    public Class<DevTableConfig> getEntityClass() {
        return DevTableConfig.class;
    }

    /**
     * 根据表名生成默认配置
     * 
     * @param tableName 表名
     * @return 生成的表配置（包含字段配置）
     */
    @Override
    @Transactional
    public DevTableConfig generateDefaultConfig(String tableName) {
        log.info("开始为表 {} 生成默认配置", tableName);
        
        try {
            // 1. 获取表结构信息
            TableStructure tableStructure = databaseMetadataService.getTableStructure(tableName);
            
            // 2. 生成表配置
            DevTableConfig tableConfig = generateTableConfig(tableStructure);
            
            // 3. 保存表配置
            DevTableConfig savedTableConfig = this.createEntity(tableConfig);
            
            // 4. 生成字段配置
            List<DevColumnConfig> columnConfigs = generateColumnConfigs(savedTableConfig.getId(), tableStructure.columns());
            
            // 5. 批量保存字段配置
            for (DevColumnConfig columnConfig : columnConfigs) {
                devColumnConfigService.createEntity(columnConfig);
            }
            
            log.info("成功为表 {} 生成默认配置，包含 {} 个字段配置", tableName, columnConfigs.size());
            
            return savedTableConfig;
            
        } catch (Exception e) {
            log.error("为表 {} 生成默认配置失败", tableName, e);
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR.getCode(), "生成默认配置失败: " + e.getMessage());
        }
    }
    
    /**
     * 生成表配置
     */
    private DevTableConfig generateTableConfig(TableStructure tableStructure) {
        String tableName = tableStructure.tableName();
        String tableComment = tableStructure.tableComment();
        
        // 生成类名：去掉前缀，转换为驼峰命名
        String className = generateClassName(tableName);
        
        // 生成模块名：根据表名前缀推断
        String moduleName = generateModuleName(tableName);
        
        // 生成包名
        String packageName = generatePackageName(moduleName);
        
        // 生成功能名称：使用表注释或类名
        String functionName = tableComment != null && !tableComment.trim().isEmpty() 
            ? tableComment.trim() 
            : className;
        
        DevTableConfig config = new DevTableConfig();
        config.setTableName(tableName);
        config.setTableComment(tableComment);
        config.setModuleName(moduleName);
        config.setPackageName(packageName);
        config.setClassName(className);
        config.setFunctionName(functionName);
        
        // 检查是否为树形结构（包含parent_id字段）
        boolean isTreeStructure = tableStructure.columns().stream()
            .anyMatch(col -> "parent_id".equalsIgnoreCase(col.columnName()));
        
        config.setIsTree(isTreeStructure ? 1 : 0);
        
        if (isTreeStructure) {
            // 设置树形结构字段
            config.setTreeNodeField("parent_id");
            config.setTreeNameField("name");
            config.setTreeCodeField("code");
        }
        
        return config;
    }
    
    /**
     * 生成字段配置列表
     */
    private List<DevColumnConfig> generateColumnConfigs(Long configId, List<ColumnInfo> columns) {
        List<DevColumnConfig> columnConfigs = new ArrayList<>();
        
        int sortOrder = 1;
        for (ColumnInfo columnInfo : columns) {
            DevColumnConfig columnConfig = generateColumnConfig(configId, columnInfo, sortOrder++);
            columnConfigs.add(columnConfig);
        }
        
        return columnConfigs;
    }
    
    /**
     * 生成单个字段配置
     */
    private DevColumnConfig generateColumnConfig(Long configId, ColumnInfo columnInfo, int sortOrder) {
        DevColumnConfig config = new DevColumnConfig();
        
        // 基础信息
        config.setConfigId(configId);
        config.setColumnName(columnInfo.columnName());
        config.setColumnType(columnInfo.columnType());
        config.setColumnLength(columnInfo.columnLength());
        config.setIsNullable(columnInfo.nullable() ? 1 : 0);
        config.setColumnDefault(columnInfo.columnDefault());
        config.setColumnComment(columnInfo.columnComment());
        config.setIsPrimaryKey(columnInfo.primaryKey() ? 1 : 0);
        
        // Java字段信息
        String javaFieldName = convertToJavaFieldName(columnInfo.columnName());
        config.setJavaFieldName(javaFieldName);
        config.setJavaType(convertToJavaType(columnInfo.columnType()));
        
        // 显示信息
        String fieldLabel = columnInfo.columnComment() != null && !columnInfo.columnComment().trim().isEmpty()
            ? extractFieldLabel(columnInfo.columnComment().trim())
            : javaFieldName;
        config.setFieldLabel(fieldLabel);
        config.setFieldDescription(columnInfo.columnComment());
        config.setSortOrder(sortOrder);
        
        // 表单配置
        config.setFormType(generateFormType(columnInfo));
        config.setIsRequired(columnInfo.nullable() ? 0 : 1);
        config.setIsEditable(columnInfo.primaryKey() ? 0 : 1);
        
        // 验证配置
        if ("String".equals(config.getJavaType()) && columnInfo.columnLength() != null) {
            config.setMaxLength(columnInfo.columnLength());
        }
        
        // 查询配置
        config.setIsQueryField(shouldBeQueryField(columnInfo) ? 1 : 0);
        config.setQueryType(generateQueryType(columnInfo));
        
        // 列表显示配置
        config.setIsListShow(shouldShowInList(columnInfo) ? 1 : 0);
        config.setListWidth(generateListWidth(columnInfo));
        config.setIsSortable(shouldBeSortable(columnInfo) ? 1 : 0);
        
        // 特殊字段处理
        if (isStatusField(columnInfo.columnName())) {
            config.setDictCode("ENABLE_STATUS");
            config.setFormType("select");
        } else if (isTypeField(columnInfo.columnName())) {
            config.setFormType("select");
        }
        
        // 设置是否可编辑：系统字段设置为不可编辑
        config.setIsEditable(isSystemField(javaFieldName) ? 0 : 1);
        
        return config;
    }
    
    /**
     * 生成类名
     * 统一不处理表名前缀，保持原表名生成类名
     * 这样即使不同模块有一样的业务表，类名也是不一样的
     */
    private String generateClassName(String tableName) {
        // 直接转换为驼峰命名，不去掉前缀
        return convertToCamelCase(tableName, true);
    }
    
    /**
     * 生成模块名
     */
    private String generateModuleName(String tableName) {
        if (tableName.startsWith("sys_")) {
            return "system";
        } else if (tableName.startsWith("dev_")) {
            return "dev";
        } else {
            return "business";
        }
    }
    
    /**
     * 生成包名
     */
    private String generatePackageName(String moduleName) {
        return "com.ruanzh." + moduleName;
    }
    
    /**
     * 转换为Java字段名
     */
    private String convertToJavaFieldName(String columnName) {
        return convertToCamelCase(columnName, false);
    }
    
    /**
     * 转换为驼峰命名
     */
    private String convertToCamelCase(String str, boolean capitalizeFirst) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = capitalizeFirst;
        
        for (char c : str.toCharArray()) {
            if (c == '_') {
                capitalizeNext = true;
            } else {
                if (capitalizeNext) {
                    result.append(Character.toUpperCase(c));
                    capitalizeNext = false;
                } else {
                    result.append(Character.toLowerCase(c));
                }
            }
        }
        
        return result.toString();
    }
    
    /**
     * 转换为Java类型
     */
    private String convertToJavaType(String columnType) {
        String type = columnType.toLowerCase().trim();
        
        // 文本与字符类型
        if (type.contains("varchar") || type.contains("char") || type.contains("text") || type.contains("json")) {
            return "String";
        }
        // 大整数
        else if (type.contains("bigint")) {
            return "Long";
        }
        // 小整数：1字节布尔，2字节短整型
        else if (type.contains("tinyint(1)")) {
            return "Boolean";
        } else if (type.contains("tinyint")) {
            return "Integer";
        } else if (type.contains("smallint")) {
            return "Integer";
        }
        // 普通整数（需在 tinyint 之后判断）
        else if (type.contains("int") || type.contains("mediumint") || type.contains("year")) {
            return "Integer";
        }
        // 精确浮点
        else if (type.contains("decimal") || type.contains("numeric")) {
            return "BigDecimal";
        }
        // 近似浮点
        else if (type.contains("double")) {
            return "Double";
        } else if (type.contains("float")) {
            return "Float";
        }
        // 日期时间类型
        else if (type.contains("datetime") || type.contains("timestamp")) {
            return "LocalDateTime";
        } else if (type.contains("date")) {
            return "LocalDate";
        } else if (type.contains("time")) {
            return "LocalTime";
        }
        // 二进制类型
        else if (type.contains("blob") || type.contains("binary") || type.contains("varbinary")) {
            return "byte[]";
        }
        // 默认兜底
        else {
            return "String";
        }
    }
    
    /**
     * 生成表单类型
     */
    private String generateFormType(ColumnInfo columnInfo) {
        String columnName = columnInfo.columnName().toLowerCase();
        String columnType = columnInfo.columnType().toLowerCase();
        
        if (columnName.contains("password")) {
            return "password";
        } else if (columnName.contains("email")) {
            return "email";
        } else if (columnName.contains("phone") || columnName.contains("mobile")) {
            return "phone";
        } else if (columnName.contains("url") || columnName.contains("link")) {
            return "url";
        } else if (columnName.contains("color") || columnName.contains("colour")) {
            return "color";
        } else if (columnName.contains("status") || columnName.contains("type") || columnName.contains("gender")) {
            return "select";
        } else if (columnType.contains("tinyint(1)")) {
            return "switch";
        } else if (columnType.contains("text") || columnType.contains("json")) {
            return "textarea";
        } else if (columnType.contains("datetime") || columnType.contains("timestamp")) {
            return "datetime";
        } else if (columnType.contains("date")) {
            return "date";
        } else if (columnType.contains("time")) {
            return "time";
        } else if (columnType.contains("blob") || columnType.contains("binary") || columnType.contains("varbinary")) {
            return "upload";
        } else if (columnType.contains("int") || columnType.contains("decimal") || columnType.contains("numeric") || columnType.contains("double") || columnType.contains("float")) {
            return "number";
        } else {
            return "input";
        }
    }
    
    /**
     * 生成查询类型
     */
    private String generateQueryType(ColumnInfo columnInfo) {
        String columnName = columnInfo.columnName().toLowerCase();
        String columnType = columnInfo.columnType().toLowerCase();
        
        if (columnName.contains("name") || columnName.contains("title") || columnName.contains("description")) {
            return "like";
        } else if (columnName.contains("status") || columnName.contains("type") || columnInfo.primaryKey()) {
            return "eq";
        } else if (columnType.contains("datetime") || columnType.contains("date")) {
            return "between";
        } else if (columnType.contains("tinyint(1)") || columnType.contains("int") || columnType.contains("decimal") || columnType.contains("double") || columnType.contains("float")) {
            return "eq";
        } else {
            return "like";
        }
    }
    
    /**
     * 是否应该作为查询字段
     */
    private boolean shouldBeQueryField(ColumnInfo columnInfo) {
        String columnName = columnInfo.columnName().toLowerCase();
        
        // 排除不需要查询的字段
        if (columnName.equals("id") || columnName.equals("created") || columnName.equals("updated") 
            || columnName.equals("created_by") || columnName.equals("updated_by") || columnName.equals("version")) {
            return false;
        }
        
        // 包含这些关键词的字段通常需要查询
        return columnName.contains("name") || columnName.contains("code") || columnName.contains("status") 
            || columnName.contains("type") || columnName.contains("title");
    }
    
    /**
     * 是否应该在列表中显示
     */
    private boolean shouldShowInList(ColumnInfo columnInfo) {
        String columnName = columnInfo.columnName().toLowerCase();
        String columnType = columnInfo.columnType().toLowerCase();
        
        // 排除不需要在列表显示的字段
        if (columnName.contains("password") || columnName.contains("description") 
            || columnName.contains("content") || columnName.contains("remark")
            || columnName.contains("detail") || columnName.contains("json")) {
            return false;
        }
        
        // 排除大文本和二进制字段
        if (columnType.contains("text") || columnType.contains("blob") 
            || columnType.contains("binary") || columnType.contains("json")) {
            return false;
        }
        
        // 排除审计字段中的部分字段
        if (columnName.equals("created_by") || columnName.equals("updated_by") || columnName.equals("version")) {
            return false;
        }
        
        return true;
    }
    
    /**
     * 是否应该可排序
     */
    private boolean shouldBeSortable(ColumnInfo columnInfo) {
        String columnName = columnInfo.columnName().toLowerCase();
        
        return columnName.equals("id") || columnName.contains("sort") || columnName.contains("order") 
            || columnName.equals("created") || columnName.equals("updated");
    }
    
    /**
     * 生成列表宽度
     */
    private Integer generateListWidth(ColumnInfo columnInfo) {
        String columnName = columnInfo.columnName().toLowerCase();
        String columnType = columnInfo.columnType().toLowerCase();
        
        if (columnName.equals("id")) {
            return 80;
        } else if (columnName.contains("status") || columnName.contains("type")) {
            return 100;
        } else if (columnType.contains("datetime") || columnType.contains("timestamp")) {
            return 160;
        } else if (columnType.contains("date")) {
            return 120;
        } else if (columnInfo.columnLength() != null && columnInfo.columnLength() > 200) {
            return 200;
        } else {
            return 150;
        }
    }
    
    /**
     * 是否为状态字段
     */
    private boolean isStatusField(String columnName) {
        return columnName.toLowerCase().contains("status");
    }
    
    /**
     * 是否为类型字段
     */
    private boolean isTypeField(String columnName) {
        return columnName.toLowerCase().contains("type");
    }

    /**
     * 是否为系统字段（不可编辑）
     */
    private boolean isSystemField(String javaFieldName) {
        return "id".equals(javaFieldName) 
            || "created".equals(javaFieldName) 
            || "createdBy".equals(javaFieldName) 
            || "updated".equals(javaFieldName) 
            || "updatedBy".equals(javaFieldName) 
            || "version".equals(javaFieldName);
    }

    /**
     * 从字段注释中提取显示名称，过滤掉冒号后的文本
     * 
     * @param comment 字段注释
     * @return 提取的显示名称
     */
    private String extractFieldLabel(String comment) {
        if (comment == null || comment.trim().isEmpty()) {
            return comment;
        }
        
        String trimmedComment = comment.trim();
        
        // 查找中文冒号的位置
        int chineseColonIndex = trimmedComment.indexOf('：');
        // 查找英文冒号的位置
        int englishColonIndex = trimmedComment.indexOf(':');
        
        // 找到第一个出现的冒号位置
        int colonIndex = -1;
        if (chineseColonIndex > 0 && englishColonIndex > 0) {
            // 两种冒号都存在，取较小的位置
            colonIndex = Math.min(chineseColonIndex, englishColonIndex);
        } else if (chineseColonIndex > 0) {
            // 只有中文冒号
            colonIndex = chineseColonIndex;
        } else if (englishColonIndex > 0) {
            // 只有英文冒号
            colonIndex = englishColonIndex;
        }
        
        if (colonIndex > 0) {
            // 返回冒号前的文本，去除前后空格
            return trimmedComment.substring(0, colonIndex).trim();
        }
        
        // 如果没有冒号，返回原始注释
        return trimmedComment;
    }
}