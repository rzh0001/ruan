# 增强代码生成器设计文档

## 概述

本设计文档描述了一个全新的代码生成器架构，通过复制和扩展MyBatis-Flex代码生成器的核心实现，创建一个高度可配置的代码生成系统。该系统支持树形列表页面生成、前后端生成分离、模板配置化，并为未来的页面配置化生成奠定基础。

## 架构设计

### 整体架构重新设计

```mermaid
graph TB
    A[RuanCodeGenerator] --> B[ConfigurationManager]
    A --> C[TemplateEngine]
    A --> D[GeneratorOrchestrator]
    
    B --> E[DatabaseConfig]
    B --> F[GenerationConfig]
    B --> G[TemplateConfig]
    B --> H[UIConfig - 未来扩展]
    
    C --> I[EnjoyTemplateEngine]
    C --> J[TemplateLoader]
    C --> K[TemplateValidator]
    
    D --> L[FrontendGenerator]
    D --> M[BackendGenerator]
    D --> N[FullStackGenerator]
    
    L --> O[StandardListGenerator]
    L --> P[TreeListGenerator]
    L --> Q[CustomTemplateGenerator]
    
    F --> R[GenerationMode]
    F --> S[TemplateType]
    F --> T[OutputConfig]
```

### 核心设计原则

1. **完全自主控制**：复制MyBatis-Flex核心实现，获得完全控制权
2. **高度可配置**：所有生成行为都可通过配置控制
3. **模块化设计**：各个生成器模块独立，易于扩展
4. **未来扩展性**：为页面配置化生成预留接口
5. **模板驱动**：所有代码生成都基于可定制的模板

### 核心组件设计

#### 1. RuanCodeGenerator - 主生成器
```java
public class RuanCodeGenerator {
    private ConfigurationManager configManager;
    private TemplateEngine templateEngine;
    private GeneratorOrchestrator orchestrator;
    
    public void generate(GenerationRequest request);
    public void generateWithConfig(String configPath);
    public void generateInteractive(); // 交互式生成
    public void generateFromUI(UIGenerationConfig config); // 未来UI配置支持
}
```

#### 2. ConfigurationManager - 配置管理器
```java
public class ConfigurationManager {
    private DatabaseConfig databaseConfig;
    private GenerationConfig generationConfig;
    private TemplateConfig templateConfig;
    
    public void loadFromFile(String configPath);
    public void loadFromUI(UIGenerationConfig uiConfig);
    public void validateConfiguration();
    public GenerationContext buildContext();
}
```

#### 3. TemplateEngine - 模板引擎
```java
public class TemplateEngine {
    private EnjoyEngine enjoyEngine;
    private TemplateLoader templateLoader;
    private TemplateValidator templateValidator;
    
    public String renderTemplate(String templatePath, Map<String, Object> context);
    public void registerCustomFunction(String name, Function function);
    public List<String> getAvailableTemplates(TemplateType type);
}
```

#### 4. GeneratorOrchestrator - 生成编排器
```java
public class GeneratorOrchestrator {
    private Map<GenerationMode, Generator> generators;
    
    public void orchestrate(GenerationContext context);
    public void registerGenerator(GenerationMode mode, Generator generator);
    public GenerationResult execute(GenerationRequest request);
}
```

## 组件和接口设计

### 1. 配置系统设计

#### DatabaseConfig - 数据库配置
```java
public class DatabaseConfig {
    private String url;
    private String username;
    private String password;
    private String driverClassName;
    private List<String> tableNames;
    private String tablePrefix;
    private List<String> excludeColumns;
}
```

#### GenerationConfig - 生成配置
```java
public class GenerationConfig {
    private GenerationMode mode;
    private TemplateType templateType;
    private boolean autoDetectTemplate;
    private OutputConfig outputConfig;
    private Map<String, Object> customProperties;
    
    // 前端配置
    private FrontendConfig frontendConfig;
    
    // 后端配置  
    private BackendConfig backendConfig;
}
```

