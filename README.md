# Ruan 后台管理系统

一个自研的**全栈中后台 / 低代码脚手架平台**（类若依 RuoYi 风格）。后端采用 Spring Boot 多模块架构，前端采用 Next.js 管理后台。当前处于活跃开发阶段，已可本地运行。

> 环境选型说明：本项目有意使用**最新**技术栈（Spring Boot 4.1.0 + Java 25），不降级。详见文末「已知问题」。

---

## 模块架构

```
ruan（父 pom）
├── ruan-commons           公共模块（BaseEntity/BaseMapper、Web 配置、异常处理、工具类）~46 java
├── ruan-modules
│   ├── ruan-module-system    系统管理 / RBAC（账户/角色/菜单/部门/字典/配置/职位/权限）~192 java
│   ├── ruan-module-dev       代码生成器（表/列配置 + 模板渲染）                ~44 java
│   ├── ruan-module-file      文件管理 / 分享 / 公开访问                        ~38 java
│   ├── ruan-module-job       定时任务（Quartz 集群 JDBC 存储）                 ~27 java
│   └── ruan-module-message   消息模块（当前仅邮件，Enjoy 模板）                 ~5 java
├── ruan-starter           启动入口 + Flyway 迁移脚本（V1–V7）
└── ruan-frontend          Next.js 管理后台（独立前端工程）
```

后端约 **350 个 Java 文件 / ~15,200 行**。

---

## 技术栈

### 后端
- **Spring Boot 4.1.0** / **Java 25**（Spring 7 / Tomcat 11 / Jackson 3，jakarta 体系）
- **MyBatis-Flex 1.11.6**（ORM）+ HikariCP
- **Sa-Token 1.45.0**（认证，会话存 Redis）
- **MySQL 8** + **Flyway**（V1 建表、V2 种子、V3 菜单、V4–V7 文件模块）
- **Quartz 2.5.2**（集群 JDBC 存储，11 张 QRTZ_ 表）
- **Caffeine 3.2.0**（本地缓存）、**Enjoy 5.1.3**（邮件 + 代码生成模板）、**POI 5.4.0**（Excel）、**jBCrypt 0.4**（密码）
- 工具：Lombok、Hutool、Guava
- 统一 `Result<T>` 响应 + `GlobalExceptionHandler`

### 前端（`ruan-frontend`）
- **Next.js 16.0.10**（App Router，端口 4000）+ **React 19.2.1** + TypeScript
- Tailwind CSS v4、Radix UI、TanStack Query v5、React Hook Form + Zod、Zustand、Monaco 编辑器、Lucide 图标

---

## 环境要求
- JDK 25
- Maven 3.9+
- Node.js 18+（建议 20+）与 npm / pnpm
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
java -jar ruan-starter/target/ruan-starter-1.0.jar --spring.profiles.active=dev
```
或直接使用仓库提供的脚本 `start-backend.bat`（同样以 dev profile 启动）。

- 默认端口：**8080**
- API 文档（test profile 开启）：`http://localhost:8080/swagger-ui.html`

### 3. 前端
```bash
cd ruan-frontend
npm install      # 或 pnpm install
npm run dev      # 开发服务器，默认端口 4000
```
访问 `http://localhost:4000`。后端 API 地址由 `ruan-frontend/.env.local` 中的 `NEXT_PUBLIC_API_URL` 配置（默认 `http://localhost:8080`）。

> 注：仓库内的 `quick-start-frontend.bat` 仍指向旧目录 `ruan-web` 且写死端口 3006，已过时，请以本 README 命令为准。

### 默认管理员账号
- 登录名：`admin`
- 密码：`admin123`
（来自 `ruan-starter/.../db/migration/V2__seed_data.sql`，BCrypt 加密）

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
4. **测试覆盖**：目前 `src/test` 基线尚不完善，正在补充中（见任务计划）。

---

## 相关文档
- 项目规范：[`PROJECT_SPECIFICATION.md`](./PROJECT_SPECIFICATION.md)
- 前端说明：[`ruan-frontend/README.md`](./ruan-frontend/README.md)
- 数据库迁移：`ruan-starter/src/main/resources/db/migration/`（V1–V7）
