# Bad Case 经验库机制

> 记录任务执行中的 bad case，把返工和遗漏转化为检查项、规范和自动化门禁。

## 1. 记录范围

以下情况必须记录：

- Bug 未复现就开始修复；
- 修复后未覆盖真实场景；
- 新功能遗漏权限、菜单、字典、数据迁移或文档同步；
- Review 才发现需求理解错误；
- 验收时才发现标准不清；
- 测试只覆盖 happy path，遗漏异常输入、并发场景、边界问题；
- 后端擅自新增降级/兼容代码；
- 同类问题反复出现。

## 2. 记录格式

```text
编号：
任务类型：
发生阶段：
问题现象：
触发条件：
漏掉的门禁：
造成的影响：
根因分类：
正确处理方式：
沉淀结论：
是否更新规范：
是否新增检查项：
是否新增测试用例：
关联任务：
```

## 3. 根因分类

```text
任务分类错误
复现不足
必要性评估不足
关联性评估不足
影响范围评估不足
验收标准不清
Review 遗漏
测试覆盖不足
文档同步遗漏
擅自降级/兼容
规范缺失
```

## 4. 回流路径

```text
记录 bad case
→ 归因到流程缺口
→ 形成检查项
→ 加入前置分析或 Review / 测试清单
→ 高频问题升级为规范
→ 可自动化问题升级为自动化门禁
```

## 5. 处理原则

- 一次错误形成一条经验。
- 重复错误形成检查项。
- 高频错误更新规范。
- 可规则化错误转成自动化门禁。
- bad case 未记录，任务不得关闭。

## 6. 已记录案例

### BC-001 CI 前端 lint 连续失败，本地 lint 却通过（2026-12-16）

```text
编号：BC-001
任务类型：修复
发生阶段：验收（GitHub 失败邮件通知）
问题现象：master 连续 6 次提交的 GitHub Actions test 工作流失败，前端 Lint 步骤退出码 1（4 error + 4 warning）；本地直接执行 npm run lint 却为 0 问题。
触发条件：本地 node_modules 由 pnpm 安装，顶层残留 extraneous 的 eslint-plugin-react-hooks@7.0.1，实际经 eslint-config-next 解析到 7.1.1，与 CI 的 npm ci（package-lock.json 中为 7.0.1）不一致；两个树表组件的 effect 把 useMemo 派生的 allParentIds 同步进 expandedKeys，触发 react-hooks/set-state-in-effect；另有 4 处针对该规则的 eslint-disable 在 CI 环境下为 unused。
漏掉的门禁：提交前虽按要求跑了 lint，但跑在被 pnpm 污染的本地依赖上，未在与 CI 一致的干净依赖（npm ci）环境下复现。
造成的影响：master 连续 6 次提交 CI 红灯，每次提交均收到 GitHub 失败邮件。
根因分类：复现不足（本地环境与 CI 依赖不一致）；规范缺失（提交前验证未强制干净依赖环境）。
正确处理方式：从 master 新建 worktree；npm ci 干净安装后复现 lint 失败；用 gh 拉取 CI 失败日志定位到具体规则与行号；两个树表用派生状态（userExpandedKeys 为 null 时跟随 allParentIds）消除"数据加载后 setExpandedKeys"的初始化 effect，用 ref 命令式句柄（expandAll/collapseAll）替代信号 prop 与 seq 去重，从根上移除 set-state-in-effect 违规、无需 eslint-disable；删除其余 4 处失效 disable；再跑 lint、tsc、test、build 四项全绿后才提交。
沉淀结论：本地 node_modules 由 pnpm 安装时，npm run lint 的结果不能作为提交门禁依据；前端提交前必须在 npm ci 干净依赖环境下执行验证。
是否更新规范：否（首次发生，先记录并按检查项回流）
是否新增检查项：是——前端提交前验证须在与 CI 一致的干净依赖环境（npm ci）下执行
是否新增测试用例：否（lint 规则问题，非业务功能缺陷）
关联任务：fix(frontend) 修复 CI 前端 lint 失败（2026-12-16）
```

### BC-002 定时任务实现开工前未完整加载规范，导致迁移归位、字典与验收返工（2026-12-17）

