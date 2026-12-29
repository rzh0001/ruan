# Ruan 后台管理系统

一个自研的**全栈中后台 / 低代码脚手架平台**（类若依 RuoYi 风格）。后端采用 Spring Boot 多模块架构，前端采用 Next.js 管理后台。当前处于活跃开发阶段，已可本地运行。

> 环境选型说明：本项目有意使用**最新**技术栈（Spring Boot 4.1.0 + Java 25），不降级。详见文末「已知问题」。

---

## 模块架构

```
ruan（父 pom）
├── ruan-commons           公共模块（BaseEntity/BaseMapper、Web 配置、异常处理、工具类）53 main java（另有 33 测试）
├── ruan-modules
│   ├── ruan-module-system    系统管理 / RBAC（账户/角色/菜单/部门/字典/配置/职位/权限）182 main java（另有 31 测试）
│   ├── ruan-module-file      文件管理 / 分享 / 公开访问                        39 main java（另有 10 测试）
│   ├── ruan-module-job       定时任务（Quartz 集群 JDBC 存储）                 32 main java（另有 12 测试）
│   └── ruan-module-message   消息模块（当前仅邮件，Enjoy 模板）                 5 main java（另有 1 测试）
├── ruan-starter           启动入口 + Flyway 迁移脚本（V1__init_full + V2__bot_init）
└── ruan-frontend          Next.js 管理后台（独立前端工程）
```

后端 src/main/java **312 个 Java 文件 / 27,969 行**（另有 src/test/java 92 个测试文件；2026-12-18 按当前 worktree 实测）。

---

## 技术栈

### 后端
- **Spring Boot 4.1.0** / **Java 25**（Spring 7 / Tomcat 11 / Jackson 3，jakarta 体系）
- **MyBatis-Flex 1.11.6**（ORM）+ HikariCP
- **Sa-Token 1.45.0**（认证，会话存 Redis）
- **MySQL 8** + **Flyway**（`V1__init_full.sql` 唯一全量终态：表结构、逻辑删除双列与 `(业务键, delete_time)` 唯一键、应用 `sys_app`/菜单 `sys_menu.app_id`、权限/角色/菜单/字典/参数种子、11 张 `pm_*` 表与 `sys_notification`；`V2__bot_init.sql` 仅初始化 5 个 bot 账户与 `user` 角色绑定，不含凭据/API Key/项目/任务/通知；目录只保留这两个脚本）
- **Quartz 2.5.2**（集群 JDBC 存储，11 张 QRTZ_ 表）
- **Caffeine 3.2.0**（本地缓存）、**Enjoy 5.1.3**（邮件模板）、**POI 5.4.0**（Excel）、**jBCrypt 0.4**（密码）
- 工具：Lombok、Hutool
- 统一 `Result<T>` 响应 + `GlobalExceptionHandler`

### 前端（`ruan-frontend`）
- **Next.js 16.0.10**（App Router，开发端口 3000）+ **React 19.2.1** + TypeScript
- Tailwind CSS v4、Radix UI、TanStack Query v5、React Hook Form + Zod、Zustand、Lucide 图标

### 已实现特性亮点
- **操作审计日志**：`@OperationLog` 注解 + AOP 自动记录关键变更（账号 / 角色 / 字典），参数自动脱敏（密码、令牌、验证码等），异常请求同样落库；管理员可通过 `GET /api/system/sys-operation-log/page` 分页查询。
- **服务运行监控**：`GET /api/system/monitor`（仅 admin）实时返回 CPU、JVM / 系统内存、磁盘、Java/OS 信息与运行时长；前端页面 `/system/monitor` 每 10 秒自动刷新。
- **邮箱验证码登录**：`POST /api/auth/send-email-code` 发送 6 位验证码（Redis TTL 300 秒、60 秒限频、一次性使用、常量时间比较），`POST /api/auth/login-by-email` 使用验证码登录；Redis 不可用时快速失败，绝不回退密码校验。
- **权限缓存精确失效**：账户角色 / 角色权限 / 角色菜单 / 部门变更后自动清理对应用户的权限与菜单缓存，避免授权延迟生效。
- **应用与菜单基础抽象**：`sys_app` 元数据 + `sys_menu.app_id`，`GET /api/system/apps` 返回全部启用应用；前端 App Layout（后台 `(dashboard)` 与 PM `(pm)` 独立路由组 `layout.tsx`）、应用切换器、按应用隔离的菜单管理/导航树与 TabBar 清空重建；路由权限守卫未命中默认拒绝，登录与切换应用一律跳 `defaultPath`，无权限由守卫显示未授权页面。
- **质量门禁**：后端 JaCoCo 按模块独立指令覆盖率门禁（阈值在各模块 pom 的 `jacoco.minimum.coverage`，低于阈值 `mvn test` 直接失败；实际覆盖率见各模块 `target/site/jacoco/index.html`）；后端模块无测试时 surefire 直接失败（`failIfNoTests`），不再静默跳过；CI frontend job 执行 `npm run lint`。

---

## 环境要求
- JDK 25
- Maven 3.9+
- Node.js 20+ 与 npm / pnpm
- Docker（用于本地 MySQL / Redis，可选但推荐）

