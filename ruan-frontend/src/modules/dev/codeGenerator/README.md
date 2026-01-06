# 代码生成器模块

## 概述

代码生成器模块提供了完整的前端代码生成功能，包括生成选项配置、代码预览、实时生成进度显示和生成结果展示。

## 主要组件

### GenerationPanel

核心代码生成面板组件，提供完整的代码生成功能。

#### 功能特性

- **多种生成选项**: 支持生成实体类、控制器、服务层、Mapper、DTO和前端代码
- **预设选项**: 提供默认选项、仅后端、仅前端、全部代码等快速预设
- **代码预览**: 生成前可预览代码内容，确保符合预期
- **实时进度**: 显示生成进度和详细状态信息
- **批量生成**: 支持同时为多个表生成代码
- **结果展示**: 详细的生成结果和文件信息展示
- **下载功能**: 支持下载生成的代码文件

#### 使用方法

##### 单表生成

```tsx
import { GenerationPanel } from '@/modules/dev/codeGenerator'

function MyComponent() {
  const handleGenerationComplete = (result) => {
    console.log('生成完成:', result)
  }

  return (
    <GenerationPanel
      configId={1}
      tableName="sys_user"
      moduleName="system"
      batchMode={false}
      onGenerationComplete={handleGenerationComplete}
    />
  )
}
```

##### 批量生成

```tsx
import { GenerationPanel } from '@/modules/dev/codeGenerator'

function BatchGenerationComponent() {
  const configIds = [1, 2, 3, 4]

  return (
    <GenerationPanel
      configIds={configIds}
      batchMode={true}
      onGenerationComplete={(result) => {
        console.log('批量生成完成:', result)
      }}
    />
  )
}
```

#### 属性说明

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| configId | number | 否 | - | 单个表配置ID（单表模式时必填） |
| configIds | number[] | 否 | [] | 表配置ID数组（批量模式时必填） |
| tableName | string | 否 | - | 表名（用于显示） |
| moduleName | string | 否 | - | 模块名（用于显示） |
| batchMode | boolean | 否 | false | 是否批量模式 |
| onGenerationComplete | function | 否 | - | 生成完成回调函数 |

### GenerationDemo

代码生成演示组件，展示 GenerationPanel 的各种使用场景。

```tsx
import { GenerationDemo } from '@/modules/dev/codeGenerator'

function DemoPage() {
  return <GenerationDemo />
}
```

### TableConfigWithGeneration

集成了表配置和代码生成功能的完整页面组件。

```tsx
import { TableConfigWithGeneration } from '@/modules/dev/tableConfig'

function ConfigPage() {
  return <TableConfigWithGeneration />
}
```

## 类型定义

### GenerationOptions

```typescript
interface GenerationOptions {
  genEntity: boolean      // 是否生成实体类
  genController: boolean  // 是否生成控制器
  genService: boolean     // 是否生成服务层
  genMapper: boolean      // 是否生成Mapper
  genDto: boolean         // 是否生成DTO
  genFrontend: boolean    // 是否生成前端代码
  overwrite: boolean      // 是否覆盖已存在的文件
  outputDir?: string      // 输出目录
}
```

### GenerationResult

```typescript
interface GenerationResult {
  success: boolean        // 是否成功
  message: string         // 结果消息
  tableName?: string      // 表名
  moduleName?: string     // 模块名
  files: GeneratedFile[]  // 生成的文件列表
  generatedAt: string     // 生成时间
  duration?: number       // 生成耗时（毫秒）
  errorDetail?: string    // 错误详情
}
```

### BatchGenerationResult

```typescript
interface BatchGenerationResult {
  success: boolean        // 是否成功
  message: string         // 结果消息
  successCount: number    // 成功的表数量
  failureCount: number    // 失败的表数量
  totalFiles: number      // 总文件数量
  results: GenerationResult[]  // 详细结果
  generatedAt: string     // 生成时间
  totalDuration?: number  // 总耗时（毫秒）
}
```

## API 服务

### generationApi

提供代码生成相关的API调用方法。

```typescript
import { generationApi } from '@/modules/dev/codeGenerator'

// 预览代码
const preview = await generationApi.previewCode({
  configId: 1,
  options: { genEntity: true, genController: true }
})

// 生成代码
const result = await generationApi.generateCode({
  configId: 1,
  options: { genEntity: true, genController: true }
})

// 批量生成
const batchResult = await generationApi.batchGenerate({
  configIds: [1, 2, 3],
  options: { genEntity: true, genController: true }
})

// 下载代码
const blob = await generationApi.downloadCode(1, {
  genEntity: true,
  genController: true
})
```

## 预设选项

模块提供了几种常用的生成选项预设：

```typescript
import {
  DEFAULT_GENERATION_OPTIONS,
  BACKEND_ONLY_OPTIONS,
  FRONTEND_ONLY_OPTIONS,
  ALL_CODE_OPTIONS
} from '@/modules/dev/codeGenerator'

// 默认选项（生成所有后端代码，不生成前端代码）
const defaultOptions = DEFAULT_GENERATION_OPTIONS

// 仅后端代码
const backendOnly = BACKEND_ONLY_OPTIONS

// 仅前端代码
const frontendOnly = FRONTEND_ONLY_OPTIONS

// 全部代码（包括前端）
const allCode = ALL_CODE_OPTIONS
```

## 样式和主题

组件使用 shadcn/ui 组件库，支持主题定制。主要使用的组件包括：

- Card, CardContent, CardHeader, CardTitle
- Button, Badge, Progress
- Tabs, TabsContent, TabsList, TabsTrigger
- Switch, Label, Alert
- ScrollArea, Separator

## 错误处理

组件内置了完善的错误处理机制：

- API调用失败时显示错误提示
- 参数验证失败时给出明确提示
- 生成过程中的错误会在结果中详细展示
- 支持重试机制

## 性能优化

- 使用 React.memo 优化组件渲染
- 合理使用 useCallback 和 useMemo
- 大文件预览使用虚拟滚动
- 批量操作支持进度显示

## 扩展性

组件设计具有良好的扩展性：

- 支持自定义生成选项
- 可扩展新的文件类型
- 支持自定义预览组件
- 可集成到不同的页面布局中

## 测试

模块包含完整的单元测试：

```bash
# 运行代码生成器相关测试
npm test -- --testPathPatterns=codeGenerator

# 运行特定组件测试
npm test -- --testPathPatterns=GenerationPanel.test.tsx
```

## 最佳实践

1. **配置验证**: 在生成代码前确保表配置和字段配置完整
2. **预览优先**: 建议先预览代码再进行实际生成
3. **批量操作**: 对于多个表，使用批量模式提高效率
4. **错误处理**: 及时处理生成过程中的错误和异常
5. **资源管理**: 大量文件生成时注意内存使用

## 故障排除

### 常见问题

1. **生成失败**: 检查表配置是否完整，字段配置是否正确
2. **预览空白**: 确认API接口正常，检查网络连接
3. **下载失败**: 检查浏览器下载设置，确认文件权限
4. **批量操作慢**: 考虑减少并发数量，分批处理

### 调试方法

1. 打开浏览器开发者工具查看网络请求
2. 检查控制台错误信息
3. 使用组件的 onGenerationComplete 回调查看详细结果
4. 查看后端日志了解服务端错误

## 更新日志

### v1.0.0
- 初始版本发布
- 支持单表和批量代码生成
- 提供完整的预览和下载功能
- 集成到表配置管理流程中