# scripts/

## verify-logic-delete-mysql.sh

逻辑删除（双字段 `deleted` + `delete_time`）真实 MySQL 迁移验证脚本，可重复执行。

- 用 Docker 起一个**临时** `mysql:8.0` 容器（默认端口 3307、独立库 `ruan_verify_dl`、随机容器名），
  先执行 V1 建表，再按 `ls V*.sql | sort -V` 顺序执行 V2→V27 全部 Flyway 迁移；
  脚本结束（含失败）由 `trap` 删除容器，不碰现有容器与 dev 库（dev 在 3306）。
- 覆盖：V1→V27 执行无 ERROR（含 V26 退役 `sys:apikey:manage`、V27 种子「API 密钥」菜单）；`deleted`/`delete_time` 列各 25（V23 的 24 张 + V25 `sys_api_key`）、`is_del` 0、`*_dt` 唯一索引 14、
  旧唯一索引已删、4 张 FK 关联表 CASCADE 保留、4 张日志表有 `deleted`；毫秒表达式返回 13 位整数；
  `sys_account.login_name` 重复 active 报 1062 → 双字段逻辑删 → 重插同名成功 → 再删再插成功；
  `deleted=1` 但 `delete_time=0` 仍阻塞同名重建（反证必须同写时间戳）；
  复合唯一键 `sys_dict_data`、`sys_account_role` 同样验证；P2 逻辑删后按 `user_id`/`file_id`/主键
  （`deleted=0`）均查不到；V23/V24/V25/V26/V27 幂等重跑；**第 9 节**：`sys_api_key` 乐观锁条件更新语义
  （`UPDATE ... SET revoked/scopes=?, version=version+1 WHERE id=? AND revoked=0 AND version=?`）——
  命中 1 行 / 同行旧 version 再执行命中 0 行（并发失败方）/ version 只 +1 一次 + 无双递增 / 已吊销行
  updateScopes 命中 0 行 / `SELECT ... FOR UPDATE` 当前读可执行并返回最新行；
  **第 10 节**：V26 后 `sys_permission` 已无 `sys:apikey:manage`、`sys_role_permission` 无对应授权、
  权限码总数 97（96 基线 + 1 扩展）；单条主键路径带限定列条件 `... WHERE id=? AND sys_api_key.account_id =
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