#### TemplateConfig - 模板配置
```java
public class TemplateConfig {
    private String templateBasePath;
    private Map<TemplateType, TemplateSet> templateSets;
    private Map<String, String> customTemplates;
    private List<String> globalFunctions;
}

public class TemplateSet {
    private List<TemplateFile> frontendTemplates;
    private List<TemplateFile> backendTemplates;
    private Map<String, Object> templateVariables;
}

public class TemplateFile {
    private String templatePath;
    private String outputPath;
    private String fileName;
    private boolean required;
    private List<String> dependencies;
}
```

### 2. 生成器接口设计

#### Generator - 基础生成器接口
```java
public interface Generator {
    GenerationResult generate(GenerationContext context);
    boolean supports(GenerationMode mode);
    void validate(GenerationContext context);
    List<String> getRequiredTemplates();
}
```

#### FrontendGenerator - 前端生成器
```java
public class FrontendGenerator implements Generator {
    private Map<TemplateType, FrontendTemplateGenerator> templateGenerators;
    
    public void registerTemplateGenerator(TemplateType type, FrontendTemplateGenerator generator);
    public FrontendGenerationResult generateFrontend(FrontendGenerationContext context);
}
```

#### TreeListGenerator - 树形列表生成器
```java
public class TreeListGenerator implements FrontendTemplateGenerator {
    public void generateTreeListPage(GenerationContext context);
    public void generateTreePanel(GenerationContext context);
    public void generateEnhancedListPage(GenerationContext context);
    public void generateTreeTypes(GenerationContext context);
}
```

### 3. 模板检测和选择

#### TemplateDetector - 模板检测器
```java
public class TemplateDetector {
    public TemplateType detectTemplateType(TableInfo table);
    public boolean hasTreeStructure(TableInfo table);
    public Map<String, Object> extractTemplateVariables(TableInfo table);
    public TemplateRecommendation recommend(TableInfo table);
}

public class TemplateRecommendation {
    private TemplateType recommendedType;
    private String reason;
    private double confidence;
    private Map<String, Object> suggestedConfig;
}
```

### 4. 未来UI配置支持

#### UIGenerationConfig - UI配置接口
```java
public class UIGenerationConfig {
    private List<TableUIConfig> tableConfigs;
    private GlobalUIConfig globalConfig;
    
    public static UIGenerationConfig fromJson(String json);
    public String toJson();
}

public class TableUIConfig {
    private String tableName;
    private TemplateType templateType;
    private Map<String, FieldUIConfig> fieldConfigs;
    private List<String> enabledFeatures;
    private Map<String, Object> customProperties;
}

public class FieldUIConfig {
    private String fieldName;
    private String displayName;
    private String componentType;
    private boolean required;
    private Map<String, Object> validationRules;
    private Map<String, Object> uiProperties;
}
```

## 数据模型设计

### 1. 表信息模型

#### TableInfo - 表信息模型
```java
public class TableInfo {
    private String tableName;
    private String tableComment;
    private String entityName;
    private String entityClassName;
    private List<ColumnInfo> columns;
    private List<IndexInfo> indexes;
    private TableStructureInfo structureInfo;
    
    public boolean hasTreeStructure();
    public ColumnInfo getParentIdColumn();
    public ColumnInfo getLevelPathColumn();
    public List<ColumnInfo> getDisplayColumns();
}
```

#### ColumnInfo - 列信息模型
```java
public class ColumnInfo {
    private String columnName;
    private String columnComment;
    private String propertyName;
    private String javaType;
    private String jdbcType;
    private boolean nullable;
    private boolean primaryKey;
    private boolean autoIncrement;
    private Integer length;
    private Integer precision;
    private Integer scale;
    private String defaultValue;
    
    // UI相关属性
    private String displayName;
    private String componentType;
    private boolean searchable;
    private boolean sortable;
    private boolean visible;
}
```

#### TableStructureInfo - 表结构信息
```java
public class TableStructureInfo {
    private boolean isTreeStructure;
    private String parentIdField;
    private String levelPathField;
    private String nameField;
    private String sortField;
    private List<String> hierarchyFields;
    private TemplateType recommendedTemplate;
}
```

### 2. 生成上下文模型

#### GenerationContext - 生成上下文
```java
public class GenerationContext {
    private TableInfo tableInfo;
    private GenerationConfig generationConfig;
    private TemplateConfig templateConfig;
    private Map<String, Object> globalVariables;
    private Map<String, Object> tableVariables;
    private OutputContext outputContext;
    
    public Map<String, Object> buildTemplateContext();
    public void addCustomVariable(String key, Object value);
}
```

