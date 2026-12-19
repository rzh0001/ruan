# 权限系统三段式权限码契约（单一真相源）

> 用户决策（m00209）：scope = 系统性全量修复；permcode = 改注解统一到三段式 + 补种子。
> 本文件是所有权限码改动的唯一权威来源。任何 Controller 注解、SQL 种子、前端权限消费都必须与此表一致。

## 1. 命名规则

三段式：`{模块}:{资源}:{动作}`

- 模块：`system` / `job` / `file` / `dev` / `dashboard`
- 资源：与 `sys_menu.permission_code` 的资源段对齐，采用驼峰，如 `account` / `role` / `dictData` / `jobInfo` / `fileConfig`
- 动作：`view` / `create` / `update` / `delete` / `export` / `count`，以及扩展动作 `logView`（仅 `job:jobLog:logView`，仅授予 admin 角色）
- 举例：`file:config:view`（文件配置-查看，资源为 `config` 而非 `fileConfig`，故第二段是 `config`）、`system:dictData:export`、`job:jobInfo:count`。种子与注解中的码一律用这种三段式，第二段严格取资源前缀表（见第 2 节）。

**禁止**：任何两段式码（如 `user:export`、`job:count`、`dict_data:export`、`loginLog:export`）一律消除。

## 2. 接口 → 权限码映射

标准 CRUD 模式（适用每个资源 Controller）统一映射：

| 接口 | 方法 | 权限码动作 |
|---|---|---|
| `POST` 根路径 create | 创建 | `:create` |
| `DELETE /{id}` remove | 删除 | `:delete` |
| `DELETE /batch` removeBatch | 批量删除 | `:delete` |
| `PUT` 根路径 update | 更新 | `:update` |
| `GET /page` page | 分页 | `:view` |
| `GET /{id}` getInfo | 详情 | `:view` |
| `GET /list` list | 列表 | `:view` |
| `GET /export` export | 导出 | `:export` |
| `GET /count` count | 统计 | `:count` |

### 2.1 system 标准资源（10 个，含 export/count）

| Controller | 资源前缀 | 已有坏码 → 新码 |
|---|---|---|
| SysAccountController | `system:account` | `user:export`→`system:account:export`, `user:count`→`system:account:count` |
| SysRoleController | `system:role` | `role:export`→`system:role:export`, `role:count`→`system:role:count` |
| SysDeptController | `system:dept` | `dept:export`→`system:dept:export`, `dept:count`→`system:dept:count` |
| SysMenuController | `system:menu` | `menu:export`→`system:menu:export`, `menu:count`→`system:menu:count` |
| SysDictController | `system:dict` | `dict:export`→`system:dict:export`, `dict:count`→`system:dict:count` |
| SysDictDataController | `system:dictData` | `dict_data:export`→`system:dictData:export`, `dict_data:count`→`system:dictData:count` |
| SysConfigController | `system:config` | `config:export`→`system:config:export`, `config:count`→`system:config:count` |
| SysPositionController | `system:position` | `position:export`→`system:position:export`, `position:count`→`system:position:count` |
| SysPermissionController | `system:permission` | `permission:export`→`system:permission:export`, `permission:count`→`system:permission:count` |
| SysLoginLogController | `system:loginLog` | `loginLog:export`→`system:loginLog:export`, `loginLog:count`→`system:loginLog:count` |

**额外接口**：
- SysDeptController `GET /tree` → `system:dept:view`
- SysMenuController `GET /tree`, `GET /debug/all`, `GET /debug/enabled` → `system:menu:view`；**`GET /navigation` 不加注解**（导航基础设施，对所有登录用户开放，否则前端侧边栏全空）
- SysDictDataController `GET /tree`, `/tree/{dictCode}`, `/list/{dictCode}`, `/all/grouped`, `/all/grouped/simple`, `/label/*`, `/value/*`, `/exists/*` → `system:dictData:view`；`POST /cache/refresh` → `system:dictData:update`
- SysAccountController `GET /check-login-name`, `GET /check-email` → `system:account:view`（后台账号表单校验，防止任意低权限用户批量枚举账号/邮箱；注册接口自身在 `AuthServiceImpl.register` 内查重，不走这两个接口）

### 2.2 system 关联表资源（4 个，无 export/count）

| Controller | 资源前缀 | create | delete | update | view |
|---|---|---|---|---|---|
| SysRolePermissionController | `system:rolePermission` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |
| SysRoleMenuController | `system:roleMenu` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |
| SysAccountRoleController | `system:accountRole` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |
| SysDataPermissionController | `system:dataPermission` | POST add | DELETE /{id}, /batch | PUT update | GET 根, /{id}, /page |