---

## 本地启动

### 1. 基础设施（MySQL + Redis）
```bash
docker-compose up -d
```
- MySQL：容器 `ruan-mysql`，宿主机映射端口 **33060**，默认库 `ruan`，root 密码 `ruan123`
- Redis：容器 `ruan-redis`，端口 **6379**，密码 `ruan123`

> 各 profile 的数据源/Redis 地址可在 `ruan-starter/src/main/resources/application-*.yml` 中覆盖。

### 2. 后端
```bash
# 打包
mvn clean package -DskipTests

# 运行（必须显式指定 profile，application.yml 不再设置默认值）
java -jar ruan-starter/target/ruan-starter-1.0-exec.jar --spring.profiles.active=dev
```
或直接使用仓库提供的脚本 `start-backend.bat`（同样以 dev profile 启动）。IDE 直接运行 MainApplication 时也需显式添加 `--spring.profiles.active=dev`。

- 默认端口：**8000**（`application.yml` 中 `server.port`）
- API 文档：`http://localhost:8000/v3/api-docs`（SpringDoc 3 OpenAPI JSON）

### 3. 前端
```bash
cd ruan-frontend
npm install      # 或 pnpm install
npm run dev      # 开发服务器，默认端口 3000
```
访问 `http://localhost:3000`。后端 API 地址由 `ruan-frontend/.env.local` 中的 `NEXT_PUBLIC_API_URL` 配置（当前为 `http://localhost:8000`）。

> 邮件链接说明：注册激活邮件里的链接指向 `app.frontend-url`（dev 默认 `http://localhost:3000`，可用环境变量 `APP_FRONTEND_URL` 覆盖），前端激活页再调用后端 `/api/auth/activate/{token}`。`app.host` 只是后端 API 地址，不用于邮件链接。

> 注：过时的 `quick-start-frontend.bat`（指向旧目录 `ruan-web` 与端口 3006）已在冗余清理中删除，前端启动请以本 README 命令为准。

### 默认管理员账号（仅本地开发便利）
- 登录名：`admin`（账号/角色 id 由 V1 迁移固定，不删除，避免破坏迁移与权限依赖）
- 初始密码：由 `app.bootstrap-admin.password` 在启动时注入；`dev` profile 默认 `admin123`（可用环境变量 `BOOTSTRAP_ADMIN_PASSWORD` 覆盖），**仅限本地开发**
- `prod` profile **无默认口令**：必须设置环境变量 `BOOTSTRAP_ADMIN_PASSWORD`，否则启动失败；首次登录强制改密（密码过期 `security.password.expire.days` 默认 90 天、重置密码后也走同一强制改密标记），未改密前只放行 `/api/auth/change-password`、`/api/auth/account-info`、`/api/auth/password-expired`、`/api/auth/logout`
- V1 中的 BCrypt hash 只是历史种子数据，运行时由 `BootstrapAdminInitializer` 用配置口令覆盖；账号已改过口令后重启不会回退

---

## 运行 Profile
| Profile | 用途 | 说明 |
|---|---|---|
| `dev` | 本地开发 | 连接本地 infra，Swagger 通常开启 |
| `test` | 测试/联调（历史） | 连接 `www.zirui.vip` 远程库；Redis 故意指向错误主机以验证降级；Sa-Token 回退本地 |
| `platform` | 独立测试 / 平台部署（当前正式环境使用） | 非 prod；数据源与 Redis 全部环境变量注入（支持 `DB_URL` / `SPRING_DATASOURCE_URL`、`REDIS_HOST` / `SPRING_DATA_REDIS_HOST`），Flyway 在新建干净 schema（如 `ruan_test_applayout`、生产库重建后的空库）执行 V1+V2+V3（V3 仅删除 `pm_project.base_branch`）；无硬编码数据库/Redis 主机。安全默认值：Swagger/springdoc 开启、`app.email.mock-enabled` 默认 `true`、关闭免激活注册、CORS 默认仅本机 8815、`TRUSTED_PROXIES` 为空；现有正式 compose 的 `EMAIL_MOCK` 不覆盖 `app.email.mock-enabled`，当前实际仍开启 Swagger 与邮件 Mock。关闭分别用 `SPRINGDOC_API_DOCS_ENABLED=false`、`SPRINGDOC_SWAGGER_UI_ENABLED=false`、`APP_EMAIL_MOCK_ENABLED=false`；跨域/反向代理需显式配置 CORS 与可信代理。当前正式环境仅内网直连，非内网开放前必须先完成上述治理。因 V2 含 5 个 bot 种子，`prod` profile 的 `ProdBotSeedGuard` 会 fail-fast，故正式环境使用本 profile |
| `prod` | 生产（保留 profile） | 全部配置走环境变量，无明文；必须注入 `BOOTSTRAP_ADMIN_PASSWORD`、`MAIL_USERNAME`、`MAIL_PASSWORD`、`APP_FRONTEND_URL`（前端 origin，如 `https://admin.example.com`，邮件里的激活/登录/解封链接都指向它）、`APP_HOST`（后端 API 地址），邮件 Mock 默认关闭（`EMAIL_MOCK=false` 可显式开启排障）；CORS 白名单 `CORS_ALLOWED_ORIGINS`（逗号分隔前端 Origin，空=不放行跨域）、可信反向代理 `TRUSTED_PROXIES`（IP/CIDR，逗号分隔，仅这些代理的请求解析 X-Forwarded-For）。启用 `prod` 时 `ProdBotSeedGuard` 检测到 5 个 `bot_*` 种子账号会 fail-fast，当前正式环境不启用该 profile |

