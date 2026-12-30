# scripts/

## verify-logic-delete-mysql.sh

逻辑删除（双字段 `deleted` + `delete_time`）真实 MySQL 迁移验证脚本，可重复执行。

- 用 Docker 起一个**临时** `mysql:8.0` 容器（默认端口 3307、独立库 `ruan_verify_dl`、随机容器名），
  先执行 `V1__init_full.sql` 全量初始化，再按 `ls V*.sql | sort -V` 顺序执行 `V2__bot_init.sql`；
  脚本结束（含失败）由 `trap` 删除容器，不碰现有容器与 dev 库（dev 在 3306）。
- 覆盖：V1+V2+V3 执行无 ERROR；`deleted`/`delete_time` 列各 38（V1 终态 39 张业务/系统表除 `sys_file_upload_log` 外 38 张，11 张 QRTZ 表不计）、`is_del` 0、`*_dt` 唯一索引 20 + `sys_notification.uk_noti_idempotency`（共 21 个以 `delete_time` 结尾的唯一键，`sys_api_key` 唯一键仅 `key` 单列）、
  旧唯一索引已删、4 张 FK 关联表 CASCADE 保留、4 张日志表有 `deleted`；毫秒表达式返回 13 位整数；
  `sys_account.login_name` 重复 active 报 1062 → 双字段逻辑删 → 重插同名成功 → 再删再插成功；
  `deleted=1` 但 `delete_time=0` 仍阻塞同名重建（反证必须同写时间戳）；
  复合唯一键 `sys_dict_data`、`sys_account_role` 同样验证；P2 逻辑删后按 `user_id`/`file_id`/主键
  （`deleted=0`）均查不到；V2 幂等重跑（固定 UUID + `INSERT IGNORE`，重跑前后账户/API Key/项目/任务/通知/应用/菜单数量不变）；**第 9 节**：`sys_api_key` 乐观锁条件更新语义
  （`UPDATE ... SET revoked/scopes=?, version=version+1 WHERE id=? AND revoked=0 AND version=?`）——
  命中 1 行 / 同行旧 version 再执行命中 0 行（并发失败方）/ version 只 +1 一次 + 无双递增 / 已吊销行
  updateScopes 命中 0 行 / `SELECT ... FOR UPDATE` 当前读可执行并返回最新行；
  **第 10 节**：终态 `sys_permission` 无 `sys:apikey:manage`、`sys_role_permission` 无对应授权、
  权限码总数 139（96 基线 + 1 扩展 `job:jobLog:logView` + 6 `system:app:*` + 36 `pm:*`）；单条主键路径带限定列条件 `... WHERE id=? AND sys_api_key.account_id =
  UNHEX(REPLACE('uuid','-',''))` 在真 MySQL 可执行：UPDATE/DELETE 只命中本账户行、不影响其他账户行，
  用他人 `account_id` 条件命中 0 行（越权不改/不删）；
  **第 11 节**：一级菜单「API 密钥」种子核对（`sys_menu` 行 parent_id NULL/menu_type 2/path `/api-key`/
  component `/api-key/page`/icon Key/permission_code NULL/sort_order 6/status 1/is_hidden 0）+
  admin/user 两条 `sys_role_menu` 授权；
  **第 12 节**：`sys_app` 2 条种子（`ruan-admin` /、`pm-workspace` /pm）+ 菜单归属 20/4 + 无跨应用父子菜单。
- 就绪检测：轮询**真实认证查询**（`mysql -uroot -p... -e "SELECT 1"` 成功才继续），不用 `mysqladmin ping`——
  `mysql:8.0` 官方镜像初始化阶段会先起 skip-grant-tables 临时实例，ping 会误报就绪（随后查询 1045/2002）。
- 用法：`bash scripts/verify-logic-delete-mysql.sh`（需要本地有 `mysql:8.0` 镜像，无外网要求）
- 退出码：0 全部通过（输出 `PASS=77 FAIL=0`）；非 0 失败并列出失败项。

### 为什么不是 JUnit 自动化

仓库按 owner 决定「先不加 Testcontainers」（见 `docs/数据库设计规范.md`「全局删除规范」），
因此本验证以**可重复脚本**固化，作为真库验证手段；JUnit 侧（`LogicDeleteSqlGuardTest`、
`LogicDeleteTimeFeasibilityTest`、`LogicDeleteMigrationContractTest`、`FileDomainLogicDeleteContractTest`）
负责不连库的 SQL 文本与契约断言。
残余风险见 `docs/数据库设计规范.md`（毫秒碰撞、原生 SQL 绕过逻辑删除等）。

