# AGENTS.md

> 本文件是本项目给 AI Agent 的**唯一规定文档（单一真相源）**。
> 所有行为规则、编码规范、验收要求统一在此维护，不再分散到其他目录。
> 项目特定技术契约（权限码、MyBatis-Flex、数据库初始化）作为参考资料保留在 `docs/`，但它们不得与本文件冲突；如冲突，以本文件为准。
> 最后更新：2026-12-14

---

## 1. 总原则

- 所有回复、文档、提交说明、问题分析、异常与日志解释一律使用**简体中文**。
- 用户明确指令优先，但不得覆盖安全、授权、数据正确性要求。
- 先理解现有代码与规范再改，不凭空重写既有架构；优先复用已有组件、常量、迁移模式。
- 不擅自推送、合并、删除分支、重置历史、修改已发布数据库迁移、操作生产环境。
- 输出必须具体：说明改了什么、为什么、如何验证、遗留什么。
- 规则用词含义：**必须**=违反即缺陷；**应当**=原则上遵守，偏离需说明；**禁止**=任何情况下不得做。

---

## 2. 语言与术语规范

### 2.1 语言
- 对话、技术文档、API 文档、Java 类/方法/字段注释、Git 提交信息、问题诊断一律中文。
- 标点用中文标点；技术术语保留英文，首次出现给中文解释；代码块后补中文说明。
- 代码标识符、配置键、数据库对象、API 路径、框架名、日志级别保持英文。
- 业务异常提示、参数校验消息、验证错误必须用中文。

### 2.2 account 术语规范（按语义区分，禁止批量替换）
- **账户主体**（登录/认证/权限主体）统一用 `account`，不用 `user`：

| 错误 | 正确 |
|---|---|
| username | loginName（数据库 login_name） |
| UserService / userInfo | AccountService / accountInfo（指账户主体时） |
| user_id（指登录账户时） | account_id |

- 前后端与数据库保持一致：Java `loginName/accountId/SysAccount`，TS `loginName/accountId/AccountInfo`，DB `login_name/account_id/sys_account`。
- **例外：用户侧业务对象、框架 API 保留 `user`**，不要批量重命名。例如 `SysUserFile`（"我的文件"）、`userId`/`userPermissions` 在用户侧语义下、HTTP `User-Agent`、`getCurrentUserId()` 等既有命名。
- 新增命名前先判断语义：是"登录账户"用 account，是"用户侧业务归属"或框架术语用 user；拿不准时沿用同类既有代码的命名风格。

---

## 3. 任务执行规范

### 3.1 设计任务
用户说“先出设计稿 / 确认后再改 / 出图片”时：
1. 只生成 HTML + PNG 设计稿，放 `docs/design/`；
2. 展示给用户确认；
3. 未确认前**禁止**修改业务代码。

### 3.2 实现任务
用户明确要求实现，或说“你直接实现 / 继续推进 / 不用问”时：
1. 边界清晰、可逆的事情直接推进，不频繁中断确认；
2. 遇到第 3.4 节高风险动作必须停下询问。

### 3.3 修复任务
按“定位 → 找根因 → 最小化修改 → 补测试/验证 → 报告遗留”顺序执行。禁止只改表象、不做验证。

### 3.4 高风险动作：必须先获得用户确认
- `git push`、合并 PR/分支、force push、删除分支/提交、重置历史；
- 修改已应用或已推送的 Flyway 迁移、操作生产数据库；
- 发送真实邮件/短信/外部通知，修改用户个人配置或密钥；
- 大范围删除文件、引入重大依赖、升级主框架版本。
即使已获授权，也要在报告中说明授权范围。

### 3.5 项目边界
- 只按当前仓库（`/Users/ruanzh/Projects/future/ruan`）的资料与会话行事。
- 禁止把其他项目（如 `fed_learning` 的 DS Bot 小队）的偏好迁移到本项目。

---

## 4. 项目事实基线

