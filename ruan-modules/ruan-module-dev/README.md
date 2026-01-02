# 开发工具模块 (ruan-module-dev)

## 概述

开发工具模块提供了代码生成器等开发辅助工具，帮助提高开发效率。

## 功能特性

### 1. 代码生成器配置管理

#### 功能描述
- 全局配置管理：统一管理代码生成器的配置参数
- 持久化存储：配置保存到数据库，应用重启后不丢失
- 自动初始化：应用启动时自动检查并初始化配置
- 配置重置：支持一键重置为默认配置

#### 配置项说明
| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| author | 代码生成器作者 | ruanzh |
| packageName | 包名 | com.ruanzh |
| entityBase | 实体基类 | com.ruanzh.commons.entity.BaseEntity |
| backendRootDir | 后端根目录 | ruan-modules |
| entityPath | 实体类路径 | entity |
| mapperPath | Mapper路径 | dao |
| servicePath | Service路径 | service |
| controllerPath | Controller路径 | controller |
| frontendRootDir | 前端根目录 | ruan-frontend/src/modules |

#### API接口

##### 获取配置
```http
GET /api/dev/code-generator-config
```

##### 更新配置
```http
PUT /api/dev/code-generator-config
Content-Type: application/json

{
  "author": "ruanzh",
  "packageName": "com.ruanzh",
  "entityBase": "com.ruanzh.commons.entity.BaseEntity",
  "backendRootDir": "ruan-modules",
  "entityPath": "entity",
  "mapperPath": "dao",
  "servicePath": "service",
  "controllerPath": "controller",
  "frontendRootDir": "ruan-frontend/src/modules"
}
```

##### 重置为默认配置
```http
POST /api/dev/code-generator-config/reset
```

#### 使用示例

##### Java代码使用
```java
@Autowired
private CodeGeneratorConfigService configService;

// 获取配置
CodeGeneratorConfig config = configService.getConfig();
System.out.println("作者: " + config.author());
System.out.println("包名: " + config.packageName());

// 更新配置
CodeGeneratorConfig newConfig = new CodeGeneratorConfig(
    "newAuthor",
    "com.newpackage",
    // ... 其他配置项
);
configService.updateConfig(newConfig);

// 重置为默认配置
configService.resetToDefault();
```

##### 前端使用
```typescript
import { codeGeneratorConfigApi } from './codeGeneratorConfig.api'

// 获取配置
const config = await codeGeneratorConfigApi.getConfig()

// 更新配置
await codeGeneratorConfigApi.updateConfig({
  author: 'newAuthor',
  packageName: 'com.newpackage',
  // ... 其他配置项
})

// 重置配置
await codeGeneratorConfigApi.resetToDefault()
```

## 技术实现

### 1. 架构设计

```
Controller层 (REST API)
    ↓
Service层 (业务逻辑)
    ↓
SysConfigService (配置存储)
    ↓
数据库 (sys_config表)
```

### 2. 数据存储

配置存储在 `sys_config` 表中：
- `module`: "code-generator"
- `group`: "config"
- `code`: 配置项名称
- `value`: 配置值
- `remark`: 配置描述

### 3. 自动初始化

应用启动时，`CodeGeneratorConfigInitializer` 会：
1. 检查数据库中是否存在配置
2. 如果不存在，创建默认配置
3. 如果配置不完整，补充缺失项

### 4. 事务管理

所有配置操作都在事务中执行，确保数据一致性。

## 部署说明

### 1. 数据库初始化

执行数据库脚本：
```sql
-- 执行 docs/database/V9__init_code_generator_config.sql
```

### 2. 应用启动

启动Spring Boot应用，配置会自动初始化。

### 3. 验证功能

1. 访问配置管理页面
2. 修改配置并保存
3. 重启应用验证配置持久化

## 监控和日志

### 启动日志
```
INFO  - 开始初始化代码生成器配置...
INFO  - 代码生成器配置已存在，配置项数量: 9
INFO  - 代码生成器配置初始化完成
```

### 操作日志
```
INFO  - 更新代码生成器配置到数据库
DEBUG - 更新配置: module=code-generator, group=config, code=author, value=ruanzh
INFO  - 代码生成器配置更新完成
```

## 故障排除

### 1. 配置丢失
- 重启应用会自动创建默认配置
- 检查数据库连接和sys_config表

### 2. 配置不完整
- 配置初始化器会自动补充缺失项
- 可手动调用重置接口

### 3. 权限问题
- 确保应用有数据库读写权限
- 检查sys_config表的权限设置

## 扩展开发

### 1. 添加新配置项

1. 修改 `CodeGeneratorConfig` Record
2. 更新默认值创建方法
3. 修改服务层的配置映射逻辑
4. 更新数据库初始化脚本

### 2. 添加配置验证

在 `CodeGeneratorConfigServiceImpl` 中添加验证逻辑：
```java
private void validateConfig(CodeGeneratorConfig config) {
    if (config.packageName() == null || !config.packageName().matches("^[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)*$")) {
        throw new IllegalArgumentException("包名格式不正确");
    }
    // 其他验证逻辑...
}
```

### 3. 添加配置缓存

可以集成Redis缓存提高性能：
```java
@Cacheable(value = "codeGeneratorConfig", key = "'config'")
public CodeGeneratorConfig getConfig() {
    // 现有逻辑...
}

@CacheEvict(value = "codeGeneratorConfig", key = "'config'")
public CodeGeneratorConfig updateConfig(CodeGeneratorConfig config) {
    // 现有逻辑...
}
```

## 版本历史

- **v1.0**: 初始版本，支持基本的配置管理
- **v1.1**: 添加数据库持久化存储
- **v1.2**: 添加自动初始化和配置验证

## 贡献指南

1. Fork 项目
2. 创建功能分支
3. 提交代码
4. 创建 Pull Request

## 许可证

本项目采用 MIT 许可证。