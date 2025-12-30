# 简化代码生成器设计文档

## 概述

本文档设计一个简化的代码生成器系统，专注于两个核心功能：全局配置管理和表配置管理。系统采用前后端分离架构，后端提供RESTful API，前端使用React + TypeScript实现。

**核心特性**：
- 全局配置管理：统一管理代码生成的全局参数
- 表配置管理：选择未配置的表，配置字段信息并保存
- 简化的功能设计，专注于配置管理

## 系统架构

### 整体架构图

```mermaid
graph TB
    subgraph "前端层"
        A[全局配置页面] --> B[表配置页面]
        B --> C[字段配置表单]
        B --> D[已配置表管理]
    end
    
    subgraph "后端API层"
        E[全局配置API] --> F[数据库元数据API]
        F --> G[表配置API]
        G --> H[字段配置API]
    end
    
    subgraph "业务逻辑层"
        I[全局配置服务] --> J[元数据读取服务]
        J --> K[表配置管理服务]
        K --> L[字段配置管理服务]
    end
    
    subgraph "数据存储层"
        M[(业务数据库)] --> N[(配置数据库)]
    end
    
    A --> E
    B --> F
    C --> G
    D --> H
    E --> I
    F --> J
    G --> K
    H --> L
    I --> N
    J --> M
    K --> N
    L --> N
```

### 技术栈选择

#### 后端技术栈
- **Spring Boot 3.5.7**: 主框架
- **MyBatis-Flex 1.11.3**: 数据访问层
- **Enjoy模板引擎**: 代码模板渲染
- **Jackson**: JSON序列化
- **Sa-Token**: 权限控制
- **Hutool**: 工具库

#### 前端技术栈
- **React 19 + TypeScript**: 主框架
- **Next.js 16**: 应用框架
- **shadcn/ui**: UI组件库
- **TanStack Query**: 状态管理
- **Monaco Editor**: 代码编辑器
- **React Hook Form + Zod**: 表单处理

### 数据模型设计

### 核心数据表

#### 1. 全局配置表 (dev_global_config)

```sql
CREATE TABLE dev_global_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_key VARCHAR(100) NOT NULL COMMENT '配置键',
    config_value VARCHAR(1000) COMMENT '配置值',
    config_description VARCHAR(500) COMMENT '配置描述',
    config_type VARCHAR(50) DEFAULT 'string' COMMENT '配置类型：string,number,boolean,json',
    
    -- 审计字段
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人ID',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    
    -- 索引
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='开发工具全局配置表';

-- 插入默认配置
INSERT INTO dev_global_config (config_key, config_value, config_description, config_type) VALUES
('base_package', 'com.ruanzh', '基础包名', 'string'),
('author', 'ruanzh', '作者', 'string'),
('backend_path', 'ruan-modules', '后端代码路径', 'string'),
('frontend_path', 'ruan-frontend/src/modules', '前端代码路径', 'string'),
('gen_entity', 'true', '是否生成实体类', 'boolean'),
('gen_controller', 'true', '是否生成控制器', 'boolean'),
('gen_service', 'true', '是否生成服务层', 'boolean'),
('gen_mapper', 'true', '是否生成Mapper', 'boolean'),
('gen_dto', 'true', '是否生成DTO', 'boolean'),
('gen_vo', 'true', '是否生成VO', 'boolean'),
('gen_frontend', 'true', '是否生成前端代码', 'boolean');
```

#### 2. 表配置表 (dev_table_config)

```sql
CREATE TABLE dev_table_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    table_name VARCHAR(100) NOT NULL COMMENT '表名',
    table_comment VARCHAR(500) COMMENT '表注释',
    module_name VARCHAR(50) NOT NULL COMMENT '模块名称',
    class_name VARCHAR(100) NOT NULL COMMENT '类名',
    function_name VARCHAR(100) NOT NULL COMMENT '功能名称',
    
    -- 树形结构配置
    is_tree_structure TINYINT DEFAULT 0 COMMENT '是否树形结构：0-否 1-是',
    parent_id_field VARCHAR(100) COMMENT '父ID字段名',
    tree_name_field VARCHAR(100) COMMENT '树节点名称字段',
    tree_code_field VARCHAR(100) COMMENT '树节点编码字段',
    tree_sort_field VARCHAR(100) COMMENT '树节点排序字段',
    
    -- 配置状态
    config_status TINYINT DEFAULT 1 COMMENT '配置状态：0-草稿 1-已完成',
    
    -- 审计字段
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人ID',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    
    -- 索引
    UNIQUE KEY uk_table_name (table_name),
    INDEX idx_module_name (module_name),
    INDEX idx_config_status (config_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='开发工具表配置表';
```

#### 3. 字段配置表 (dev_column_config)