## verify-pm-concurrency-mysql.sh

PM 模块**真库/真事务并发 409 行为级冒烟**脚本，可重复执行。

- 用 Docker 起**临时** `mysql:8.0`（3307、库 `ruan_verify_pm`）+ `redis:7`（6380），不动 dev 库（3306/6379）；
  `trap` 结束时自动删容器。
- 调用 `mvn -o -Dpm.smoke.mysql=true -Dtest=PmConcurrencyMysqlSmokeTest ... test`：真实 Spring Boot 上下文
  在空库上自动执行 Flyway V1→V2→V3，覆盖 §5.3 四项并发验收（同 version 并发改任务仅一方 409、
  comments-with-status 两实体同事务并发 + 整体回滚、创建重试 @Idempotent 拦截 num 不跳号、
  owner 转让并发仅一次成功）、真库 UPDATE/DELETE 无 MySQL 1093、以及所有 UpdateChain 更新路径
  返回 VO 与 DB 一致（MyBatis L1 cache 回归守卫）。
- 用法：`bash scripts/verify-pm-concurrency-mysql.sh`（需本地有 `mysql:8.0` / `redis:7` 镜像、mvn 与 `/tmp/ruan-m2`）
- 退出码：0 全部通过；非 0 失败并清理临时容器。

## platform profile（新建库 / 当前正式环境 V1+V2+V3 部署）

- `ruan-starter/src/main/resources/application-platform.yml`：非 prod；数据源与 Redis 全部由环境变量注入，支持 `DB_URL` / `SPRING_DATASOURCE_URL` 与 `REDIS_HOST` / `SPRING_DATA_REDIS_HOST` 两套命名；`dev` profile 数据源 URL 与 Redis host 也已改为可环境变量注入（`DB_URL` / `SPRING_DATASOURCE_URL`、`REDIS_HOST` / `SPRING_DATA_REDIS_HOST`），保留本地默认值。因 `V2__bot_init.sql` 含 5 个 bot 种子，`prod` profile 的 `ProdBotSeedGuard` 会 fail-fast；当前正式环境使用 `platform` profile。
- 仅对新建干净 schema（如 `ruan_test_applayout`，或 owner 明确批准重建后的生产库）启用 `SPRING_PROFILES_ACTIVE=platform`；`spring.flyway.baseline-on-migrate=false` 且 `clean-disabled=true`，误指向旧 V1..V31 库会直接失败而不是静默跳过。生产库默认不得触碰；仅在 owner 明确批准后由光头强重建并执行 V1+V2+V3（见 `docs/正式环境PM与bot使用指南.md`）。
- 启动后执行 `scripts/init-test-bot-credentials.sh` 生成 5 bot 凭据（见下节），再重启后端或清 API Key 缓存。
- 端到端自验：`bash scripts/verify-platform-profile.sh`（需本地 mysql:8.0、redis:7 镜像与已构建 exec jar；临时容器/文件跑完即删）覆盖 platform profile 启动、空库 V1+V2+V3、`GET /api/system/apps` 401 边界、凭据脚本 0600/不打印、5 账户/5 Key 生效与零业务种子。

## init-test-bot-credentials.sh

新建库 5 个 bot 凭据初始化（配合 `V2__bot_init.sql` 使用；默认仅用于本地/测试库，仅在 owner 明确授权重建生产库后由光头强执行，默认不得指向生产库）。

- V2 只种子 `bot_zongzhi` / `bot_laoba` / `bot_reviewer` / `bot_tester` / `bot_deploy` 的 5 个账户及 `user` 角色绑定，
  账户 `password` 为不可登录占位 `!BOT_PASSWORD_UNSET!`；不含 API Key、项目、任务或通知种子。
- 脚本为 5 个 bot 生成随机 16 位登录口令（BCrypt，优先 Python `bcrypt`，否则 `htpasswd`）与随机 API Key secret，
  不假设 `sys_api_key` 已有行：按固定公开 key 按需 `INSERT IGNORE` 创建并轮换 `secret_hash` / 权限码（库里只存 `hex(SHA-256(secret))`），并将
  `{loginName,password,apiKey,apiSecret}` 写入权限 0600 的凭据文件（默认 `${TMPDIR:-/tmp}/ruan-bot-credentials.json`）。
