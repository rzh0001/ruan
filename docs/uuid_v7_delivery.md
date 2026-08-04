# UUID v7 全量迁移 · 交付说明

> 迁移目标：项目所有表主键从「数据库自增 BIGINT」改为「UUID v7」，物理存储为 `BINARY(16)`；
> 后端 Java 实体用 `java.util.UUID`，前端 id 类型由 `number` 统一改为 `string`，
> 树根哨兵由 `0` 改为 `null` / `''`。整个技术栈 ID 类型一致，便于分布式/分库分表与数据迁移。

---

## 0. 当前完成状态

| 层 | 状态 | 产物 / 验证 |
|----|------|------------|
| 数据库 | ✅ 已完成 | `docs/database/init_uuid_v7.sql`（V1~V9 合并全量脚本，BINARY(16)，树根 NULL） |
| 后端 Java | ✅ 已完成并通过打包 | `ruan-starter/target/ruan-starter-1.0-exec.jar`（约 89MB，Spring 上下文初始化成功） |
| 前端 TS | ✅ 已完成 | `npx tsc --noEmit` → **0 errors** |
| 前端 build | ✅ 已通过 | `npx next build` 成功（见 `build_final.log`） |
| 代码生成器模板 | ⚠️ 部分缺口 | `entity.tpl` 外键列仍生成为 `Long`，见第 4 节 |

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
   - 脚本已合并原 Flyway V1~V9 的全部建表/初始数据逻辑。
   - 所有主键为 `BINARY(16)`，默认由后端 UUID v7 生成器写入；树形表根节点外键为 `NULL`。
3. 重新初始化业务数据（菜单、字典、角色等），或直接导入备份中已转换为 UUID 的数据。

### Flyway 衔接（二选一）

- **方案 A（推荐，干净 baseline）**：删库重建后清空 `flyway_schema_history`，
  在 `application.yml` 设置 `spring.flyway.baseline-version=10`（或 `baseline-on-migrate=true`），
  让 Flyway 认为 V1~V9 已应用，后续只跑新的 V10+ 迁移。
- **方案 B（手工对齐）**：执行完 `init_uuid_v7.sql` 后，往 `flyway_schema_history`
  插入 V1~V9 的成功记录（`installed_rank` 连续、`success=1`），避免 Flyway 重复执行旧迁移。

> 注意：本迁移**故意不再保留逐版本 V1~V9 的增量脚本**——因为结构已彻底改变，
> 增量演进无任何意义，全量 `init_uuid_v7.sql` 即为新的「版本 1」基线。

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
     `sysPosition.api.ts` / `sysMenu.api.ts` / `sysDept.api.ts` / `tableConfig.api.ts`（含 `columnConfig` 两处）。

3. **表单 zod 外键字段**（FK 由 `number` → `string`）
   - `ColumnConfigForm`（configId）、`MenuConfigForm`（parentId）、`SysDictDataForm`（parentId）、
     `AccountForm`（deptId / positionId）、`TableConfigForm`（configId 默认值 `|| 0` → `|| ''`）。
   - 根因：`SelectClearField` 顶级节点 `value: 0`、清空时 emit `""`，前端需归一为 `null` 再提交；
     后端 `UuidBinaryTypeHandler` 仅接受 UUID 字符串或 `null`。

4. **Hook 内 `id > 0` 守卫**（6 个文件）
   - `sysMenu` / `sysPosition` / `sysDict` / `sysDictData` / `sysDept` 的 `*.hooks.ts`、
     `tableConfig.hooks.ts`：`useGetX(id: string, ...)` 内 `enabled: id > 0` → `id.length > 0`。

5. **树表格 `Set<number>` + `keyword.trim()`**
   - `SysMenuTreeTable.tsx` / `SysDeptTreeTable.tsx`：所有 `Set<number>` → `Set<string>`；`filterTree(treeData, keyword.trim())` → `filterTree(treeData, keyword ?? '')`。

