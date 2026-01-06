# 代码生成API接口文档

## 概述

本文档描述了代码生成器的API接口，包括代码预览、生成和下载功能。

## API接口列表

### 1. 代码预览接口

**接口地址**: `POST /api/dev/code-generation/preview/{configId}`

**功能描述**: 预览指定表配置的生成代码，返回文件名和内容的映射

**请求参数**:
- `configId` (路径参数): 表配置ID
- `options` (请求体，可选): 生成选项

**响应格式**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "TestEntity.java": "public class TestEntity { ... }",
    "TestController.java": "public class TestController { ... }",
    "TestService.java": "public interface TestService { ... }"
  },
  "timestamp": "2026-01-05T20:45:00"
}
```

### 2. 代码生成接口

**接口地址**: `POST /api/dev/code-generation/generate/{configId}`

**功能描述**: 根据表配置生成代码文件，返回生成结果和文件信息

**请求参数**:
- `configId` (路径参数): 表配置ID
- `options` (请求体，可选): 生成选项

**响应格式**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "success": true,
    "message": "代码生成成功，共生成 8 个文件",
    "tableName": "sys_user",
    "moduleName": "system",
    "files": [
      {
        "fileName": "SysUser.java",
        "filePath": "src/main/java/com/ruanzh/system/entity/SysUser.java",
        "fileType": "java",
        "fileSize": 2048
      }
    ],
    "generatedAt": "2026-01-05T20:45:00",
    "fileCount": 8,
    "totalLines": 320,
    "totalSize": 16384
  },
  "timestamp": "2026-01-05T20:45:00"
}
```

### 3. 代码下载接口（ZIP格式）

**接口地址**: `POST /api/dev/code-generation/download/{configId}`

**功能描述**: 生成代码并打包为ZIP文件下载

**请求参数**:
- `configId` (路径参数): 表配置ID
- `options` (请求体，可选): 生成选项

**响应格式**: 直接返回ZIP文件流

**响应头**:
- `Content-Type`: `application/octet-stream`
- `Content-Disposition`: `attachment; filename="generated_code_sys_user_20260105_204500.zip"`

### 4. 单个文件下载接口

**接口地址**: `POST /api/dev/code-generation/download/{configId}/file?fileName={fileName}`

**功能描述**: 下载指定的单个代码文件

**请求参数**:
- `configId` (路径参数): 表配置ID
- `fileName` (查询参数): 文件名
- `options` (请求体，可选): 生成选项

**响应格式**: 直接返回文件内容

**响应头**:
- `Content-Type`: 根据文件类型自动设置
- `Content-Disposition`: `attachment; filename="SysUser.java"`

### 5. 获取默认生成选项

**接口地址**: `GET /api/dev/code-generation/options/default`

**功能描述**: 获取代码生成的默认选项配置

**响应格式**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "genEntity": true,
    "genController": true,
    "genService": true,
    "genMapper": true,
    "genDto": true,
    "genVo": true,
    "genFrontend": false,
    "overwrite": false,
    "outputDir": null
  },
  "timestamp": "2026-01-05T20:45:00"
}
```

## 批量操作接口

### 6. 批量生成代码

**接口地址**: `POST /api/dev/code-generator/generate/batch`

**功能描述**: 批量生成多个表的代码文件

**请求参数**:
```json
{
  "tableConfigIds": [1, 2, 3],
  "options": {
    "genEntity": true,
    "genController": true,
    "genService": true,
    "genMapper": true,
    "genDto": true,
    "genVo": true,
    "genFrontend": false
  },
  "parallel": false,
  "continueOnError": true
}
```

**响应格式**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "allSuccess": true,
    "total": 3,
    "successCount": 3,
    "failureCount": 0,
    "results": [
      {
        "success": true,
        "tableName": "sys_user",
        "fileCount": 8
      }
    ],
    "startTime": "2026-01-05T20:45:00",
    "endTime": "2026-01-05T20:45:05",
    "totalDuration": 5000,
    "message": "批量生成完成：全部 3 个表生成成功，共生成 24 个文件"
  },
  "timestamp": "2026-01-05T20:45:05"
}
```

### 7. 批量下载代码

**接口地址**: `POST /api/dev/code-generator/download/batch`

**功能描述**: 批量生成代码并打包为ZIP文件下载

**请求参数**: 同批量生成接口

**响应格式**: 直接返回ZIP文件流，包含所有表的代码文件，按表名分文件夹组织

## 生成选项说明

### GenerationOptions 参数

| 参数名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| genEntity | boolean | true | 是否生成实体类 |
| genController | boolean | true | 是否生成控制器 |
| genService | boolean | true | 是否生成服务层 |
| genMapper | boolean | true | 是否生成Mapper |
| genDto | boolean | true | 是否生成DTO |
| genVo | boolean | true | 是否生成VO |
| genFrontend | boolean | false | 是否生成前端代码 |
| overwrite | boolean | false | 是否覆盖已存在的文件 |
| outputDir | string | null | 输出目录 |

### 预设选项

- `GenerationOptions.createDefault()`: 默认选项（生成所有后端代码，不生成前端代码）
- `GenerationOptions.createBackendOnly()`: 仅后端代码
- `GenerationOptions.createFrontendOnly()`: 仅前端代码
- `GenerationOptions.createAll()`: 全部代码（包括前端）

## 错误处理

### 常见错误码

- `200`: 成功
- `400`: 请求参数错误
- `404`: 资源不存在
- `500`: 服务器内部错误

### 错误响应格式

```json
{
  "code": 500,
  "message": "生成代码失败: 表配置不存在",
  "data": null,
  "timestamp": "2026-01-05T20:45:00"
}
```

## 使用示例

### 1. 预览代码

```javascript
// 使用默认选项预览
fetch('/api/dev/code-generation/preview/1', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  }
})

// 使用自定义选项预览
fetch('/api/dev/code-generation/preview/1', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    genEntity: true,
    genController: false,
    genService: true
  })
})
```

### 2. 生成并下载代码

```javascript
// 下载ZIP文件
fetch('/api/dev/code-generation/download/1', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    genEntity: true,
    genController: true,
    genService: true
  })
})
.then(response => response.blob())
.then(blob => {
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'generated_code.zip';
  a.click();
});
```

### 3. 批量操作

```javascript
// 批量生成多个表的代码
fetch('/api/dev/code-generator/generate/batch', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    tableConfigIds: [1, 2, 3],
    options: {
      genEntity: true,
      genController: true,
      genService: true,
      genFrontend: true
    },
    parallel: true,
    continueOnError: true
  })
})
```

## 安全考虑

1. **文件名验证**: 所有文件名都经过安全性验证，防止路径遍历攻击
2. **权限控制**: 需要相应的权限才能访问代码生成功能
3. **资源限制**: 批量操作有数量限制，防止资源耗尽
4. **错误处理**: 详细的错误信息记录，但不向客户端暴露敏感信息

## 性能优化

1. **并行生成**: 支持并行生成多个表的代码，提高效率
2. **缓存机制**: 模板编译结果缓存，减少重复编译
3. **流式下载**: 大文件采用流式下载，减少内存占用
4. **压缩优化**: ZIP文件采用最优压缩算法

## 扩展性

1. **模板引擎**: 基于Enjoy模板引擎，支持自定义模板
2. **插件机制**: 支持扩展新的代码生成器
3. **多语言支持**: 可扩展支持多种编程语言的代码生成
4. **自定义配置**: 支持全局和项目级别的配置定制