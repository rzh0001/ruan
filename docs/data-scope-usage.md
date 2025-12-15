# 数据权限系统使用指南

## 概述

数据权限系统通过AOP切面和MyBatis拦截器实现透明的数据权限过滤，支持基于部门层级和用户角色的细粒度权限控制。

## 核心组件

### 1. @DataScope 注解

用于标记需要进行数据权限过滤的方法：

```java
@DataScope(deptAlias = "dept_id", userAlias = "create_by")
public List<SysAccount> getAccountsWithDataScope() {
    // 查询逻辑
}
```

**注解参数：**
- `value`: 数据权限字段名称，默认为 "create_by"
- `deptAlias`: 部门字段名称，默认为 "dept_id"  
- `userAlias`: 用户字段名称，默认为 "create_by"
- `enabled`: 是否启用数据权限过滤，默认为 true

### 2. DataScopeAspect 切面

自动拦截带有 @DataScope 注解的方法，在方法执行前设置数据权限条件。

### 3. DataScopeHandler 处理器

根据用户权限范围生成相应的SQL过滤条件：

- **ALL (1)**: 超级管理员，无权限限制
- **DEPT_AND_CHILD (2)**: 本部门及下级部门数据
- **DEPT_ONLY (3)**: 仅本部门数据  
- **SELF_ONLY (4)**: 仅本人数据
- **CUSTOM (5)**: 自定义数据权限

### 4. DataScopeInterceptor 拦截器

MyBatis拦截器，自动在SQL查询中添加权限过滤条件。

## 使用方法

### 1. 在Service方法上添加注解

```java
@Service
public class SysAccountServiceImpl implements SysAccountService {
    
    @DataScope(deptAlias = "dept_id", userAlias = "create_by")
    public List<SysAccount> getAccountsWithDataScope() {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_ACCOUNT.STATUS.ne(STATUS_BLOCKED))
                .orderBy(SYS_ACCOUNT.CREATE_TIME.desc());
        
        return accountMapper.selectListByQuery(queryWrapper);
    }
}
```

### 2. 在Controller中调用

```java
@RestController
public class SysAccountController {
    
    @GetMapping("listWithDataScope")
    public List<SysAccount> listWithDataScope() {
        return sysAccountService.getAccountsWithDataScope();
    }
}
```

### 3. 使用工具类进行权限检查

```java
// 检查是否可以访问指定数据
boolean canAccess = DataScopeUtils.canAccessData(dataCreatorId, dataDeptId);

// 检查当前用户权限范围
String description = DataScopeUtils.getDataScopeDescription();

// 获取可访问的部门ID列表
List<Long> deptIds = DataScopeUtils.getAccessibleDeptIds();
```

## 权限范围说明

### 超级管理员 (ALL)
- 可以查看所有数据
- 不会添加任何SQL过滤条件

### 部门主管 (DEPT_AND_CHILD)  
- 可以查看本部门及所有下级部门的数据
- 可以查看自己创建的数据
- SQL条件：`(dept_id IN (1,2,3) OR create_by = userId)`

### 部门员工 (DEPT_ONLY)
- 可以查看本部门的数据
- 可以查看自己创建的数据  
- SQL条件：`(dept_id = deptId OR create_by = userId)`

### 普通员工 (SELF_ONLY)
- 只能查看自己创建的数据
- SQL条件：`create_by = userId`

### 自定义权限 (CUSTOM)
- 基于sys_data_permission表的具体权限分配
- 可以扩展实现复杂的权限逻辑

## 注意事项

1. **数据库字段要求**：
   - 数据表需要包含 `create_by` 字段（数据创建者）
   - 数据表需要包含 `dept_id` 字段（所属部门）

2. **用户权限信息**：
   - 用户登录时需要加载完整的权限信息到 LoginAccount
   - 包括 dataScope、deptId、managedDeptIds 等字段

3. **性能考虑**：
   - 权限过滤在SQL层面进行，性能较好
   - 建议在相关字段上建立索引

4. **线程安全**：
   - 使用ThreadLocal存储权限条件，线程安全
   - 请求结束后会自动清理

## 扩展开发

### 自定义权限处理器

可以扩展 DataScopeHandler 实现更复杂的权限逻辑：

```java
@Component
public class CustomDataScopeHandler extends DataScopeHandler {
    
    @Override
    protected String generateCustomCondition(LoginAccount loginAccount, DataScope dataScope) {
        // 实现自定义权限逻辑
        return "custom_condition";
    }
}
```

### 集成到现有业务

1. 在现有的Service方法上添加 @DataScope 注解
2. 确保数据表包含必要的权限字段
3. 在用户登录时加载权限信息
4. 测试验证权限过滤效果

## 示例代码

完整的使用示例请参考：
- `SysAccountServiceImpl.getAccountsWithDataScope()`
- `SysAccountController.listWithDataScope()`
- `DataScopeTest` 测试用例