```text
编号：BC-002
任务类型：新功能 + 补救
发生阶段：开工前与 Review / 验收
问题现象：定时任务前端、后端、测试实现完成后，owner 指出开工前未完整读取 AGENTS.md 与前后端/数据库规范；产出存在迁移未纳入 Flyway、列表页硬编码状态标签、V15 菜单授权不完整、悬停验收缺失等规范缺口。
触发条件：任务进入后未完整读取 /Users/ruanzh/Projects/future/ruan/AGENTS.md、ruan-frontend/AGENTS.md、docs/前端开发规范.md「列表页 UI 约定」、docs/后端开发规范.md、docs/数据库设计规范.md，直接进入实现。
漏掉的门禁：开工前置规范读取；新功能必要性与影响范围评估；Redis/MySQL 可用时的真实浏览器两态验收；Review  checklist；交付前 bad case 记录。
造成的影响：需要单独补救轮次，迁移归位与授权补齐、状态展示改用 DICT、修复 auto 模式超过 10 行时底部分页遮挡最后一行、补写五段式交付报告并重跑全部门禁。
根因分类：流程跳步（规范读取与 Review 门禁缺失）；影响范围评估不足；验收标准不清。
正确处理方式：开工前完整读取两份 AGENTS.md 与三类技术规范；按新功能流程先评估必要性、关联性、影响范围和验收标准；列表页严格复用共享组件和 DICT；迁移直接放入 Flyway migration 目录并验证版本连续；提交前执行四组前端门禁、mvn -B test、git diff --check 与真实浏览器两态验收；按模板记录 bad case。
沉淀结论：规范读取是任务执行的硬门禁，不得在完成后用 Review 替代；涉及菜单/权限的新功能必须同时验证菜单种子、角色菜单授权、权限码与角色权限授权；列表页浏览器验收必须同时覆盖 2 行与超过 10 行、排序三态、空态和布局遮挡。
是否更新规范：否（现有规范已覆盖，问题在执行未遵循）
是否新增检查项：是——开工前置规范读取清单与新增资源四项授权自查纳入任务进入检查表
是否新增测试用例：否（补入既有契约、API 与浏览器验收）
关联任务：补救定时任务实现的规范符合性（2026-12-17）
```

### BC-003 启动初始化未校验存量 cron 导致后端启动中止（2026-12-17）

```text
编号：BC-003
任务类型：修复
发生阶段：真实启动验收
问题现象：dev profile 启动时，JobInfoServiceImpl.init() 遍历 job_info 全量任务直接调用 ScheduleUtils.createScheduleJob，历史脏 cron 触发 org.quartz.CronExpression 解析异常，异常冒泡导致 Spring Boot 应用无法完成启动。
触发条件：数据库存在 6 条非法 cron（日和周同时为 *、分钟越界、缺起始值、Step 中含全角问号）；创建/更新接口虽已有 CronExpressionValidator 校验，但启动初始化未做存量容错。
漏掉的门禁：真实 dev profile 启动验收；启动路径异常输入覆盖；存量数据兼容性检查。
造成的影响：本地后端启动失败，定时任务运行日志查看接口无法验证；一条脏数据即可阻断整个应用启动。
根因分类：测试覆盖不足（只校验创建/更新入口，遗漏启动初始化）；影响范围评估不足（未考虑历史脏数据）。
正确处理方式：在 init() 只读校验 cron，非法任务记录 WARN（含 id/name/cron）并跳过调度，合法任务照常调度；不改库、不改迁移、不改 @DependsOn 与事务行为；补单测覆盖非法任务不抛异常、合法任务仍被调度、非法任务被跳过且日志含完整上下文；用真实 dev 环境启动并调用健康检查、登录与运行日志查看器接口验证。
沉淀结论：任何读取存量数据并触发外部系统初始化的路径，都必须按单条记录隔离异常；接口入口校验不能替代启动/批处理等旁路入口的容错。
是否更新规范：否（现有规范已要求异常输入验证与真实验收，问题在执行遗漏）
是否新增检查项：是——启动初始化路径必须覆盖非法存量数据的隔离与告警
是否新增测试用例：是——JobInfoServiceImplTest 新增 init_skipsInvalidCronJobsAndSchedulesValidJobs
关联任务：修复脏 cron 导致后端启动失败（2026-12-17）
```

### BC-004 只读 API Key 通过 PM 上传与申请加入写入数据（2026-12-26）

