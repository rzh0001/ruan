# Ruan Frontend

Ruan 后台管理系统前端：Next.js App Router + React + TypeScript 管理后台。

## 技术栈

- **框架**：Next.js 16.0.10（App Router，默认开发端口 **3000**）
- **语言**：React 19.2.1 + TypeScript（严格模式）
- **样式**：Tailwind CSS v4、Radix UI
- **数据**：TanStack Query v5、Zustand
- **表单**：React Hook Form + Zod
- **测试**：Jest 30 + React Testing Library
- **代码质量**：ESLint（react-hooks / jsx-a11y / Next.js 规则）+ TypeScript `--noEmit`
- **图标**：Lucide React

## 项目结构

```
src/
├── app/                            # Next.js App Router
│   ├── (auth)/login/               # 登录
│   ├── (auth)/register/            # 注册（注册成功后提示查收激活邮件，附直接登录入口）
│   ├── activate/[token]/           # 账户激活（GET /api/auth/activate/{token}，展示成功/失败）
│   ├── (dashboard)/                # 管理后台（需登录）
│   │   ├── dashboard/              # 首页
│   │   ├── system/                 # 账户/角色/部门/菜单/字典/参数配置/岗位
│   │   ├── file/                   # 文件配置与分享
│   │   └── test/                   # 组件/性能试验页
│   └── share/[shareCode]/          # 公开文件分享页（免登录）
├── modules/
│   ├── commons/                    # 公共 API、组件、hooks、stores、工具
│   ├── system/                     # 系统管理业务模块（每模块聚合为 *.data.ts）
│   └── file/                       # 文件管理业务模块
└── components/ui/                  # 基础 UI 组件
```

系统管理模块已扁平化：每个功能以 `<feature>.data.ts`（API + hooks + schema + 类型）配 `Page` / `ListPanel` / `TreeTable` 三件套组织，不再拆 `api.ts`、`hooks.ts`、`types.ts`、`index.ts`。

## 开发指南

### 环境要求

- Node.js 20+ 与 npm
- 后端服务（见仓库根 README，默认 `http://localhost:8000`）

### 安装与启动

```bash
npm install
npm run dev          # http://localhost:3000
```

生产构建：

```bash
npm run build
npm start
```

### 后端 API 地址

复制 `.env.example` 为 `.env.local` 并按需配置（后端默认 8000 端口）：

```env
NEXT_PUBLIC_API_URL=http://localhost:8000
```

`next.config.ts` 中的默认值仅在没有 `.env.local` 时生效。

## 质量门禁（CI 同样执行）

```bash
npx tsc --noEmit     # 类型检查
npm run lint         # ESLint：0 error / 0 warning
npm test             # Jest 单元测试
npm run build        # 生产构建
```

提交前请确认以上四条全部通过；CI（`.github/workflows/test.yml`）会在每个 PR/推送上执行。

## 贡献指南

1. 遵循本仓库的模块扁平化约定，新功能优先扩展 `<feature>.data.ts`
2. 使用 TypeScript 类型定义，避免 `any`
3. effect 中不要同步 `setState`（派生状态用计算或 ref 守卫）
4. 组件保持响应式，并为交互元素补充可访问性属性
5. 为新功能补 Jest 测试

## 许可证

MIT License
