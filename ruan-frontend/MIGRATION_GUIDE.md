# React Query 数据刷新规范

> 本文档描述前端当前的服务端状态与刷新约定。行为规则以根目录 `AGENTS.md` 为准。

## 查询与刷新约定

- 使用 TanStack Query v5 管理服务端状态，查询键直接写在各模块 `*.data.ts` 的 hook 内，不单独建查询键管理文件。
- CRUD mutation 成功后，用 `queryClient.invalidateQueries` 刷新当前列表及相关联数据（如账户操作后刷新部门树、字典操作后刷新字典缓存）。
- 所有模块共享 `defaultQueryConfig`。

```typescript
export const defaultQueryConfig = {
  staleTime: 30 * 1000,
  gcTime: 5 * 60 * 1000,
  refetchOnWindowFocus: false,
  retry: 1,
}
```

> 注意：TanStack Query v5 中缓存时间字段为 `gcTime`（旧版 `cacheTime` 已废弃）。

## 当前各模块查询键

| 模块 | 目录 | 查询键 |
|---|---|---|
| 字典 | `system/sysDict` | `['dicts', params]`、`['dict-tree']` |
| 字典数据 | `system/sysDictData` | `['dictDatas', params]`、`['dictData-tree', dictCode?]` |
| 账户 | `system/account` | `['account', params]` |
| 角色 | `system/role` | `['role', params]` |
| 部门 | `system/sysDept` | `['dept', params]` |
| 菜单 | `system/sysMenu` | `['menu', params]` |
| 配置 | `system/config` | `['config', params]` |

## 新增模块时

1. 在 `*.data.ts` 中定义查询键并使用 `useQuery` + `defaultQueryConfig`。
2. 在 mutation 的 `onSuccess` 中刷新自身列表及所有受影响的关联查询。
3. 用 `useRefreshDictData()` 刷新字典缓存（字典变更后）。