#### OutputContext - 输出上下文
```java
public class OutputContext {
    private String outputBasePath;
    private String frontendOutputPath;
    private String backendOutputPath;
    private boolean overwriteExisting;
    private List<String> excludePatterns;
    private Map<String, String> pathMappings;
}
```

### 3. 生成结果模型

#### GenerationResult - 生成结果
```java
public class GenerationResult {
    private boolean success;
    private List<GeneratedFile> generatedFiles;
    private List<GenerationError> errors;
    private List<GenerationWarning> warnings;
    private GenerationStatistics statistics;
    
    public void addGeneratedFile(GeneratedFile file);
    public void addError(GenerationError error);
    public void addWarning(GenerationWarning warning);
}
```

#### GeneratedFile - 生成的文件
```java
public class GeneratedFile {
    private String filePath;
    private String fileName;
    private String content;
    private FileType fileType;
    private long fileSize;
    private boolean overwritten;
    private String templateUsed;
}
```

## 模板设计

### 1. 模板组织结构

```
templates/
├── frontend/
│   ├── standard/          # 标准列表模板
│   │   ├── listPage.tpl
│   │   ├── form.tpl
│   │   ├── types.tpl
│   │   ├── api.tpl
│   │   ├── hooks.tpl
│   │   └── index.tpl
│   ├── tree/              # 树形列表模板
│   │   ├── treeListPage.tpl
│   │   ├── treePanel.tpl
│   │   ├── enhancedListPage.tpl
│   │   ├── treeTypes.tpl
│   │   ├── treeApi.tpl
│   │   ├── treeHooks.tpl
│   │   └── index.tpl
│   └── custom/            # 自定义模板
│       └── ...
├── backend/
│   ├── entity.tpl
│   ├── controller.tpl
│   ├── service.tpl
│   ├── serviceImpl.tpl
│   ├── mapper.tpl
│   └── dto/
│       ├── createDto.tpl
│       ├── updateDto.tpl
│       └── queryDto.tpl
└── config/
    ├── template-sets.json  # 模板集配置
    └── global-functions.js # 全局模板函数
```

### 2. 树形列表主页面模板 (treeListPage.tpl)