```sql
CREATE TABLE dev_column_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_id BIGINT NOT NULL COMMENT '配置ID',
    
    -- 数据库字段信息
    column_name VARCHAR(100) NOT NULL COMMENT '数据库字段名',
    column_type VARCHAR(100) NOT NULL COMMENT '数据库字段类型',
    column_length INT COMMENT '字段长度',
    is_nullable TINYINT NOT NULL COMMENT '是否可为空：0-否 1-是',
    column_default VARCHAR(500) COMMENT '默认值',
    column_comment VARCHAR(500) COMMENT '字段注释',
    is_primary_key TINYINT DEFAULT 0 COMMENT '是否主键：0-否 1-是',
    
    -- Java字段信息
    java_field_name VARCHAR(100) NOT NULL COMMENT 'Java字段名',
    java_type VARCHAR(100) NOT NULL COMMENT 'Java类型',
    
    -- 显示配置
    field_label VARCHAR(100) NOT NULL COMMENT '字段显示名称',
    field_description VARCHAR(500) COMMENT '字段描述',
    sort_order INT DEFAULT 0 COMMENT '排序',
    
    -- 表单配置
    form_type VARCHAR(50) DEFAULT 'input' COMMENT '表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox',
    is_required TINYINT DEFAULT 0 COMMENT '是否必填：0-否 1-是',
    is_readonly TINYINT DEFAULT 0 COMMENT '是否只读：0-否 1-是',
    placeholder VARCHAR(200) COMMENT '占位符',
    
    -- 验证规则
    min_length INT COMMENT '最小长度',
    max_length INT COMMENT '最大长度',
    min_value DECIMAL(10,2) COMMENT '最小值',
    max_value DECIMAL(10,2) COMMENT '最大值',
    regex_pattern VARCHAR(500) COMMENT '正则表达式',
    validation_message VARCHAR(200) COMMENT '验证失败消息',
    
    -- 查询配置
    is_query_field TINYINT DEFAULT 0 COMMENT '是否查询字段：0-否 1-是',
    query_type VARCHAR(50) DEFAULT 'eq' COMMENT '查询类型：eq,ne,like,gt,ge,lt,le,in,between',
    
    -- 列表显示配置
    is_list_show TINYINT DEFAULT 1 COMMENT '是否在列表显示：0-否 1-是',
    list_width INT COMMENT '列表列宽度',
    is_sortable TINYINT DEFAULT 0 COMMENT '是否可排序：0-否 1-是',
    
    -- 数据字典配置
    dict_code VARCHAR(100) COMMENT '数据字典编码',
    
    -- 审计字段
    created DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人ID',
    updated DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    
    -- 索引
    INDEX idx_config_id (config_id),
    INDEX idx_column_name (column_name),
    INDEX idx_sort_order (sort_order),
    
    -- 外键约束
    CONSTRAINT fk_dev_column_config_id FOREIGN KEY (config_id) REFERENCES dev_table_config(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='开发工具字段配置表';
```

## 核心组件设计

### 1. 数据库元数据读取服务

```java
/**
 * 数据库元数据读取服务
 * 负责读取数据库表结构信息
 */
@Service
public class DatabaseMetadataService {
    
    private final DataSource dataSource;
    
    /**
     * 获取所有表信息
     */
    public List<TableInfo> getAllTables() {
        // 使用JDBC元数据API读取表信息
    }
    
    /**
     * 获取表的详细结构信息
     */
    public TableStructure getTableStructure(String tableName) {
        // 读取表的字段、索引、约束等信息
    }
    
    /**
     * 获取表的字段信息
     */
    public List<ColumnInfo> getTableColumns(String tableName) {
        // 读取字段的详细信息
    }
}
```

### 2. 配置管理服务

