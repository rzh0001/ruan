# ruan-module-pm 技术设计

> 基于 `docs/PRD-AI编程任务管理平台.md` v0.8；与已合并的 PR #9（API Key HMAC 基础设施）、PR #10（用户个人域 `/api/user/apikey` 自管、按表模式范围条件规则）、PR #11（`@Idempotent` 通用防重复提交）对齐。
> 状态：逐项讨论中（已定：①代码组织 ②方言与项目权限落地 ③状态可配置+自由编辑 ④接口字段级 schema ⑤并发 version 规范 ⑥项目级 CRUD 接口；已按阮老师接口 review 清单对齐 PR #9/#10/#11）。
> 命名：模块 `ruan-module-pm`、表前缀 `pm_`、类名前缀 `Pm*`（owner 确认维持）。

## 1. 代码组织（已定）

### 1.1 Maven
- 新增 `ruan-modules/ruan-module-pm/pom.xml`：parent `ruan-modules`，依赖 `ruan-commons`（按需 `ruan-module-system` 复用权限加载），启用父 pom `jacoco-maven-plugin`，`<jacoco.minimum.coverage>0.50</jacoco.minimum.coverage>`（只升不降）；
- `ruan-modules/pom.xml` 加 `<module>ruan-module-pm</module>`；`ruan-starter/pom.xml` 加 `<dependency>`。

### 1.2 包结构（`com.ruanzh.pm`）
```
com.ruanzh.pm
├── config/        PmDataPermissionConfig（按表模式注册 ScopeRule）、ApiKey/OperationLog 接口规范
├── constant/      PmStatus / PmPermissionCodes
├── controller/    PmTaskController / PmProjectController / PmPlanController /
│                  PmMemberController / PmStandardController / PmAttachmentController / PmBadCaseController
├── entity/        11 个实体（继承 BaseEntity；主键 @Id uuidV7 + UuidBinaryTypeHandler）
│   ├── dto/       record DTO（{Entity}CreateDto/UpdateDto/QueryDto + {Action}Req）
│   └── vo/        TaskContextVO / ActivityVO / StandardWithCasesVO 等
├── dao/           11 个 Mapper（继承 BaseMapper<T>）
├── service/
│   ├── impl/      基础 CRUD Service
│   └── biz/       业务 Service（PmTaskBizService / PmProjectBizService / ...）
├── permission/    ProjectPermissionService
└── util/          PmTaskNoAllocator（防重复用 ruan-commons @Idempotent，不自建 PmIdempotencyService）
```

### 1.3 11 张表 × Service 分配
| 表 | 基础 Service | BizService |
|---|---|---|
| pm_project | PmProjectService | PmProjectBizService（创建事务+owner 成员、删项目、系统管理员边界） |
| pm_plan | PmPlanService | — |
| pm_task | PmTaskService | PmTaskBizService（状态编辑、编号、幂等、转派、assignee 权限） |
| pm_task_standard | PmTaskStandardService | PmTaskStandardBizService（验收勾选、标准变更写 edit 活动） |
| pm_task_case | PmTaskCaseService | — |
| pm_task_activity | PmTaskActivityService | PmTaskActivityBizService（只追加、活动生成、metadata） |
| pm_task_attachment | PmTaskAttachmentService | PmTaskAttachmentBizService（引用计数、受控下载） |
| pm_project_member | PmProjectMemberService | PmProjectMemberBizService（角色授予/owner FOR UPDATE 转让） |
| pm_project_member_manage | PmProjectMemberManageService | PmProjectMemberManageBizService（申请/邀请/审批/过期） |
| pm_bad_case | PmBadCaseService | PmBadCaseBizService（经验库检索、checklist 带入） |
| pm_task_state | PmTaskStateService | PmTaskStateBizService（全局模板+项目覆盖状态维护） |

### 1.4 规范
实体继承 BaseEntity（含 deleted/delete_time）；DTO 一律 record + @Valid；Controller 返回 Result<T>；JavaDoc 含 @author ruanzh/@since 1.0；4 空格缩进、无通配符导入。

## 2. 方言与项目权限落地（已定，对齐 PR #10 表模式规则）

### 2.1 ruan-commons 已合并通用扩展点（PR #10，零业务概念）
`ScopeConditionProvider` **只保留** `QueryCondition buildCondition(QueryTable table, LoginAccount account)`；规则通过 `ScopeRule(ScopeTablePattern pattern, ScopeConditionProvider provider, ScopeMode mode, ScopeNullPolicy nullPolicy)` 调用 `RuanDataPermissionDialect.registerScopeCondition(rule)` 按表模式注册：
- `exact` / `prefix`（`user_*` / `pm_*`），`exact` 优先、非重叠 prefix 同表至多命中一条，冲突在 `freezeScopeConditionRules()` 启动 fail-fast；`registerScopeConditionExclude(String)` 精确排除（只抑制 prefix，回落 legacy 链，不是豁免）；
- 模式：`STRICT`（`REPLACE + DENY`，provider 返回 null/异常 → `1=0`，超管/ALL 也不放行，个人域用）、`REPLACE + FALLBACK_GLOBAL`（provider 返回 null 回落 legacy，项目域允许超管例外）、`COMBINE`（legacy AND provider 条件）；
- 逐表判定包含主表 + 全部 JOIN 表（含自连接别名），不顶层 return、fail-closed 一致；单条主键路径（getById/updateById/deleteById）provider 条件必须内联字面量，使用 `ScopeSqlLiterals` 生成 UUID/字符串字面量，禁止带 `?` 的 `QueryColumn.eq`。

### 2.2 ruan-module-pm 注册实现
`PmDataPermissionConfig` 启动时注册 `ScopeRule.replaceFallback("pm_*", new PmProjectScopeProvider())`（或精确枚举 11 张 pm_ 表；prefix `pm_*` 由启动 freeze 检查不与其它模块重叠）。**关键**：在 PR #10 已合并方言下，`FALLBACK_GLOBAL` 的 provider 返回 `null` 对未注册 dept/owner 的 `pm_*` 表会回落 legacy 并注入 `1 = 0`；因此 provider **绝不能用返回 `null` 表示放行**，所有需放行情形必须返回**非空恒真条件** `new RawQueryCondition("1 = 1")` 或显式行级条件：
- `superAdmin || LoginAccount.permissions.contains("pm:project:manage")` → 返回 `new RawQueryCondition("1 = 1")`（非超管管理员同样可见/可改任意项目，但仍按服务层角色/权限码判写与 owner 专属动作）；
- `pm_task_state.project_id IS NULL`（全局模板行）→ 返回 `new RawQueryCondition("1 = 1")`（全局模板字典可读）；项目覆盖行按下面项目维度过滤；
- `pm_project_member` / `pm_project_member_manage` → 返回 `account_id = 当前用户 OR project_id IN (成员项目)`（本人可读/申请邀请 bootstrap；单条主键路径用 `ScopeSqlLiterals.uuidBinary` 内联字面量）；
- 其余 `pm_*` 表 → `project_id IN (SELECT pm_project_member.project_id WHERE account_id=? AND deleted=0) AND project_id IN (SELECT id FROM pm_project WHERE deleted=0)`，`pm_project` 用 `id` 列特例（均用 QueryWrapper + TableDef，禁裸 SQL 字符串）；
- 单条主键路径条件用 `ScopeSqlLiterals` 内联字面量；`sys_role`/`sys_role_permission`/`sys_permission` 已在 `EXEMPT_TABLES`，沿用而非新增豁免。