```text
编号：BC-004
任务类型：修复
发生阶段：正式环境权限实测与回归验收
问题现象：仅含 pm:module:access 与 7 个细粒度读码的只读 API Key 调用 POST /api/pm/upload 返回 200 并写入 sys_file（带 ownerType/ownerId 时还写 pm_task_attachment 与 pm_task_activity）；调用 POST /api/pm/project/{projectId}/join-requests 也无 key 侧写码校验（对非成员项目可写申请记录）。
触发条件：附件上传 BizService 入口只校验项目成员身份（permissionsOf != null）未调 ProjectPermissionService.require 校验 pm:attachment:upload；申请加入对 API Key 没有成员角色可查，但缺少 key.allowedPermissionCodes 写码约束。
漏掉的门禁：API Key 方案 E 收口时只覆盖了 @RequirePermission 系统域准入与 GET 细粒度读码，遗漏「非成员/跨角色写端点」与「Service 内只校验成员未校验写码」两类写入口审计；契约测试只覆盖 GET 读权限未覆盖上传与申请加入写权限。
造成的影响：只读凭证可绕过授权写入文件表与 PM 关联/活动表，破坏最小权限与只读承诺。
根因分类：影响范围评估不足；测试覆盖不足
正确处理方式：上传在对象存储 I/O 与落库前统一调 ProjectPermissionService.require(projectId, pm:attachment:upload)（API Key 先判 key 侧再判项目角色码）；申请加入对 API Key 用 requireAnyApiKeyPermission(pm:member:invite, pm:member:update) 判 key 侧成员写码（非成员无项目角色，web 行为不变）；内部 linkFiles 保持由调用方入口写码约束；补 HTTP 契约测试与隔离环境真后端 HMAC 实测，验证只读 key 403 且表 0 新增。
沉淀结论：所有写端点验收必须同时验证「只含准入码+读码的 key 返回 HTTP 403 且目标表 0 新增」与「含对应写码的 key 正常写入」；对非成员可调用的写接口，API Key 侧必须显式指定 key 写码集合，不能默认复用项目角色码。
是否更新规范：是（docs/PM技术设计.md §6.3/§6.6/§7.2/§7.3/§7.8 结果态口径）
是否新增检查项：是——新增/改造写端点时自查非成员可调用分支与只读 key 零写入断言
是否新增测试用例：是——PmApiKeyWritePermissionContractTest、PmTaskAttachmentBizServiceTest、ApiKeyServiceLayerGuardContractTest
关联任务：item 107 修复只读 API Key 上传与申请加入写入缺口（2026-12-26）
```

### BC-005 参数异常未纳入全局异常处理器导致 500 与 ERROR 全栈（2026-12-28）

```text
编号：BC-005
任务类型：修复
发生阶段：正式环境 PM 实测（#116/#117/#122）
问题现象：POST /api/pm/upload 缺 multipart file 参数、非法 UUID 路径参数均返回 HTTP 500 并打印 ERROR 全栈。
触发条件：调用方省略 file part 或传入非 UUID 路径参数，抛 MissingServletRequestPartException / MultipartException / MethodArgumentTypeMismatchException，全局异常处理器未覆盖，落入 Exception 兜底。
漏掉的门禁：异常输入契约测试；参数类异常与 500 兜底分离；日志级别检查。
造成的影响：客户端参数错误被记为服务端故障，产生 ERROR 全栈噪音并阻断实测。
根因分类：测试覆盖不足；规范缺失（参数异常覆盖清单未列 multipart part 与类型转换）
正确处理方式：GlobalExceptionHandler 新增 MissingServletRequestPartException / MultipartException / MethodArgumentTypeMismatchException 处理器（MaxUploadSizeExceededException 单独 413），统一 400 + Result{code:400}、只回显参数名不回显非法原值、仅 warn + debug 日志；补 Controller + GlobalExceptionHandler 的 MockMvc 契约测试与日志级别断言。
沉淀结论：新增接收 multipart 或路径 UUID 的端点时，必须覆盖「缺 part / 非 multipart / 非法 UUID」三类请求，断言 HTTP 400 + body.code=400 且无 ERROR 全栈。
是否更新规范：是（docs/PM技术设计.md §6.6 上传行错误语义）
是否新增检查项：是——参数异常契约测试须含三类异常输入与无 ERROR 日志断言
是否新增测试用例：是——PmParameterErrorContractTest、GlobalExceptionHandlerTest
关联任务：item 111 修复正式环境 PM 三类阻断（2026-12-28）
```

### BC-006 业务异常 HTTP 200 与 JSR-303 HTTP 400 契约不一致（2026-12-28）

