## 完成内容

- 前端新增 `/job/job-info`、`/job/job-log` 两个路由及任务管理、任务日志列表页，复用 `SearchForm`、`ColumnControl`、`DataTable`、`Pagination`、`BatchActions`、`RecordDetailDialog`、`useCrudPage` 与 `SortableTableHead`。
- 路由权限守卫按资源区分 `/job/job-info` 与 `/job/job-log`；任务列表提供新增、编辑、删除、批量删除、导出、刷新、立即执行、暂停/恢复，任务日志提供查看、删除、批量删除、清空、导出与刷新。
- 状态展示统一消费 `DICT` 与 `DictLabel`，任务状态使用 `ENABLE_STATUS`，日志状态使用 `YES_NO`，颜色来自后端 `tagColor`。
- 后端新增 4 个操作端点：`POST /api/job/job-info/{id}/run`、`POST /api/job/job-info/{id}/pause`、`POST /api/job/job-info/{id}/resume`、`POST /api/job/job-info/{id}/change-status`，均使用 `job:jobInfo:update` 权限；新增 `JobStatusChangeReq` 和可执行示例任务 `SampleLogTask`。
- 数据库迁移归位为 `ruan-starter/src/main/resources/db/migration/V15__seed_job_management_menus.sql`，版本在 V14 之后连续；脚本插入定时任务目录、任务管理菜单、任务日志菜单，并为超管授予三个菜单和 12 个 `job:*` 接口权限。
- AGENTS.md 第 3 节仅删除错误的 worktree 路径规定，其余规则保持原样。
- Review 修复：V15 未纳入 Flyway 与超管接口权限授权不完整；列表页硬编码状态标签；共享 `DataTable` 在 `auto` 模式超过 10 行时底部分页遮挡最后一行。
- 记录 bad case BC-002，沉淀"开工前置规范读取"和"新增资源四项授权自查"检查项。

## 根因分析

- 首轮实现未在开始前完整读取全局与前端 AGENTS.md、前端/后端/数据库技术规范，导致迁移目录、列表页字典消费与浏览器两态验收未按规范落地。
- V15 最初放在 `docs/database/`，Flyway 的 `classpath:db/migration` 不会加载，菜单与授权无法随服务启动生效。
- 超管角色在 V1 已由 `FROM sys_menu` 获得当时全部菜单，但该写法不会覆盖后加的 job 菜单；V5/V7 已插入 `job:*` 权限码，V15 仍需显式补齐角色权限授权以确保完整。
- `DataTable` 的 `auto` 模式下分页属于表格卡片 sticky 元素，当前页数据超过 10 行时分页覆盖最后一行；共享容器原先用 `sortedData.length` 判断底部留白，不能表达服务端分页的总行数。
- 列表页状态标签原先用页面内 `Record<number,string>` 硬编码，未使用 `DICT` 与后端 `tagColor`。

## 修改文件

- `AGENTS.md`
- `docs/bad-case经验库.md`
- `docs/frontend-job-management.md`
- `docs/job-management-delivery.md`
- `ruan-starter/src/main/resources/db/migration/V15__seed_job_management_menus.sql`
- `ruan-frontend/src/app/(dashboard)/job/job-info/page.tsx`
- `ruan-frontend/src/app/(dashboard)/job/job-log/page.tsx`
- `ruan-frontend/src/components/DataTable.tsx`
- `ruan-frontend/src/components/RoutePermissionGuard.tsx`
- `ruan-frontend/src/modules/job/jobInfo/JobInfoPage.tsx`
- `ruan-frontend/src/modules/job/jobInfo/JobInfoListPanel.tsx`
- `ruan-frontend/src/modules/job/jobInfo/jobInfo.data.ts`
- `ruan-frontend/src/modules/job/jobLog/JobLogPage.tsx`
- `ruan-frontend/src/modules/job/jobLog/JobLogListPanel.tsx`
- `ruan-frontend/src/modules/job/jobLog/jobLog.data.ts`
- `ruan-frontend/src/modules/job/job.data.test.ts`
- `ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/controller/JobInfoController.java`
- `ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/entity/dto/JobStatusChangeReq.java`
- `ruan-modules/ruan-module-job/src/main/java/com/ruanzh/job/task/SampleLogTask.java`
- `ruan-modules/ruan-module-job/src/test/java/com/ruanzh/job/controller/JobInfoControllerOperationTest.java`
- `ruan-modules/ruan-module-job/src/test/java/com/ruanzh/job/task/SampleLogTaskTest.java`

## 验证结果

- `mvn -B test`：退出码 0，BUILD SUCCESS；各模块测试全部通过，job 模块 16 个测试通过，commons/system/file 分别为 117/141/26 个测试通过。
- `npm run lint`：退出码 0，0 error / 0 warning。
- `npx tsc --noEmit`：退出码 0。
- `npm test -- --runInBand`：退出码 0，12 个测试套件、121 个测试全部通过。
- `npm run build`：退出码 0，编译并生成 `/job/job-info`、`/job/job-log` 路由。
- `git diff --check`：退出码 0。
- 启动验证：后端服务启动成功，Flyway 将 schema 从 V14 升到 V15；`flyway_schema_history` 中 V15 成功，超管拥有 3 个 job 菜单与 12 个 `job:*` 权限。
- 浏览器验收（Playwright Chromium，1440×900，真实 admin 登录）：2 行数据时两页各显示 2 行、分页显示 `1–2 / 共 2 条`；超过 10 行数据时两页各显示 10 行、分页分别显示 `1–10 / 共 25 条` 与 `1–10 / 共 27 条`，最后一行底边等于分页顶边，无遮挡。
- 浏览器验收确认：表头全部居中且有列分隔线；卡片与分页圆角均为 `12px`、卡片 `overflow: visible`，无双圆角卡片；点击「任务名称」表头依次出现升序、降序、取消三态。
- 浏览器验收确认：空数据时两页分页均显示 `0 / 共 0 条`。
- 截图与验收结果路径：`.tmp-job-acceptance/screenshots/`、`.tmp-job-acceptance/check-final-accept.json`、`.tmp-job-acceptance/check-final-over10-accept.json`、`.tmp-job-acceptance/check-empty.json`、`.tmp-job-acceptance/check-layout-two.json`、`.tmp-job-acceptance/check-layout-many-final.json`。

## 遗留问题

- 启动本地后端验证时 Flyway 自动将本地开发库从 V14 升级到 V15；未手工执行迁移 SQL，未操作生产库。
