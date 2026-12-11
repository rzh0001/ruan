# 前端模块化架构设计

> 本文描述**当前实际目录结构**。系统管理模块已于 2026-12 完成扁平化改造（见文末「迁移记录」），
> 每个子模块由原来的 `api/ + hooks/ + types/ + components/ + index.ts` 五文件结构，
> 收敛为「一个 `.data.ts` 聚合文件 + 页面/面板组件」。

## 目录结构概览

```
src/modules/
├── commons/                        # 公共模块
│   ├── index.ts                    # 公共导出
│   └── utils/
│       └── date-utils.ts           # 日期工具
├── file/                           # 文件模块（保留分层结构，见下文说明）
│   ├── file.api.ts                 # API
│   ├── file.hooks.ts               # 数据 hooks
│   ├── file.types.ts               # 类型定义
│   ├── index.ts                    # 统一导出
│   ├── FilePage.tsx
│   ├── FileConfigPage.tsx
│   └── ShareManagePage.tsx
└── system/                         # 系统管理（扁平化结构）
    ├── account/
    │   ├── account.data.ts         # 类型 + API + hooks 聚合
    │   ├── AccountPage.tsx         # 页面入口
    │   └── AccountListPanel.tsx    # 列表 + 表单
    ├── config/
    │   ├── config.data.ts
    │   ├── ConfigPage.tsx
    │   └── ConfigListPanel.tsx
    ├── role/
    │   ├── role.data.ts
    │   ├── RolePage.tsx
    │   └── RoleListPanel.tsx
    ├── sysDept/
    │   ├── sysDept.data.ts
    │   ├── SysDeptPage.tsx
    │   └── SysDeptTreeTable.tsx    # 树形表格 + 表单
    ├── sysDict/
    │   ├── sysDict.data.ts
    │   ├── SysDictPage.tsx
    │   └── SysDictListPanel.tsx
    ├── sysDictData/
    │   ├── sysDictData.data.ts
    │   ├── SysDictDataPage.tsx
    │   ├── SysDictDataManagePage.tsx
    │   ├── SysDictDataListPanel.tsx
    │   ├── SysDictDataTreePanel.tsx
    │   └── SysDictSelector.tsx
    ├── sysMenu/
    │   ├── sysMenu.data.ts
    │   ├── SysMenuPage.tsx
    │   └── SysMenuTreeTable.tsx
    └── sysPosition/
        ├── sysPosition.data.ts
        ├── SysPositionPage.tsx
        └── SysPositionListPanel.tsx
```

## 设计原则

### 🎯 按功能模块组织 (Feature-Based Organization)

- ✅ **高内聚**：一个功能的数据、类型、请求、页面、表单集中在一个子目录
- ✅ **低耦合**：跨模块只通过明确的 API / 类型引用，不直接改对方内部实现
- ✅ **易维护**：修改功能时只需关注对应子模块
- ✅ **易扩展**：新增功能新建子模块即可

对比「按技术层次组织」（`components/`、`hooks/`、`api/`、`types/` 各自散落全局），
按功能组织让一次需求变更的改动文件集中在一个目录，查找成本显著降低。

### 📁 扁平化模块结构（system 模块标准）

每个 system 子模块遵循同一结构：

```
<feature>/
├── <feature>.data.ts        # 'use client'；接口类型 + xxxApi + useXxx hooks + 选项/列配置
├── <Feature>Page.tsx        # 页面入口：查询表单 + 数据表格 + 分页 + 弹窗
└── <Feature>ListPanel.tsx   # 列表表格 + 新增/编辑表单（树形模块为 <Feature>TreeTable.tsx）
```

`.data.ts` 是单一数据源，典型导出（以 `account.data.ts` 为例）：

```typescript
export interface SysAccount extends BaseEntity { /* 与后端实体对齐 */ }
export interface AccountCreateDto { /* ... */ }
export interface AccountUpdateDto extends AccountCreateDto { /* ... */ }
export interface AccountQueryDto extends BaseQuery { /* ... */ }
export type AccountVO = SysAccount

export const accountApi = { /* getList / create / update / delete / import ... */ }

export function useAccountTableData(queryParams, forceRefreshTrigger?) { /* ... */ }
export function useCreateAccount() { /* ... */ }
export function useUpdateAccount() { /* ... */ }
export function useDeleteAccount() { /* ... */ }
```

页面入口用 `dynamic(..., { ssr: false })` 懒加载表单，减小首屏包体：

```typescript
// AccountPage.tsx
const AccountForm = dynamic(
  () => import('@/modules/system/account/AccountListPanel').then(m => m.AccountForm),
  { ssr: false }
)
```

路由只做一层转发：

```typescript
// app/(dashboard)/system/account/page.tsx
import { AccountPage } from '@/modules/system/account/AccountPage'
export default AccountPage
```