```java
/**
 * 代码生成配置管理服务
 */
@Service
@Transactional
public class CodeGenConfigBizService {
    
    private final CodeGenConfigService configService;
    private final CodeGenFieldConfigService fieldConfigService;
    private final DatabaseMetadataService metadataService;
    
    /**
     * 创建表配置（包含默认字段配置）
     */
    public CodeGenConfigVO createTableConfig(String tableName) {
        // 1. 读取表结构
        TableStructure structure = metadataService.getTableStructure(tableName);
        
        // 2. 生成默认配置
        CodeGenConfig config = generateDefaultConfig(structure);
        
        // 3. 保存配置
        CodeGenConfig savedConfig = configService.save(config);
        
        // 4. 生成默认字段配置
        List<CodeGenFieldConfig> fieldConfigs = generateDefaultFieldConfigs(structure, savedConfig.getId());
        fieldConfigService.saveBatch(fieldConfigs);
        
        return convertToVO(savedConfig, fieldConfigs);
    }
    
    /**
     * 生成默认配置
     */
    private CodeGenConfig generateDefaultConfig(TableStructure structure) {
        CodeGenConfig config = new CodeGenConfig();
        config.setTableName(structure.getTableName());
        config.setTableComment(structure.getTableComment());
        
        // 根据表名推断模块名和类名
        String className = convertToClassName(structure.getTableName());
        config.setClassName(className);
        config.setModuleName(inferModuleName(structure.getTableName()));
        config.setFunctionName(inferFunctionName(structure.getTableComment()));
        
        return config;
    }
    
    /**
     * 生成默认字段配置
     */
    private List<CodeGenFieldConfig> generateDefaultFieldConfigs(TableStructure structure, Long configId) {
        return structure.getColumns().stream()
                .map(column -> generateDefaultFieldConfig(column, configId))
                .collect(Collectors.toList());
    }
    
    /**
     * 生成单个字段的默认配置
     */
    private CodeGenFieldConfig generateDefaultFieldConfig(ColumnInfo column, Long configId) {
        CodeGenFieldConfig fieldConfig = new CodeGenFieldConfig();
        fieldConfig.setConfigId(configId);
        fieldConfig.setColumnName(column.getColumnName());
        fieldConfig.setColumnType(column.getColumnType());
        fieldConfig.setColumnLength(column.getColumnLength());
        fieldConfig.setIsNullable(column.isNullable() ? 1 : 0);
        fieldConfig.setColumnDefault(column.getColumnDefault());
        fieldConfig.setColumnComment(column.getColumnComment());
        fieldConfig.setIsPrimaryKey(column.isPrimaryKey() ? 1 : 0);
        
        // 生成Java字段信息
        fieldConfig.setJavaFieldName(convertToJavaFieldName(column.getColumnName()));
        fieldConfig.setJavaType(mapToJavaType(column.getColumnType()));
        
        // 生成显示配置
        fieldConfig.setFieldLabel(generateFieldLabel(column));
        fieldConfig.setSortOrder(generateSortOrder(column));
        
        // 生成表单配置
        fieldConfig.setFormType(inferFormType(column));
        fieldConfig.setIsRequired(column.isNullable() ? 0 : 1);
        fieldConfig.setPlaceholder(generatePlaceholder(column));
        
        // 生成验证规则
        generateValidationRules(fieldConfig, column);
        
        // 生成查询配置
        fieldConfig.setIsQueryField(isQueryField(column) ? 1 : 0);
        fieldConfig.setQueryType(inferQueryType(column));
        
        // 生成列表显示配置
        fieldConfig.setIsListShow(isListShow(column) ? 1 : 0);
        
        // 推断数据字典配置
        String dictCode = inferDictCode(column.getColumnName());
        if (dictCode != null) {
            fieldConfig.setDictCode(dictCode);
            fieldConfig.setFormType("select");
        }
        
        return fieldConfig;
    }
    
    /**
     * 推断数据字典编码
     */
    private String inferDictCode(String columnName) {
        // 根据字段名推断字典编码
        if (columnName.equals("status")) return "sys_status";
        if (columnName.equals("gender")) return "sys_gender";
        if (columnName.equals("type")) return "sys_type";
        if (columnName.endsWith("_type")) return "sys_" + columnName;
        if (columnName.endsWith("_status")) return "sys_" + columnName;
        return null;
    }
    
    /**
     * 推断表单控件类型
     */
    private String inferFormType(ColumnInfo column) {
        String columnType = column.getColumnType().toLowerCase();
        String columnName = column.getColumnName().toLowerCase();
        
        // 根据字段类型推断
        if (columnType.contains("text")) return "textarea";
        if (columnType.contains("date")) return "date";
        if (columnType.contains("datetime") || columnType.contains("timestamp")) return "datetime";
        if (columnType.contains("int") || columnType.contains("decimal")) return "number";
        if (columnType.contains("tinyint") && column.getColumnLength() == 1) return "switch";
        
        // 根据字段名推断
        if (columnName.contains("password")) return "password";
        if (columnName.contains("email")) return "email";
        if (columnName.contains("phone") || columnName.contains("mobile")) return "tel";
        if (columnName.contains("url")) return "url";
        if (columnName.contains("description") || columnName.contains("remark") || columnName.contains("content")) return "textarea";
        
        return "input";
    }
    
    /**
     * 判断是否为查询字段
     */
    private boolean isQueryField(ColumnInfo column) {
        String columnName = column.getColumnName().toLowerCase();
        String columnType = column.getColumnType().toLowerCase();
        
        // 主键不作为查询字段
        if (column.isPrimaryKey()) return false;
        
        // 审计字段不作为查询字段
        if (isAuditField(columnName)) return false;
        
        // 文本类型且长度适中的字段作为查询字段
        if (columnType.contains("varchar") && column.getColumnLength() <= 200) return true;
        
        // 状态、类型等枚举字段作为查询字段
        if (columnName.contains("status") || columnName.contains("type") || columnName.contains("level")) return true;
        
        // 外键字段作为查询字段
        if (columnName.endsWith("_id") && !columnName.equals("id")) return true;
        
        return false;
    }
    
    /**
     * 判断是否为审计字段
     */
    private boolean isAuditField(String columnName) {
        return Arrays.asList("created", "created_by", "updated", "updated_by", "version").contains(columnName);
    }
}
```

### 3. 代码生成引擎

