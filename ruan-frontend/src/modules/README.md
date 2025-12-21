# 前端模块化架构设计

## 目录结构概览

```
src/modules/
├── commons/                    # 公共模块
│   ├── components/            # 通用组件
│   ├── hooks/                 # 通用Hooks
│   ├── lib/                   # 工具库
│   ├── stores/                # 全局状态管理
│   ├── types/                 # 通用类型定义
│   └── utils/                 # 工具函数
└── system/                     # 系统管理模块
    ├── account/               # 账户管理子模块
    │   ├── api/              # API接口
    │   ├── components/       # 组件
    │   ├── hooks/            # Hooks
    │   ├── types/            # 类型定义
    │   └── index.ts          # 统一导出
    ├── role/                  # 角色管理子模块（待开发）
    ├── dept/                  # 部门管理子模块（待开发）
    └── index.ts               # 系统模块统一导出
```

## 设计原则

### 🎯 按功能模块组织 (Feature-Based Organization)

**优势：**
- ✅ **高内聚**：相关功能代码集中在一起
- ✅ **低耦合**：模块间依赖关系清晰
- ✅ **易维护**：修改功能时只需关注对应模块
- ✅ **易扩展**：新增功能时创建新模块即可
- ✅ **团队协作**：不同开发者可以并行开发不同模块

**对比传统按技术层次组织：**

❌ **传统方式 (按技术层次)**
```
src/
├── components/
│   ├── AccountForm.tsx
│   ├── AccountList.tsx
│   ├── RoleForm.tsx
│   └── RoleList.tsx
├── hooks/
│   ├── useAccounts.ts
│   └── useRoles.ts
├── api/
│   ├── accounts.ts
│   └── roles.ts
└── types/
    ├── account.ts
    └── role.ts
```

✅ **新方式 (按功能模块)**
```
src/modules/
├── account/
│   ├── components/
│   ├── hooks/
│   ├── api/
│   └── types/
└── role/
    ├── components/
    ├── hooks/
    ├── api/
    └── types/
```

### 🔄 统一导出模式

每个模块都有 `index.ts` 文件统一导出：

```typescript
// modules/system/account/index.ts
export * from './types/account'
export * from './api/accounts'
export * from './hooks/useAccounts'
export { AccountForm } from './components/AccountForm'
export { AccountListPage } from './components/AccountListPage'
```

**使用方式：**
```typescript
// 导入整个模块
import { AccountListPage, useAccounts, accountsApi } from '@/modules/system/account'

// 或者导入特定功能
import { AccountForm } from '@/modules/system/account/components/AccountForm'
```

### 📁 标准模块结构

每个功能模块都遵循相同的目录结构：

```
{module}/
├── api/                    # API接口层
│   └── {module}.ts        # RESTful API接口定义
├── components/             # 组件层
│   ├── {Module}Form.tsx   # 表单组件（新增/编辑/详情）
│   └── {Module}ListPage.tsx # 列表页面组件
├── hooks/                  # 数据管理层
│   └── use{Module}s.ts    # 数据查询和变更hooks
├── types/                  # 类型定义层
│   └── {module}.ts        # TypeScript类型定义
├── index.ts               # 统一导出
└── README.md              # 模块文档
```

## 模块分类

### 🌐 Commons 公共模块

包含所有模块共享的功能：

- **components/** - 通用UI组件（Button、Modal、Table等）
- **hooks/** - 通用业务逻辑hooks
- **lib/** - 第三方库封装（API客户端、认证等）
- **stores/** - 全局状态管理（用户信息、主题等）
- **types/** - 通用类型定义（API响应、分页等）
- **utils/** - 工具函数（格式化、验证等）

### 🏢 Business 业务模块

按业务领域划分的功能模块：

- **system/** - 系统管理
  - **account/** - 账户管理
  - **role/** - 角色管理
  - **dept/** - 部门管理
  - **menu/** - 菜单管理

- **job/** - 任务调度（待开发）
  - **task/** - 任务管理
  - **schedule/** - 调度管理

- **binance/** - 币安模块（待开发）
  - **trading/** - 交易管理
  - **market/** - 市场数据

## 开发规范

### 📝 命名规范

- **模块名**：小写，使用连字符分隔（如：`user-profile`）
- **组件名**：PascalCase（如：`AccountForm`）
- **文件名**：PascalCase（如：`AccountForm.tsx`）
- **Hook名**：camelCase，以use开头（如：`useAccounts`）
- **API文件**：复数形式（如：`accounts.ts`）

### 🔗 导入规范

```typescript
// ✅ 推荐：使用模块统一导出
import { AccountListPage, useAccounts } from '@/modules/system/account'

// ✅ 可接受：导入特定文件（当需要明确依赖时）
import { AccountForm } from '@/modules/system/account/components/AccountForm'

// ❌ 避免：跨模块直接导入内部文件
import { AccountForm } from '@/modules/system/account/components/AccountForm'
import { useRoles } from '@/modules/system/role/hooks/useRoles' // 应该通过模块导出
```

### 🛡️ 类型安全

- 所有模块必须提供完整的TypeScript类型定义
- 类型定义与后端API完全对应
- 使用严格的类型检查

### 🚀 性能优化

- 支持按需导入，减少打包体积
- 组件懒加载
- 合理的缓存策略

## 扩展指南

### 添加新模块

1. **创建模块目录结构**
```bash
mkdir -p src/modules/system/newmodule/{api,components,hooks,types}
```

2. **创建基础文件**
```typescript
// types/newmodule.ts
export interface NewModule {
  id: number
  name: string
  // ...
}

// api/newmodules.ts
export const newmodulesApi = {
  getList: () => apiClient.get('/newmodules'),
  // ...
}

// hooks/useNewModules.ts
export function useNewModules() {
  // ...
}

// components/NewModuleListPage.tsx
export function NewModuleListPage() {
  // ...
}

// index.ts
export * from './types/newmodule'
export * from './api/newmodules'
export * from './hooks/useNewModules'
export { NewModuleListPage } from './components/NewModuleListPage'
```

3. **更新父模块导出**
```typescript
// modules/system/index.ts
export * from './account'
export * from './newmodule' // 添加新模块
```

### 模块间通信

- **通过Props传递**：父子组件间数据传递
- **通过Context**：跨层级组件数据共享
- **通过全局Store**：跨模块状态共享
- **通过事件**：松耦合的模块间通信

## 最佳实践

### 1. 保持模块独立性
- 避免模块间的强耦合
- 通过明确的接口进行模块间通信
- 共享逻辑提取到commons模块

### 2. 统一错误处理
- 使用统一的错误处理机制
- 提供友好的用户反馈
- 完善的错误日志记录

### 3. 代码复用
- 通用组件放在commons模块
- 业务组件支持配置化
- 合理抽象，避免过度设计

### 4. 文档维护
- 每个模块都有README文档
- 及时更新API文档
- 提供使用示例

### 5. 测试覆盖
- 单元测试覆盖核心逻辑
- 集成测试验证模块协作
- E2E测试保证用户体验

## 迁移指南

从传统结构迁移到新结构：

1. **分析现有代码**：识别功能模块边界
2. **创建新目录结构**：按功能模块组织
3. **移动文件**：将相关文件移动到对应模块
4. **更新导入路径**：修改所有import语句
5. **创建统一导出**：为每个模块创建index.ts
6. **测试验证**：确保功能正常工作
7. **清理旧结构**：删除空目录和无用文件

这种模块化架构设计提供了更好的代码组织方式，提升了开发效率和代码可维护性！