6. **页面级 `0` 哨兵 → `''` / `null`**
   - `FilePage.tsx`：`currentFolderId` / `previewFileId` / `shareFileId` 状态与比较由 `0`/`number` 改为 `''`/`string`。
   - `TableConfigWithGeneration.tsx` / `TableConfigFormPage.tsx` / `TableConfigEditPage.tsx`：
     `tableConfigId` 状态 `number | null` → `string | null`；`parseInt(configId)` / `|| 0` → `configId ?? null` / `?? ''`；`Number(configId)` → `configId`。

7. **组件内硬编码 number id / ref 类型**
   - `DictCodePicker.tsx`：mock 数据 `id: 1/2/3/4` → `'1'/'2'/'3'/'4'`。
   - `CodePreviewWrapper.tsx`：`useRef<number | null>` → `useRef<string | null>`。
   - `TableSelectorDialog.tsx`：`getRowId` 返回 `indexOf(item)`（number）→ `item.tableName`（string）。

8. **重复导出歧义**
   - `src/modules/system/index.ts` 显式 `export type { ExpandSignal } from './sysMenu'`，
     消除 `sysMenu` 与 `sysDept` 重复导出 `ExpandSignal` 的 TS2308。

### 前端 follow-up 清单（运行时验证项，非类型错误）
- [ ] 启动 dev server，逐页验证列表/树/表单的「选中/批量删除/编辑」在 UUID 下正常工作。
- [ ] 验证 `FilePage` 目录切换、`SelectClearField` 清空后提交为 `null`（非 `0`/`''`）。
- [ ] 验证代码生成器生成的实体 + 前后端是否能正确读写 FK（`BINARY(16)`）。
- [ ] 验证 import/export（后端对应 `/import`、`/template` 端点此前缺失，前序已知缺口，需另立项）。

---

## 4. 代码生成器 `entity.tpl` 外键缺口（已知，待修）

位置：`ruan-modules/ruan-module-dev/src/main/resources/templates/frontend-generator/backend/entity.tpl`

现状：
- 第 68–75 行：主键已正确生成
  `@Id(keyType = KeyType.Generator, value = "uuidV7") private UUID <prop>;` ✅
- 第 77 行：非主键列统一 `private #(column.getPropertySimpleType()) <prop>;`
  —— 对于 **指向 UUID 主键的外键列**，`getPropertySimpleType()` 返回 `Long`，
  **未加 `UuidBinaryTypeHandler` 映射**，无法与 `BINARY(16)` 列对应，读写会报类型转换错误。❌

修复建议（任选其一）：
1. **改模板**（推荐）：在第 77 行 `#else` 分支里，对「被识别为 UUID 外键」的列改为
   `private UUID <prop>;` 并加 `@Column(typeHandler = UuidBinaryTypeHandler.class)`；
   需要在代码生成元数据中标记哪些列是 UUID FK（可在 `ColumnConfig` 增加 `isUuidFk` 标识）。
2. **全局类型处理器**：在 MyBatis-Flex 配置里为 `UUID` 类型注册全局 `UuidBinaryTypeHandler`，
   这样即使字段是 `UUID`，也能自动映射 `BINARY(16)`（但仍需把 FK 列的类型从 `Long` 改为 `UUID`）。

> 主键本身没问题，只有「外键列（关联 UUID 主键的 BINARY(16)）」受影响。

---

## 5. 临时文件清理

以下为本次迁移过程中产生的临时产物，可删除：
- `tsc*.log`、`build*.log`（tsc / next build 日志，最终仅保留 `tsc6.log`、`build_final.log` 作归档参考）
- `fix_fe_ids*.py`（前端 id 类型批量修正脚本，已生效，无需保留）
- `E:\ruan\tsc5.log` 等中间日志

（清理动作见交付收尾步骤，未自动删除以免误删。）