```java
/**
 * 代码生成引擎
 */
@Service
public class CodeGenerationEngine {
    
    private final EnjoyEngine enjoyEngine;
    private final CodeGenConfigService configService;
    private final CodeGenFieldConfigService fieldConfigService;
    
    /**
     * 生成代码
     */
    public GenerationResult generateCode(Long configId, GenerationOptions options) {
        // 1. 加载配置
        CodeGenConfig config = configService.getById(configId);
        List<CodeGenFieldConfig> fieldConfigs = fieldConfigService.getByConfigId(configId);
        
        // 2. 构建模板数据
        Map<String, Object> templateData = buildTemplateData(config, fieldConfigs);
        
        // 3. 生成各类文件
        GenerationResult result = new GenerationResult();
        
        if (options.isGenEntity()) {
            result.addFile(generateEntity(templateData));
        }
        
        if (options.isGenDto()) {
            result.addFiles(generateDTOs(templateData));
        }
        
        if (options.isGenVo()) {
            result.addFile(generateVO(templateData));
        }
        
        if (options.isGenController()) {
            result.addFile(generateController(templateData));
        }
        
        if (options.isGenService()) {
            result.addFiles(generateService(templateData));
        }
        
        if (options.isGenMapper()) {
            result.addFile(generateMapper(templateData));
        }
        
        if (options.isGenFrontend()) {
            result.addFiles(generateFrontendCode(templateData));
        }
        
        return result;
    }
    
    /**
     * 构建模板数据
     */
    private Map<String, Object> buildTemplateData(CodeGenConfig config, List<CodeGenFieldConfig> fieldConfigs) {
        Map<String, Object> data = new HashMap<>();
        
        // 基础配置
        data.put("config", config);
        data.put("fields", fieldConfigs);
        
        // 分类字段
        data.put("queryFields", fieldConfigs.stream().filter(f -> f.getIsQueryField() == 1).collect(Collectors.toList()));
        data.put("listFields", fieldConfigs.stream().filter(f -> f.getIsListShow() == 1).collect(Collectors.toList()));
        data.put("formFields", fieldConfigs.stream().filter(f -> !isAuditField(f.getColumnName())).collect(Collectors.toList()));
        data.put("requiredFields", fieldConfigs.stream().filter(f -> f.getIsRequired() == 1).collect(Collectors.toList()));
        data.put("dictFields", fieldConfigs.stream().filter(f -> f.getDictCode() != null).collect(Collectors.toList()));
        
        // 工具方法
        data.put("StringUtils", new StringUtils());
        data.put("DateUtils", new DateUtils());
        
        return data;
    }
    
    /**
     * 生成实体类
     */
    private GeneratedFile generateEntity(Map<String, Object> templateData) {
        String content = enjoyEngine.getTemplate("entity.tpl").renderToString(templateData);
        String fileName = templateData.get("config").getClassName() + ".java";
        String filePath = buildFilePath("entity", fileName, templateData);
        
        return new GeneratedFile(fileName, filePath, content, "java");
    }
    
    /**
     * 生成前端代码
     */
    private List<GeneratedFile> generateFrontendCode(Map<String, Object> templateData) {
        List<GeneratedFile> files = new ArrayList<>();
        
        // 生成类型定义
        files.add(generateTypeScript(templateData));
        
        // 生成API服务
        files.add(generateApiService(templateData));
        
        // 生成表单组件
        files.add(generateFormComponent(templateData));
        
        // 生成列表组件
        files.add(generateListComponent(templateData));
        
        // 生成页面组件
        files.add(generatePageComponent(templateData));
        
        // 生成Hooks
        files.add(generateHooks(templateData));
        
        return files;
    }
}
```

### 4. 前端核心组件

#### 配置管理页面组件