| 项 | 事实 |
|---|---|
| 后端 | Maven 多模块，Spring Boot 4.1.0，Java 25，MyBatis-Flex 1.11.6，Sa-Token，Redis，Caffeine，Flyway，JaCoCo |
| 前端 | `ruan-frontend`：Next.js 16 App Router，React 19，TS 5，Tailwind 4，shadcn/ui，Zustand，TanStack Query，React Hook Form + Zod，Axios，Jest |
| 数据库 | MySQL 8 + `utf8mb4`；主键用 UUID v7，存储为 `BINARY(16)`，JSON/前端为字符串；当前迁移至 V14 |
| 默认端口 | 后端 8000，前端 3000；默认账号 `admin/admin123` |
| 可运行 jar | `ruan-starter/target/ruan-starter-1.0-exec.jar` |
| CI | 后端 Java 25 + `mvn -B test`；前端 Node 24 + `npm ci && npm run lint && npm test -- --runInBand && npm run build` |
| 后端模块 | `ruan-commons`、`ruan-modules/{system,file,job,message}`、`ruan-starter` |
| 启动 profile | `dev` 本地；`test` 连外部库且 Redis 故意不可用（验证降级，非故障）；`prod` 全走环境变量 |

- 菜单和权限来自数据库种子；新增页面必须同步迁移/种子与授权，否则“页面存在但不可见”。
- Quartz 自动配置被 `application.yml` 显式排除（Spring Boot 4.1.0 上游 bug 的临时 workaround）；升级后验证能否移除，禁止在业务代码恢复手动 Quartz 配置。

---

## 5. 参考资料（只读，不与本文件冲突）

以下为项目技术契约/历史资料，按任务需要查阅，但规则以本文件为准：

- `docs/permission-system-contract.md`：三段式权限码单一真相源。
- `docs/MyBatis-Flex查询规范.md`：查询细节参考。
- `docs/database/init_uuid_v7.sql`：数据库初始化与字典种子。
- `ruan-starter/src/main/resources/db/migration/`：Flyway 迁移（V1–V14）。
- `ruan-frontend/README.md`：前端说明。
- 三份交付报告（三轮优化 / 夜间修复 / 数据字典统一）：历史经验与验收证据。

---

## 6. 后端开发规范

### 6.1 分层架构（核心）
```
Controller → BizService → Service(基础CRUD) → Mapper
```
- **必须**：所有自定义复杂业务逻辑写在 `BizService`（`{Entity}BizService` / `{Module}BizService`），基础 `Service` 只放基础 CRUD 和简单查询，禁止在基础 Service/实体类中写业务方法。
- 依赖方向：BizService 可依赖基础 Service，禁止反向依赖。
- 事务边界放 Service 层；写后缓存/会话同步须在事务成功后进行，避免提交失败导致状态不一致。

### 6.2 包结构
```
com.ruanzh.{module}
├── entity/ entity/dto/ entity/vo/ controller/
├── service/ service/impl/ service/biz/
└── dao/
```
公共模块：`base/ common/ constant/ orm/ util/ web/{aspect,config,doc,domain,exception,satoken}`。

### 6.3 DTO / VO / 参数校验
- Controller 入参**必须**用 DTO + `@Valid`，**禁止**直接用 Entity；DTO 用 JSR-303 注解校验，错误消息中文。
- DTO **优先** Java `record`（不可变、线程安全）；需要可变/继承/复杂 setter 时才用 class。命名：`{Entity}CreateDto`、`{Entity}UpdateDto`、`{Entity}QueryDto`、`{Action}{Entity}Req`。
- VO：本项目**广泛使用 VO**（如 `SysAccountVO`、各类 `*TreeVO`、`ServerMonitorVO`），用于脱敏、树形/聚合结构、前后端契约隔离。新增 VO 放 `entity/vo/`；简单场景可直接返回 Entity 并对敏感字段加 `@JsonIgnore`。不要一刀切禁用 VO。
- 数据转换：MapStruct 或手动转换处理 Record / Entity / VO 之间映射。

### 6.4 返回值与异常
- Controller **必须**返回 `Result<T>`：`Result.success(data)`、`Result.error(message)`、空数据 `Result.success(Collections.emptyList())`、布尔 `Result.success(true/false)`。禁止依赖全局包装器隐式包装。
- 参数校验异常、业务异常由 `@RestControllerAdvice` 全局处理器转 `Result`，消息中文。
- `@Async` / `EventListener` 内**必须**自行捕获异常并记录完整堆栈（异步线程无全局兜底）。