### 2.3 ProjectPermissionService（动态查项目权限）
- `boolean hasPermission(UUID accountId, UUID projectId, String code)` / `void require(UUID projectId, String code)`；
- 查 `pm_project_member` → `role_id` → `sys_role_permission`（元数据表已 exempt，QueryWrapper + TableDef，禁新增 @Select 撞 NativeSelectGuard 门禁）；
- 缓存 `(accountId, projectId) → Set<String>` Redis 60s，成员角色变更/移出/项目删除/角色权限变更/角色启停/账号停用 afterCommit 清缓存；Redis 故障 fail-closed；
- projectId 解析：路径/参数直接带；否则先按主数据 id 查其 project_id（受项目维度过滤）；`POST /api/pm/upload` 必须带 projectId；
- 错误语义：无成员/项目已删 → 404；是成员但无权限码 → 403。

### 2.4 特殊角色与约束
owner 唯一（project_owner 角色恰好一条），转让事务内 `SELECT ... FOR UPDATE` 锁 pm_project 行；写成员校验 role.scope=project 且 status=1；owner 专属动作校验 role_code=project_owner；状态无流程控制/无 DoD，assignee/创建者限制仅 project_member。

### 2.5 单测
① 普通成员只返回自己参与的项目；② 非成员 0 行；③ pm:project:manage 持有者可查/改任意项目设置，但**不可删项目（仅 owner 可删）**、项目内任务写 403；④ ProjectPermissionService 动态查与缓存失效；⑤ 认证上下文与项目维度不冲突。

## 3. 状态定义与编辑（已定：可配置、无流程控制）

**原则**：当前没有流程控制和流转规则，状态由用户自由编辑；不做状态机、不做迁移校验、不做 DoD 门禁。

- `pm_task_state` 表（纳入模块表清单，共 11 张）：全局模板状态（见下表）+ 项目可覆盖（改名称/颜色/顺序、项目内新增状态）；
- 作用域：全局模板 + 项目可覆盖（Jira 模式）；新建项目复制默认模板；
- `pm_task.status` 仍是 VARCHAR code，编辑时只校验 code 属于该项目生效状态集合；
- 不做 `pm_workflow_transition` 流转表、不做状态迁移校验（允许跳步/回退/改任意状态）、不把 DoD 绑在状态上；
- 改状态走普通字段更新（受项目角色权限控制），写 `operation=edit` 活动（metadata 记 from/to）；提供"项目状态列表"接口。

### 预设状态（全局默认模板，11 个）

只列阶段态，不列通过/未通过等结论态、不单列设计评审：

| code | 名称 | category | 说明 |
|---|---|---|---|
| backlog | 待规划 | todo | 刚进池子、未排期 |
| todo | 待办 | todo | 已排期、可开始 |
| designing | 设计中 | active | 方案/设计阶段（含设计评审） |
| developing | 开发中 | active | 正在开发/修复 |
| reviewing | 评审中 | active | 代码评审中 |
| testing | 测试中 | active | 测试验证中 |
| deploying | 发布中 | active | 等待或正在部署 |
| verifying | 验收中 | active | 交付前验收中 |
| blocked | 阻塞 | active | 被依赖/外部问题卡住 |
| done | 已完成 | done | 正常完成态 |
| closed | 已关闭 | done | 不再处理（无效/重复单等） |

> 结论通过/未通过不设状态，记在评论与活动流；验收标准的 `pending/passed/failed` 属于验收标准自身状态，不受本表影响。

> 颜色/显示名从 `pm_task_state` 读，前端不硬编码；`category` 仅语义分类（todo/active/done），当前不驱动流程规则，供统计与未来扩展。


## 4. 接口字段级 schema（已定）

### 4.1 通用约定（沿用 ruan）
- Controller 入参 Java `record` DTO + `@Valid`，错误文案中文；统一返回 `Result<T>`（`code/message/data/timestamp/traceId`）。
- 分页：`PageUtils.of(pageNum, pageSize)`（默认 1/10，上限 100），返回 MyBatis-Flex `Page<T>`。
- ID：UUID v7 字符串（36 字符），BINARY(16) 存储；时间 `yyyy-MM-dd HH:mm:ss`（与 `JacksonConfig` / `DateTimeFormatterUtil.getDefaultDateTimeFormatter()` 一致，时区 Asia/Shanghai）。
- 对外枚举用字符串 code（除 `priority` 为数值外，`type/status` 等均用字符串 code）；响应 VO 统一带 `id/projectId/created/createdBy/updated/updatedBy/version`，不暴露 `deleted/delete_time`；任务 VO 额外带 `key`（`project.key + "-" + num`）。

### 4.2 任务创建 `POST /api/pm/task`
- 必填：`projectId`、`type`、`title`；
- 可选：`status`（允许指定，须属于该项目生效状态集合，默认 `backlog`）、`description`、`priority`（默认 3）、`assigneeId`、`parentId`、`planId`、`estimate`；
- 初始标准/案例：`standards?: [{ content, cases?: [{ content }] }]`，同事务写入；
- 服务端生成：`id`（UUID v7）、`num`（`pm_project.num_seq` 事务计数器）、`reporterId`（当前账户）、`projectId` 冗余到子表；
- 创建写一条 `operation=system` 活动（记录创建事实，见 4.7）。

### 4.3 任务更新 `PUT /api/pm/task/{id}`
- 允许改：`title/description/type/priority/status/assigneeId/parentId/planId/estimate`；
- 禁止改：`projectId/num/id/reporterId/created/deleted/version`；
- 状态 `status` 可在普通更新中改（须属于该项目生效状态集合）；接口 5/6 保留给 agent 最简回写；
- 必须带 `version`（请求体字段，全局规范，见 §5）。

### 4.4 任务查询 `GET /api/pm/task`
- 筛选项：`projectId`（**非必填**，不传按项目数据权限自动过滤到「我参与的所有项目」）、`status`、`type`、`assigneeId`、`reporterId`、`parentId`、`planId`、`keyword`（模糊 title/description）、`titleKeyword`（仅模糊 title，不匹配 description，供父任务按标题搜索等场景使用）；
- 分页：`pageNum/pageSize`（`PageUtils.of`），排序默认 `updated desc`。
- 列表/写接口返回的任务 VO 附带聚合字段：`standardsTotal`、`standardsPassed`、`assigneeName`、`reporterName`（均为昵称优先，空则真实姓名、登录名）、`statusName`、`statusColor`、`statusCategory`（项目生效状态字典）；聚合失败时降级为空，不影响主查询。任务详情/上下文 VO 的 `assigneeName`、`reporterName` 由 `PmAccountNameResolver` 填充。

### 4.5 详情与上下文分工
| 接口 | 用途 | 返回 |
|---|---|---|
| `GET /api/pm/task/{id}` | 任务本体视图（前端详情/编辑页，轻量） | `task` VO + `standards`（含 `cases`）+ 项目/计划基础信息（名称、key、repo_url） |
| `GET /api/pm/task/{id}/context` | Agent 一次性上下文包（面向 agent 消费） | 上述全部 + `activities`（最近 50 条，含 `session_id/model`）+ `attachments`（含 `attachmentId/fileId/downloadUrl`）+ `badCases` + `checklistBadCases` |
| `GET /api/pm/task/{id}/activities?page=...` | 完整活动历史分页 | `Page<ActivityVO>` |

- 两者底层复用同一装配器，避免字段漂移；`attachments[].downloadUrl` 指向 `GET /api/pm/attachment/{attachmentId}/download`（受控，非 sys_file 直链）。