```typescript
// src/modules/generator/components/ConfigurationPage.tsx
'use client'

import { useState, useEffect } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { toast } from 'sonner'

import { generatorApi } from '../api/generator'
import { TableSelector } from './TableSelector'
import { FieldConfigPanel } from './FieldConfigPanel'
import { CodePreview } from './CodePreview'
import { TemplateSelector } from './TemplateSelector'

import type { 
  TableInfo, 
  CodeGenConfig, 
  CodeGenFieldConfig, 
  GenerationOptions 
} from '../types'

export function ConfigurationPage() {
  const [selectedTable, setSelectedTable] = useState<string>('')
  const [config, setConfig] = useState<CodeGenConfig | null>(null)
  const [fieldConfigs, setFieldConfigs] = useState<CodeGenFieldConfig[]>([])
  const [activeTab, setActiveTab] = useState('basic')
  
  const queryClient = useQueryClient()
  
  // 获取数据库表列表
  const { data: tables, isLoading: tablesLoading } = useQuery({
    queryKey: ['tables'],
    queryFn: generatorApi.getTables,
  })
  
  // 获取表配置
  const { data: tableConfig, isLoading: configLoading } = useQuery({
    queryKey: ['config', selectedTable],
    queryFn: () => generatorApi.getTableConfig(selectedTable),
    enabled: !!selectedTable,
  })
  
  // 保存配置
  const saveConfigMutation = useMutation({
    mutationFn: generatorApi.saveConfig,
    onSuccess: () => {
      toast.success('配置保存成功')
      queryClient.invalidateQueries({ queryKey: ['config', selectedTable] })
    },
    onError: (error) => {
      toast.error('配置保存失败: ' + error.message)
    },
  })
  
  // 生成代码
  const generateCodeMutation = useMutation({
    mutationFn: (options: GenerationOptions) => 
      generatorApi.generateCode(config!.id, options),
    onSuccess: (result) => {
      toast.success('代码生成成功')
      // 处理生成结果
    },
    onError: (error) => {
      toast.error('代码生成失败: ' + error.message)
    },
  })
  
  // 当选择表时，加载或创建配置
  useEffect(() => {
    if (tableConfig) {
      setConfig(tableConfig.config)
      setFieldConfigs(tableConfig.fieldConfigs)
    }
  }, [tableConfig])
  
  // 处理表选择
  const handleTableSelect = async (tableName: string) => {
    setSelectedTable(tableName)
    
    // 如果表没有配置，创建默认配置
    if (!tableConfig) {
      try {
        const newConfig = await generatorApi.createTableConfig(tableName)
        setConfig(newConfig.config)
        setFieldConfigs(newConfig.fieldConfigs)
      } catch (error) {
        toast.error('创建配置失败: ' + error.message)
      }
    }
  }
  
  // 处理基础配置更新
  const handleConfigUpdate = (updates: Partial<CodeGenConfig>) => {
    if (!config) return
    
    const updatedConfig = { ...config, ...updates }
    setConfig(updatedConfig)
    
    // 自动保存
    saveConfigMutation.mutate({
      config: updatedConfig,
      fieldConfigs,
    })
  }
  
  // 处理字段配置更新
  const handleFieldConfigUpdate = (fieldId: number, updates: Partial<CodeGenFieldConfig>) => {
    const updatedFieldConfigs = fieldConfigs.map(field =>
      field.id === fieldId ? { ...field, ...updates } : field
    )
    setFieldConfigs(updatedFieldConfigs)
    
    // 自动保存
    if (config) {
      saveConfigMutation.mutate({
        config,
        fieldConfigs: updatedFieldConfigs,
      })
    }
  }
  
  // 处理代码生成
  const handleGenerate = (options: GenerationOptions) => {
    if (!config) return
    generateCodeMutation.mutate(options)
  }
  
  return (
    <div className="container mx-auto p-6">
      <div className="mb-6">
        <h1 className="text-3xl font-bold">代码生成器配置</h1>
        <p className="text-gray-600 mt-2">选择数据库表并配置代码生成规则</p>
      </div>
      
      <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
        {/* 左侧：表选择 */}
        <div className="lg:col-span-1">
          <Card>
            <CardHeader>
              <CardTitle>选择数据表</CardTitle>
            </CardHeader>
            <CardContent>
              <TableSelector
                tables={tables || []}
                selectedTable={selectedTable}
                onTableSelect={handleTableSelect}
                loading={tablesLoading}
              />
            </CardContent>
          </Card>
        </div>
        
        {/* 右侧：配置面板 */}
        <div className="lg:col-span-3">
          {config && (
            <Tabs value={activeTab} onValueChange={setActiveTab}>
              <TabsList className="grid w-full grid-cols-4">
                <TabsTrigger value="basic">基础配置</TabsTrigger>
                <TabsTrigger value="fields">字段配置</TabsTrigger>
                <TabsTrigger value="preview">代码预览</TabsTrigger>
                <TabsTrigger value="generate">生成代码</TabsTrigger>
              </TabsList>
              
              <TabsContent value="basic" className="space-y-4">
                <BasicConfigPanel
                  config={config}
                  onUpdate={handleConfigUpdate}
                />
              </TabsContent>
              
              <TabsContent value="fields" className="space-y-4">
                <FieldConfigPanel
                  fieldConfigs={fieldConfigs}
                  onUpdate={handleFieldConfigUpdate}
                />
              </TabsContent>
              
              <TabsContent value="preview" className="space-y-4">
                <CodePreview
                  config={config}
                  fieldConfigs={fieldConfigs}
                />
              </TabsContent>
              
              <TabsContent value="generate" className="space-y-4">
                <GenerationPanel
                  config={config}
                  onGenerate={handleGenerate}
                  loading={generateCodeMutation.isPending}
                />
              </TabsContent>
            </Tabs>
          )}
        </div>
      </div>
    </div>
  )
}
```

#### 字段配置面板组件