### 6.5 命名、注解、代码风格
- 类名：实体名词、配置 `*Config`、工具 `*Util`、常量 `*Constants`、异常 `*Exception`、切面 `*Aspect`。方法/变量驼峰，常量全大写下划线，避免单字母变量（循环变量除外）。
- 依赖注入推荐构造器注入；日志用 `@Slf4j`。
- 所有公共类/方法**必须**有 JavaDoc，格式含 `@author ruanzh`、`@since 1.0`；复杂逻辑加中文行内注释。
- 4 空格缩进，左大括号不换行，右大括号独占一行，方法间空一行；禁止通配符导入，导入按字母序，静态导入置后。

### 6.6 MyBatis-Flex 查询
- **优先 Java API**（QueryWrapper / updateChain），类型安全、IDE 友好、重构友好；XML 仅用于复杂联表/存储过程等必要场景。
- 避免 `SELECT *`、N+1、循环内数据库访问；批量操作优先；分页明确字段，深分页用游标。
- 状态/枚举字段用常量，不写魔法数字。

### 6.7 配置规范
- Jackson：`LocalDateTime=yyyy-MM-dd HH:mm:ss`、`LocalDate=yyyy-MM-dd`、`LocalTime=HH:mm:ss`，时区 `Asia/Shanghai`，地区 `Locale.CHINA`，`WRITE_DATES_AS_TIMESTAMPS=false`。
- Web MVC：移除默认 `StringHttpMessageConverter`，避免与全局响应包装冲突。
- Maven：编译版本 3.14.1，source/target Java 25，UTF-8，`-parameters`；必须配置 MyBatis-Flex Processor 与 Lombok 注解处理器。

### 6.8 权限与安全
- Sa-Token 认证，会话存 Redis；敏感接口**必须**加权限校验。
- 权限码三段式 `<模块>:<资源>:<动作>`；`AuthController` 不加权限注解；标准资源 9/10 动作，关联表资源无 export/count。
- 数据权限按角色能级 + 部门上下文实现，禁止散落硬编码部门逻辑。
- 前端 `hasPermission('system:xxx:view')` 守卫页面入口；新增资源须补权限码种子与角色授权。
- 操作审计：账户/角色/字典关键变更接口**必须**埋点；新增同类接口同步接入。
- 已移除 dev 危险端点 `/test-password`、`/fix-password` 等，**禁止恢复**。
- 密码加密存储；空/损坏哈希 `verifyPassword` 返回 false 而非 500。

### 6.9 缓存决策
| 场景 | 载体 |
|---|---|
| 会话/token、权限码、菜单、防重/分布式计数、需跨实例一致或主动失效 | Redis |
| 系统配置、部门树、低频本地读且写后清空 | Caffeine |

- 默认 `@Cacheable` 走 Redis（`@Primary`）；Caffeine 必须显式 `cacheManager="caffeineCacheManager"`。
- Redis 不可用时业务有降级；新缓存需说明 TTL 与失效策略，默认 TTL 10 分钟。
- MinIO 客户端按 endpoint/ak/sk/region 指纹缓存，使用有界 LRU（上限 16），避免无界缓存与跨桶串用。

---

## 7. 前端开发规范

### 7.1 技术与目录
- App Router：页面 `page.tsx`、布局 `layout.tsx`；组件 PascalCase，hooks `use*` camelCase，API 文件 camelCase，常量 UPPER_SNAKE_CASE。
- 共享组件放 `src/components/`，shadcn 组件放 `ui/`；system 业务模块已扁平化为 `*.data.ts` + Page/ListPanel/TreeTable，不再新增五文件结构。
- 接口默认地址由 `.env.example` 管理，**禁止**提交 `.env.local`。
- 类型与后端对齐；UUID v7 前端一律 `string`，禁止当 `number`。

### 7.2 交互与组件
- **禁止** `alert`/`confirm`/`prompt`；确认用 AlertDialog，通知用 sonner Toast，输入用 Dialog + Form，加载用 Loading/Skeleton。
- 组件优先函数组件 + 明确 Props 接口，推荐命名导出（页面组件除外）。
- 页面组件保持薄，业务逻辑下沉到 hooks/components/data 层。
- 详情弹窗：切换 Tab 保持固定高度；禁止白边；圆角使用统一 token；无重复当前部门展示。
- 角色列表“数据权限范围”用字典标签，不硬编码。
- GET 请求禁止随机 `_t`/`_r` 抖动参数；刷新用 React Query `forceRefreshTrigger` 或后端 `no-store`。
- 新增页面必须同步考虑路由、权限码、菜单种子、角色授权。

