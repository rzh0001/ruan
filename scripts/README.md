# scripts/

## verify-logic-delete-mysql.sh

逻辑删除（双字段 `deleted` + `delete_time`）真实 MySQL 迁移验证脚本，可重复执行。

- 用 Docker 起一个**临时** `mysql:8.0` 容器（默认端口 3307、独立库 `ruan_verify_dl`、随机容器名），
  先执行 V1 建表，再按 `ls V*.sql | sort -V` 顺序执行 V2→V28 全部 Flyway 迁移；
  脚本结束（含失败）由 `trap` 删除容器，不碰现有容器与 dev 库（dev 在 3306）。
- 覆盖：V1→V28 执行无 ERROR（含 V26 退役 `sys:apikey:manage`、V27 种子「API 密钥」菜单、V28 PM 阶段 1：`sys_role.scope` + 11 张 `pm_` 表 + PM 权限/角色/菜单种子）；`deleted`/`delete_time` 列各 36（V23 的 24 张 + V25 `sys_api_key` + V28 11 张 `pm_` 表）、`is_del` 0、`*_dt` 唯一索引 19（V24 14 + V28 5）、
  旧唯一索引已删、4 张 FK 关联表 CASCADE 保留、4 张日志表有 `deleted`；毫秒表达式返回 13 位整数；
  `sys_account.login_name` 重复 active 报 1062 → 双字段逻辑删 → 重插同名成功 → 再删再插成功；
  `deleted=1` 但 `delete_time=0` 仍阻塞同名重建（反证必须同写时间戳）；
  复合唯一键 `sys_dict_data`、`sys_account_role` 同样验证；P2 逻辑删后按 `user_id`/`file_id`/主键
  （`deleted=0`）均查不到；V23/V24/V25/V26/V27/V28 幂等重跑；**第 9 节**：`sys_api_key` 乐观锁条件更新语义
  （`UPDATE ... SET revoked/scopes=?, version=version+1 WHERE id=? AND revoked=0 AND version=?`）——
  命中 1 行 / 同行旧 version 再执行命中 0 行（并发失败方）/ version 只 +1 一次 + 无双递增 / 已吊销行
  updateScopes 命中 0 行 / `SELECT ... FOR UPDATE` 当前读可执行并返回最新行；
  **第 10 节**：V26 后 `sys_permission` 已无 `sys:apikey:manage`、`sys_role_permission` 无对应授权、
  权限码总数 130（96 基线 + 1 扩展 + V28 PM 33）；单条主键路径带限定列条件 `... WHERE id=? AND sys_api_key.account_id =
  UNHEX(REPLACE('uuid','-',''))` 在真 MySQL 可执行：UPDATE/DELETE 只命中本账户行、不影响其他账户行，
  用他人 `account_id` 条件命中 0 行（越权不改/不删）；
  **第 11 节**：V27 一级菜单「API 密钥」种子核对（`sys_menu` 行 parent_id NULL/menu_type 2/path `/api-key`/
  component `/api-key/page`/icon Key/permission_code NULL/sort_order 6/status 1/is_hidden 0）+
  admin/user 两条 `sys_role_menu` 授权。
- 就绪检测：轮询**真实认证查询**（`mysql -uroot -p... -e "SELECT 1"` 成功才继续），不用 `mysqladmin ping`——
  `mysql:8.0` 官方镜像初始化阶段会先起 skip-grant-tables 临时实例，ping 会误报就绪（随后查询 1045/2002）。
- 用法：`bash scripts/verify-logic-delete-mysql.sh`（需要本地有 `mysql:8.0` 镜像，无外网要求）
- 退出码：0 全部通过（输出 `PASS=66 FAIL=0`）；非 0 失败并列出失败项。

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
  在空库上自动执行 Flyway V1→V28，覆盖 §5.3 四项并发验收（同 version 并发改任务仅一方 409、
  comments-with-status 两实体同事务并发 + 整体回滚、创建重试 @Idempotent 拦截 num 不跳号、
  owner 转让并发仅一次成功）、真库 UPDATE/DELETE 无 MySQL 1093、以及所有 UpdateChain 更新路径
  返回 VO 与 DB 一致（MyBatis L1 cache 回归守卫）。
- 用法：`bash scripts/verify-pm-concurrency-mysql.sh`（需本地有 `mysql:8.0` / `redis:7` 镜像、mvn 与 `/tmp/ruan-m2`）
- 退出码：0 全部通过；非 0 失败并清理临时容器。

## deploy-smoke/browser_smoke.py

部署后登录态浏览器冒烟（Playwright Chromium，1440×900），纳入 `skills/deploy-ruan/deploy.sh` 的必过步骤，清单见 `docs/部署验收清单.md`。

- 覆盖：仪表盘、系统管理（账户/菜单）、文件、运维（定时任务）、API 密钥、PM 三页、`/pm` 父路由（`GET /pm`、`GET /pm?_rsc=1`、面包屑点击、侧栏高亮、返回导航）与 `/pm/task` 任务详情 4 个标签；测试库无任务数据且确认列表为空时详情步骤显式 `SKIP`，列表有数据但缺「详情」或弹窗/标签异常仍判失败。
- 逐条归因 `console.error` / `pageerror` / `HTTP>=400`：未登录阶段的 `/api/system/sys-menu/navigation` 401 与 `/login` 跳转允许，其余（含任意 `/pm` 404）判失败。
- 凭据从 `--credentials` 指向的 0600 JSON（`LOGIN_NAME`/`PASSWORD`，可选 `BASE_URL`；Unix 下权限过宽会直接失败）或环境变量 `RUAN_SMOKE_LOGIN_NAME`/`RUAN_SMOKE_PASSWORD` 读取，不打印明文。
- 用法：`python3 scripts/deploy-smoke/browser_smoke.py --base-url http://10.0.0.27:8805 --credentials /path/to/credentials.json [--screenshot-dir DIR]`
- 退出码：0 表示无失败（详情步骤因空列表 `SKIP` 时仍为 0）；非 0 输出失败项与事件归因。
