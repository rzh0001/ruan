# 表单字段组件

这个目录包含了所有的表单字段组件，每个组件都是独立的文件，遵循单一职责原则。

## 最佳实践

### ✅ 推荐的导入方式

```typescript
// 推荐：直接从具体组件导入
import { TextField, SelectField, NumberField } from '@/modules/commons/components/form-fields'

// 或者更具体的导入
import { TextField } from '@/modules/commons/components/form-fields/TextField'
import { SelectField } from '@/modules/commons/components/form-fields/SelectField'
```

### ⚠️ 兼容性导入（不推荐）

```typescript
// 为了向后兼容，仍然支持从 FormField 导入，但不推荐
import { TextField, SelectField } from '@/modules/commons/components/FormField'
```

## 组件列表

- **TextField** - 文本输入字段
- **NumberField** - 数字输入字段
- **TextareaField** - 多行文本输入字段
- **SelectField** - 下拉选择字段
- **CheckboxField** - 复选框字段
- **IconField** - 图标选择字段
- **ImageUploadField** - 图片上传字段
- **DictSelectField** - 字典选择字段

## 设计原则

1. **单一职责** - 每个组件只负责一种输入类型
2. **独立文件** - 每个组件都在独立的文件中，便于维护和测试
3. **统一接口** - 所有组件都遵循相同的 props 接口规范
4. **类型安全** - 完整的 TypeScript 类型支持
5. **可复用** - 组件设计为通用，可在任何表单中使用

## 使用示例

```typescript
import { useForm } from 'react-hook-form'
import { TextField, SelectField, NumberField } from '@/modules/commons/components/form-fields'

function MyForm() {
  const form = useForm()
  
  return (
    <Form {...form}>
      <form>
        <TextField
          control={form.control}
          name="name"
          label="姓名"
          required
          placeholder="请输入姓名"
        />
        
        <SelectField
          control={form.control}
          name="type"
          label="类型"
          options={[
            { label: '选项1', value: 1 },
            { label: '选项2', value: 2 },
          ]}
        />
        
        <NumberField
          control={form.control}
          name="age"
          label="年龄"
          placeholder="请输入年龄"
        />
      </form>
    </Form>
  )
}
```

## 扩展新组件

当需要添加新的表单字段类型时：

1. 在此目录下创建新的组件文件
2. 遵循现有组件的接口规范
3. 在 `index.ts` 中添加导出
4. 更新此 README 文档