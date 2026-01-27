# 带清除图标的选择控件

## 概述

`SelectWithClearIcon` 是一个增强的选择控件，具有以下特性：
- 未选中时显示下拉箭头图标
- 选中后显示删除图标，点击可清除选择
- 基于 Radix UI Select 构建，保持无障碍性
- 支持键盘导航和屏幕阅读器

## 组件结构

```
SelectWithClearIcon/
├── select-with-clear-icon.tsx    # 底层UI组件
├── SelectWithClearIcon.tsx       # 高级封装组件
└── SelectWithClearIconField.tsx  # 表单字段组件
```

## 基础使用

### 1. 直接使用封装组件

```tsx
import { SelectWithClearIconComponent } from "@/components/SelectWithClearIcon"

const options = [
  { value: "apple", label: "苹果" },
  { value: "banana", label: "香蕉" },
  { value: "orange", label: "橙子" },
]

function MyComponent() {
  const [value, setValue] = useState<string | undefined>()

  return (
    <SelectWithClearIconComponent
      value={value}
      onValueChange={setValue}
      placeholder="请选择水果..."
      options={options}
    />
  )
}
```

### 2. 在表单中使用

```tsx
import { SelectWithClearIconField } from "@/components/form/SelectWithClearIconField"

function MyForm() {
  const [category, setCategory] = useState<string | undefined>()

  return (
    <SelectWithClearIconField
      label="任务类别"
      value={category}
      onValueChange={setCategory}
      placeholder="请选择类别"
      options={categoryOptions}
      required
      error={errors.category}
      description="选择任务的类别"
    />
  )
}
```

## API 参考

### SelectWithClearIconComponent Props

| 属性 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `value` | `string \| undefined` | - | 当前选中的值 |
| `onValueChange` | `(value: string \| undefined) => void` | - | 值变化回调 |
| `placeholder` | `string` | "请选择..." | 占位符文本 |
| `options` | `Option[]` | - | 选项数组 |
| `disabled` | `boolean` | `false` | 是否禁用 |
| `className` | `string` | - | 自定义样式类 |
| `size` | `"sm" \| "default"` | `"default"` | 组件大小 |

### SelectWithClearIconField Props

继承 `SelectWithClearIconComponent` 的所有属性，额外包含：

| 属性 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `label` | `string` | - | 字段标签 |
| `required` | `boolean` | `false` | 是否必填 |
| `error` | `string` | - | 错误信息 |
| `description` | `string` | - | 字段描述 |

### Option 接口

```tsx
interface Option {
  value: string      // 选项值
  label: string      // 显示文本
  disabled?: boolean // 是否禁用
}
```

## 功能特性

### 1. 图标状态切换

- **未选中状态**：显示下拉箭头图标 (ChevronDown)
- **已选中状态**：显示删除图标 (X)

### 2. 交互行为

- 点击选择框主体区域：打开/关闭下拉列表
- 点击删除图标：清除当前选择，不会打开下拉列表
- 删除图标有悬停效果：`hover:bg-accent hover:text-accent-foreground`

### 3. 无障碍支持

- 支持键盘导航 (Tab, Enter, Arrow keys)
- 支持屏幕阅读器
- 正确的 ARIA 属性
- 删除按钮有 `title` 属性提示

### 4. 样式定制

组件使用 Tailwind CSS 类名，支持通过 `className` 属性自定义样式：

```tsx
<SelectWithClearIconComponent
  className="w-full max-w-xs"
  // ... 其他属性
/>
```

## 使用场景

### 1. 基础选择

适用于需要清除功能的单选场景：

```tsx
// 用户偏好设置
<SelectWithClearIconComponent
  value={theme}
  onValueChange={setTheme}
  placeholder="选择主题"
  options={themeOptions}
/>
```

### 2. 表单字段

在表单中使用，支持验证和错误显示：

```tsx
<SelectWithClearIconField
  label="部门"
  value={department}
  onValueChange={setDepartment}
  options={departmentOptions}
  required
  error={errors.department}
/>
```

### 3. 筛选条件

在搜索或筛选界面中使用：

```tsx
<SelectWithClearIconComponent
  value={statusFilter}
  onValueChange={setStatusFilter}
  placeholder="筛选状态"
  options={statusOptions}
/>
```

## 最佳实践

### 1. 选项数据管理

```tsx
// 推荐：使用常量定义选项
const STATUS_OPTIONS = [
  { value: "active", label: "启用" },
  { value: "inactive", label: "禁用" },
] as const

// 推荐：从API获取动态选项
const [options, setOptions] = useState<Option[]>([])

useEffect(() => {
  fetchOptions().then(setOptions)
}, [])
```

### 2. 表单集成

```tsx
// 推荐：与表单库集成
import { useForm } from "react-hook-form"

function MyForm() {
  const { register, setValue, watch } = useForm()
  const categoryValue = watch("category")

  return (
    <SelectWithClearIconField
      value={categoryValue}
      onValueChange={(value) => setValue("category", value)}
      // ... 其他属性
    />
  )
}
```

