# Account 账户管理模块

## 目录结构

```
account/
├── api/                    # API 接口层
│   └── accounts.ts         # 账户相关的API接口
├── components/             # 组件层
│   ├── AccountForm.tsx     # 账户表单组件（新增/编辑/详情）
│   └── AccountListPage.tsx # 账户列表页面组件
├── hooks/                  # 自定义Hooks
│   └── useAccounts.ts      # 账户相关的数据管理hooks
├── types/                  # 类型定义
│   └── account.ts          # 账户相关的TypeScript类型定义
├── index.ts               # 模块统一导出
└── README.md              # 模块说明文档
```

## 功能特性

### 🔧 API 接口 (api/accounts.ts)
- `getList()` - 分页查询账户列表
- `getById()` - 根据ID查询账户详情
- `create()` - 创建新账户
- `update()` - 更新账户信息
- `delete()` - 删除账户
- `batchDelete()` - 批量删除账户

### 🎯 自定义Hooks (hooks/useAccounts.ts)
- `useAccounts()` - 账户列表查询（支持无缓存实时查询）
- `useAccount()` - 账户详情查询
- `useCreateAccount()` - 创建账户
- `useUpdateAccount()` - 更新账户
- `useDeleteAccount()` - 删除账户
- `useBatchDeleteAccounts()` - 批量删除账户

### 🎨 组件 (components/)
- `AccountForm` - 多模式表单组件
  - 创建模式：新增账户
  - 编辑模式：修改账户信息
  - 详情模式：只读查看账户信息
- `AccountListPage` - 完整的账户管理页面
  - 搜索筛选
  - 分页展示
  - 批量操作
  - 列控制
  - 导入导出

### 📝 类型定义 (types/account.ts)
- `SysAccount` - 账户实体类型
- `SysAccountQueryDto` - 查询参数类型
- `SysAccountCreateDto` - 创建参数类型
- `SysAccountUpdateDto` - 更新参数类型
- `SysAccountVO` - 视图对象类型

## 使用方式

### 1. 导入整个模块
```typescript
import { AccountListPage, useAccounts, accountsApi } from '@/modules/system/account'
```

### 2. 导入特定功能
```typescript
// 只导入组件
import { AccountForm } from '@/modules/system/account/components/AccountForm'

// 只导入hooks
import { useAccounts } from '@/modules/system/account/hooks/useAccounts'

// 只导入API
import { accountsApi } from '@/modules/system/account/api/accounts'

// 只导入类型
import type { SysAccount } from '@/modules/system/account/types/account'
```

### 3. 在路由中使用
```typescript
// app/(dashboard)/system/accounts/page.tsx
import { AccountListPage } from '@/modules/system/account'

export default function SystemAccountsPage() {
  return <AccountListPage />
}
```

## 设计原则

### 📁 按功能模块组织
- 所有账户相关的代码都在 `account/` 目录下
- 便于查找和维护相关功能
- 模块间职责清晰，耦合度低

### 🔄 统一导出
- 通过 `index.ts` 统一导出所有功能
- 支持按需导入，减少打包体积
- 提供清晰的模块API

### 🛡️ 类型安全
- 完整的TypeScript类型定义
- 前后端类型完全对应
- 编译时类型检查

### 🚀 性能优化
- 无缓存数据查询，确保数据实时性
- 组件懒加载支持
- 优化的错误处理机制

### 🎯 用户体验
- 友好的错误提示
- 完善的加载状态
- 响应式设计
- 无障碍访问支持

## 扩展指南

### 添加新功能
1. 在对应的目录下添加新文件
2. 在 `index.ts` 中导出新功能
3. 更新类型定义（如需要）
4. 添加相应的测试

### 添加新组件
```typescript
// components/AccountCard.tsx
export function AccountCard({ account }: { account: SysAccount }) {
  // 组件实现
}

// 在 index.ts 中导出
export { AccountCard } from './components/AccountCard'
```

### 添加新Hook
```typescript
// hooks/useAccountStats.ts
export function useAccountStats() {
  // Hook实现
}

// 在 index.ts 中导出
export { useAccountStats } from './hooks/useAccountStats'
```

## 最佳实践

1. **保持模块独立性** - 避免与其他模块产生强耦合
2. **统一错误处理** - 使用统一的错误处理机制
3. **类型优先** - 优先定义类型，确保类型安全
4. **组件复用** - 设计可复用的组件，避免重复代码
5. **性能考虑** - 合理使用缓存和懒加载
6. **用户体验** - 提供友好的交互反馈