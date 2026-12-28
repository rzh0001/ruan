# ruan-frontend AGENTS.md

> 前端目录 AI 行为入口。全局规则见 `../AGENTS.md`；本文件只放前端目录必加载规则与按需索引，技术细则放 `../docs/`。

## 必读顺序

1. `../AGENTS.md`：全局行为、worktree 强制规则、提交与报告格式。
2. `../docs/前端开发规范.md`：前端细则；改列表页时**必须**读「列表页 UI 约定（AI 必读）」。

## 前端硬规则

- 所有回复、文档、提交说明用简体中文。
- 每次修改必须在从 `master` 新建的 worktree 内完成，禁止在主工作区 `master` 直接改代码（见 `../AGENTS.md` 第 3 节）。
- 列表页**必须**复用 `src/components/` 下的 `SearchForm`、`ColumnControl`、`DataTable`、`Pagination`、`BatchActions`、`RecordDetailDialog` 与 `useCrudPage`；**禁止**另造分页、搜索、批量条或详情弹窗。
- 分页**必须**作为 `DataTable` 的 `footer` 传入：`<DataTable footer={<Pagination {...paginationProps} />} />`，禁止在表格卡片外再套一层。
- 圆角只用 `rounded-(--radius-ui-*)`；间距、滚动模式、导航配色按 `../docs/前端开发规范.md` 的「列表页 UI 约定」执行，不写魔法值。
- 表头统一用 `src/components/TableSortHead.tsx` 的 `SortableTableHead`，全部居中、列间有分隔线；可排序列走升 → 降 → 取消三态客户端排序，只排当前已加载数据，禁止为此扩展后端接口或改 `queryParams`。
- 列表页各区块垂直间距统一为 8px（等于查询条件与搜索按钮的间距）；主容器 `py-2 px-3`、内容区 `py-2 px-4`、搜索区 `mb-2 shrink-0`，水平 padding 不动。
- 日期时间控件**必须**使用 shadcn 自绘 UI（`src/components/ui/date-time-picker.tsx` 导出的 `DateTimePicker` 等），不能优先调用浏览器原生 `showPicker()`；始终弹出 shadcn/Radix 面板，避免 Chromium 原生蓝底日历样式不统一。
- 重要输入数据（如 cron 表达式、关键业务编码）**必须**在前端校验合法性并给出明确错误提示，不能只靠后端；表单/弹窗尺寸要够用，不压缩关键字段与错误提示。
- 提交前必须跑 `npm run lint`、`npx tsc --noEmit`、`npm test -- --runInBand`、`npm run build`；ESLint 警告按错误处理。
- 提交前必须完成自 review（对照规范检查正确性、安全、契约、测试充分性）并交阮老师只读 review（提交前 + PR 级）；GitGuardian/CI 必须通过。

## 按需索引

| 任务 | 必读 |
|---|---|
| 列表页 / 组件 / 表头排序 / 间距 / 分页 / 导航配色 | `../docs/前端开发规范.md` |
| 字典码 | `../docs/前端开发规范.md`「字典与主题」+ `src/lib/dictCodes.ts` |
| React Query 查询键与刷新 | `MIGRATION_GUIDE.md` |
| 验收命令与已知遗留 | `../docs/项目经验与规范.md` |