> **说明**：`file/` 模块仍保留 `api / hooks / types / index.ts` 的分层结构，
> 属于尚未迁移的历史模块；新代码请按上面的扁平化结构组织。

## 模块分类

### 🌐 Commons 公共模块
- **utils/** - 通用工具函数（日期格式化等）
- **index.ts** - 公共导出入口

### 🏢 System 业务模块
系统管理的 8 个子模块：账户（account）、角色（role）、部门（sysDept）、菜单（sysMenu）、
字典（sysDict）、字典数据（sysDictData）、系统配置（config）、职位（sysPosition）。

另有 **file/** 文件模块（配置、文件、分享管理），暂保留分层结构。

## 开发规范

### 📝 命名规范

| 对象 | 规则 | 示例 |
|---|---|---|
| 子模块目录 | 小写或 camelCase | `account`、`sysDict` |
| 数据聚合文件 | `<feature>.data.ts` | `account.data.ts` |
| 页面组件 | PascalCase + `Page` | `AccountPage.tsx` |
| 列表/表单面板 | PascalCase + `ListPanel` / `TreeTable` | `AccountListPanel.tsx` |
| API 对象 | camelCase + `Api` | `accountApi` |
| hooks | `use` 前缀 + 动宾 | `useAccountTableData`、`useCreateAccount` |
| 类型/接口 | PascalCase | `SysAccount`、`AccountCreateDto` |

### 🔗 导入规范

system 模块**没有 `index.ts`**，一律直接导入具体文件：

```typescript
// ✅ 推荐：从 .data.ts 导入类型与 API/hooks
import { accountApi, useAccountTableData } from '@/modules/system/account/account.data'
import type { SysAccount } from '@/modules/system/account/account.data'

// ✅ 推荐：导入页面/面板组件
import { AccountPage } from '@/modules/system/account/AccountPage'

// ✅ file 模块仍可走统一导出
import { fileApi } from '@/modules/file'

// ❌ 避免：跨模块直接改对方内部实现，或假设 system 子模块有 index.ts
import { ... } from '@/modules/system/account' // 不存在
```

### 🛡️ 类型安全
- 所有接口类型与后端实体/DTO 完全对应，放在 `.data.ts` 中统一维护
- 使用严格的 TypeScript 类型检查（`tsc --noEmit`）

### 🚀 性能优化
- 表单组件用 `dynamic(..., { ssr: false })` 懒加载
- React Query 管理服务端状态，配合 `no-store` 响应头控制刷新
- 按需导入，避免整包引入

## 扩展指南

### 新增 system 子模块

1. 创建目录并编写数据聚合文件：

```typescript
// src/modules/system/newFeature/newFeature.data.ts
'use client'
export interface NewFeature extends BaseEntity { /* ... */ }
export const newFeatureApi = { /* ... */ }
export function useNewFeatureTableData(...) { /* ... */ }
```

2. 编写列表/表单面板，导出 `<Feature>Form`：

```typescript
// NewFeatureListPanel.tsx
export function NewFeatureListPanel() { /* 表格 + 查询 */ }
export function NewFeatureForm() { /* 新增/编辑弹窗 */ }
```

3. 编写页面入口，懒加载表单：

```typescript
// NewFeaturePage.tsx
const NewFeatureForm = dynamic(
  () => import('@/modules/system/newFeature/NewFeatureListPanel').then(m => m.NewFeatureForm),
  { ssr: false }
)
```

4. 在路由转发：

```typescript
// app/(dashboard)/system/new-feature/page.tsx
import { NewFeaturePage } from '@/modules/system/newFeature/NewFeaturePage'
export default NewFeaturePage
```

### 模块间通信

- **Props**：父子组件间数据传递
- **Context**：跨层级组件数据共享
- **全局 Store**：跨模块状态共享
- **事件**：松耦合的模块间通信

## 最佳实践

1. **保持模块独立**：避免强耦合，共享逻辑提到 commons
2. **统一错误处理**：统一机制 + 友好反馈 + 日志记录
3. **代码复用**：通用组件/逻辑下沉，业务组件配置化，避免过度抽象
4. **文档维护**：结构或 API 变更时同步更新本文
5. **测试覆盖**：核心逻辑单测、模块协作集成测试、关键流程 E2E

## 迁移记录

- **2026-12**：system 下 8 个子模块完成扁平化。原 `api.ts / hooks.ts / types.ts / index.ts`
  及独立表单组件被合并为单一 `<feature>.data.ts` + `Page/ListPanel/TreeTable`，
  文件数由 60 降为 27；移除了对 `@monaco-editor/react` 等未使用依赖的引用。
- `file/` 模块尚未迁移，仍保留分层结构。