### 7.3 字典与主题
- 字典码统一引用 `src/lib/dictCodes.ts` 的 `DICT` 常量，禁止裸字符串。
- 通过 `useDictDataMap` / `DictLabel` / `DataTable` 列 `dictCode` 消费字典。
- 字典变更后 `useRefreshDictData()` 刷新全局缓存（staleTime 5min / gcTime 10min）。
- 颜色使用后端 `tagColor`，禁止前端手写状态色表。
- 主题/圆角用统一 token，新增样式优先复用。

### 7.4 质量门禁
- 提交前**必须**：`npm run lint`（0 error/0 warning）、`npx tsc --noEmit`、`npm test -- --runInBand`、`npm run build` 全绿；新增路由须产出。
- Jest + React Testing Library；ESLint 警告按错误处理。

---

## 8. 数据库规范

### 8.1 命名与字段
- 表名下划线命名，系统表 `sys_` 前缀，业务表模块前缀，英文命名。
- 字段下划线命名；主键统一 `id`；外键 `{关联表}_id`；状态字段 `status TINYINT`。
- 每业务表公共字段：`id`、`created`、`created_by`、`updated`、`updated_by`、`version`，按需 `status`。
- 字段注释格式 `COMMENT '字段描述：具体说明'`；状态/枚举字段列出全部取值含义；外键说明关联表与业务含义。

### 8.2 类型与索引
- 短串 `VARCHAR(100)`、中串 `VARCHAR(500)`、长文 `TEXT`、固定编码 `CHAR(n)`；主键/外键 `BIGINT`（本项目主键实际为 `BINARY(16)` 的 UUID v7，外键同理）；状态 `TINYINT`；金额 `DECIMAL(10,2)`；业务时间 `DATETIME`，系统时间 `TIMESTAMP`。
- 必建：主键索引、业务唯一 `uk_{字段}`、高频状态 `idx_status`、外键 `idx_{字段}`；组合索引 `idx_{字段1}_{字段2}`。
- 索引只加在有真实查询支撑的路径；无支撑的索引属写放大，应删除。
- 引擎 InnoDB，字符集 `utf8mb4` / `utf8mb4_unicode_ci`。

### 8.3 迁移与数据
- 所有 DDL 纳入版本控制，增量升级，重要变更给回滚方案；设计评审 → 测试验证 → 部署 → 监控。
- 主键为 UUID v7，DB 存储 `BINARY(16)`、Java 用 `java.util.UUID`、JSON/前端用字符串；parent/id 比较禁止用 `0L`（历史 NPE 根因）。
- Flyway 版本递增，**禁止改写已发布迁移**；版本须连续；修复用新版本迁移。曾出现 V3 checksum mismatch（未发布时可 `flyway repair`）。
- 字典统一：前端标签/颜色从后端字典读取，`tagColor` 是颜色真相源；新增状态字段须同步数据库种子 + 后端常量/VO 注释 + 前端类型 + 契约测试。
- 关键字典：`sys_account_status` 正常 1 / 冻结 -1 / 未激活 0；`account_type` 管理员 1 / 新注册用户 2；超管唯一来源为角色含 admin。

---

## 9. Git 与交付规范

### 9.1 Worktree 强制规则（用户习惯，必须遵守）

- **每次修改都必须从 `master` 新建一个 worktree，禁止直接在主工作区 `/Users/ruanzh/Projects/future/ruan` 的 `master` 分支上改代码。**
- worktree 路径：`/Users/ruanzh/.codex/worktrees/<有意义名称>/ruan`。
- worktree 命名必须有意义，能一眼看出本次改动主题。例如：
  - `dict-unify`：数据字典统一
  - `permission-fix`：权限修复
  - `agent-spec`：Agent 规范整理
  - `night-lint`：夜间 lint 修复