### 4.6 活动写接口（4/5/6）与任务状态字典
- **4 评论** `POST /api/pm/task/{id}/comments`：`{ note?, attachmentIds?:[<fileId>], sessionId?, model? }`；`note` 或 `attachmentIds` 至少一项非空；取消 `extra`；生成 `operation=comment` 活动。
- **5 改状态** `PUT /api/pm/task/{id}/status`：`{ status, version, note?, sessionId?, model? }`；校验状态属于该项目生效状态集合 + 状态推进权限（`pm:task:edit`，或任务执行人 + `pm:task:verify`）+ `version` 乐观锁。
- **6 评论+状态/标准** `POST /api/pm/task/{id}/comments-with-status`：`{ note?, attachmentIds?, evidence?:[{standardId,fileId}], status?, standards?:[{id,status,version}], version?, sessionId?, model? }`；顶层 `version` 为 `pm_task.version`（改 `status` 时必填），`standards[]` 每项 `version` 为 `pm_task_standard.version`（改标准状态时必填）；同一事务校验/递增两张实体，任一命中 0 行抛 409；`standards` 状态 `pending/passed/failed`，`evidence` 挂 `owner_type=standard`、`attachmentIds` 挂 `owner_type=activity`；无 DoD 门禁；纯追加评论/附件不填 `version`。
- **附件字段**：入参统一 `fileId`（`sys_file.id`），响应 VO 同时给 `attachmentId`、`fileId`、`downloadUrl`。
- **状态字典** `GET /api/pm/project/{projectId}/statuses`：返回该项目生效状态列表 `{code,name,color,category,sortOrder}`（全局模板 + 项目覆盖）；写接口见 §6.4。

### 4.7 活动记录原则（owner 确认）
每一次修改任务及其子数据（创建/普通更新/改状态/勾选标准/转派/附件挂载/删除）都写一条 `pm_task_activity`，`operation=edit|comment|attachment|system`，`metadata` 记 `{field,from,to}`；活动只追加，禁止修改/删除。活动与上下文 VO 的 `actorName` 由 `PmAccountNameResolver` 批量查 `sys_account` 填充（昵称优先，空则真实姓名、登录名）。

### 4.8 任务业务通知接入（item 129）

PM 任务写操作在业务事务内组装 `NotificationPublishCommand`，统一调用通知中心
`NotificationService.publish`，由平台在业务事务 AFTER_COMMIT 后异步幂等落库到 `sys_notification`；
PM 模块不直接写通知表，通知发布/平台投递失败只记 warn，不回滚已提交主业务。

| eventType | 触发入口 | 接收人 | 通知文案 | 幂等键 `eventKey` |
|---|---|---|---|---|
| `pm.task.assign` | 创建任务带执行人；普通更新中 `assigneeId` 变化且新执行人非空 | 写后执行人 + 报告人，去重，排除操作人 | 标题「任务已指派」；摘要含任务标题与指派提示 | `pm-task:assign:<taskId>:<写后version>:<actorId>` |
| `pm.task.comment` | 评论接口；评论+状态/标准接口的评论部分；改状态接口状态未变但写评论备注 | 执行人 + 报告人，去重，排除操作人 | 标题「任务有新评论」；摘要含任务标题与查看提示 | `pm-task:comment:<taskId>:<activityId>:<actorId>` |
| `pm.task.status` | 改状态接口实际改状态；评论+状态/标准接口实际改状态；普通更新中 `status` 变化且未同时转派 | 执行人 + 报告人，去重，排除操作人 | 标题「任务状态已变更」；摘要含任务标题与旧/新状态显示名 | `pm-task:status:<taskId>:<写后version>:<actorId>` |
| `pm.task.edit` | 普通更新实际修改非指派/状态字段；清空执行人按普通编辑处理 | 执行人 + 报告人，去重，排除操作人 | 标题「任务已更新」；摘要含任务标题与实际变更字段中文名 | `pm-task:edit:<taskId>:<写后version>:<actorId>` |

- 普通更新同一请求多字段同时变化只发一条，优先级为 **指派/转派 > 状态变更 > 普通编辑**，避免双发；无字段变化、乐观锁冲突回滚不发通知。
- 评论+状态/标准同一请求同时含评论与状态变更时发两条独立事件，分别使用评论活动 ID 与写后任务版本；仅勾选验收标准/证据不发通知。
- `category=pm`、`channel=in_app`、`targetType=task`、`targetId=taskId`、`targetUrl=/pm/task/{taskId}`；侧栏「收件箱」按 `category=pm` 消费通知，点击通知直达独立详情页 `/pm/task/{taskId}`；旧列表入口 `/pm/task` 重定向到 `/pm/project`。
- `payload` 只存最小非敏感上下文：`taskId`、`projectId`、`event`，状态事件附 `fromStatus/toStatus`，编辑事件附 `changedFields`；不存任务描述、评论正文、会话内容或任何凭据。通知正文对任务标题与摘要按平台上限裁剪（UTF-16 安全，不拆代理对）。
- 同一接收人同一 `eventKey` 由平台唯一键 `uk_noti_idempotency` 幂等去重；API Key 访问 `/api/notification/**` 一律 403，站内通知仅面向 Web 会话审计与铃铛展示，bot 接力由 Orca handoff 唤醒，见 `docs/PM与Orca-bot接力指南.md`。

## 5. 幂等与并发（已定）

### 5.1 防重复提交（基础设施，独立于 PM）
- 通用防重由 `ruan-commons` 的 `@Idempotent` 注解 + AOP 提供（芋道式，服务端自动生成 key=`登录账户 + 方法签名 + 参数摘要`，Redis SETNX TTL 10s，成功保留不删、异常删 key、Redis 故障 fail-closed），web/API Key 统一、客户端零改动；独立任务推进，详见 item 73。

### 5.2 并发防覆盖（全局规范）
- **规范**：除查询/新增外，**其他所有 DB 操作（更新/删除/状态变更/标准勾选/成员角色变更/owner 转让等）都必须带 `version` 防覆盖**；`version` 统一放**请求体字段**（与 `BaseEntity.@Column(version = true)` 一致），必填；
- 冲突由 MyBatis-Flex 乐观锁触发，经 `GlobalExceptionHandler` 统一返回 **409「数据已被其他用户修改，请刷新后重试」**，不另造错误码；**条件更新（UpdateChain 等）命中 0 行不会抛乐观锁异常**，Service 必须显式判 `affected == 0` 后抛 `BusinessException(ErrorCode.CONFLICT, "数据已被其他用户修改，请刷新后重试")`（与已合并 `UserApiKeyServiceImpl` 一致）；
- 查询、新增（INSERT）不带 `version`；纯追加型写（新增评论/活动/附件关联行）不带 `version`，但若同请求还改了实体（如接口 6 带 `status`/`standards`），则必须带被改实体的 `version`；逻辑删也带 `version`。

### 5.3 编号与 owner 转让并发
- **任务编号 `num`**：`pm_project.num_seq INT NOT NULL DEFAULT 0`，创建任务同事务 `UPDATE pm_project SET num_seq = num_seq + 1 WHERE id = ?` 取新值；唯一键 `uk_pm_task_project_num_dt` 兜底，无应用层重试；
- **owner 转让**：事务内 `SELECT ... FOR UPDATE` 锁 `pm_project` 行，旧 owner→admin、新 owner→owner 原子完成；
- **验收用例**：① 两个不同 key/请求并发改同一任务，仅一方成功、另一方 409；② 并发验收仅一方成功、另一方 409；③ 创建任务重试 `num` 不跳号（由防重拦截）；④ owner 转让并发仅一次成功。


## 6. 项目级 CRUD 接口（已定）

通用约定：所有更新/删除请求体必带 `version`（§5.2）；所有写接口标注 `@Idempotent`（§5.1）；不按人/agent 身份分权限，按项目角色与权限码判权（§2.3 / PRD §5.8.2）；项目状态表名 `pm_task_state`。