```typescript
'use client'

import { useState } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { ActionButtons } from '@/modules/commons/components/ActionButtons'
import { #{frontendComponentName}TreePanel } from './#{frontendComponentName}TreePanel'
import { #{frontendComponentName}ListPage } from './#{frontendComponentName}ListPage'
import { #{frontendComponentName}Form } from './#{frontendComponentName}Form'
import { useCreate#{frontendComponentName}, useUpdate#{frontendComponentName}, useDelete#{frontendComponentName} } from './#{frontendEntityName}.hooks'
import type { #{entityClassName}, #{frontendComponentName}CreateDto, #{frontendComponentName}UpdateDto } from './#{frontendEntityName}.types'

export function #{frontendComponentName}TreeListPage() {
  // 选中的节点（用于右侧列表过滤）
  const [selectedNodeId, setSelectedNodeId] = useState<number | null>(null)
  
  // 表单状态
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editingItem, setEditingItem] = useState<#{entityClassName} | null>(null)
  const [parentId, setParentId] = useState<number | undefined>(undefined)

  // CRUD 操作
  const createMutation = useCreate#{frontendComponentName}()
  const updateMutation = useUpdate#{frontendComponentName}()
  const deleteMutation = useDelete#{frontendComponentName}()

  // 处理树形节点选择
  const handleTreeNodeSelect = (nodeId: number | null) => {
    setSelectedNodeId(nodeId)
  }

  // 打开创建对话框
  const openCreateDialog = (parentNodeId?: number) => {
    setParentId(parentNodeId)
    setEditingItem(null)
    setIsFormOpen(true)
  }

  // 打开编辑对话框
  const openEditDialog = (item: #{entityClassName}) => {
    setEditingItem(item)
    setParentId(undefined)
    setIsFormOpen(true)
  }

  // 处理表单提交
  const handleFormSubmit = async (data: #{frontendComponentName}CreateDto | #{frontendComponentName}UpdateDto) => {
    try {
      if (editingItem) {
        await updateMutation.mutateAsync(data as #{frontendComponentName}UpdateDto)
      } else {
        const createData = { 
          ...data, 
          #{parentIdField}: data.#{parentIdField} !== undefined ? data.#{parentIdField} : (parentId || 0) 
        } as #{frontendComponentName}CreateDto
        await createMutation.mutateAsync(createData)
      }
      setIsFormOpen(false)
      setEditingItem(null)
      setParentId(undefined)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  // 处理删除
  const handleDelete = async (item: #{entityClassName}) => {
    try {
      await deleteMutation.mutateAsync(item.id)
    } catch (error) {
      // 错误已在hooks中处理
    }
  }

  return (
    <div className="h-full flex flex-col">
      {/* 页面标题和操作栏 */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">#{tableComment}管理</h1>
        </div>
        
        <ActionButtons
          onAdd={() => openCreateDialog(0)}
          onRefresh={() => {}}
          showImport={false}
          showExport={false}
        />
      </div>

      {/* 主要内容区域 */}
      <div className="flex-1 min-h-0">
        <div className="h-full flex gap-6">
          {/* 左侧树形面板 */}
          <div className="w-80 flex-shrink-0">
            <#{frontendComponentName}TreePanel
              selectedNodeId={selectedNodeId}
              onNodeSelect={handleTreeNodeSelect}
              onAdd={openCreateDialog}
              onEdit={openEditDialog}
              onDelete={handleDelete}
            />
          </div>

          {/* 右侧列表页面 */}
          <div className="flex-1 min-h-0">
            <#{frontendComponentName}ListPage
              selectedParentId={selectedNodeId}
              onEdit={openEditDialog}
              onDelete={handleDelete}
              onAdd={openCreateDialog}
              onClearSelection={() => setSelectedNodeId(null)}
            />
          </div>
        </div>
      </div>

      {/* 表单对话框 */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-2xl">
          <DialogHeader>
            <DialogTitle>
              {editingItem ? '编辑#{tableComment}' : '新增#{tableComment}'}
            </DialogTitle>
          </DialogHeader>
          
          <#{frontendComponentName}Form
            initialData={editingItem || undefined}
            parentId={parentId}
            onSubmit={handleFormSubmit}
            onCancel={() => setIsFormOpen(false)}
            loading={createMutation.isPending || updateMutation.isPending}
          />
        </DialogContent>
      </Dialog>
    </div>
  )
}
```

### 3. 配置驱动的模板选择

#### template-sets.json 配置文件
```json
{
  "templateSets": {
    "STANDARD_LIST": {
      "name": "标准列表",
      "description": "适用于普通的CRUD列表页面",
      "frontendTemplates": [
        {
          "templatePath": "frontend/standard/listPage.tpl",
          "outputPath": "#{moduleName}/#{entityName}",
          "fileName": "#{frontendComponentName}ListPage.tsx",
          "required": true
        },
        {
          "templatePath": "frontend/standard/form.tpl", 
          "outputPath": "#{moduleName}/#{entityName}",
          "fileName": "#{frontendComponentName}Form.tsx",
          "required": true
        }
      ],
      "detectionRules": {
        "excludeFields": ["parent_id", "level_path"],
        "maxComplexity": 10
      }
    },
    "TREE_LIST": {
      "name": "树形列表",
      "description": "适用于具有层级关系的数据管理",
      "frontendTemplates": [
        {
          "templatePath": "frontend/tree/treeListPage.tpl",
          "outputPath": "#{moduleName}/#{entityName}",
          "fileName": "#{frontendComponentName}TreeListPage.tsx",
          "required": true
        },
        {
          "templatePath": "frontend/tree/treePanel.tpl",
          "outputPath": "#{moduleName}/#{entityName}",
          "fileName": "#{frontendComponentName}TreePanel.tsx", 
          "required": true
        }
      ],
      "detectionRules": {
        "requiredFields": ["parent_id"],
        "optionalFields": ["level_path", "sort_order"],
        "minHierarchyDepth": 2
      }
    }
  },
  "globalVariables": {
    "author": "ruanzh",
    "version": "1.0",
    "generateTime": "#{date}"
  }
}
```

