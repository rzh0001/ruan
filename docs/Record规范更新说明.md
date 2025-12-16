# Java Record规范更新说明

## 更新概述

本次更新将项目的DTO和VO规范现代化，引入Java Record作为首选的数据传输对象实现方式。

## 主要变更

### 1. 开发规范更新

**文件**：`.kiro/steering/SpringBoot开发规范.md`

**新增内容**：
- DTO和VO使用规范章节
- Java Record优先使用原则
- Record与传统Class的使用场景对比
- 数据转换最佳实践
- 性能和兼容性考虑

### 2. 代码生成器模板更新

**已有模板**：
- `createDto.tpl` - 创建DTO模板（已是Record格式）
- `updateDto.tpl` - 更新DTO模板（已是Record格式）

**新增模板**：
- `queryDto.tpl` - 查询DTO模板
- `vo.tpl` - 视图对象模板

**更新模板**：
- `controller.tpl` - 控制器模板，添加Record转换注释

### 3. API端点规范化

**前端API调用更新**：
- 统一使用RESTful风格的端点
- 移除冗余的路径段（如`/add`、`/remove`、`/getInfo`）

**端点对照表**：
| 操作 | 旧端点 | 新端点 | HTTP方法 |
|------|--------|--------|----------|
| 创建 | `/api/sysAccount/add` | `/api/sysAccount` | POST |
| 删除 | `/api/sysAccount/remove/{id}` | `/api/sysAccount/{id}` | DELETE |
| 更新 | `/api/sysAccount/update` | `/api/sysAccount` | PUT |
| 详情 | `/api/sysAccount/getInfo/{id}` | `/api/sysAccount/{id}` | GET |
| 列表 | `/api/sysAccount/list` | `/api/sysAccount` | GET |
| 分页 | `/api/sysAccount/page` | `/api/sysAccount/page` | GET |

## Record使用优势

### 1. 不可变性
- Record实例创建后不可修改
- 线程安全，无需额外同步
- 减少并发问题

### 2. 简洁性
- 自动生成构造器、getter、equals、hashCode、toString
- 减少样板代码
- 提高代码可读性

### 3. 性能优势
- 更少的内存占用
- 更快的序列化/反序列化
- 更好的JVM优化

### 4. 类型安全
- 编译时类型检查
- 减少运行时错误
- 更好的IDE支持

## 使用示例

### Record DTO
```java
/**
 * 系统账户创建DTO
 */
public record SysAccountCreateDto(
    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 20, message = "登录名长度必须在3-20个字符之间")
    String loginName,
    
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    String password,
    
    @Email(message = "邮箱格式不正确")
    String email,
    
    @NotNull(message = "部门ID不能为空")
    Long deptId
) {
    // 紧凑构造器：数据预处理
    public SysAccountCreateDto {
        if (loginName != null) {
            loginName = loginName.trim().toLowerCase();
        }
    }
}
```

### Record VO
```java
/**
 * 系统账户视图对象
 */
public record SysAccountVO(
    Long id,
    String loginName,
    String nickname,
    String email,
    String phone,
    Long deptId,
    String deptName,
    Integer status,
    LocalDateTime lastLoginTime,
    LocalDateTime created,
    String createdBy,
    LocalDateTime updated,
    String updatedBy
) {}
```

### 数据转换
```java
// Record到Entity转换
public SysAccount createAccount(SysAccountCreateDto createDto) {
    SysAccount account = new SysAccount();
    account.setLoginName(createDto.loginName());
    account.setPassword(passwordEncoder.encode(createDto.password()));
    account.setEmail(createDto.email());
    account.setDeptId(createDto.deptId());
    return account;
}

// Entity到Record转换
public SysAccountVO toVO(SysAccount entity) {
    return new SysAccountVO(
        entity.getId(),
        entity.getLoginName(),
        entity.getNickname(),
        entity.getEmail(),
        entity.getPhone(),
        entity.getDeptId(),
        entity.getDept() != null ? entity.getDept().getName() : null,
        entity.getStatus(),
        entity.getLastLoginTime(),
        entity.getCreated(),
        entity.getCreatedBy(),
        entity.getUpdated(),
        entity.getUpdatedBy()
    );
}
```

## 兼容性说明

### Java版本要求
- **最低要求**：Java 14（预览特性）
- **推荐版本**：Java 16+（正式特性）
- **当前项目**：Java 25（完全支持）

### 框架支持
- **Spring Boot**：3.0+完全支持Record
- **Jackson**：2.12+支持Record序列化
- **Bean Validation**：完全支持Record验证
- **MyBatis-Flex**：支持Record作为参数和返回值

### 工具支持
- **IDE**：IntelliJ IDEA 2020.3+、Eclipse 2021-03+
- **构建工具**：Maven 3.6+、Gradle 6.7+
- **代码生成**：MyBatis-Flex代码生成器支持Record模板

## 迁移建议

### 新项目
- 直接使用Record定义所有DTO和VO
- 使用代码生成器生成Record格式的代码

### 现有项目
- 逐步迁移：新功能使用Record
- 重构时将传统Class改为Record
- 保持向后兼容性

### 特殊情况
- 需要继承时使用传统Class
- 需要可变性时使用传统Class
- 复杂业务逻辑时考虑传统Class

## 注意事项

1. **BeanUtils不支持Record**：需要手动转换或使用MapStruct
2. **序列化配置**：确保Jackson配置支持Record
3. **验证注解**：Record组件上的验证注解正常工作
4. **文档生成**：Swagger/OpenAPI完全支持Record
5. **测试支持**：JUnit和Mockito支持Record测试

## 后续计划

1. **完善代码生成器**：优化Record模板
2. **添加MapStruct支持**：自动生成转换器
3. **性能测试**：验证Record性能优势
4. **培训文档**：编写Record使用指南
5. **最佳实践**：总结Record使用经验

## 总结

本次更新将项目的数据传输对象现代化，引入Java Record提供更好的性能、安全性和开发体验。通过规范化的使用指南和代码生成器支持，确保团队能够高效地使用这一现代特性。