```typescript
// src/modules/generator/components/FieldConfigPanel.tsx
'use client'

import { useState } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { Badge } from '@/components/ui/badge'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { 
  Collapsible, 
  CollapsibleContent, 
  CollapsibleTrigger 
} from '@/components/ui/collapsible'
import { ChevronDown, ChevronRight, Settings } from 'lucide-react'

import { DictSelect } from '@/modules/commons/components/DictSelect'
import type { CodeGenFieldConfig } from '../types'

interface FieldConfigPanelProps {
  fieldConfigs: CodeGenFieldConfig[]
  onUpdate: (fieldId: number, updates: Partial<CodeGenFieldConfig>) => void
}

export function FieldConfigPanel({ fieldConfigs, onUpdate }: FieldConfigPanelProps) {
  const [expandedFields, setExpandedFields] = useState<Set<number>>(new Set())
  const [filterType, setFilterType] = useState<string>('all')
  
  // 过滤字段
  const filteredFields = fieldConfigs.filter(field => {
    switch (filterType) {
      case 'query':
        return field.isQueryField === 1
      case 'required':
        return field.isRequired === 1
      case 'dict':
        return field.dictCode != null
      default:
        return true
    }
  })
  
  // 切换字段展开状态
  const toggleFieldExpanded = (fieldId: number) => {
    const newExpanded = new Set(expandedFields)
    if (newExpanded.has(fieldId)) {
      newExpanded.delete(fieldId)
    } else {
      newExpanded.add(fieldId)
    }
    setExpandedFields(newExpanded)
  }
  
  // 批量操作
  const handleBatchUpdate = (updates: Partial<CodeGenFieldConfig>) => {
    filteredFields.forEach(field => {
      onUpdate(field.id, updates)
    })
  }
  
  return (
    <div className="space-y-4">
      {/* 工具栏 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <span>字段配置</span>
            <div className="flex items-center space-x-2">
              <Select value={filterType} onValueChange={setFilterType}>
                <SelectTrigger className="w-32">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部字段</SelectItem>
                  <SelectItem value="query">查询字段</SelectItem>
                  <SelectItem value="required">必填字段</SelectItem>
                  <SelectItem value="dict">字典字段</SelectItem>
                </SelectContent>
              </Select>
              
              <Button
                variant="outline"
                size="sm"
                onClick={() => setExpandedFields(new Set(filteredFields.map(f => f.id)))}
              >
                展开全部
              </Button>
              
              <Button
                variant="outline"
                size="sm"
                onClick={() => setExpandedFields(new Set())}
              >
                收起全部
              </Button>
            </div>
          </CardTitle>
        </CardHeader>
        
        <CardContent>
          {/* 批量操作 */}
          <div className="flex items-center space-x-4 p-4 bg-gray-50 rounded-lg">
            <span className="text-sm font-medium">批量操作:</span>
            
            <Button
              variant="outline"
              size="sm"
              onClick={() => handleBatchUpdate({ isQueryField: 1 })}
            >
              设为查询字段
            </Button>
            
            <Button
              variant="outline"
              size="sm"
              onClick={() => handleBatchUpdate({ isRequired: 1 })}
            >
              设为必填
            </Button>
            
            <Button
              variant="outline"
              size="sm"
              onClick={() => handleBatchUpdate({ isListShow: 1 })}
            >
              显示在列表
            </Button>
          </div>
        </CardContent>
      </Card>
      
      {/* 字段列表 */}
      <div className="space-y-2">
        {filteredFields.map(field => (
          <Card key={field.id}>
            <Collapsible
              open={expandedFields.has(field.id)}
              onOpenChange={() => toggleFieldExpanded(field.id)}
            >
              <CollapsibleTrigger asChild>
                <CardHeader className="cursor-pointer hover:bg-gray-50">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center space-x-3">
                      {expandedFields.has(field.id) ? (
                        <ChevronDown className="h-4 w-4" />
                      ) : (
                        <ChevronRight className="h-4 w-4" />
                      )}
                      
                      <div>
                        <div className="flex items-center space-x-2">
                          <span className="font-medium">{field.fieldLabel}</span>
                          <code className="text-sm bg-gray-100 px-2 py-1 rounded">
                            {field.columnName}
                          </code>
                          <Badge variant="outline">{field.javaType}</Badge>
                        </div>
                        
                        <div className="flex items-center space-x-2 mt-1">
                          {field.isRequired === 1 && (
                            <Badge variant="destructive" className="text-xs">必填</Badge>
                          )}
                          {field.isQueryField === 1 && (
                            <Badge variant="secondary" className="text-xs">查询</Badge>
                          )}
                          {field.dictCode && (
                            <Badge variant="default" className="text-xs">字典</Badge>
                          )}
                          {field.isPrimaryKey === 1 && (
                            <Badge variant="outline" className="text-xs">主键</Badge>
                          )}
                        </div>
                      </div>
                    </div>
                    
                    <Settings className="h-4 w-4 text-gray-400" />
                  </div>
                </CardHeader>
              </CollapsibleTrigger>
              
              <CollapsibleContent>
                <CardContent>
                  <FieldConfigForm
                    field={field}
                    onUpdate={(updates) => onUpdate(field.id, updates)}
                  />
                </CardContent>
              </CollapsibleContent>
            </Collapsible>
          </Card>
        ))}
      </div>
    </div>
  )
}

// 字段配置表单组件
function FieldConfigForm({ 
  field, 
  onUpdate 
}: { 
  field: CodeGenFieldConfig
  onUpdate: (updates: Partial<CodeGenFieldConfig>) => void 
}) {
  return (
    <Tabs defaultValue="display" className="w-full">
      <TabsList className="grid w-full grid-cols-4">
        <TabsTrigger value="display">显示配置</TabsTrigger>
        <TabsTrigger value="form">表单配置</TabsTrigger>
        <TabsTrigger value="query">查询配置</TabsTrigger>
        <TabsTrigger value="validation">验证规则</TabsTrigger>
      </TabsList>
      
      <TabsContent value="display" className="space-y-4">
        <div className="grid grid-cols-2 gap-4">
          <div>
            <Label htmlFor="fieldLabel">显示名称</Label>
            <Input
              id="fieldLabel"
              value={field.fieldLabel}
              onChange={(e) => onUpdate({ fieldLabel: e.target.value })}
            />
          </div>
          
          <div>
            <Label htmlFor="sortOrder">排序</Label>
            <Input
              id="sortOrder"
              type="number"
              value={field.sortOrder}
              onChange={(e) => onUpdate({ sortOrder: parseInt(e.target.value) })}
            />
          </div>
        </div>
        
        <div>
          <Label htmlFor="fieldDescription">字段描述</Label>
          <Textarea
            id="fieldDescription"
            value={field.fieldDescription || ''}
            onChange={(e) => onUpdate({ fieldDescription: e.target.value })}
          />
        </div>
        
        <div className="flex items-center space-x-4">
          <div className="flex items-center space-x-2">
            <Switch
              checked={field.isListShow === 1}
              onCheckedChange={(checked) => onUpdate({ isListShow: checked ? 1 : 0 })}
            />
            <Label>在列表中显示</Label>
          </div>
          
          <div className="flex items-center space-x-2">
            <Switch
              checked={field.isSortable === 1}
              onCheckedChange={(checked) => onUpdate({ isSortable: checked ? 1 : 0 })}
            />
            <Label>可排序</Label>
          </div>
        </div>
      </TabsContent>
      
      <TabsContent value="form" className="space-y-4">
        <div className="grid grid-cols-2 gap-4">
          <div>
            <Label htmlFor="formType">表单类型</Label>
            <Select
              value={field.formType}
              onValueChange={(value) => onUpdate({ formType: value })}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="input">输入框</SelectItem>
                <SelectItem value="textarea">文本域</SelectItem>
                <SelectItem value="select">选择框</SelectItem>
                <SelectItem value="date">日期选择</SelectItem>
                <SelectItem value="datetime">日期时间选择</SelectItem>
                <SelectItem value="number">数字输入</SelectItem>
                <SelectItem value="switch">开关</SelectItem>
                <SelectItem value="radio">单选框</SelectItem>
                <SelectItem value="checkbox">复选框</SelectItem>
              </SelectContent>
            </Select>
          </div>
          
          <div>
            <Label htmlFor="placeholder">占位符</Label>
            <Input
              id="placeholder"
              value={field.placeholder || ''}
              onChange={(e) => onUpdate({ placeholder: e.target.value })}
            />
          </div>
        </div>
        
        <div className="flex items-center space-x-4">
          <div className="flex items-center space-x-2">
            <Switch
              checked={field.isRequired === 1}
              onCheckedChange={(checked) => onUpdate({ isRequired: checked ? 1 : 0 })}
            />
            <Label>必填</Label>
          </div>
          
          <div className="flex items-center space-x-2">
            <Switch
              checked={field.isReadonly === 1}
              onCheckedChange={(checked) => onUpdate({ isReadonly: checked ? 1 : 0 })}
            />
            <Label>只读</Label>
          </div>
        </div>
        
        {/* 数据字典配置 */}
        {field.formType === 'select' && (
          <div>
            <Label htmlFor="dictCode">数据字典编码</Label>
            <DictSelect
              dictCode="sys_dict_type"
              value={field.dictCode || ''}
              onChange={(value) => onUpdate({ dictCode: value })}
              placeholder="选择字典编码"
            />
          </div>
        )}
      </TabsContent>
      
      <TabsContent value="query" className="space-y-4">
        <div className="flex items-center space-x-2">
          <Switch
            checked={field.isQueryField === 1}
            onCheckedChange={(checked) => onUpdate({ isQueryField: checked ? 1 : 0 })}
          />
          <Label>作为查询字段</Label>
        </div>
        
        {field.isQueryField === 1 && (
          <div>
            <Label htmlFor="queryType">查询类型</Label>
            <Select
              value={field.queryType}
              onValueChange={(value) => onUpdate({ queryType: value })}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="eq">等于</SelectItem>
                <SelectItem value="ne">不等于</SelectItem>
                <SelectItem value="like">模糊查询</SelectItem>
                <SelectItem value="gt">大于</SelectItem>
                <SelectItem value="ge">大于等于</SelectItem>
                <SelectItem value="lt">小于</SelectItem>
                <SelectItem value="le">小于等于</SelectItem>
                <SelectItem value="in">包含</SelectItem>
                <SelectItem value="between">区间</SelectItem>
              </SelectContent>
            </Select>
          </div>
        )}
      </TabsContent>
      
      <TabsContent value="validation" className="space-y-4">
        <div className="grid grid-cols-2 gap-4">
          <div>
            <Label htmlFor="minLength">最小长度</Label>
            <Input
              id="minLength"
              type="number"
              value={field.minLength || ''}
              onChange={(e) => onUpdate({ minLength: parseInt(e.target.value) || null })}
            />
          </div>
          
          <div>
            <Label htmlFor="maxLength">最大长度</Label>
            <Input
              id="maxLength"
              type="number"
              value={field.maxLength || ''}
              onChange={(e) => onUpdate({ maxLength: parseInt(e.target.value) || null })}
            />
          </div>
        </div>
        
        <div className="grid grid-cols-2 gap-4">
          <div>
            <Label htmlFor="minValue">最小值</Label>
            <Input
              id="minValue"
              type="number"
              step="0.01"
              value={field.minValue || ''}
              onChange={(e) => onUpdate({ minValue: parseFloat(e.target.value) || null })}
            />
          </div>
          
          <div>
            <Label htmlFor="maxValue">最大值</Label>
            <Input
              id="maxValue"
              type="number"
              step="0.01"
              value={field.maxValue || ''}
              onChange={(e) => onUpdate({ maxValue: parseFloat(e.target.value) || null })}
            />
          </div>
        </div>
        
        <div>
          <Label htmlFor="regexPattern">正则表达式</Label>
          <Input
            id="regexPattern"
            value={field.regexPattern || ''}
            onChange={(e) => onUpdate({ regexPattern: e.target.value })}
            placeholder="如：^[a-zA-Z0-9_]+$"
          />
        </div>
        
        <div>
          <Label htmlFor="validationMessage">验证失败消息</Label>
          <Input
            id="validationMessage"
            value={field.validationMessage || ''}
            onChange={(e) => onUpdate({ validationMessage: e.target.value })}
          />
        </div>
      </TabsContent>
    </Tabs>
  )
}
```

