# UUID v7 全量迁移 · 交付说明

> **历史交付说明（2026-12-11 当时状态）**：本文记录 UUID v7 迁移当时的操作，迁移演进写的是 V1–V7、前端文件名写的是 `*.api.ts`/`*.hooks.ts`，均为当时事实。当前项目已推进到迁移 V14、前端 system 模块已扁平化为 `*.data.ts`；规则以根目录 `AGENTS.md` 为准。



> 迁移目标：项目所有表主键从「数据库自增 BIGINT」改为「UUID v7」，物理存储为 `BINARY(16)`；
> 后端 Java 实体用 `java.util.UUID`，前端 id 类型由 `number` 统一改为 `string`，
> 树根哨兵由 `0` 改为 `null` / `''`。整个技术栈 ID 类型一致，便于分布式/分库分表与数据迁移。

---

## 0. 当前完成状态

| 层 | 状态 | 产物 / 验证 |
|----|------|------------|
| 数据库 | ✅ 已完成 | `docs/database/init_uuid_v7.sql`（V1~V7 合并全量脚本，BINARY(16)，树根 NULL） |
| 后端 Java | ✅ 已完成并通过打包 | `ruan-starter/target/ruan-starter-1.0-exec.jar`（约 89MB，Spring 上下文初始化成功） |
| 前端 TS | ✅ 已完成 | `npx tsc --noEmit` → **0 errors** |
| 前端 build | ✅ 已通过 | `npx next build` 成功（见 `build_final.log`） |

错误收敛轨迹：`tsc` 基线 149 → 145 → 85 → 57 → 19 → 16 → **0**（前端）。

---

## 1. 数据库重建步骤

1. 备份现有数据（如需要）：
   ```bash
   mysqldump -u<user> -p<pass> ruan > ruan_before_uuidv7.sql
   ```
2. 用全量脚本重建库（会 DROP 旧表后按 UUID v7 结构重建）：
   ```bash
   mysql -u<user> -p<pass> ruan < docs/database/init_uuid_v7.sql
   ```
   - 脚本已合并当前 Flyway V1~V7（V7 为 reconcile 幂等收敛）的全部建表/初始数据逻辑。
   - 所有主键为 `BINARY(16)`，默认由后端 UUID v7 生成器写入；树形表根节点外键为 `NULL`。
3. 重新初始化业务数据（菜单、字典、角色等），或直接导入备份中已转换为 UUID 的数据。

### Flyway 衔接（二选一）

> 适用范围：以下方案 A / B **只针对"只用 `init_uuid_v7.sql`、不执行仓库 `db/migration` 增量脚本"的部署**。
> 若使用仓库的 Flyway 迁移脚本（V1 → V2 → … → V7），请直接让 Flyway 顺序执行，不要手动 baseline；
> 已应用草稿 V5/V6 的环境不要指望只靠 repair 让它们重跑，改用 V7 幂等收敛，避免混淆。

- **方案 A（推荐，干净 baseline）**：删库重建后清空 `flyway_schema_history`，
  在 `application.yml` 设置 `spring.flyway.baseline-version=7`（或 `baseline-on-migrate=true`），
  让 Flyway 认为 V1~V7 已应用，后续只跑新的 V8+ 迁移。
- **方案 B（手工对齐）**：执行完 `init_uuid_v7.sql` 后，往 `flyway_schema_history`
  插入 V1~V7 的成功记录（`installed_rank` 连续、`success=1`），避免 Flyway 重复执行旧迁移。

> 注意：迁移演进当前为 V1~V7（V7 为 reconcile 幂等收敛）；全量 `init_uuid_v7.sql` 已包含
> V1~V7 的建表与种子结果，故手动 baseline 到 7 后不要再执行 V1~V7。

---

## 2. 后端要点

- 主键字段：`@Id(keyType = KeyType.Generator, value = "uuidV7") private UUID id;`
- `BINARY(16) ⇄ UUID` 双向转换由 `UuidBinaryTypeHandler` 负责（MyBatis-Flex 类型处理器）。
- 所有 `BaseEntity` 及其子类 `id` 类型为 `UUID`。
- 外键字段（指向 UUID 主键的 `BINARY(16)` 列）**必须**使用 `UUID` 类型 + `UuidBinaryTypeHandler`，
  否则 `Long` 无法映射到 `BINARY(16)`（见第 4 节生成器缺口）。
- 启动：`java -jar ruan-starter/target/ruan-starter-1.0-exec.jar --spring.profiles.active=dev --server.port=8080`
  （沙箱内 `SERVER__PORT` 被 harness 占用，必须显式指定端口）。