```text
编号：BC-006
任务类型：修复
发生阶段：正式环境 PM 实测（#115/#118）
问题现象：BusinessException 返回 HTTP 200 + body.code=400/404/409，而 JSR-303 参数校验失败返回 HTTP 400，导致 HTTP 层状态码语义分裂。
触发条件：业务异常经 GlobalExceptionHandler 固定 ResponseEntity.ok(body)（仅 503 特判），前端按 body.code 解析但网关/监控/第三方 bot 按 HTTP 状态判定。
漏掉的门禁：HTTP 状态码契约测试；前后端异常契约一致性评审。
造成的影响：调用方和基础设施无法依据 HTTP 状态识别业务失败，与既有 400 契约冲突。
根因分类：规范缺失；影响范围评估不足
正确处理方式：GlobalExceptionHandler.handleBusinessException 将业务码映射为真实 HTTP 状态（标准 4xx/5xx 直映，历史 1001/1002/1003/1004/1005/1006/2001/2002/2003/4009 按语义映射），响应体保留原 Result.code；前端 apiClient 同时兼容真实 HTTP 4xx/5xx + JSON 与历史 HTTP 200 + body.code≠200；同步契约文档与既有测试断言，补映射与前端解析测试。
沉淀结论：业务异常统一返回真实 HTTP 状态码且保留业务码 body.code；前端错误解析必须同时兼容两种响应形态，避免既有 200+body.code 调用方被中断。
是否更新规范：是（docs/permission-system-contract.md §2.6、docs/PM技术设计.md §7.6、docs/通知中心平台能力.md）
是否新增检查项：是——新增业务异常须断言 HTTP 状态与 body.code 双契约
是否新增测试用例：是——GlobalExceptionHandlerTest、IdempotentErrorContractTest、NotificationContractTest、PmApiKey*PermissionContractTest、client.backendUnavailable.test.ts
关联任务：item 111 修复正式环境 PM 三类阻断（2026-12-28）
```

### BC-007 API Key 状态流转权限与冷启动项目发现缺口（2026-12-28）

```text
编号：BC-007
任务类型：修复
发生阶段：正式环境 PM 实测（#112/#120/#123）
问题现象：bot_tester 的 9 码 API Key 含 task:comment/task:verify 但无 task:edit，无法推进自己被分派任务状态；API Key 列项目必须外部预置 projectId，否则一律 403，冷启动需人工查库配置。
触发条件：状态推进仅校验 pm:task:edit；GET /api/pm/project 对 API Key 强制要求 projectId + pm:project:read，且无最小只读的「我的可见项目」入口。
漏掉的门禁：API Key 冷启动路径设计；执行 bot 权限模型与角色矩阵对齐；最小只读端点审计。
造成的影响：测试/执行 bot 需额外授予高权限 task:edit 才能推进状态，存在越权改他人任务字段风险；新 bot 无法自助发现可见项目。
根因分类：影响范围评估不足；权限模型设计缺口
正确处理方式：状态推进开放「任务执行人（assignee_id=当前账户）+ pm:task:verify」路径并强制 key.allowedPermissionCodes 上限，不放开 PUT /api/pm/task/{id} 字段编辑；新增 GET /api/pm/project/my-projects（pm:module:access + @OperationLog）返回 id/key/name/repoUrl 最小只读列表（RUAN-2 后已移除 baseBranch 字段），数据范围由 PmProjectScopeProvider 与 Web 同口径过滤，不要求 projectId 或 pm:project:read；补 HTTP 契约与 Service 单测。
沉淀结论：面向 bot 的写权限须按动作拆分（状态流转与字段编辑分离），且必须校验执行人归属与 key 侧允许码；面向 API Key 的冷启动必须提供零外部配置的最小只读项目发现入口，与 Web 数据权限同口径。
是否更新规范：是（docs/permission-system-contract.md §2.8、docs/PM技术设计.md §4.6/§6.6/§7.2/§7.6、docs/API-Key认证-系统基建.md）
是否新增检查项：是——API Key 契约测试须覆盖「执行 bot 仅凭 verify 推进自己状态、越权改字段 403」与「无 projectId 冷启动列表仅返回可见项目」
是否新增测试用例：是——PmTaskStatusPermissionContractTest、PmApiKeyReadPermissionContractTest、PmTaskBizServiceTest、PmProjectBizServiceTest
关联任务：item 111 修复正式环境 PM 三类阻断（2026-12-28）
```