## 错误处理设计

### 1. 模板检测错误处理

```java
public class TemplateDetectionException extends RuntimeException {
    public TemplateDetectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

### 2. 生成模式验证

```java
public void validateGenerationMode(GenerationMode mode, Table table) {
    if (mode == GenerationMode.FRONTEND_ONLY && !hasFrontendConfig()) {
        throw new IllegalArgumentException("前端生成模式需要配置FrontendConfig");
    }
    
    if (mode == GenerationMode.BACKEND_ONLY && !hasBackendConfig()) {
        throw new IllegalArgumentException("后端生成模式需要配置后端相关配置");
    }
}
```

## 正确性属性

*属性是一个特征或行为，应该在系统的所有有效执行中保持为真——本质上是关于系统应该做什么的正式声明。属性作为人类可读规范和机器可验证正确性保证之间的桥梁。*

### 属性反思

在定义正确性属性之前，我对验收标准进行了分析，识别出以下可以合并或优化的属性：

- **生成模式属性**：需求2.2、2.3、2.4可以合并为一个综合的生成模式验证属性
- **模板选择属性**：需求5.1、5.2、5.3可以合并为一个智能模板检测属性

### 核心正确性属性

**属性 1：树形模式组件生成完整性**
*对于任何* 选择树形列表模板的表结构，生成的代码应该包含TreePanel组件、ListPage组件和主页面组件，且主页面正确整合两个子组件
**验证需求：1.1, 1.2, 1.4**

**属性 2：生成模式文件隔离性**
*对于任何* 指定的生成模式（前端、后端、全栈），生成器应该只创建对应模式的文件，不会创建其他模式的文件
**验证需求：2.2, 2.3, 2.4**

**属性 3：模板配置响应性**
*对于任何* 模板配置变更，生成器应该根据新配置生成对应的代码结构，且支持标准列表和树形列表两种模板类型
**验证需求：3.1, 3.2, 3.3, 3.4**

**属性 4：树形组件接口完整性**
*对于任何* 生成的树形面板组件，应该包含节点选择、添加、编辑、删除的接口定义，以及与列表页面的数据交互接口
**验证需求：4.1, 4.2, 4.3, 4.5**

**属性 5：智能模板检测准确性**
*对于任何* 数据表结构，如果包含parent_id或level_path等层级字段，生成器应该建议树形模板；否则应该默认使用标准模板；手动指定的模板类型应该优先于自动检测
**验证需求：5.1, 5.2, 5.3, 5.4**

**属性 6：向后兼容性保持**
*对于任何* 现有的代码生成功能，在引入新的分离生成模式后，原有的统一生成功能应该保持不变且正常工作
**验证需求：2.5**

**属性 7：生成日志信息完整性**
*对于任何* 代码生成过程，系统应该在日志中记录所选择的模板类型、生成模式和选择原因，提供完整的生成过程追踪信息
**验证需求：5.5**

## 测试策略

### 双重测试方法

本设计采用单元测试和基于属性的测试相结合的方法：

- **单元测试**：验证具体示例、边界情况和错误条件
- **基于属性的测试**：验证应该在所有输入中保持的通用属性
- **集成测试**：验证组件间的交互和端到端流程

### 单元测试

- **模板选择器测试**：验证特定表结构的模板选择逻辑
- **代码生成器测试**：验证各种生成模式的具体场景
- **配置验证测试**：验证配置参数的边界值和错误情况

### 基于属性的测试

使用Java的property-based testing库（如jqwik）进行测试：

- **最小迭代次数**：每个属性测试运行100次迭代
- **测试标记格式**：`**Feature: enhanced-code-generator, Property {number}: {property_text}**`
- **随机数据生成**：生成随机的表结构、配置参数和生成模式组合

### 集成测试

- **端到端生成测试**：验证完整的代码生成流程
- **模板渲染测试**：验证生成的代码文件内容正确性
- **文件系统测试**：验证文件创建和覆盖逻辑

### 性能测试

- **大表生成测试**：验证处理大量字段表的性能
- **批量生成测试**：验证同时生成多个表的性能
- **内存使用测试**：验证生成过程的内存占用