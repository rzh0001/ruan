# Account 模块

账户管理模块，提供完整的账户 CRUD 功能和导入导出功能。

## 文件结构

```
account/
├── account.types.ts        # 类型定义（DTO、VO、查询参数等）
├── account.api.ts          # API 接口（增删改查、导入导出）
├── account.hooks.ts        # 自定义 Hooks（数据查询、状态管理）
├── AccountForm.tsx         # 账户表单组件
├── AccountListPage.tsx     # 账户列表页面
├── index.ts                # 模块统一导出
└── README.md               # 模块说明文档
```

## 设计理念

采用扁平化的文件结构，所有文件都在模块根目录下，通过文件名前缀和后缀来标识文件类型：

- **类型文件**：`account.types.ts` - 包含所有 TypeScript 类型定义
- **API 文件**：`account.api.ts` - 包含所有后端接口调用
- **Hooks 文件**：`account.hooks.ts` - 包含自定义 React Hooks
- **组件文件**：`AccountXxx.tsx` - 使用 PascalCase 命名的 React 组件

这种结构的优势：
- ✅ 文件层级少，导入路径简单
- ✅ 文件名有标志性，一目了然
- ✅ 避免过度嵌套，减少目录切换
- ✅ 适合小到中型模块（5-10 个文件）

## 主要功能

### 1. 账户列表管理
- 分页查询
- 条件搜索
- 批量操作
- 列显示控制

### 2. 账户表单
- 新增账户
- 编辑账户
- 查看详情
- 表单验证

### 3. 导入导出
- Excel 数据导出
- Excel 数据导入
- 模板下载
- 导入结果展示

## 使用示例

### 导入模块

```typescript
// 导入所有内容
import { 
  AccountListPage,
  AccountForm,
  accountsApi,
  useAccounts,
  type SysAccount,
  type SysAccountQueryDto 
} from '@/modules/system/account'

// 或者按需导入
import { AccountListPage } from '@/modules/system/account'
```

### 使用页面组件

```typescript
// 在路由页面中使用
export default function SystemAccountsPage() {
  return <AccountListPage />
}
```

### 使用 API

```typescript
import { accountsApi } from '@/modules/system/account'

// 查询列表
const result = await accountsApi.getList({ pageNum: 1, pageSize: 10 })

// 创建账户
const account = await accountsApi.create(createDto)

// 导出数据
const blob = await accountsApi.export(queryParams)
```

### 使用 Hooks

```typescript
import { useAccounts } from '@/modules/system/account'

function MyComponent() {
  const { data, loading, error, loadData } = useAccounts(queryParams)
  
  // 使用数据...
}
```

## 类型定义

### SysAccount
账户实体类型，对应后端 Entity

### SysAccountCreateDto
创建账户的数据传输对象

### SysAccountUpdateDto
更新账户的数据传输对象

### SysAccountQueryDto
查询账户的参数对象

## API 接口

### accountsApi
包含所有账户相关的 API 接口：
- `getList(params)` - 分页查询
- `getById(id)` - 根据 ID 查询
- `create(data)` - 创建账户
- `update(data)` - 更新账户
- `delete(id)` - 删除账户
- `batchDelete(ids)` - 批量删除
- `export(params)` - 导出数据
- `import(file)` - 导入数据
- `downloadTemplate()` - 下载模板

## 技术栈

- React 19
- TypeScript
- TanStack Query
- React Hook Form
- Zod
- shadcn/ui

## 开发规范

1. **类型优先**：所有数据结构都要定义 TypeScript 类型
2. **组件复用**：使用 commons 模块的通用组件
3. **错误处理**：使用 toast 提示用户操作结果
4. **代码简洁**：避免重复代码，提取通用逻辑

## 扩展指南

如果需要添加新功能：

1. **添加类型**：在 `account.types.ts` 中定义新的类型
2. **添加 API**：在 `account.api.ts` 中添加新的接口
3. **添加 Hook**：在 `account.hooks.ts` 中添加新的 Hook（如需要）
4. **添加组件**：创建新的组件文件，如 `AccountDetail.tsx`
5. **更新导出**：在 `index.ts` 中导出新的内容

## 参考

这个模块可以作为其他业务模块的参考模板，复制并修改即可快速创建新模块。

## 对比传统结构

### 传统结构（多层嵌套）
```
account/
├── api/
│   └── accounts.ts
├── components/
│   ├── AccountForm.tsx
│   └── AccountListPage.tsx
├── hooks/
│   └── useAccounts.ts
└── types/
    └── account.ts
```

### 新结构（扁平化）
```
account/
├── account.types.ts
├── account.api.ts
├── account.hooks.ts
├── AccountForm.tsx
└── AccountListPage.tsx
```

**优势对比**：
- 导入路径：`./account.api` vs `../api/accounts`
- 文件查找：直接在根目录 vs 需要进入子目录
- 文件识别：文件名即类型 vs 需要看目录结构
- 维护成本：更低 vs 更高

这种扁平化结构特别适合中小型模块，让开发更加高效。