## API接口设计

### 后端API接口

```java
/**
 * 代码生成器API控制器
 */
@RestController
@RequestMapping("/api/generator")
public class GeneratorController {
    
    private final DatabaseMetadataService metadataService;
    private final CodeGenConfigBizService configBizService;
    private final CodeGenerationEngine generationEngine;
    
    /**
     * 获取数据库表列表
     */
    @GetMapping("/tables")
    public Result<List<TableInfo>> getTables() {
        List<TableInfo> tables = metadataService.getAllTables();
        return Result.success(tables);
    }
    
    /**
     * 获取表结构信息
     */
    @GetMapping("/tables/{tableName}/structure")
    public Result<TableStructure> getTableStructure(@PathVariable String tableName) {
        TableStructure structure = metadataService.getTableStructure(tableName);
        return Result.success(structure);
    }
    
    /**
     * 获取表配置
     */
    @GetMapping("/config/{tableName}")
    public Result<CodeGenConfigVO> getTableConfig(@PathVariable String tableName) {
        CodeGenConfigVO config = configBizService.getTableConfig(tableName);
        return Result.success(config);
    }
    
    /**
     * 创建表配置
     */
    @PostMapping("/config/{tableName}")
    public Result<CodeGenConfigVO> createTableConfig(@PathVariable String tableName) {
        CodeGenConfigVO config = configBizService.createTableConfig(tableName);
        return Result.success(config);
    }
    
    /**
     * 保存配置
     */
    @PutMapping("/config")
    public Result<Void> saveConfig(@Valid @RequestBody SaveConfigRequest request) {
        configBizService.saveConfig(request);
        return Result.success();
    }
    
    /**
     * 预览代码
     */
    @PostMapping("/preview")
    public Result<Map<String, String>> previewCode(@Valid @RequestBody PreviewRequest request) {
        Map<String, String> codeFiles = generationEngine.previewCode(request.getConfigId(), request.getOptions());
        return Result.success(codeFiles);
    }
    
    /**
     * 生成代码
     */
    @PostMapping("/generate")
    public Result<GenerationResult> generateCode(@Valid @RequestBody GenerateRequest request) {
        GenerationResult result = generationEngine.generateCode(request.getConfigId(), request.getOptions());
        return Result.success(result);
    }
    
    /**
     * 批量生成代码
     */
    @PostMapping("/batch-generate")
    public Result<BatchGenerationResult> batchGenerate(@Valid @RequestBody BatchGenerateRequest request) {
        BatchGenerationResult result = configBizService.batchGenerate(request);
        return Result.success(result);
    }
}
```

