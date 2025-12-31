# API路径统一和字段重命名总结

## 修改概述

根据用户要求，完成了以下两个主要修改：
1. 将 `superClass` 字段重命名为 `entityBase`
2. 统一所有开发模块的API路径，使用 `/api/dev/**` 前缀

## 字段重命名

### 修改内容
- **原字段名**：`superClass`
- **新字段名**：`entityBase`
- **字段含义**：实体基类，用于指定生成的Java实体类继承的父类

### 修改的文件

#### 后端文件
1. **CodeGeneratorConfig.java**
   - 将 `superClass` 字段重命名为 `entityBase`
   - 更新字段描述为"实体基类"
   - 更新 `createDefault()` 方法中的参数顺序

#### 前端文件
1. **codeGeneratorConfig.api.ts**
   - 更新 TypeScript 接口中的字段名

2. **CodeGeneratorConfigPage.tsx**
   - 更新表单验证模式中的字段名
   - 更新 defaultValues 中的字段名
   - 更新 handleReset 方法中的字段名
   - 更新表单字段的 Label 和 placeholder

## API路径统一

### 统一规则
所有开发模块的API路径统一使用 `/api/dev/**` 前缀，以便区分不同模块的API。

### 修改的API路径

#### 后端Controller
1. **CodeGeneratorConfigController**
   - 原路径：`/api/codeGeneratorConfig`
   - 新路径：`/api/dev/code-generator-config`

2. **DevTableConfigController**
   - 原路径：`/api/devTableConfig`
   - 新路径：`/api/dev/table-config`

3. **DevColumnConfigController**
   - 原路径：`/api/devColumnConfig`
   - 新路径：`/api/dev/column-config`

4. **CodeGenConfigController**
   - 原路径：`/api/codeGenConfig`
   - 新路径：`/api/dev/code-gen-config`

5. **GeneratorController**
   - 已经使用：`/api/dev/generator`（无需修改）

#### 前端API文件
1. **codeGeneratorConfig.api.ts**
   - 所有API路径更新为 `/api/dev/code-generator-config`

2. **tableConfig.api.ts** (dev模块)
   - 所有API路径更新为 `/api/dev/table-config`

3. **columnConfig.api.ts** (dev模块)
   - 所有API路径更新为 `/api/dev/column-config`

4. **tableConfig.api.ts** (system模块)
   - 所有API路径更新为 `/api/dev/table-config`

5. **columnConfig.api.ts** (system模块)
   - 所有API路径更新为 `/api/dev/column-config`

## API路径对照表

| 功能模块 | 原路径 | 新路径 | 说明 |
|---------|--------|--------|------|
| 代码生成器配置 | `/api/codeGeneratorConfig` | `/api/dev/code-generator-config` | 代码生成器全局配置 |
| 表配置管理 | `/api/devTableConfig` | `/api/dev/table-config` | 数据库表配置 |
| 字段配置管理 | `/api/devColumnConfig` | `/api/dev/column-config` | 数据库字段配置 |
| 代码生成配置 | `/api/codeGenConfig` | `/api/dev/code-gen-config` | 代码生成业务配置 |
| 代码生成器 | `/api/dev/generator` | `/api/dev/generator` | 无需修改 |

## 验证结果

- ✅ 后端编译成功
- ✅ 前端TypeScript检查通过
- ✅ 字段重命名完成
- ✅ API路径统一完成

## 影响范围

### 前端影响
- 所有使用dev模块API的前端页面需要使用新的API路径
- 代码生成器配置页面的字段名已更新

### 后端影响
- 所有dev模块的Controller API路径已更新
- 代码生成器配置的字段名已更新

### 数据库影响
- 无影响，配置存储在系统配置表中，字段映射在代码层面处理

## 注意事项

1. **API路径变更**：前端调用dev模块API时，需要使用新的 `/api/dev/**` 路径
2. **字段名变更**：使用代码生成器配置时，需要使用新的 `entityBase` 字段名
3. **向后兼容**：由于是重构阶段，无需考虑向后兼容性
4. **文档更新**：相关API文档需要同步更新

## 总结

通过这次修改，实现了：
1. 更加语义化的字段命名（`entityBase` 比 `superClass` 更准确）
2. 统一的API路径规范（所有dev模块使用 `/api/dev/**` 前缀）
3. 更好的模块化管理和API组织结构

这些改进提高了代码的可读性和维护性，为后续开发提供了更好的基础。