### 6.1 项目 `pm_project`
| 方法/路径 | 用途 | 权限 |
|---|---|---|
| `POST /api/pm/project` | 创建项目（同事务写 owner 成员 + 复制全局状态模板） | 系统域 `pm:project:create` |
| `GET /api/pm/project` | 我的项目列表（分页，项目维度数据权限自动过滤；VO 聚合 `memberCount`/`taskCount`） | `pm:module:access` |
| `GET /api/pm/project/my-projects` | 我的可见项目最小只读列表（`id/key/name/repoUrl`；不分页、不要求 `projectId`，供 API Key 冷启动） | `pm:module:access`（数据权限自动过滤，不泄露其他项目） |
| `GET /api/pm/project/{id}` | 项目详情（VO 聚合 `memberCount`/`taskCount`） | 项目成员 / superAdmin / `pm:project:manage` |
| `GET /api/pm/project/{projectId}/overview` | 项目概览统计：任务总数/进行中/待验收（`code=verifying`）/已完成/待处理 Bad Case、按状态字典顺序的状态计数、近 7 天完成趋势（`pm_task_activity` 状态变更活动按日聚合） | `pm:module:access` + 项目读权限（数据权限自动过滤） |
| `PUT /api/pm/project/{id}` | 改项目设置（`key/name/description/repo_url` + `version`） | 项目域 `pm:project:update` 或系统域 `pm:project:manage` |
| `DELETE /api/pm/project/{id}` | 逻辑删项目（`version`；子表保留不级联；项目逻辑删后不可见） | **仅 owner**（`role_code=project_owner`，不含 admin / `pm:project:manage`） |

### 6.2 计划 `pm_plan`
| 方法/路径 | 用途 | 权限 |
|---|---|---|
| `GET /api/pm/project/{projectId}/plans` | 计划列表 | 项目成员 |
| `POST /api/pm/project/{projectId}/plans` | 新建计划 | `pm:plan:create` |
| `PUT /api/pm/plan/{id}` | 改计划（带 `version`） | `pm:plan:update` |
| `DELETE /api/pm/plan/{id}` | 逻辑删计划（带 `version`） | `pm:plan:delete` |

### 6.3 成员与申请/邀请
**不提供直接加成员接口**；成员进入统一走申请/邀请流程。

| 方法/路径 | 用途 | 权限 |
|---|---|---|
| `GET /api/pm/project/{projectId}/members` | 成员列表（已有） | 项目成员 |
| `PUT /api/pm/project/{projectId}/members/{memberId}` | 改角色（带 `version`；admin 不可动 owner、任何人都不能给自己升权） | `pm:member:update` |
| `DELETE /api/pm/project/{projectId}/members/{memberId}` | 移出成员（带 `version`） | `pm:member:remove` |
| `PUT /api/pm/project/{projectId}/owner` | 转让 owner（带 `version`，`FOR UPDATE`） | owner 专属 |
| `POST /api/pm/project/{projectId}/join-requests` | 申请加入（固定 `type=apply`、`account_id=当前账户`，同一 account+project 仅一条 pending） | web 非成员可调用；API Key 另须 `key.allowedPermissionCodes` 含 `pm:member:invite` 或 `pm:member:update` |
| `POST /api/pm/project/{projectId}/invites` | 邀请加入（固定 `type=invite`，必填 `target_role_id` 仅 member/admin、不可 owner，必填 `expires_at`） | `pm:member:invite` |
| `GET /api/pm/project/{projectId}/invite-candidates` | 邀请候选人搜索（`keyword` 按昵称/真实姓名/登录名模糊匹配启用账户；排除当前账户、项目现有成员、待处理申请/邀请；最多 20 条；仅返回 `accountId`/`accountName`/`loginName`） | `pm:member:invite` |
| `GET /api/pm/project/{projectId}/join-requests` | 申请/邀请列表（项目成员看全部；非成员仅可见自己的记录） | 项目成员 / 本人 |
| `PUT /api/pm/join-request/{id}/decision` | 审批/同意（`status` + 可选 `targetRoleId`；apply 由 admin/owner 可改 admin，invite 由被邀请人同意仅允许改 `status/handled_by/handled_at`；带 `version`） | 按 type 判权 |

成员与申请/邀请 VO 的 `accountName`、`requestedByName` 由 `PmAccountNameResolver` 批量查 `sys_account` 填充（昵称优先，空则真实姓名、登录名）。`PmAccountNameResolver` 统一以 `id IN (UNHEX(?), ...)` 参数化条件对齐 `sys_account.id` 的 `binary(16)` 列，并在内部查询上下文执行（仅取展示字段，调用方业务权限先行校验）。

前端人员展示统一使用展示名（`accountName`/`assigneeName`/`reporterName`/`actorName`/`requestedByName`），不展示账户 UUID，缺失时显示「未知成员」；任务详情活动流的人员字段变更通过项目成员列表把 `assigneeId`/`reporterId` 解析为姓名；任务表单执行人从项目成员中选择，父任务通过 `GET /api/pm/task` 用 `titleKeyword` 在当前项目内按标题搜索（不匹配描述）并点选候选人（按子任务类型过滤合法父任务类型、排除自身，提交时携带所选任务 ID），不直接输入 UUID；邀请成员通过 `invite-candidates` 按姓名/登录名搜索并点选候选人，提交时携带所选 `accountId`（用户不直接输入 UUID）。

### 6.4 任务状态字典 `pm_task_state`
| 方法/路径 | 用途 | 权限 |
|---|---|---|
| `GET /api/pm/project/{projectId}/statuses` | 生效状态列表（全局模板 + 项目覆盖；同名 code 项目覆盖行替换全局模板，删除项目覆盖行回退全局） | 项目成员 |
| `POST /api/pm/project/{projectId}/statuses` | 项目新增/覆盖状态（同名 code 覆盖全局模板） | `pm:project:update` 或 `pm:project:manage` |
| `PUT /api/pm/task-state/{id}` | 改项目覆盖状态（带 `version`，不可改全局内置态） | `pm:project:update` 或 `pm:project:manage` |
| `DELETE /api/pm/task-state/{id}` | 删项目覆盖状态（带 `version`，**不可删全局内置态**；删后回退全局同名态） | `pm:project:update` 或 `pm:project:manage` |

### 6.5 Bad Case `pm_bad_case`
| 方法/路径 | 用途 | 权限 |
|---|---|---|
| `GET /api/pm/bad-case` | 检索（`projectId/source/category/status`） | 项目成员（含 `status=checklist` 经验库带入）；API Key 须传 `projectId` 且具备 `pm:badcase:read` |
| `POST /api/pm/bad-case` | 记录 bad case（`task_id NOT NULL`、`source` 必填） | `pm:badcase:create` |
| `PUT /api/pm/bad-case/{id}` | 改 bad case（带 `version`） | `pm:badcase:update` |
| `DELETE /api/pm/bad-case/{id}` | 逻辑删（带 `version`） | `pm:badcase:delete` |


### 6.6 接口 → `@RequirePermission` / `@OperationLog` 映射（工程硬约束）
API Key 可达端点必须标注 `@RequirePermission`（系统域准入码，同时构成端点白名单）+ `@OperationLog`，启动 fail-fast；未标注 `@RequirePermission` 的端点 API Key 请求 403。`@RequirePermission` 判系统域码（如 `pm:module:access`），API Key 请求先判 `code ∈ key.allowedPermissionCodes`（超管 `*` 不穿透），再判账号权限；项目域权限码统一在 Service 按 projectId 动态查并同样先判 key 侧上限。下表覆盖 §4.6、§6.1–6.5 的**全部接口**；owner 专属动作（转让 owner、删本项目）除 `role_code=project_owner` 外，API Key 请求还要求 `pm:project:update` 在 `key.allowedPermissionCodes` 内；系统域 `pm:project:manage` 绕过分支同样要求该码在 key 允许集合内。

