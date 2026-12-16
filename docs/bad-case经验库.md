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