- 禁止无意义命名（如 `test`、`tmp`、`a`、`work`、`temp` 等）。
- 修改在 worktree 内完成并提交；推送/合并仍需用户确认。
- 主工作区只用于查看和统筹，不承载实际改动。

### 9.2 提交与分支

- 提交格式：`<type>(<scope>): 中文描述`；type 含 `feat/fix/docs/style/refactor/test/chore/build/ci/perf/revert`。
- 主分支 `master`，`origin/master` 为远端基线；短生命周期分支/worktree（`night-*`、`dsh-*`、`fe-permission-fix`）用于测试与修复。
- 合并前必须跑第 10 章验收，禁止仅凭“本地能跑”合并。
- 设计稿与验证图片在交付前必须 `git add` 提交或明确删除；禁止提交 `.env.local`、`application-me.yml`、密钥、日志。
- 历史日志 `backend.log`/`frontend.log` 不再新增同类文件，服务日志放 `/tmp`。

---

## 10. 测试与验收规范

### 10.1 后端
- JUnit 5；测试类 `*Test`，测试方法以 `test` 开头。
- JaCoCo 指令覆盖率门禁 20%（目标 >70%），新增模块纳入分母后逐步上调；以最新全量验收输出为准。
- 集成测试 `@SpringBootTest`，独立测试库；test profile Redis 故意不可用（非故障）。

### 10.2 前端
- 见 7.4 四项门禁，全部必须通过。

### 10.3 关键流程与数据
- 真实浏览器验证：登录、导航菜单（含三级）、字典 CRUD、账户 CRUD、权限守卫、监控页、邮件验证码（若配置）。
- Flyway 后检查 schema 版本、关键字典数据；`/api/auth/health` 200、`/login` 200。

### 10.4 验收命令清单
```bash
# 后端
mvn -B -q test

# 前端
cd ruan-frontend
npm run lint
npx tsc --noEmit
npm test -- --runInBand
npm run build

# 服务（按需）
curl -f http://localhost:8000/api/auth/health
curl -f http://localhost:3000/login
```
涉及迁移时额外验证 Flyway 版本与关键数据。

---

## 11. 已知遗留与处理原则

| 遗留项 | 处理原则 |
|---|---|
| VO 转换 N+1、父名称填充不一致 | 后续迭代，新代码禁止复制 |
| `updateProfile` 会话写回在事务 commit 前 | 新类似代码必须事务成功后同步 |
| email/mobile 历史空串致 DB 唯一索引未加 | 保留应用层查重，清理数据后再加 |
| 部分测试偏异常分支 | 补 happy path 与自排除分支 |
| `AccountForm` 残留 6 处 raw dictCode | 后续改 `DICT` 常量 |
| test profile Redis 不可用 | 设计如此，不修 |
| Quartz 自动配置显式排除 | 上游 bug workaround，不恢复 |

---

## 12. 报告格式

每次完成修改后按此格式中文报告：

```md
## 完成内容
- ...

## 根因分析
- ...

## 修改文件
- ...

## 验证结果
- 命令：...
- 结果：...（退出码、测试数量）

## 遗留问题
- ...（无则写“无”）
```

---

## 13. 文档规范

- **只记录结果态**：文档描述系统/规范"现在是什么样"，不写"当初怎么改、为什么这么改"的前情后要、过程叙述、历史沿革。
- **及时更新**：代码或事实变更后，必须同步更新对应文档到最新结果，禁止留下过时内容再用"历史说明/当时状态"横幅打补丁。
- 不写"错误收敛轨迹 xx→xx→0""迁移步骤（针对未修复模块）""待修复清单"等过程性内容；待办放任务跟踪，不放文档。
- 历史交付/复盘材料（如三份 `*.md` 报告）作为既成事实归档保留，但新写或常维护的文档一律结果态。
- 文档以简洁为要：能用表格/清单说清的，不写长段落。

---

## 14. 禁止行为清单

- 不为完成任务绕过权限、测试、迁移规范。
- 不迁移其他项目的经验与偏好到本项目。
- 不删除看不懂的历史逻辑，先确认兼容用途。
- 不只在页面“看起来正常”就结束，必须执行验收命令。
- 不提交个人配置、密钥、`.env.local`、`application-me.yml`。
- 不在未确认设计稿时大改 UI。
- 不修改已发布迁移、不自动 push/merge。