### 前端 build 注意（沙箱环境坑）
- 本沙箱 harness 向 `NODE_OPTIONS` 注入了 `--use-system-ca`（及一个 `genie-safe-delete` shim），
  Turbopack 的 Worker 拒绝该参数：`Initiated Worker with invalid NODE_OPTIONS env variable: --use-system-ca is not allowed`。
- 在本沙箱内执行生产构建需先清空该变量：
  ```bash
  NODE_OPTIONS= npx next build
  ```
  （类型检查 `npx tsc --noEmit` 不受此影响，已确认 0 errors。）
- 用户本机正常环境无需此处理；若本机也报同类错，同样清空 `NODE_OPTIONS` 即可。

---

## 3. 前端要点（id: number → string）

统一改动清单（已落入代码，tsc 0 errors）：

1. **共享基础设施**
   - `src/hooks/useSelection.ts`：`selectedIds` 状态 `number[]` → `string[]`（泛型 `T extends { id: string }`）。
   - `src/components/DataTable.tsx`、`src/components/SimpleDataTable.tsx`：`selectedIds?: string[]`、`getRowId: (item) => string`。
   - `src/components/TreePanel.tsx`：`getAllNodeIds` / 节点 id 集合 `number[]` → `string[]`。
   - `src/hooks/useTableActions.ts`：`handleBatchDelete` / `confirmBatchDelete` 参数 `number[]` → `string[]`。
   - `src/hooks/useCrudMutations.ts`：`useBatchDeleteMutation` 的 `mutationFn: (ids: string[])`。

2. **批量删除 API**（全部 `ids: number[]` → `ids: string[]`）
   - `account.api.ts` / `config.api.ts` / `role.api.ts` / `sysDict.api.ts` / `sysDictData.api.ts` /
     `sysPosition.api.ts` / `sysMenu.api.ts` / `sysDept.api.ts`。

3. **表单 zod 外键字段**（FK 由 `number` → `string`）
   - `SysDictDataForm`（parentId）、`AccountForm`（deptId / positionId）。
   - 根因：`SelectClearField` 顶级节点 `value: 0`、清空时 emit `""`，前端需归一为 `null` 再提交；
     后端 `UuidBinaryTypeHandler` 仅接受 UUID 字符串或 `null`。

4. **Hook 内 `id > 0` 守卫**（6 个文件）
   - `sysMenu` / `sysPosition` / `sysDict` / `sysDictData` / `sysDept` 的 `*.hooks.ts`：
     `useGetX(id: string, ...)` 内 `enabled: id > 0` → `id.length > 0`。

5. **树表格 `Set<number>` + `keyword.trim()`**
   - `SysMenuTreeTable.tsx` / `SysDeptTreeTable.tsx`：所有 `Set<number>` → `Set<string>`；`filterTree(treeData, keyword.trim())` → `filterTree(treeData, keyword ?? '')`。

6. **页面级 `0` 哨兵 → `''` / `null`**
   - `FilePage.tsx`：`currentFolderId` / `previewFileId` / `shareFileId` 状态与比较由 `0`/`number` 改为 `''`/`string`。

7. **组件内硬编码 number id / ref 类型**
   - `DictCodePicker.tsx`：mock 数据 `id: 1/2/3/4` → `'1'/'2'/'3'/'4'`。

8. **重复导出歧义**
   - `src/modules/system/index.ts` 显式 `export type { ExpandSignal } from './sysMenu'`，
     消除 `sysMenu` 与 `sysDept` 重复导出 `ExpandSignal` 的 TS2308。

### 前端 follow-up 清单（运行时验证项，非类型错误）
- [ ] 启动 dev server，逐页验证列表/树/表单的「选中/批量删除/编辑」在 UUID 下正常工作。
- [ ] 验证 `FilePage` 目录切换、`SelectClearField` 清空后提交为 `null`（非 `0`/`''`）。
- [ ] 验证 import/export（后端对应 `/import`、`/template` 端点此前缺失，前序已知缺口，需另立项）。

---

## 4. 临时文件清理

以下为本次迁移过程中产生的临时产物，可删除：
- `tsc*.log`、`build*.log`（tsc / next build 日志，最终仅保留 `tsc6.log`、`build_final.log` 作归档参考）
- `fix_fe_ids*.py`（前端 id 类型批量修正脚本，已生效，无需保留）
- `E:\ruan\tsc5.log` 等中间日志

（清理动作见交付收尾步骤，未自动删除以免误删。）
