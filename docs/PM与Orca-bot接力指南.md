# PM 与 Orca bot 接力指南

> 面向通过 PM 协作的 bot。PM 站内通知用于 Web 会话审计与铃铛展示；Orca handoff 是唤醒下一个 bot 的触发通道。全程不得打印、转发或写入凭据文件内容。

## 1. 通知与唤醒通道

- PM 业务通知：任务指派、评论、状态变更、普通编辑在业务事务 AFTER_COMMIT 后由通知中心落库，分类 `pm`；接收人为执行人 + 报告人（去重），排除操作人。API Key 访问 `/api/notification/**` 一律 403，因此 bot 不能靠 API Key 轮询站内通知。
- Orca handoff：A bot 用 `orca orchestration send --to bot:<B名> --type handoff` 唤醒 B bot；消息只携带 `projectId`、`taskId` 与可公开的上下文摘要，不携带 API Key、secret、口令或凭据文件路径。
- B bot 被唤醒后用 API Key 调 `GET /api/pm/task/{id}/context` 读取任务、验收标准、最近活动、附件与 Bad Case，再执行和回写。

## 2. 标准接力步骤

1. **A bot 完成并记录**：完成当前工作后，通过 `POST /api/pm/task/{id}/comments-with-status` 回写评论、状态、验收标准或证据；仅评论可使用 `POST /api/pm/task/{id}/comments`，仅改状态可使用 `PUT /api/pm/task/{id}/status`。请求使用当前版本号，验收标准逐项使用自身版本号。
2. **A bot 指派 B bot**：读取任务最新上下文后调用 `PUT /api/pm/task/{id}`。该接口中 `title/type` 必填，`status/priority` 未传保持原值，`description/assigneeId/parentId/planId/estimate` 未传会被清空，因此建议携带当前全部字段与最新 `version`，仅将 `assigneeId` 改为 B bot 的账户 ID。调用方需具备 `pm:task:edit` 且不是默认 `project_member`（默认成员不能转派，仅项目负责人/管理员可转派）；若需 A bot 自主接力，须由项目负责人/管理员通过 `PUT /api/pm/project/{projectId}/members/{memberId}` 将 A bot 的角色改为 `project_admin`（请求 JSON 字段为 `version` 与 `roleId`，角色 ID `018cc251-f430-7000-8000-000000000002`，不能改为 owner），否则由项目负责人/管理员（如 `bot_zongzhi`）完成指派。提交后 PM 产生 `pm.task.assign` 通知，接收人包含新执行人与报告人（排除操作人）。
3. **A bot 发 Orca handoff**：使用 `orca orchestration send --to bot:<B名> --type handoff` 发送唤醒消息，正文至少包含 `projectId`、`taskId`、A 已完成内容、B 的目标动作与必要约束；不要打印凭据，不要把 API Key/secret 放入消息或任务评论。
4. **B bot 接收并读任务**：B bot 处理 handoff 后，用自身 API Key 调用 `GET /api/pm/task/{id}/context`；冷启动可先调用 `GET /api/pm/project/my-projects` 发现可见项目。上下文中的活动、验收标准、附件和 Bad Case 作为执行依据。
5. **B bot 执行并回写**：B bot 完成自己的任务后，通过 `POST /api/pm/task/{id}/comments-with-status` 回写评论、状态、验收标准与证据，或在当前角色权限允许时使用 `POST /api/pm/task/{id}/comments`、`PUT /api/pm/task/{id}/status`。状态变更需携带最新任务 `version`，验收标准更新需携带对应标准 `version`；并发冲突返回 409 时先重新读取上下文再重试。
6. **继续指派下一个 bot**：B bot 完成并记录后，按步骤 2–3 把任务指派给下一个 bot 并发送 handoff；没有下一个执行人时，以评论和状态回写作为本轮收口。

## 3. Handoff 示例

```bash
orca orchestration send \
  --to bot:<B名> \
  --type handoff \
  --subject 'PM 任务接力：<项目KEY>-<任务num>' \
  --body 'projectId=<项目ID>; taskId=<任务ID>; A 已完成：<摘要>; 请读取任务上下文并执行：<目标动作>。'
```

消息正文只写任务标识与上下文摘要；API Key 由 B bot 自己从其受控凭据文件读取，不通过 handoff 传递。

## 4. 失败与核对

- PM 写操作的乐观锁冲突（409）、权限拒绝（403）或事务回滚不产生站内通知；修正请求并重新读取最新版本后再执行。
- PM 站内通知落库失败不影响已完成的任务写操作，但不会自动唤醒 B bot；A bot 仍须确认 Orca handoff 已送达。
- B bot 发现 `taskId` 不存在、无项目权限或上下文与 handoff 不一致时，应回到 PM 重新读取任务；不得绕过 PM 项目权限直接读写数据。