**读接口细粒度码（API Key）**：项目角色持有对应细粒度读码（`pm:badcase:read`/`pm:task:read`/`pm:member:read`/`pm:attachment:read`/`pm:plan:read`/`pm:task-state:read`/`pm:project:read` 等，均由 `V1__init_full.sql` 终态种子定义），因此这些读码的 GET 端点在 Service 层经 `ProjectPermissionService.requireApiKeyProjectRead(projectId, code)` 统一校验（API Key 须传 `projectId` 且 key 允许对应读码，先判 key 侧上限再判项目角色码；不传 `projectId` → 403）；web 会话维持原有「projectId 可空、按数据权限方言过滤」行为（含 `GET /api/pm/project` 空 `projectId` 正常分页）。`GET /api/pm/project/my-projects` 是 API Key 冷启动专用最小只读列表例外：**不要求 `projectId` 与 `pm:project:read`**，入口 `pm:module:access`，返回范围与 Web 项目列表同口径由数据权限方言自动过滤（仅成员项目；API Key 超管/管理码放行须 key 显式允许 `pm:project:manage`，否则回落成员项目维度）。内部任务写接口的状态合法性校验复用 `effectiveStates`，不额外要求 `pm:task-state:read`。`PmProjectScopeProvider` 的 `1=1` 放行分支对 API Key 请求叠加 `pm:project:manage ∈ key.allowedPermissionCodes`，否则回落成员项目维度。

| 接口 | `@RequirePermission`（系统域码） | 项目域权限码 / 判权 |
|---|---|---|
| `POST /api/pm/project` | `pm:project:create` | 创建者自动 owner |
| `GET /api/pm/project` | `pm:module:access` | 数据权限自动过滤；API Key 另须传 `projectId` 且具备 `pm:project:read` |
| `GET /api/pm/project/my-projects` | `pm:module:access` | 数据权限自动过滤（仅可见项目）；最小只读、不分页、不要求 `projectId`；API Key 与 Web 同口径，不额外要求 `pm:project:read` |
| `GET /api/pm/project/{id}` | `pm:module:access` | 项目成员 / superAdmin / `pm:project:manage`；API Key 另须 `pm:project:read` |
| `PUT /api/pm/project/{id}` | `pm:module:access` | `pm:project:update` 或 `pm:project:manage` |
| `DELETE /api/pm/project/{id}` | `pm:module:access` | 仅 owner（`role_code=project_owner`） |
| `GET /api/pm/project/{projectId}/plans` | `pm:module:access` | 项目成员；API Key 另须 `pm:plan:read` |
| `POST /api/pm/project/{projectId}/plans` | `pm:module:access` | `pm:plan:create` |
| `PUT /api/pm/plan/{id}` | `pm:module:access` | `pm:plan:update` |
| `DELETE /api/pm/plan/{id}` | `pm:module:access` | `pm:plan:delete` |
| `GET /api/pm/project/{projectId}/members` | `pm:module:access` | 项目成员；API Key 另须 `pm:member:read` |
| `PUT /api/pm/project/{projectId}/members/{memberId}` | `pm:module:access` | `pm:member:update` |
| `DELETE /api/pm/project/{projectId}/members/{memberId}` | `pm:module:access` | `pm:member:remove` |
| `PUT /api/pm/project/{projectId}/owner` | `pm:module:access` | owner 专属（`role_code=project_owner`） |
| `POST /api/pm/project/{projectId}/join-requests` | `pm:module:access` | web 非成员可申请；API Key 须 `key.allowedPermissionCodes` 含 `pm:member:invite` 或 `pm:member:update`（否则 HTTP 403，不写申请记录），且项目存在未删、非成员、无 pending |
| `POST /api/pm/project/{projectId}/invites` | `pm:module:access` | `pm:member:invite` |
| `GET /api/pm/project/{projectId}/invite-candidates` | `pm:module:access` | `pm:member:invite`（API Key 须含该码） |
| `GET /api/pm/project/{projectId}/join-requests` | `pm:module:access` | 项目成员 / 本人；API Key 另须 `pm:member:read` |
| `PUT /api/pm/join-request/{id}/decision` | `pm:module:access` | 按 type 判权 |
| `GET /api/pm/project/{projectId}/statuses` | `pm:module:access` | 项目成员；API Key 另须 `pm:task-state:read` |
| `POST /api/pm/project/{projectId}/statuses` | `pm:module:access` | `pm:project:update` 或 `pm:project:manage` |
| `PUT /api/pm/task-state/{id}` | `pm:module:access` | `pm:project:update` 或 `pm:project:manage` |
| `DELETE /api/pm/task-state/{id}` | `pm:module:access` | `pm:project:update` 或 `pm:project:manage` |
| `GET /api/pm/bad-case` | `pm:module:access` | 项目成员；API Key 另须 `pm:badcase:read` + `projectId` |
| `POST /api/pm/bad-case` | `pm:module:access` | `pm:badcase:create` |
| `PUT /api/pm/bad-case/{id}` | `pm:module:access` | `pm:badcase:update` |
| `DELETE /api/pm/bad-case/{id}` | `pm:module:access` | `pm:badcase:delete` |
| `GET /api/pm/task/{id}` | `pm:module:access` | 项目成员；API Key 另须 `pm:task:read` |
| `GET /api/pm/task` | `pm:module:access` | 项目成员（数据权限自动过滤）；API Key 另须 `pm:task:read` + `projectId` |
| `POST /api/pm/task` | `pm:module:access` | `pm:task:create` |
| `PUT /api/pm/task/{id}` | `pm:module:access` | `pm:task:edit` |
| `DELETE /api/pm/task/{id}` | `pm:module:access` | `pm:task:delete` |
| `GET /api/pm/task/{id}/context` | `pm:module:access` | 项目成员；API Key 另须 `pm:task:read` |
| `GET /api/pm/task/{id}/activities` | `pm:module:access` | 项目成员；API Key 另须 `pm:task:read` |
| `POST /api/pm/task/{id}/comments` | `pm:module:access` | `pm:task:comment` |
| `PUT /api/pm/task/{id}/status` | `pm:module:access` | `pm:task:edit`，或任务执行人（`assigneeId=当前账户`）+ `pm:task:verify`；API Key 所选路径所需权限码须同时在 `allowedPermissionCodes` 内；不放开其他字段编辑 |
| `POST /api/pm/task/{id}/comments-with-status` | `pm:module:access` | 评论 → `pm:task:comment`；改状态 → `pm:task:edit` 或任务执行人 + `pm:task:verify`；标准/证据 → `pm:task:verify` |
| `POST /api/pm/upload` | `pm:module:access` | 必带 `projectId`，项目域 `pm:attachment:upload`（Service 入口 `ProjectPermissionService.require(projectId, ATTACHMENT_UPLOAD)`：API Key 先判 `key.allowedPermissionCodes` 含 `pm:attachment:upload` 再判项目角色码，只读 key HTTP 403 且 `sys_file` 0 新增；web 由项目角色码决定；Controller 缺 `projectId` → HTTP 400，缺 `file` multipart part / 非 multipart 请求 → HTTP 400 + `body.code=400`，上传超限 → HTTP 413 + `body.code=413`；Service 内 `projectId=null`/非成员/项目不存在 → HTTP 404 + `body.code=404`；web 项目角色无写码 → HTTP 403 + `body.code=403`） |
| `GET /api/pm/attachment/{attachmentId}/download` | `pm:module:access` | `pm:attachment:read`（仅此端点豁免 sys_file owner-scope） |