### 新建库（V1+V2+V3）部署口径
- 仅指向新建干净 schema（如 `ruan_test_applayout`），禁止复用旧 V1..V31 库或执行 repair。生产库默认不得触碰；仅在 owner 明确批准后由光头强执行「重建生产库 + V1/V2/V3 + 5 bot 账号与凭据初始化」。当前正式环境已按该口径从空库重建 V1+V2（均 success），并以 `platform` profile 运行；V3 为待部署增量迁移（不可逆，执行前备份），随本需求验收合入后由光头强部署时由 Flyway 在现有库上执行，详见 [`docs/正式环境PM与bot使用指南.md`](./docs/正式环境PM与bot使用指南.md)。
- 以 `SPRING_PROFILES_ACTIVE=platform` 启动，必须注入 `DB_URL`（或 `SPRING_DATASOURCE_URL`）、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PASSWORD`、`BOOTSTRAP_ADMIN_PASSWORD`（缺失由 `PlatformConfigurationGuard` 启动期 fail-fast）；可选 `APP_HOST`、`APP_FRONTEND_URL`、`CORS_ALLOWED_ORIGINS`、`TRUSTED_PROXIES`。
- 迁移完成后执行 `scripts/init-test-bot-credentials.sh`（0600 凭据文件、不打印明文），再重启后端或清 Redis API Key 缓存；5 个 bot 无 `dashboard:view`，登录首落 `/dashboard` 显示「未授权访问」属预期，通过应用切换器进入 PM。

---

## 已知问题 / 注意事项
1. **Quartz 自动配置被手动排除**：`application.yml` 中排除了 `QuartzAutoConfiguration`。根因是 Spring Boot 4.1.0 引用了已被移除的 `DatabaseInitializationDependencyConfigurer`，属上游 bug 的临时 workaround。升级 Spring Boot 后请验证是否可移除该 exclude。
2. **test profile 的 Redis 是故意不可用的**：`application-test.yml` 把 Redis host 指向错误主机，用于测试无 Redis 时的降级路径（Sa-Token 回退本地会话）。属预期行为，非故障。
3. **默认密码仅用于本地开发**：`docker-compose.yml` 与 `application-test.yml` 中存在默认密码（如 `ruan123`），仅适合本机/内网。任何可暴露的部署前请改为强密码或通过环境变量注入。
4. **测试覆盖**：JaCoCo 只挂载在有源码的 6 个模块（commons / system / file / job / message / starter），聚合 pom（ruan、ruan-modules）不再声明插件、无静默跳过；每模块独立指令覆盖率门禁：`jacoco.minimum.coverage` = commons 0.55、system 0.38、file 0.36、job 0.55、message 0.22、starter 0.55（只升不降；低于即 `mvn test` 失败）；surefire `failIfNoTests` 默认开启，某模块测试被清空会直接失败而不是跳过 JaCoCo。本地一次 `mvn clean test`（2026-12-18）实测：515 个测试全部通过，覆盖率 commons 60.06%、system 42.80%、file 43.22%、job 58.78%、message 25.88%、starter 62.50%；覆盖率随迭代变化，以各模块 `target/site/jacoco/index.html`（或 jacoco.csv）为准。

---

## 开发与交付流程

- Git 路线与标准自动化流程以 [`AGENTS.md`](./AGENTS.md) 第 3 节和 [`docs/项目经验与规范.md`](./docs/项目经验与规范.md) 为准：`master` 是唯一生产基线，`test` 只是测试投放点；老八开发（含自测、自 review）→ 阮老师两轮只读 review（提交前 + PR 级）→ 合入 `test` → 光头强部署 `test` → 测试小妹真机测试 → owner 验收 → 只合该需求分支到 `master` → 光头强部署生产。
- 合入 `master` 与生产部署必须 owner 验收确认，生产环境在 owner 验收前严禁触碰；测试汇报使用改动点 × 测试种类矩阵。

---

## 相关文档
- Agent 与项目规范（唯一规定源）：[`AGENTS.md`](./AGENTS.md)
- 前端说明：[`ruan-frontend/README.md`](./ruan-frontend/README.md)
- 项目经验、标准自动化流程与测试汇报矩阵：[`docs/项目经验与规范.md`](./docs/项目经验与规范.md)
- 正式环境 PM 与 bot 使用指南（含 API Key HMAC 调用）：[`docs/正式环境PM与bot使用指南.md`](./docs/正式环境PM与bot使用指南.md)
- 数据库迁移：`ruan-starter/src/main/resources/db/migration/`（仅 `V1__init_full.sql` 全量终态 + `V2__bot_init.sql` 5 个 bot 账户种子）