- 口令与 secret 不打印到终端/日志，不接受命令行明文口令；数据库口令只从环境变量 `MYSQL_PWD` 读取。
- 凭据文件只由部署/使用者在受控终端读取，不得把内容输出到日志、报告、item 或代码；生产重建后凭据文件同样必须保持 0600，读取与调用方式见 `docs/正式环境PM与bot使用指南.md`。
- 正式环境 5 bot 凭据文件为 NAS `/vol2/ruan-prod/prod_bot_credentials.json`（0600；本机副本为 deploy-watch bot 家目录的 `prod_bot_credentials.json`）；admin 初始口令来自 NAS `/vol2/ruan-prod/.env` 的 `BOOTSTRAP_ADMIN_PASSWORD`（仅首次初始化及首次改密前），首登改密后的当前口令与部署冒烟使用 deploy-watch bot 家目录的 `prod_admin_credentials.json`（0600，`LOGIN_NAME` / `PASSWORD` / 可选 `BASE_URL`），改密后须同步维护；旧 `prod_pm_credentials.json` 已失效。
- 用法：`MYSQL_PWD=... bash scripts/init-test-bot-credentials.sh --host 127.0.0.1 --port 13307 --database ruan_bot_verify --user root --output /tmp/ruan-bot-credentials.json`
  （需本机 `mysql` 客户端，或用 `MYSQL_DOCKER_CONTAINER=<临时容器名>` 在容器内执行；`--force` 覆盖已有凭据文件；拒绝写入仓库目录）。
- 若数据库已启动过后端，轮换后需重启后端或清理 Redis `apikey:meta` / `apikey:account` 缓存再联调；脚本结尾会查询确认
  5 个账户与 5 把 Key 都已更新生效。
- 验收提示：5 个 bot 无 `dashboard:view`，登录后首落 `/dashboard` 会显示「未授权访问」，需通过应用切换器进入 PM；部署浏览器冒烟若用普通账号也会看到该预期页，需使用有对应路由权限的验收账号或按该口径确认流程。

## deploy-smoke/browser_smoke.py

部署后登录态浏览器冒烟（Playwright Chromium，1440×900），纳入 `skills/deploy-ruan/deploy.sh` 的必过步骤，清单见 `docs/部署验收清单.md`。

- 覆盖：仪表盘、系统管理（账户/应用管理/菜单）、文件、运维（定时任务）、API 密钥、PM 三页、`/pm` 父路由（`GET /pm`、`GET /pm?_rsc=1`、面包屑点击、侧栏高亮、返回导航）与 `/pm/task` 任务详情 4 个标签；测试库无任务数据且确认列表为空时详情步骤显式 `SKIP`，列表有数据但缺「详情」或弹窗/标签异常仍判失败。
- v4 bot 适配：支持 `--credentials` 指向 `init-test-bot-credentials.sh` 产出的 `bots[]` 凭据（`--bot <loginName>` 选择，默认首个），或 `--allow-unauthorized-landing` 显式放行低权限账号登录首落 `/dashboard` 的「未授权访问」；此时先校验通过应用切换器进入 `pm-workspace.default_path=/pm/project`，后台管理页显式 `SKIP`，仅冒烟 `/api-key` 与 PM 三页。
- 逐条归因 `console.error` / `pageerror` / `HTTP>=400`：未登录阶段的 `/api/system/sys-menu/navigation` 401 与 `/login` 跳转允许，其余（含任意 `/pm` 404）判失败。
- 凭据从 `--credentials` 指向的 0600 JSON（`LOGIN_NAME`/`PASSWORD`，可选 `BASE_URL`；Unix 下权限过宽会直接失败）或环境变量 `RUAN_SMOKE_LOGIN_NAME`/`RUAN_SMOKE_PASSWORD` 读取，不打印明文。
- 用法：`python3 scripts/deploy-smoke/browser_smoke.py --base-url http://10.0.0.27:8805 --credentials /path/to/credentials.json [--screenshot-dir DIR]`
- 退出码：0 表示无失败（详情步骤因空列表 `SKIP` 时仍为 0）；非 0 输出失败项与事件归因。
