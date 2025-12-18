# Ruan Frontend

基于 Next.js 15 + shadcn/ui 的现代化管理系统前端

## 技术栈

- **框架**: Next.js 15 (App Router)
- **语言**: TypeScript
- **样式**: Tailwind CSS
- **组件库**: shadcn/ui
- **状态管理**: Zustand + TanStack Query
- **表单处理**: React Hook Form + Zod
- **图标**: Lucide React

## 项目结构

```
src/
├── app/                          # Next.js App Router
│   ├── (auth)/                   # 认证路由组
│   │   ├── login/
│   │   └── register/
│   └── (dashboard)/              # 管理后台路由组
│       ├── dashboard/
│       ├── system/               # 系统管理
│       ├── job/                  # 任务调度
│       └── binance/              # 币安模块
├── modules/                      # 业务模块
│   ├── commons/                  # 公共模块
│   │   ├── components/           # 通用组件
│   │   ├── api/                  # API 服务
│   │   ├── types/                # 类型定义
│   │   ├── stores/               # 状态管理
│   │   ├── hooks/                # 自定义 Hooks
│   │   └── lib/                  # 工具库
│   ├── system/                   # 系统管理模块
│   ├── job/                      # 任务调度模块
│   └── binance/                  # 币安模块
└── components/                   # shadcn/ui 组件
    └── ui/
```

## 开发指南

### 环境要求

- Node.js 18+
- npm

### 安装依赖

```bash
npm install
```

### 启动开发服务器

```bash
npm run dev
# 或者
./start-frontend.bat
```

访问 http://localhost:3000

### 构建生产版本

```bash
npm run build
```

## 功能特性

### 已完成功能

- ✅ 项目基础架构搭建
- ✅ 认证系统（登录/登出）
- ✅ 响应式布局和导航
- ✅ 系统账户管理（列表页面）
- ✅ 统一的 API 客户端
- ✅ 状态管理和数据缓存
- ✅ 错误处理和加载状态
- ✅ URL 查询参数持久化

### 开发中功能

- 🚧 账户管理 CRUD 操作
- 🚧 角色权限管理
- 🚧 部门管理
- 🚧 菜单管理

### 计划功能

- 📋 任务调度管理
- 📋 币安模块功能
- 📋 代码生成器

## 开发规范

### 组件命名

- 页面组件：`{Module}{Entity}Page` (如 `AccountListPage`)
- 业务组件：`{Entity}{Action}` (如 `AccountForm`)
- 通用组件：`{Function}` (如 `Loading`, `ErrorBoundary`)

### 文件组织

- 页面路由：`app/(group)/path/page.tsx`
- 业务组件：`modules/{module}/components/{entity}/`
- API 服务：`modules/{module}/api/{entity}.ts`
- 类型定义：`modules/{module}/types/{entity}.ts`

### 状态管理

- 全局状态：使用 Zustand
- 服务端状态：使用 TanStack Query
- 表单状态：使用 React Hook Form

## API 集成

后端 API 地址配置在 `.env.local` 文件中：

```env
NEXT_PUBLIC_API_URL=http://localhost:8080
```

## 部署

### 开发环境

```bash
npm run dev
```

### 生产环境

```bash
npm run build
npm start
```

## 贡献指南

1. 遵循项目的代码规范和目录结构
2. 使用 TypeScript 进行类型安全开发
3. 组件必须支持响应式设计
4. 提交前确保代码通过 ESLint 检查
5. 为新功能编写相应的类型定义

## 许可证

MIT License