> 所有上表接口均标注 `@OperationLog`（写操作必标；读接口按审计约定标注）；`@Idempotent` 标注所有写接口（见 §5.1）；`@RequirePermission` 不替代 `role_code=project_owner` 与项目域动态判权。

## 7. 每个 P0 功能的业务验收口径（已定）

> 口径范围：PRD v0.8 §6 的 5 个 P0 功能 + P0 前置与配套能力（项目维度数据权限、项目与成员管理、附件与 Bad Case），与 §1–§6、§6.6 映射表、`PermissionDomain`、`ProjectPermissionService` 及 `pm_task_state` 生效集合一致。本节只定义「做到什么算完成」的业务判定、权限边界与错误码口径；统一错误码约定见 §7.6。

### 7.1 项目维度数据权限（P0 前置 B5）

- **注册与覆盖**：按 `prefix:pm_*` 表模式注册项目维度范围条件规则（§2.2），覆盖 11 张 `pm_` 表；与其它模块表模式不重叠，冲突在启动阶段 fail-fast。
- **永不返回 null 放行**：provider 返回 `null` 或异常一律视为拒绝（0 行）；需要放行时必须返回非空恒真条件 `1 = 1` 或显式行级条件。
- **普通成员可见性**：7 张普通业务表按 `project_id IN (成员项目) AND project_id IN (未删项目)`；`pm_project` 用 `id` 列特例；`pm_project_member` / `pm_project_member_manage` 允许 `account_id = 当前账户 OR project_id IN (成员项目)`（支持申请/邀请 bootstrap）；`pm_task_state` 全局模板行（`project_id IS NULL`）可读、项目覆盖行按成员项目过滤。
- **非成员 fail-closed**：非成员、被移出成员、项目已逻辑删 → 0 行，项目及其任务/活动/附件均不可见（只读归档属二期）。
- **超管与管理码边界**：`superAdmin` 或持有系统域 `pm:project:manage` 码者数据权限放行，可读任意项目；写边界仍按 §2.4 与 PRD §8.3.3(1) 判定——超管不自动拥有项目内写权限（须显式加入项目取得项目角色），`pm:project:manage` 可读任意项目、改任意项目设置、介入成员管理，但**不可删除项目（仅 owner 可删）**、不可绕过项目角色写项目内任务。
- **认证上下文与内部查询**：认证上下文（账号/密钥校验阶段）早退、不注入项目维度条件，此上下文中 `pm_` 业务表 deny-all、元数据白名单表保持原样；内部身份仅用于存在性探测与权限缓存失效枚举，不向调用方返回他人业务数据。
- **单条主键与 JOIN 别名一致**：按 id 查/改/删的单条路径条件内联字面量、不含占位符，与 QueryWrapper 路径同口径；主表及全部 JOIN 表（含自连接别名）均限定列并逐表受约束，无裸 SQL 拼接。

### 7.2 项目与成员管理（含申请/邀请、owner 唯一与转让）

- **创建项目**：同事务写项目、创建者 owner 成员行、复制全局默认状态模板；创建者自动成为 owner；项目 KEY 全局唯一（重复 → 409）；owner 角色缺失时 fail-closed 不产生残缺项目，全局状态模板为空时告警并继续（V1 已 seed 11 条模板）。
- **改项目设置**：项目域 `pm:project:update` 或系统域 `pm:project:manage`；整体更新 key/name/description/repo_url，带 `version`，条件更新 0 行 → 409；改 KEY 跨项目查重 → 409。
- **删除项目**：**仅 owner**（`role_code=project_owner`），`project_admin`、`pm:project:manage`、superAdmin 均不可删（403）；带 `version` 条件逻辑删，0 行 → 409；子表保留不级联，项目删后其任务/活动/附件对成员不可见；项目成员权限缓存提交后失效。
- **成员进入（无直接加成员接口）**：成员只经「申请 → 审批通过」或「邀请 → 被邀请人同意」写入成员表；同一 `account + project` 仅允许一条 pending（含申请与邀请），重复 → 409。
- **申请与邀请**：申请固定 `type=apply`、`account_id=当前账户`，非成员可对未删项目发起，已是成员 → 409；邀请固定 `type=invite`，须 `pm:member:invite`，不可邀请自己，目标角色须为有效启用的项目角色且不可 owner，到期时间必填且晚于当前（否则 400），已是成员或已有 pending → 409。
- **申请加入的 API Key 写码约束**：`POST /api/pm/project/{projectId}/join-requests` 对 API Key 额外要求 `key.allowedPermissionCodes` 含 `pm:member:invite` 或 `pm:member:update` 任一成员写码（`ProjectPermissionService.requireAnyApiKeyPermission`），不满足 → HTTP 403（`ApiKeyAuthException`）且不写申请记录（申请人尚非目标项目成员，不判目标项目角色码）；web 会话保持「非成员可申请」不变。候选只取 `pm:member:invite`/`pm:member:update` 是有意收窄：`pm:member:approve` 属审批他人申请、`pm:member:remove` 属移除成员，与「发起自己的加入申请」无关，不纳入门槛；API Key 写码校验先于 `requireProjectExists`，无写码时统一 403（不泄露项目是否存在），有写码后再按项目存在/非成员/pending 判 404/409。API Key 处理邀请同意（`PUT /api/pm/join-request/{id}/decision`，`type=invite`）只要求是被邀请人本人，不额外要求 `pm:member:invite/update` 写码（与 web 端被邀请人同意模型一致）。
- **审批/同意按 type 判权**：`apply` 由 `pm:member:approve` 的 owner/admin 处理且不可自审（403）；`invite` 仅被邀请人本人可处理（他人 403），仅允许改状态与处理人/处理时间，传目标角色 → 400；通过后校验授予角色并写成员行、更新记录状态同事务完成，任一 0 行整体 409 回滚；拒绝不写成员、不触发缓存失效。
- **过期懒判定**：pending 记录到期后在本次处理中置 `status=expired` 并独立提交落库，外层返回 400「该申请已过期」；再次处理返回 409「该申请已处理，不可重复审批」。
- **角色变更与移出**：须 `pm:member:update` / `pm:member:remove`；admin 不可动 owner、任何人都不可改自己角色或给自己升权、owner 不可移除（403）；新角色须 `scope=project`、`status=1` 且非 owner（400）；带 `version`，0 行 → 409；成员角色变更/移出后权限缓存 `afterCommit` 失效。
- **owner 唯一与转让**：项目内恰有一条 `project_owner` 成员，owner 只能经转让产生；转让为 owner 专属（非 owner 403，superAdmin/`pm:project:manage` 不例外），新 owner 须为当前项目成员且非自己（400）；事务内 `SELECT ... FOR UPDATE` 锁 `pm_project` 行，旧 owner→admin、新 owner→owner 原子完成且 `pm_project.version` 递增，带 `version`，并发仅一方成功、另一方 409；双方权限缓存 `afterCommit` 失效。

### 7.3 P0 任务 CRUD + 结构化验收标准

