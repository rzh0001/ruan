# Ruan 后台管理系统

一个自研的**全栈中后台 / 低代码脚手架平台**（类若依 RuoYi 风格）。后端采用 Spring Boot 多模块架构，前端采用 Next.js 管理后台。当前处于活跃开发阶段，已可本地运行。

> 环境选型说明：本项目有意使用**最新**技术栈（Spring Boot 4.1.0 + Java 25），不降级。详见文末「已知问题」。

---

## 模块架构

```
ruan（父 pom）
├── ruan-commons           公共模块（BaseEntity/BaseMapper、Web 配置、异常处理、工具类）44 java
├── ruan-modules
│   ├── ruan-module-system    系统管理 / RBAC（账户/角色/菜单/部门/字典/配置/职位/权限）168 java
│   ├── ruan-module-file      文件管理 / 分享 / 公开访问                        34 java
│   ├── ruan-module-job       定时任务（Quartz 集群 JDBC 存储）                 23 java
│   └── ruan-module-message   消息模块（当前仅邮件，Enjoy 模板）                 5 java
├── ruan-starter           启动入口 + Flyway 迁移脚本（V1–V19）
└── ruan-frontend          Next.js 管理后台（独立前端工程）
```

后端 **275 个 Java 文件 / ~20,405 行**（2026-12-11 冗余清理后）。

---

## 技术栈

### 后端
- **Spring Boot 4.1.0** / **Java 25**（Spring 7 / Tomcat 11 / Jackson 3，jakarta 体系）
- **MyBatis-Flex 1.11.6**（ORM）+ HikariCP
- **Sa-Token 1.45.0**（认证，会话存 Redis）
- **MySQL 8** + **Flyway**（V1 建表与种子数据（UUID v7/BINARY(16)）、V2 清理已删除的 dev 代码生成器模块、V3 查询性能索引、V4–V7 权限体系与数据权限迁移、V8 操作审计日志、V9 菜单路径、V10–V12 数据字典与状态、V13–V14 乱码修复、V15–V16 定时任务菜单/权限、V17 任务日志 trace_id、V18 运维工具菜单调整、V19 job_exec_status 字典；当前 V19）
- **Quartz 2.5.2**（集群 JDBC 存储，11 张 QRTZ_ 表）
- **Caffeine 3.2.0**（本地缓存）、**Enjoy 5.1.3**（邮件模板）、**POI 5.4.0**（Excel）、**jBCrypt 0.4**（密码）
- 工具：Lombok、Hutool
- 统一 `Result<T>` 响应 + `GlobalExceptionHandler`

### 前端（`ruan-frontend`）
- **Next.js 16.0.10**（App Router，开发端口 3000）+ **React 19.2.1** + TypeScript
- Tailwind CSS v4、Radix UI、TanStack Query v5、React Hook Form + Zod、Zustand、Lucide 图标

### 已实现特性亮点
- **操作审计日志**：`@OperationLog` 注解 + AOP 自动记录关键变更（账号 / 角色 / 字典），参数自动脱敏（密码、令牌、验证码等），异常请求同样落库；管理员可通过 `GET /api/system/sys-operation-log/page` 分页查询；迁移脚本 `V8__operation_log.sql`。
- **服务运行监控**：`GET /api/system/monitor`（仅 admin）实时返回 CPU、JVM / 系统内存、磁盘、Java/OS 信息与运行时长；前端页面 `/system/monitor` 每 10 秒自动刷新。
- **邮箱验证码登录**：`POST /api/auth/send-email-code` 发送 6 位验证码（Redis TTL 300 秒、60 秒限频、一次性使用、常量时间比较），`POST /api/auth/login-by-email` 使用验证码登录；Redis 不可用时快速失败，绝不回退密码校验。
- **权限缓存精确失效**：账户角色 / 角色权限 / 角色菜单 / 部门变更后自动清理对应用户的权限与菜单缓存，避免授权延迟生效。
- **质量门禁**：后端 JaCoCo 覆盖率门禁（≥20%，实测 30.98%）；CI frontend job 执行 `npm run lint`（0 error / 0 warning）。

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

# 运行（默认 dev profile）
java -jar ruan-starter/target/ruan-starter-1.0-exec.jar --spring.profiles.active=dev
```
或直接使用仓库提供的脚本 `start-backend.bat`（同样以 dev profile 启动）。

- 默认端口：**8000**（`application.yml` 中 `server.port`）
- API 文档：`http://localhost:8000/v3/api-docs`（SpringDoc 3 OpenAPI JSON）

### 3. 前端
```bash
cd ruan-frontend
npm install      # 或 pnpm install
npm run dev      # 开发服务器，默认端口 3000
```
访问 `http://localhost:3000`。后端 API 地址由 `ruan-frontend/.env.local` 中的 `NEXT_PUBLIC_API_URL` 配置（当前为 `http://localhost:8000`）。

> 注：过时的 `quick-start-frontend.bat`（指向旧目录 `ruan-web` 与端口 3006）已在冗余清理中删除，前端启动请以本 README 命令为准。

### 默认管理员账号
- 登录名：`admin`
- 密码：`admin123`
（来自 `ruan-starter/src/main/resources/db/migration/V1__init_full.sql`，BCrypt 加密）

---

## 运行 Profile
| Profile | 用途 | 说明 |
|---|---|---|
| `dev` | 本地开发 | 连接本地 infra，Swagger 通常开启 |
| `test` | 测试/联调 | 连接 `www.zirui.vip` 远程库；Redis 故意指向错误主机以验证降级；Sa-Token 回退本地 |
| `prod` | 生产 | 全部配置走环境变量，无明文 |

---

## 已知问题 / 注意事项
1. **Quartz 自动配置被手动排除**：`application.yml` 中排除了 `QuartzAutoConfiguration`。根因是 Spring Boot 4.1.0 引用了已被移除的 `DatabaseInitializationDependencyConfigurer`，属上游 bug 的临时 workaround。升级 Spring Boot 后请验证是否可移除该 exclude。
2. **test profile 的 Redis 是故意不可用的**：`application-test.yml` 把 Redis host 指向错误主机，用于测试无 Redis 时的降级路径（Sa-Token 回退本地会话）。属预期行为，非故障。
3. **默认密码仅用于本地开发**：`docker-compose.yml` 与 `application-test.yml` 中存在默认密码（如 `ruan123`），仅适合本机/内网。任何可暴露的部署前请改为强密码或通过环境变量注入。
4. **测试覆盖**：已引入 JaCoCo（`mvn test` 后见各模块 `target/site/jacoco/index.html`），并设 20% 指令覆盖率回归门禁（已从 7% 上调）；当前实测约 30.98%（ruan-commons 42.99%、ruan-module-file 24.05%、ruan-module-job 20.60%、ruan-module-system 28.66%；274 个测试全部通过，目标 >70%；各模块均通过 20% 门禁）。

---

## 相关文档
- Agent 与项目规范（唯一规定源）：[`AGENTS.md`](./AGENTS.md)
- 前端说明：[`ruan-frontend/README.md`](./ruan-frontend/README.md)
- 数据库迁移：`ruan-starter/src/main/resources/db/migration/`（当前 V1–V19；V4–V7 权限与数据权限，V8 操作审计，V9–V14 菜单/字典/乱码修复，V15–V18 定时任务菜单/权限/trace_id/运维工具菜单，V19 任务执行状态字典）
