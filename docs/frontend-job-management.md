# 定时任务前端管理页

## 页面与入口

- 任务列表：`/job/job-info`（侧边栏「定时任务 → 任务管理」）
- 任务日志：`/job/job-log`（侧边栏「定时任务 → 任务日志」）

侧边栏菜单由后端 `/api/system/sys-menu/navigation` 返回，数据库菜单种子见
`ruan-starter/src/main/resources/db/migration/V15__seed_job_management_menus.sql`。
未执行种子时仍可通过上述 URL 直接访问；页面路由门禁分别要求
`job:jobInfo:view` 与 `job:jobLog:view`，超管默认放行。

## 已接通的后端接口

- 任务：`/api/job/job-info` 的 page/create/update/delete/batch/list/export/count，以及 `{id}/run`、`{id}/pause`、`{id}/resume`、`{id}/change-status` 操作端点。
- 日志：`/api/job/job-log` 的 page/delete/batch/list/export/count。

## 能力边界（重要）

- 暂停 / 恢复 / 状态切换：前端列表操作仍通过 `PUT /api/job/job-info` 的 `status` 字段（0 正常、1 暂停）
  做局部更新；后端同时提供 `{id}/pause`、`{id}/resume`、`{id}/change-status` 端点供其他调用方使用。
- 立即执行：统一收敛在 `jobInfo.data.ts` 的 `runJobNow` 适配函数，实际调用
  `POST /api/job/job-info/{id}/run`。
- 清空日志：后端无 clear 接口，使用 `list` 拉取全部 ID 后 `DELETE /batch` 的安全实现。

## 本地验证示例任务

后端已提供可直接使用的任务 Bean `sampleLogTask`（`SampleLogTask`），逻辑为写 INFO 日志并由基类自动写入 `job_log`，
标注 `@DisallowConcurrentExecution`，创建任务时应把「并发执行」设为禁止（1）。

1. 启动后端与前端（需要数据库、Redis 与 Quartz JDBC job store 可用）。
2. 在「任务管理」页面新增任务：
   - 任务名称：`示例日志任务`
   - 任务组名：`system`
   - 调用目标：`sampleLogTask`
   - Cron 表达式：`0/5 * * * * ?`（每 5 秒执行一次；仅本地验证用）
   - 错误策略：`立即执行`（1）
   - 并发执行：`禁止并发`（1，与 `@DisallowConcurrentExecution` 一致）
   - 状态：`正常`（0）
3. 保存后查看后端日志，应出现 `[SampleLogTask] 开始执行示例任务` / `示例任务执行成功`；
   「任务日志」页面会新增 status=0 的记录。
4. 点击任务行的「立即执行」，实际调用 `POST /api/job/job-info/{id}/run`，无需等待 Cron 触发即可产生一条日志。

后端操作端点（均使用 `job:jobInfo:update` 权限）：
`POST /api/job/job-info/{id}/run`、`POST /api/job/job-info/{id}/pause`、
`POST /api/job/job-info/{id}/resume`、`POST /api/job/job-info/{id}/change-status`（body: `{"status": 0|1}`）。
