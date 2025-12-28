# 代码生成器全局配置说明

## 配置项详解

### 🔧 通用基础配置（前后端共用）
- **default_author**: 默认作者名，会出现在生成的代码注释中
- **default_version**: 默认版本号，用于代码注释

### 🏗️ 后端基类配置
- **backend_base_package**: 后端基础包名，如 `com.ruanzh`，所有生成的类都会在此包下
- **backend_base_entity**: 后端基础实体类，生成的Entity会继承此类（如 `BaseEntity`）
- **backend_base_controller**: 后端基础控制器类，生成的Controller会继承此类
- **backend_base_service**: 后端基础服务接口，生成的Service会继承此接口

### 🎛️ 生成开关（简化版）
- **backend_enable**: 是否生成后端代码（总开关）
  - 启用时会生成：Entity、Controller、Service、ServiceImpl、Mapper、DTO、VO
  - 禁用时不生成任何后端代码
- **frontend_enable**: 是否生成前端代码（总开关）
  - 启用时会生成：types.ts、api.ts、Form.tsx、ListPanel.tsx、Page.tsx、hooks.ts
  - 禁用时不生成任何前端代码

### 🎨 后端代码风格配置
- **backend_use_lombok**: 是否使用Lombok注解（@Data、@Builder等）
- **backend_use_swagger**: 是否使用Swagger注解（@Schema、@Operation等）
- **backend_use_validation**: 是否使用验证注解（@NotNull、@Valid等）
- **backend_use_record_dto**: 是否使用Java Record作为DTO（而非传统Class）

### 📁 路径配置
- **backend_modules_path**: 后端模块输出路径，如 `ruan-modules`
- **frontend_modules_path**: 前端模块输出路径，如 `ruan-frontend/src/modules`

### 🚫 前端字段排除配置
- **frontend_exclude_columns**: 前端排除字段列表，这些字段不会出现在前端表单中，多个用逗号分隔

## frontend_exclude_columns 详细说明

`frontend_exclude_columns` 用于指定哪些字段不参与前端表单生成，通常包括：

### 默认排除字段
```
id,created,created_by,updated,updated_by,version
```

### 各字段说明
- **id**: 主键，通常自动生成，不需要用户输入
- **created**: 创建时间，系统自动设置
- **created_by**: 创建人ID，系统自动设置
- **updated**: 更新时间，系统自动设置  
- **updated_by**: 更新人ID，系统自动设置
- **version**: 乐观锁版本号，系统自动管理

### 自定义排除字段
您可以根据业务需要添加其他字段，例如：
```
id,created,created_by,updated,updated_by,version,deleted,tenant_id
```

### 排除字段的影响
被排除的字段：
- ✅ 仍会在Entity中定义
- ✅ 仍会在数据库操作中处理
- ❌ 不会出现在CreateDto和UpdateDto中
- ❌ 不会出现在前端表单中
- ❌ 不会作为查询条件

## backend_use_record_dto 说明

这个配置控制DTO的生成方式：

### 启用Record (推荐)
```java
// 生成Java Record格式的DTO
public record SysAccountCreateDto(
    @NotBlank String loginName,
    @NotBlank String password,
    @Email String email
) {}
```

### 禁用Record (传统方式)
```java
// 生成传统Class格式的DTO
@Data
public class SysAccountCreateDto {
    @NotBlank
    private String loginName;
    
    @NotBlank
    private String password;
    
    @Email
    private String email;
}
```

### Record的优势
- 🔒 **不可变性**: 天然线程安全
- 📝 **简洁代码**: 自动生成构造器、getter、equals、hashCode
- ⚡ **性能更好**: 内存占用更少，序列化更快
- 🛡️ **类型安全**: 编译时检查，减少运行时错误

## 前端生成说明

前端代码生成是统一的，不需要细分控制。当启用前端生成时，会生成：

- **types.ts**: TypeScript类型定义
- **api.ts**: API服务层
- **Form.tsx**: 表单组件
- **ListPanel.tsx**: 列表组件  
- **Page.tsx**: 页面组件
- **hooks.ts**: 自定义Hooks
- **index.ts**: 模块导出文件

## 后端生成说明

后端代码生成也是统一的，当启用后端生成时，会生成完整的分层架构：

- **Entity**: 数据库实体类
- **Controller**: REST API控制器
- **Service**: 业务服务接口
- **ServiceImpl**: 业务服务实现
- **Mapper**: 数据访问层
- **DTO**: 数据传输对象（CreateDto、UpdateDto、QueryDto）
- **VO**: 视图对象

## 配置建议

### 开发环境推荐配置
- 启用后端和前端生成开关（backend_enable、frontend_enable）
- 使用Record DTO（backend_use_record_dto）现代化开发
- 启用Lombok、Swagger、Validation（backend_use_lombok、backend_use_swagger、backend_use_validation）
- 设置合适的前端排除字段（frontend_exclude_columns）

### 生产环境注意事项
- 确保基类路径正确
- 验证输出路径权限
- 测试生成的代码编译通过

## 简化说明

相比之前的版本，新的全局配置进行了以下简化：

1. **移除后端细分控制**: 不再单独控制Entity、Controller、Service等的生成，统一由`backend_enable`控制
2. **移除模板配置**: 模板固定，不再提供配置选项
3. **前端统一生成**: 前端代码要么全部生成，要么全部不生成，不提供细分控制
4. **专注核心配置**: 保留最重要的配置项，移除复杂的细节控制
5. **配置项前缀化**: 添加前缀区分前后端配置
   - `backend_` 前缀：后端专用配置
   - `frontend_` 前缀：前端专用配置
   - 无前缀：前后端共用配置
6. **移除表前缀处理**: 因为前端生成时每次都是生成指定表，不需要表前缀过滤
7. **明确排除字段用途**: `frontend_exclude_columns`明确表示这是前端表单生成时使用的排除字段
8. **简化字段名**: 移除冗余后缀，如`_class`、`_generation`等，使配置更简洁

这样的简化使配置更加清晰易懂，减少了配置复杂度，同时保持了足够的灵活性。通过前缀化的配置项命名，可以更好地区分哪些配置用于后端，哪些用于前端，哪些是通用配置。