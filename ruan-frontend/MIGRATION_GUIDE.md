# React Query 数据刷新问题修复指南

## 概述

我们修复了React Query数据刷新不一致的问题，采用最简单直接的方案：
- **直接在hooks中写死查询键** - 不需要额外的管理文件
- **统一的配置** - 只提供一个通用的配置对象
- **确保相关数据刷新** - 在mutation的onSuccess中刷新所有相关查询

## 已完成修复的模块

✅ **字典管理** (`src/modules/system/dict/`)
- 查询键：`['dicts', params]`, `['dict-tree']`
- 新增、修改、删除后自动刷新相关数据

✅ **字典数据管理** (`src/modules/system/dictData/`)
- 查询键：`['dictDatas', params]`, `['dictData-tree', dictCode?]`, `['dictData-by-type', dictCode]`
- 支持按字典类型过滤，操作后自动刷新

✅ **列配置管理** (`src/modules/dev/columnConfig/`)
- 查询键：`['columnConfig', params]`
- 操作后自动刷新列表数据

✅ **表配置管理** (`src/modules/dev/tableConfig/`)
- 查询键：`['tableConfig', params]`, `['database', 'tables']`
- 支持表结构查询，操作后自动刷新

✅ **账户管理** (`src/modules/system/account/`)
- 查询键：`['account', params]`
- 账户操作会同时刷新部门树数据（因为可能影响部门统计）

## 解决方案特点

### 1. 简单直接
```typescript
// 直接写死查询键，简单明了
export function useDictTableData(queryParams: DictQueryDto) {
  return useQuery({
    queryKey: ['dicts', queryParams],
    queryFn: () => dictApi.getList(queryParams),
    ...defaultQueryConfig,
  })
}
```

### 2. 统一配置
```typescript
// 只有一个通用配置，所有模块共享
import { defaultQueryConfig } from '@/modules/commons/utils/query-utils'

export const defaultQueryConfig = {
  staleTime: 30 * 1000, // 30秒内不重新获取
  cacheTime: 5 * 60 * 1000, // 5分钟缓存时间
  refetchOnWindowFocus: false, // 窗口聚焦时不自动刷新
  retry: 1, // 失败时重试1次
}
```

### 3. 确保数据刷新
```typescript
// 在mutation的onSuccess中刷新相关查询
export function useCreateDict() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictCreateDto) => dictApi.create(data),
    onSuccess: () => {
      toast.success('创建字典成功')
      // 刷新相关查询
      queryClient.invalidateQueries({ queryKey: ['dicts'] })
      queryClient.invalidateQueries({ queryKey: ['dict-tree'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建字典失败')
    },
  })
}
```

## 待修复的模块

### 🔄 高优先级

1. **部门管理** (`src/modules/system/sysDept/`)
   - 当前使用自定义的useTableData hook
   - 需要迁移到React Query

2. **角色管理** (`src/modules/system/role/`)
   - 当前查询键：`['role', params]`
   - 已使用React Query，只需检查数据刷新逻辑

### 🔄 中优先级

3. **菜单管理** (`src/modules/system/menu/`)
   - 当前使用自定义的useTableData hook
   - 需要完全迁移到React Query

4. **系统配置** (`src/modules/system/config/`)
   - 当前查询键：`['config', params]`
   - 已使用React Query，只需检查数据刷新逻辑

## 迁移步骤（针对未修复的模块）

### 1. 检查当前实现
- 如果已使用React Query，只需检查mutation的onSuccess是否正确刷新数据
- 如果使用自定义useTableData，需要完全迁移

### 2. 迁移到React Query（如果需要）
```typescript
// 旧的方式（使用自定义hook）
const {
  data,
  total,
  loading,
  error,
  updateParams,
} = useTableData(queryParams)

// 新的方式（使用React Query）
const {
  data: queryResult,
  isLoading: loading,
  error,
} = useQuery({
  queryKey: ['moduleName', queryParams],
  queryFn: () => api.getList(queryParams),
  ...defaultQueryConfig,
})

const data = queryResult?.data?.records || []
const total = queryResult?.data?.totalRow || 0
```

### 3. 确保mutation刷新数据
```typescript
export function useCreateModule() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: CreateDto) => api.create(data),
    onSuccess: () => {
      toast.success('创建成功')
      // 刷新相关查询
      queryClient.invalidateQueries({ queryKey: ['moduleName'] })
      // 如果影响其他模块，也要刷新
      queryClient.invalidateQueries({ queryKey: ['relatedModule'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建失败')
    },
  })
}
```

## 验证修复效果

1. **数据刷新测试**：
   - 新增一条记录，检查列表是否立即更新 ✅
   - 修改一条记录，检查列表和详情是否立即更新 ✅
   - 删除一条记录，检查列表是否立即更新 ✅

2. **关联数据刷新测试**：
   - 账户操作后，部门树是否更新 ✅
   - 字典操作后，字典树是否更新 ✅

## 总结

通过这个简单直接的方案，我们解决了数据刷新问题：
- ✅ 不需要复杂的查询键管理文件
- ✅ 不需要学习新的API
- ✅ 直接在hooks中写死查询键，简单明了
- ✅ 确保所有相关数据都会被刷新
- ✅ 用户操作后立即看到最新数据

现在用户在进行新增、修改、删除操作后，相关页面的数据会立即刷新，无需手动刷新页面。