- **创建**：必填 `projectId`/`type`/`title`；`status` 可指定但须属于该项目生效状态集合（从 `pm_task_state` 推导），默认 `backlog`；`priority` 默认 3；`num` 由 `pm_project.num_seq` 同事务事务计数器分配，唯一键兜底、无应用层重试；`reporterId` 为当前账户、`projectId` 冗余到子表；初始 `standards` + `cases` 同事务写入；写一条 `operation=system` 活动（创建事实）。
- **更新**：允许改 `title/description/type/priority/status/assigneeId/parentId/planId/estimate`；禁止改 `id/projectId/num/reporterId/created/deleted/version`；状态须属该项目生效集合；带 `version` 条件更新，0 行 → 409；每次实际字段变更写一条 `operation=edit` 活动（metadata 记 `field/from/to`，只追加）。
- **写权限边界**：按项目域码（`pm:task:create/edit/delete/comment/verify`）经 `ProjectPermissionService` 动态判权；默认 `project_member` 编辑/以 `pm:task:edit` 改状态仅限 `assignee=自己 或 reporter=自己`（否则 403），不可转派 `assigneeId` 或调整 `parentId`（403）；admin/owner 及自定义角色按权限码判、无额外限制；`pm:project:manage` 不旁路项目内任务写。状态推进另开放「任务执行人 + `pm:task:verify`」路径（不依赖 `pm:task:edit`，仅限 `assigneeId=当前账户`，不放开字段编辑）。
- **上传写权限边界**：`POST /api/pm/upload`（Controller `@RequirePermission(pm:module:access)` 系统域准入 + `@OperationLog`）在对象存储上传与 `sys_file` 落库之前由 `PmTaskAttachmentBizService.upload` 调用 `ProjectPermissionService.require(projectId, PmPermissionCodes.ATTACHMENT_UPLOAD)`：API Key 要求 `pm:attachment:upload ∈ key.allowedPermissionCodes` 且当前项目角色持有 `pm:attachment:upload`，只读 key 返回 HTTP 403（`ApiKeyAuthException`），`sys_file`/`pm_task_attachment`/`pm_task_activity` 均 0 写入；web 会话由项目角色码决定（无项目写码 403、非成员 404）。内部挂载 `linkFiles` 不重复索要 `pm:attachment:upload`，由调用方入口权限（评论 `pm:task:comment`、验收证据 `pm:task:verify`、上传 `pm:attachment:upload`）约束，避免仅勾评论写码的 API Key 评论附件被误拒。
- **删除**：带 `version` 条件逻辑删（`deleted=1`、`delete_time` 毫秒），0 行 → 409；写 `operation=edit` 活动（`deleted 0→1`）；子任务不级联删、活动流保留。
- **验收标准与证据**：标准状态仅 `pending/passed/failed`；勾选标准与状态修改按动作判权（`pm:task:verify`）并在同一事务校验任务与标准的 `version`，任一 0 行 → 409 且整体回滚（无半写入）；验收证据挂 `owner_type=standard`（案例证据归其所属标准）、评论附件挂 `owner_type=activity`、任务正文图片挂 `owner_type=task`；无 DoD 门禁、允许跳步与回退；纯追加评论/附件不带 `version`，同请求改实体时须带被改实体 `version`。
- **活动流原则**：每次修改任务及其子数据（创建/更新/改状态/勾选标准/转派/附件挂载/删除）都写一条 `pm_task_activity`，`operation=comment|attachment|edit|system`；活动只追加、禁止修改删除；`session_id/model` 原样落库，可追溯到执行会话与模型。

### 7.4 P0 子任务拆解（父子层级；依赖关系二期）

- **父子约束**：父任务与子任务须同项目；父子链不可成环（不可挂到自身或其后代下）；类型组合遵循 PRD 契约 `epic→story→task→subtask`（`bug` 可挂 `task/story`）；层级深度 ≤4（根=1）；违反 → 400。
- **变更复核**：父任务或类型发生变化时须重新校验类型组合、防环与深度。
- **范围边界**：依赖关系属二期，不提供依赖接口与依赖校验；不做「父任务 done 前所有子任务 done」门禁（与 §3 状态自由编辑、无流程控制/无 DoD 一致）；删除父任务不级联、不阻断，子任务保留。

### 7.5 P0 可配置状态（全局模板 + 项目覆盖）+ 成员门控

- **生效集合**：全局模板行（`project_id IS NULL`）+ 项目覆盖行；同名 `code` 的项目覆盖行替换全局行、项目新增 `code` 追加、按 `sortOrder/code` 升序；删除项目覆盖行后回退全局同名态；状态颜色/显示名从 `pm_task_state` 读，前端不硬编码。
- **维护边界**：全局内置态不可改/不可删（400）；新增/覆盖项目状态同 `code` 已存在 → 409；项目覆盖行改/删须 `pm:project:update` 或 `pm:project:manage`，带 `version`，0 行 → 409。
- **状态自由编辑**：任务状态只校验 `code` 属于该项目生效集合，无状态机、无迁移校验、无 DoD 门禁，允许跳步与回退；改状态写 `operation=edit` 活动（status from→to）；结论通过/未通过记在评论与活动流，不设结论态。
- **成员门控**：项目成员是数据权限与项目内读写的基础；非成员/项目已删 → 0 行或 404，是成员但无权限码或触碰角色限制 → 403；`@RequirePermission` 是系统域准入码与 API Key 端点白名单，不替代项目角色与权限码判定。

### 7.6 P0 REST API 读写接口（§6.6 全量 38 端点）

- **端点与注解**：§6.6 映射表全量 38 端点（2a 13 + 2b 12 + 2c 12 + API Key 冷启动 `my-projects` 1）；API Key 可达端点必须标注 `@RequirePermission` + `@OperationLog`，启动 fail-fast；未授予 `pm:module:access` 的 API Key 访问 PM 端点 403；不使用 `@SaCheckPermission`。
- **准入与判权分层**：`@RequirePermission` 判系统域准入码，web 与 API Key 共用同一身份上下文；API Key 请求先判 `code ∈ key.allowedPermissionCodes`；项目域权限码由 `ProjectPermissionService` 按实体所属 `projectId` 动态查（`PermissionDomain` 区分系统域/项目域码），不按人或 agent 身份分权，只按项目角色与权限码判权。
- **防重复提交**：`@Idempotent` 覆盖全部写接口（服务端按登录账户 + 方法签名 + 参数摘要生成 key，Redis SETNX TTL 10s，成功保留不删、异常删 key、客户端零改动）；10s 内同请求重复提交 → HTTP 409 + `body.code=4009`「重复请求，请勿重复提交」；业务异常后同请求可重试；Redis 故障 fail-closed → HTTP 503。
- **并发防覆盖**：除查询/新增/纯追加外，所有更新/删除/状态变更/标准勾选/成员角色变更/owner 转让请求体必带 `version`（放请求体字段）；条件更新命中 0 行必须显式视为冲突 → 409「数据已被其他用户修改，请刷新后重试」，不另造错误码。

| 错误码 | 何时返回 |
|---|---|
| 400 | 参数校验失败（必填缺失、格式/枚举/日期区间非法、状态不属生效集合、全局内置态不可改删、邀请已过期或不可改目标角色、owner 不可转让给自己、父子类型/层级/同项目/防环不合法等语义错误） |
| 403 | 已登录且可见但无项目域权限码或触发角色限制（含默认 member 非 assignee/创建者编辑、不可转派/改父、改自己角色/给自己升权、admin 不可动 owner、非 owner 转让或删项目、非被邀请人处理邀请、自审、API Key 缺少 `pm:module:access` 系统域准入） |
| 404 | 无成员身份、项目不存在或已逻辑删、按 id 操作实体受项目维度数据权限过滤后不可见（含内部存在性探测判定不存在） |
| 409 | `version` 不符或条件更新 0 行（含并发验收仅一方成功、并发 owner 转让失败方）、项目 KEY/状态 code 重复、已有 pending、已是成员、申请已处理不可重复审批 |
| 4009（HTTP 409） | 10s 防重窗口内同账户同方法同参数摘要重复提交（`@Idempotent`）；响应体保留业务码 4009 |
| 503 | Redis 缓存或防重基础设施故障，fail-closed 拒绝写请求与项目权限查询 |