### 前端API服务

```typescript
// src/modules/generator/api/generator.ts
import { apiClient } from '@/modules/commons/lib/api/client'
import type {
  TableInfo,
  TableStructure,
  CodeGenConfigVO,
  SaveConfigRequest,
  PreviewRequest,
  GenerateRequest,
  GenerationResult,
  CodeGenTemplateVO,
} from '../types'

export const generatorApi = {
  // 获取数据库表列表
  getTables: () =>
    apiClient.get<TableInfo[]>('/api/generator/tables'),
  
  // 获取表结构信息
  getTableStructure: (tableName: string) =>
    apiClient.get<TableStructure>(`/api/generator/tables/${tableName}/structure`),
  
  // 获取表配置
  getTableConfig: (tableName: string) =>
    apiClient.get<CodeGenConfigVO>(`/api/generator/config/${tableName}`),
  
  // 创建表配置
  createTableConfig: (tableName: string) =>
    apiClient.post<CodeGenConfigVO>(`/api/generator/config/${tableName}`),
  
  // 保存配置
  saveConfig: (data: SaveConfigRequest) =>
    apiClient.put<void>('/api/generator/config', data),
  
  // 预览代码
  previewCode: (data: PreviewRequest) =>
    apiClient.post<Record<string, string>>('/api/generator/preview', data),
  
  // 生成代码
  generateCode: (configId: number, options: GenerationOptions) =>
    apiClient.post<GenerationResult>('/api/generator/generate', {
      configId,
      options,
    }),
  
  // 批量生成代码
  batchGenerate: (configIds: number[], options: GenerationOptions) =>
    apiClient.post<BatchGenerationResult>('/api/generator/batch-generate', {
      configIds,
      options,
    }),
}
```

## 实现计划

### 第一阶段：基础功能
1. 数据库表结构读取功能
2. 基础配置管理（表配置CRUD）
3. 默认字段配置生成
4. 简单的代码生成功能

### 第二阶段：高级配置
1. 详细的字段配置功能
2. 数据字典集成
3. 自定义验证规则
4. 代码预览功能

### 第三阶段：批量操作和优化
1. 批量操作支持
2. 权限控制
3. 性能优化
4. 错误处理完善

### 第四阶段：系统集成
1. 集成到主系统
2. 用户体验优化
3. 文档和测试
4. 最终验收

这个设计方案提供了一个完整的前端可配置代码生成器系统，具有良好的扩展性和用户体验。系统采用现代化的技术栈，遵循最佳实践，能够满足复杂的代码生成需求。