### 2.3 AuthController — 不加权限注解

认证入口全部放行。`POST /reset-password` 保留已有 `@SaCheckRole("admin")`。

### 2.4 job 模块（2 个，标准 9 接口）

| Controller | 资源前缀 | 已有坏码 → 新码 |
|---|---|---|
| JobInfoController | `job:jobInfo` | `job:export`→`job:jobInfo:export`, `job:count`→`job:jobInfo:count` |
| JobLogController | `job:jobLog` | `jobLog:export`→`job:jobLog:export`, `jobLog:count`→`job:jobLog:count` |

**扩展动作（V16 新增，不修改 V1–V15 已发布迁移）**：
- `RuntimeLogController` `GET /api/job/runtime-log`、`GET /api/job/runtime-log/files` → `job:jobLog:logView` + `admin` 角色双门禁（运行日志正文仅超管可看；权限码种子见 `V16__seed_runtime_log_permission.sql`，`V18__adjust_job_menus.sql` 清理历史非 admin 授权，不纳入 V5 的 96 码基线）。

### 2.5 file 模块

**FileController**（`/api/file/sys-file`，用户文件操作，资源前缀 `file:my`）：
- GET download/preview/`/\{id\}`/page/share/list/user/page/user/folder/list/config/default → `file:my:view`
- POST upload/upload/batch/share/user/folder → `file:my:create`
- PUT /user/rename、POST /user/move、POST /user/favorite/* → `file:my:update`
- DELETE /\{id\}、DELETE /share/*、DELETE /user/*、POST /user/batch-delete → `file:my:delete`

**FileConfigController**（`/api/file/sys-file-config`，资源前缀 `file:config`）：
- GET page/list/\{\id\} → `file:config:view`
- POST → `file:config:create`；PUT → `file:config:update`；DELETE /\{id\} → `file:config:delete`

**PublicFileController**（`/api/public/file-share`）：不加注解（`/api/public/**` 已整体放行）。

## 3. SQL 种子（sys_permission + sys_role_permission）

- 表：`sys_permission` 的 DDL 在 V1（V1:178-199），`permission_code` 有 UNIQUE 约束，`permission_type` 默认 3；**V1 中没有任何 `sys_permission` INSERT**，不要就地修改 V1（会触发 checksum mismatch）。**96 个权限码种子统一定义在 `V5__permission_code_seed.sql`**。
- V5 以 `INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)` 一次性写入 96 条，id 用 `UUID_TO_BIN(UUID())`，`permission_name` 用中文描述；`permission_code` 的 UNIQUE 约束 + `INSERT IGNORE` 保证种子段可重复执行。
- 授权：超管角色 `018cc251-f400-71d7-834f-5e1cc912b79f` 授予**全部 96 个**权限码；普通用户角色 `018cc251-f401-7c58-8b8d-7f32383c0581` 授予**18 个** `:view` 码（只读）。
- 授权 SQL 的实际幂等写法为 `INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id) SELECT UUID_TO_BIN(UUID()), <role_uuid>, p.id FROM sys_permission p WHERE p.permission_code IN (...)`：依赖 `sys_role_permission` 上 `(role_id, permission_id)` 的唯一键 + `INSERT IGNORE` 避免重复运行冲突，**不是** `WHERE NOT EXISTS` 也不是 `ON DUPLICATE KEY UPDATE`。数量由 V5 的 `permission_code IN (...)` 列表精确锁定（admin 96 / user 18）。
- **不要**引入任何 `dev:` 前缀权限码（V2__remove_dev_module.sql 会清理 dev 菜单/权限）。

完整权限码清单（共 96 个）：
- system:account: {create,update,delete,view,export,count} (6)
- system:role: {create,update,delete,view,export,count} (6)
- system:dept: {create,update,delete,view,export,count} (6)
- system:menu: {create,update,delete,view,export,count} (6)
- system:dict: {create,update,delete,view,export,count} (6)
- system:dictData: {create,update,delete,view,export,count} (6)
- system:config: {create,update,delete,view,export,count} (6)
- system:position: {create,update,delete,view,export,count} (6)
- system:permission: {create,update,delete,view,export,count} (6)
- system:loginLog: {create,update,delete,view,export,count} (6)
- system:rolePermission: {create,update,delete,view} (4)
- system:roleMenu: {create,update,delete,view} (4)
- system:accountRole: {create,update,delete,view} (4)
- system:dataPermission: {create,update,delete,view} (4)
- job:jobInfo: {create,update,delete,view,export,count} (6)
- job:jobLog: {create,update,delete,view,export,count} (6)
- file:my: {create,update,delete,view} (4)
- file:config: {create,update,delete,view} (4)

**扩展码 1 个（V16）**：`job:jobLog:logView`（任务日志-查看运行日志，三段式扩展动作 `logView`，由 V16 种子并仅授予 admin；不改写 V5 的 96 码基线）。当前契约全集为基线 96 + 扩展 1 = 97 个。

- **V18 菜单授权**：`sys_role_menu` 对 `job:jobInfo`、`job:jobLog`、`job:runtimeLog` 分别使用独立固定 UUID v7 授权给超管，避免 `INSERT ... SELECT ... WHERE menu_code IN (...)` 共用主键只生效一条。
- **V19 数据字典**：新增 `job_exec_status`，`0=成功`（绿）/`1=失败`（红）；`job_log.status` 使用该字典，禁止复用语义相反的 `YES_NO`。

注：`:view` 类码在 sys_menu.permission_code 中也存在同名字段的场景——sys_permission 表与 sys_menu 是两个独立表，允许同 code 分别存在；`loadUserPermissions` 取并集去重。但为审计清晰，sys_permission 种子仍完整写入全部 96 个码（含 view）。

## 4. 后端逻辑修复

1. **邮箱放行**：`ruan-commons/.../SaTokenConfiguration.java:51` 改 `excludePathPatterns("/api/auth/loginByEmail")` → `"/api/auth/login-by-email"`。
2. **superAdmin 注入**：`PermissionLoadServiceImpl.buildLoginAccount` 中根据 `roles.contains("admin")` 或 `accountType==1` 设置 `loginAccount.setSuperAdmin(true)`。
3. **superAdmin 鉴权放行**：`SaTokenStpInterface.getPermissionList` 中，若 `isSuperAdmin()` 返回 `List.of("*")`（Sa-Token 通配）或直接放行所有注解；`getRoleList` 同理。需确认 `@SaCheckPermission` 在 `*` 下放行——Sa-Token 默认支持 `*` 通配符。
4. **数据权限 CUSTOM**：接线 `hasDataPermission/getAccessibleDataIds`（SysDataPermissionService/Mapper）到实际数据查询链路，超管与 ALL 数据范围放行。
5. **单条主键操作 byId 越权修复**：`ruan-commons/.../RuanDataPermissionDialect.java` 的两个 `StringBuilder` 变体 `prepareAuth`（`String schema, String tableName, ...` 与 `TableInfo, ...`）原本继承父类空实现，导致 `getById`/`updateById`/`deleteById` 等单条主键操作绕过数据权限（列表查询有部门/本人过滤，按主键访问却无过滤）。现已落地注入：向 whereSql 末尾追加 ` AND \`col\` IN (...)`（部门维度）或 ` AND \`owner\` = 'userId'`（SELF_ONLY），权限值以 SQL 字面量内联（UUID 安全）。同时把 `QueryWrapper` 变体从「仅 SELECT 注入」放宽为「INSERT 外均注入」，覆盖 `updateByQuery`/`deleteByQuery` 同类越权。放行规则与查询链路一致（未登录/超管/ALL/表未注册 → 不注入）；**dataScope 为空、SELF_ONLY 缺 userId、部门档位无可用部门时改为注入失败关闭哨兵**（`...0005` / `...0006`），不再静默放行。回归测试：`ruan-commons/src/test/java/com/ruanzh/orm/RuanDataPermissionDialectTest.java`（11 项：含失败关闭、未注册表拒绝、豁免表放行等断言，全绿）。

## 5. 前端修复

- `src/proxy.ts`：白名单含 `/file`、`/test`；Edge 中间件只做 token **存在性初筛**（读 cookie/header，无验签能力），合法性由后端在每个 `/api` 请求上经 Sa-Token 校验，401 时由 `src/lib/client.ts` 清除本地会话并跳转登录。不存在 httpOnly cookie 实现，当前 cookie 由前端写入（SameSite=Lax，30 天）。
- `src/stores/auth.ts` / `src/lib/auth.ts`：消费 `user.permissions`、`user.roles`，暴露 `hasPermission(code)` / `hasRole(code)`；会话唯一源为 zustand persist 的 `auth-storage`，不再写 `localStorage['user']`；登出同步清本地并异步调用 `POST /api/auth/logout`；切部门有请求序号保护，过期响应丢弃。
- 侧边栏/路由：用后端返回的 `menus` + 权限码过滤；按钮级：create/update/delete/export 按 `:xxx` 码控制显示。
- token 存储：token 同时存 `localStorage['token']`（API 客户端读取）与前端写入的 cookie（中间件读取）；用户数据只存 `auth-storage`，跨窗口同步监听其 storage 事件并抑制回写自激。

## 6. 数据权限分层契约（角色能级 + 部门上下文）

> 方案 B 决策：数据权限与功能权限分层，**切部门只改变数据可见范围，不改变功能权限**。

- **功能权限（全局、登录时确定）**：`user.permissions` / `user.roles` / `user.menus` 在登录时由 `PermissionLoadServiceImpl` 加载，来源为角色与菜单，**与会话当前部门无关**。会话级切换部门时不重算，前端菜单/按钮权限码保持不变。
- **数据权限（会话级、切部门重算）**：`sys_account_dept` 支持一个账户多部门；登录时解析默认部门（优先主部门 `is_primary=1`），会话只选中一个部门。`dataScope` / `effectiveDataScope` / `managedDeptIds` / `currentDeptId` 由 `DataScopeMergeService.applyDeptScope` 以选中部门为锚点重算，方言层逐请求从 Sa-Token 会话读取，不缓存。
- **合并规则**（`mergeEffectiveScope`）：超管或任一方为 `ALL(1)` → `ALL`；双方均空 → `SELF_ONLY(4)`（失败关闭，绝不把「未配置」当成全量放行）；其余取 `Math.max(roleScope, deptScope)`——角色能级是「最宽上限」，部门只能在角色允许范围内继续收紧，不能放宽到角色能级之外；`SELF_ONLY(4)` 优先于 `CUSTOM(5)`，避免数字比较把本人范围放大成自定义授权集合。例：角色 `DEPT_AND_CHILD(2)` + 部门 `DEPT_ONLY(3)` → `DEPT_ONLY(3)`。
- **CUSTOM(5)**：最终档位为 CUSTOM 时加载 `sys_data_permission` 的部门级授权，并与当前会话部门（含后代）**取交集**；无授权或无交集时注入失败关闭哨兵，查询为空。
- **存量兼容**：`sys_account.dept_id / position_id / data_scope` 三列保留作为回退来源。迁移脚本 V4 只回填显式配置过的 2~5 档，`1(ALL)/NULL` 落成 NULL 走继承，避免默认值放大权限。
- **Flyway 契约**：已发布迁移 V1 不得就地修改（会触发 checksum 校验失败）；权限码种子统一放在新增迁移 `V5__permission_code_seed.sql`（新增 96 条权限码种子 + admin 全量授权 + user 的 18 个 view 授权；V1 中并无 sys_permission INSERT），V4 只负责方案 B 结构变更与数据回填。V4 现作为**新库基线**保持内容不变。迁移顺序为 V1 → V2 → V3 → V4 → V5 → V6 → V7。对已应用过**草稿 V4** 的环境：须先 `flyway repair` 刷新 V4 的 checksum，否则 Flyway 会在 V4 处 checksum mismatch 而根本跑不下去；但 `flyway repair` **只刷新校验和，不会让已经 success 的草稿 V5 / V6 重跑**（草稿 V5 若少码会永久缺权限码，草稿 V6 的加固逻辑也不会再执行）。因此"repair 后再执行 V6"对已 success 的迁移无效：要么删除 `flyway_schema_history` 中 V5/V6 的成功记录让 Flyway 重新执行，要么（**推荐**）直接靠 `V7__permission_reconcile.sql` 幂等收敛——V7 在 SQL 中写死 96 码，补齐 sys_permission 种子 + admin/user 授权，并重复 V6 的幂等加固，在已应用最终 V5/V6 的库上为 no-op。V6 为幂等加固：用 information_schema + 动态 SQL 把 `sys_account_dept.data_scope` 中非 2~5（含旧 DEFAULT 1 复制来的 ALL）与 NULL 收紧为 NULL，补齐 idx_ad_account / idx_ad_dept / idx_position_dept 与 V3 三索引，缺列时补 `sys_position.dept_id/data_scope`。
- **前端切换契约**：`POST /api/auth/switch-dept` 返回刷新后的 `LoginAccount`；前端写回 store（唯一源 `auth-storage`）后按 queryKey 失效业务数据缓存（保留 `navigation-menu` / `sysDict` / `sysDictData` / `dictData` / `sysMenu` 等静态数据），避免 TanStack Query staleTime 导致看到旧部门数据；连续切换只接受最后一次响应，登出后到达的响应直接丢弃。

## 7. 验收标准

- 全项目 0 个两段式 `@SaCheckPermission` 码。
- 所有 96 个权限码在 sys_permission 表有种子、有超管授权。
- 邮箱登录可匿名访问；超管可访问所有接口。
- `mvn test` 与前端 `npm run build` 通过。