> 未登录/无有效登录上下文 → 401（沿用全局认证口径）；异常文案统一中文，409 固定文案「数据已被其他用户修改，请刷新后重试」。

### 7.7 P0 任务上下文打包

- **轻量详情 vs 一次性上下文包**：`GET /api/pm/task/{id}` 返回 task（含 `key`）+ `standards`（含 `cases`）+ 项目/计划基础信息（名称、key、`repo_url`）；`GET /api/pm/task/{id}/context` 在上述全部之外再带最近 50 条 `activities`（含 `session_id/model`）、`attachments`（含 `attachmentId/fileId/downloadUrl`）、本任务 `badCases` 及同项目 `status=checklist` 的 `checklistBadCases`；两者复用同一装配器，公共字段完全一致。
- **活动历史**：`GET /api/pm/task/{id}/activities` 提供完整活动历史分页（created 倒序，§4.1 分页约定）；`metadata` 按 §8.3.3(7) schema（edit 为字段 diff、attachment 为对象）。
- **受控附件链接**：`attachments[].downloadUrl` 一律指向 `GET /api/pm/attachment/{attachmentId}/download`，不暴露 `sys_file.url` 直链或 public 预览地址。
- **Bad Case 带入**：检索按项目维度过滤，`status=checklist` 等值筛选即经验库带入；所有 VO 不暴露 `deleted/delete_time`，任务 VO 额外带 `key = project.key + "-" + num`。

### 7.8 附件与 Bad Case

- **上传**：`POST /api/pm/upload`（`@RequirePermission(pm:module:access)` + `@OperationLog`，项目域 `pm:attachment:upload`）必带 `projectId` 且当前账户在目标项目角色持有 `pm:attachment:upload`（API Key 还须 `pm:attachment:upload ∈ key.allowedPermissionCodes`，只读 key HTTP 403；web 无项目写码 403；非成员 404），校验在对象存储上传前完成；复用文件模块上传能力（去重/大小/类型校验）并落 `sys_file` 记录，**不创建 `sys_user_file`「我的文件」记录**；可选 `ownerType(task|standard)+ownerId` → 写 `pm_task_attachment` 关联行并写一条 `operation=attachment` 活动；同 owner + file 重复挂载走业务幂等（复用，不重复计数）。
- **引用计数闭环**：PM 附件关联写入是 `sys_file.ref_count` 的唯一 +1 来源，每条关联只 +1；不挂载上传不产生 PM 引用（+0）；逻辑删任务/标准时子表保留、**不 decrement**（证据不丢）；仅在明确删除附件行或彻底清除时对称 `decrement`。
- **受控下载**：仅 `GET /api/pm/attachment/{attachmentId}/download` 豁免 `sys_file` owner-scope（内部身份读文件），鉴权顺序为先按附件受项目数据权限过滤（非成员/不可见 404）→ 再按实体所属 `projectId` 判 `pm:attachment:read`（成员无码 403）→ 读不到文件 404；流式响应带 Content-Type/Content-Disposition/Content-Length。
- **Bad Case**：`task_id NOT NULL`、`source` 必填，`status` 默认 `open`，`actor_type` 按认证方式缺省（web→user / API Key→agent）；改/删按实体所属项目动态判 `pm:badcase:update/delete` 并带 `version`（0 行 → 409）；检索参数 `projectId/source/category/status` 均可空，传 `projectId` 须为可见项目（404）。

### 7.9 已知边界与口径登记（非阻断）

- **上传防重摘要边界**：`@Idempotent` 参数摘要按类型跳过 `MultipartFile`，因此上传接口在 10s 防重窗口内同账户同 `projectId`/owner 参数连续上传不同文件会被判重复请求（4009）；如需精细防重，后续为上传补文件摘要参数。
- **`delete_time` 时钟口径**：PM 表逻辑删取应用时钟毫秒，既有系统表逻辑删取 DB 时钟毫秒；两者均为 13 位毫秒整数且业务唯一键以 `delete_time` 区分 active（0）与历史行，跨来源比较需留意口径差异。
- **API Key 菜单与生命周期**：V1 菜单「API 密钥」仅授权 admin/user 两角色，与现有 RBAC 一致；API Key 生命周期在用户个人域自管，PM 不重复建接口或权限码。
- **管理码不自加成员**：以 §6.3 无直接加成员接口为准，持 `pm:project:manage` 的非成员不自加成员，成员仅经申请审批或邀请同意进入。
- **回读一致性口径**：全局 MyBatis-Flex 一级缓存设为 `STATEMENT`（每次语句后清缓存），保证条件更新后同事务回读返回最新实体与 `version`，不返回旧值。
- **其余边界**：同一 `account + project` 仅一条 pending 由业务层判定保证（无数据库部分唯一索引）；Bad Case 列表暂不分页；申请/邀请到期状态由处理时懒判定置 `expired`，不依赖定时任务；项目逻辑删后只读归档能力属二期。

### 7.10 看板视图分组与拖拽交互（前端）

- **分组切换**：项目看板 `/pm/project/[projectId]/board`（`ProjectBoardView`）工具栏提供「分组：按状态 / 按执行人 / 按计划」切换，复用 `PmSelect`（底层 shadcn Select，禁止原生 `<select>`），默认按状态。
- **按状态**：列由项目生效状态字典（`GET /api/pm/project/{projectId}/statuses`）按 `sortOrder` 生成；保留「折叠完成列」入口与卡片跨列拖拽改状态（`PUT /api/pm/task/{id}/status`，携带 `version` 乐观锁，冲突或失败后重新拉取任务列表）。
- **按执行人**：列由项目成员列表（`GET /api/pm/project/{projectId}/members`）生成，成员列标题取 `accountName`（缺失回退「未知成员」）并配头像，末尾固定追加「未分配」列；任务上存在但未出现在成员列表中的 `assigneeId` 自动补独立执行人列（取任务 `assigneeName`），保证已移出成员的历史任务不丢失。无 `assigneeId` 的任务归入「未分配」。
- **按计划**：列由项目计划列表（`GET /api/pm/project/{projectId}/plans`）生成，末尾固定追加「未归属计划」列；任务上存在但计划列表未覆盖的 `planId` 以「未知计划」补列；无 `planId` 的任务归入「未归属计划」。
- **数据派生边界**：三种分组的列与聚合均从现有成员/计划/状态字典/已加载任务接口数据派生（聚合逻辑在 `boardGrouping.ts`），前端不写死成员或计划名单，不新增或修改后端接口契约。按执行人/按计划分组下卡片额外显示状态标签，便于识别状态。
- **拖拽禁用与提示**：仅「按状态」分组允许拖拽改状态（卡片 `draggable`、列 `dragover/drop` 处理与 `handleDrop` 三层守卫）；非「按状态」分组下工具栏下方常驻可见提示「已禁用拖拽改状态；切换『按状态』分组后可拖拽改状态」，并隐藏「折叠完成列」按钮（单列折叠按钮仍可用，单列折叠状态按分组独立保存，折叠完成列按钮仅在全部 done 状态列已折叠时显示「展开完成列」）。
- **筛选、显示列与加载更多**：执行人/优先级/计划/类型四项筛选先作用于已加载任务再进入各分组，三种分组共用；筛选导致列内无任务时保留空分组并显示「暂无任务」；列集合（成员/计划及兜底列）基于全部已加载任务与成员/计划列表派生，不因筛选而增减。「显示列」菜单列出当前分组的全部列并控制显隐，各分组隐藏配置独立互不影响；全部列隐藏时显示「暂无可见列」。「加载更多」按页累加任务列表后重新在各分组内聚合，三种分组下均可用。