### 3. 性能优化

```tsx
// 推荐：使用 useMemo 优化大量选项
const options = useMemo(() => 
  rawData.map(item => ({
    value: item.id,
    label: item.name,
    disabled: !item.active
  })), [rawData]
)
```

## 测试页面

项目中提供了完整的测试页面：

1. **基础功能测试**: `/test-select-with-clear-icon`
   - 演示基础使用方法
   - 展示图标状态切换
   - 多种场景示例

2. **表单集成测试**: `/test-form-with-clear-icon`
   - 演示在表单中的使用
   - 表单验证集成
   - 实时数据预览

3. **修复验证测试**: `/test-clear-fix`
   - 验证删除按钮修复效果
   - 测试清空逻辑
   - 实时状态监控

4. **组件对比展示**: `/dev/components`
   - 与现有组件的对比
   - 功能特性展示
   - 交互演示

## 技术实现

### 1. 核心逻辑

```tsx
// 图标状态判断 - 修复后
const hasValue = Boolean(value && value !== "" && value !== undefined)

// 清除功能 - 修复后
const handleClear = (e: React.MouseEvent) => {
  e.preventDefault()
  e.stopPropagation()
  onValueChange?.(undefined)
}

// 值变化处理 - 确保空字符串转换为 undefined
const handleValueChange = (newValue: string) => {
  onValueChange?.(newValue === "" ? undefined : newValue)
}

// 确保传给 Radix UI 的值是正确的
const selectValue = hasValue ? value : ""
```

### 2. 样式实现

```tsx
// 条件渲染图标 - 最终修复：删除按钮独立于 Trigger
return (
  <div className="relative">
    <SelectPrimitive.Trigger
      className={cn(
        "flex h-9 w-full items-center justify-between...",
        hasValue && "pr-8", // 为删除按钮留出空间
        className
      )}
      {...props}
    >
      <div className="flex-1 text-left truncate">
        {children}
      </div>
      
      {!hasValue && (
        <SelectPrimitive.Icon asChild>
          <ChevronDownIcon className="h-4 w-4 opacity-50" />
        </SelectPrimitive.Icon>
      )}
    </SelectPrimitive.Trigger>
    
    {hasValue && (
      <button
        type="button"
        className="absolute right-2 top-1/2 -translate-y-1/2 flex items-center justify-center w-4 h-4 cursor-pointer hover:bg-accent hover:text-accent-foreground rounded-sm transition-colors z-10"
        onClick={handleClear}
        onMouseDown={(e) => e.preventDefault()}
        title="清除选择"
      >
        <X className="h-3 w-3" />
      </button>
    )}
  </div>
)
```

### 3. 问题修复说明

#### 问题1: 删除按钮点击后弹出下拉框
**根本原因**: 删除按钮位于 `SelectPrimitive.Trigger` 内部，无论如何阻止事件冒泡都会触发 Trigger 的点击事件
**最终解决方案**: 
- 将删除按钮完全移出 `SelectPrimitive.Trigger`
- 使用绝对定位 (`absolute`) 将删除按钮覆盖在 Trigger 上方
- 为删除按钮添加 `z-10` 确保在最上层
- 在 Trigger 上添加 `pr-8` 为删除按钮预留空间

#### 问题2: 清空后文本显示异常
**原因**: Radix UI Select 对 `undefined` 值处理不当
**解决方案**:
- 确保传给 Select 的值是有效的字符串或空字符串
- 在值变化时正确转换空字符串为 `undefined`
- 使用 `hasValue` 状态正确判断是否显示占位符

## 注意事项

1. **事件冒泡**：删除图标的点击事件会阻止冒泡，避免触发下拉列表
2. **类型安全**：使用 TypeScript 确保类型安全
3. **无障碍性**：保持 Radix UI 的无障碍特性
4. **性能**：大量选项时考虑虚拟滚动或分页加载
5. **兼容性**：与现有的 shadcn/ui 组件保持一致的设计语言

## 更新日志

### v1.0.2 (2025-01-27)
- 🐛 **重要修复**: 彻底解决删除按钮点击弹出下拉框的问题
- ✨ 重新设计组件结构，删除按钮独立于 Select Trigger
- 🎨 使用绝对定位优化删除按钮布局
- 🔧 改进样式处理，确保视觉效果一致

### v1.0.1 (2025-01-27)
- 🐛 修复删除按钮点击后弹出下拉框的问题
- 🐛 修复清空后文本显示异常的问题
- ✨ 改进删除按钮的事件处理逻辑
- 🔧 优化数据清除逻辑，确保正确处理 undefined 值

### v1.0.0 (2025-01-27)
- 🎉 初始版本发布
- ✨ 支持图标状态切换
- 🔧 提供基础组件和表单字段组件
- 📝 完整的 TypeScript 类型支持
- ♿ 无障碍访问支持