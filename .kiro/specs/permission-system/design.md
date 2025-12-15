# 权限系统设计文档

## 概述

本文档设计了一个基于Spring Boot + Sa-Token + MyBatis-Flex的多层级权限管理系统。该系统支持部门层级管理、基于角色的权限控制、数据权限范围限制以及灵活的任务分配机制。系统采用RBAC（基于角色的访问控制）模型，结合数据权限范围控制，实现细粒度的权限管理。

## 架构

### 整体架构

```
┌─────────────────────────────────────────────────────────────┐
│                    权限系统架构                                │
├─────────────────────────────────────────────────────────────┤
│  Controller Layer (控制层)                                   │
│  ├── SysAccountController (com.ruanzh.sys.controller)       │
│  ├── SysDeptController (com.ruanzh.sys.controller)         │
│  ├── SysRoleController (com.ruanzh.sys.controller)         │
│  ├── SysMenuController (com.ruanzh.sys.controller)         │
│  └── SysPermissionController (com.ruanzh.sys.controller)   │
├─────────────────────────────────────────────────────────────┤
│  Service Layer (业务层)                                      │
│  ├── SysAccountService (com.ruanzh.sys.service)           │
│  ├── SysDeptService (com.ruanzh.sys.service)              │
│  ├── SysRoleService (com.ruanzh.sys.service)              │
│  ├── SysMenuService (com.ruanzh.sys.service)              │
│  ├── SysPermissionService (com.ruanzh.sys.service)        │
│  └── DataPermissionService (com.ruanzh.sys.service)       │
├─────────────────────────────────────────────────────────────┤
│  Security Layer (安全层)                                     │
│  ├── DataScopeAspect (数据权限切面)                          │
│  ├── PermissionUtils (权限工具类)                            │
│  ├── SaTokenUtils (认证工具类)                               │
│  └── DataScopeHandler (数据权限处理器)                       │
├─────────────────────────────────────────────────────────────┤
│  Data Layer (数据层)                                         │
│  ├── SysAccountMapper (com.ruanzh.sys.dao)                │
│  ├── SysDeptMapper (com.ruanzh.sys.dao)                   │
│  ├── SysRoleMapper (com.ruanzh.sys.dao)                   │
│  ├── SysMenuMapper (com.ruanzh.sys.dao)                   │
│  ├── SysPermissionMapper (com.ruanzh.sys.dao)             │
│  └── SysDataPermissionMapper (com.ruanzh.sys.dao)         │
├─────────────────────────────────────────────────────────────┤
│  Database Layer (数据库层)                                   │
│  ├── sys_account (用户表) - 现有表，扩展权限字段              │
│  ├── sys_dept (部门表)                                       │
│  ├── sys_role (角色表)                                       │
│  ├── sys_menu (菜单表)                                       │
│  ├── sys_permission (接口权限表)                            │
│  ├── sys_account_role (用户角色关联表)                       │
│  ├── sys_role_menu (角色菜单关联表)                          │
│  ├── sys_role_permission (角色权限关联表)                    │
│  └── sys_data_permission (数据权限表)                        │
└─────────────────────────────────────────────────────────────┘
```

### 权限控制流程

```
用户请求 → Sa-Token认证 → 获取用户权限信息 → 数据权限切面拦截 → 
SQL权限过滤 → 返回授权数据
```

## 组件和接口

### 核心组件

#### 1. 权限认证组件
- **SaTokenUtils**: 扩展现有的Sa-Token工具类，增加权限相关方法
- **PermissionUtils**: 权限检查和验证工具类
- **LoginAccount**: 扩展登录用户信息，包含完整的权限数据

#### 2. 数据权限组件
- **DataScopeAspect**: AOP切面，自动拦截带有@DataScope注解的方法
- **DataScopeHandler**: 数据权限处理器，根据用户权限生成SQL过滤条件
- **@DataScope**: 数据权限注解，标记需要进行权限过滤的方法

#### 3. 业务服务组件
- **SysAccountService**: 用户管理服务（基于现有sys_account表）
- **SysDeptService**: 部门管理服务，包含层级计算逻辑
- **SysRoleService**: 角色管理服务
- **SysMenuService**: 菜单管理服务，包含菜单树构建逻辑
- **SysPermissionService**: 接口权限管理服务
- **DataPermissionService**: 数据权限分配服务

所有服务类位于 `com.ruanzh.sys.service` 包下

### 接口设计

#### 权限检查接口
```java
public interface PermissionChecker {
    boolean hasPermission(String permission);
    boolean hasAnyPermission(String... permissions);
    boolean hasRole(String role);
    boolean hasAnyRole(String... roles);
    boolean canAccessData(String dataType, Long dataId);
    List<Long> getAccessibleDeptIds();
}
```

#### 菜单服务接口
```java
public interface MenuService {
    List<MenuVO> getUserMenuTree(Long userId);
    List<MenuVO> getAllMenuTree();
    List<String> getUserPermissions(Long userId);
    boolean hasMenuPermission(Long userId, String menuCode);
    void refreshUserMenuCache(Long userId);
}
```

#### 数据权限服务接口
```java
public interface DataPermissionService {
    void assignDataPermission(Long userId, String dataType, Long dataId, Integer permissionType);
    void revokeDataPermission(Long userId, String dataType, Long dataId);
    List<SysDataPermission> getUserDataPermissions(Long userId, String dataType);
    void batchAssignPermission(List<Long> userIds, String dataType, Long dataId, Integer permissionType);
}
```

## 数据模型

### 核心实体关系

```
SysAccount (用户) - 现有表，扩展权限字段 (com.ruanzh.sys.entity)
├── belongsTo SysDept (所属部门)
├── hasOne SysPosition (职位)
├── hasMany SysRole (角色) through sys_account_role
└── hasMany SysDataPermission (数据权限)

SysDept (部门) - (com.ruanzh.sys.entity)
├── hasMany SysDept (子部门) self-reference
├── hasMany SysAccount (部门用户)
└── hasOne SysAccount (部门主管) as leader

SysRole (角色) - (com.ruanzh.sys.entity)
├── hasMany SysAccount (用户) through sys_account_role
├── hasMany SysMenu (菜单) through sys_role_menu
└── hasMany SysPermission (接口权限) through sys_role_permission

SysMenu (菜单) - (com.ruanzh.sys.entity)
├── hasMany SysMenu (子菜单) self-reference
└── hasMany SysRole (角色) through sys_role_menu

SysPermission (接口权限) - (com.ruanzh.sys.entity)
└── hasMany SysRole (角色) through sys_role_permission
```

### 数据权限范围枚举

```java
public enum DataScopeEnum {
    ALL(1, "全部数据权限"),           // 超级管理员
    DEPT_AND_CHILD(2, "本部门及下级部门"), // 部门主管
    DEPT_ONLY(3, "本部门数据权限"),    // 部门员工
    SELF_ONLY(4, "仅本人数据权限"),    // 普通员工
    CUSTOM(5, "自定义数据权限");       // 特殊分配
}
```

## 正确性属性

*属性是一个特征或行为，应该在系统的所有有效执行中保持为真——本质上是关于系统应该做什么的正式声明。属性作为人类可读规范和机器可验证正确性保证之间的桥梁。*

### 部门管理属性

**属性 1: 部门层级一致性**
*对于任何*部门结构，当创建或修改部门时，所有部门的层级和路径信息应该与实际的父子关系保持一致
**验证: 需求 1.1, 1.5**

**属性 2: 部门主管权限自动设置**
*对于任何*用户被设置为部门主管时，该用户的isDeptLeader标记应该被设置为true，并且其管辖部门列表应该包含该部门及所有下级部门
**验证: 需求 1.2, 2.2**

**属性 3: 部门树形结构完整性**
*对于任何*部门查询操作，返回的结果应该形成完整的树形结构，且每个部门的子部门列表应该包含其所有直接下级部门
**验证: 需求 1.3**

**属性 4: 部门删除安全性**
*对于任何*部门删除操作，只有当该部门没有子部门且没有用户时，删除操作才应该成功
**验证: 需求 1.4**

### 数据权限属性

**属性 5: 部门主管数据访问范围**
*对于任何*部门主管，其数据查询结果应该包含且仅包含本部门及所有下级部门的数据
**验证: 需求 2.1, 2.4**

**属性 6: 普通员工数据访问限制**
*对于任何*普通员工，其数据查询结果应该只包含自己创建的数据和被明确分配的数据
**验证: 需求 3.1**

**属性 7: 权限分配记录完整性**
*对于任何*数据权限分配操作，系统应该创建相应的权限分配记录，包含分配者、被分配者、数据信息和时间戳
**验证: 需求 3.2, 4.1**

**属性 8: 权限过期自动回收**
*对于任何*设置了过期时间的数据权限，当到达过期时间时，该权限应该被自动标记为无效
**验证: 需求 3.4, 4.2**

### 角色权限属性

**属性 9: 多角色权限合并**
*对于任何*具有多个角色的用户，其最终权限应该是所有角色权限的并集
**验证: 需求 5.2**

**属性 10: 角色权限实时更新**
*对于任何*角色权限的修改，所有拥有该角色的用户权限应该立即反映这些变更
**验证: 需求 5.3, 7.3**

**属性 11: 权限验证一致性**
*对于任何*权限验证操作，相同的用户和权限组合应该始终返回相同的验证结果
**验证: 需求 6.2, 6.3**

### 菜单权限属性

**属性 12: 菜单树形结构完整性**
*对于任何*菜单查询操作，返回的菜单树应该保持正确的父子关系，且用户只能看到其有权限的菜单
**验证: 需求 6.2, 7.2**

**属性 13: 用户菜单权限一致性**
*对于任何*用户，其可访问的菜单应该与其角色拥有的菜单权限保持一致
**验证: 需求 5.1, 5.2**

### 安全审计属性

**属性 14: 权限变更日志完整性**
*对于任何*权限相关的变更操作，系统应该记录包含操作者、时间、变更内容的完整日志
**验证: 需求 8.1, 8.2**

**属性 15: 违规访问记录**
*对于任何*被拒绝的数据访问尝试，系统应该记录访问者、目标数据和拒绝原因
**验证: 需求 3.3, 8.3**

## 错误处理

### 权限异常体系

```java
// 基础权限异常
public class PermissionException extends RuntimeException

// 具体异常类型
public class AccessDeniedException extends PermissionException      // 访问被拒绝
public class InsufficientPermissionException extends PermissionException // 权限不足
public class DataScopeException extends PermissionException        // 数据权限异常
public class RoleNotFoundException extends PermissionException     // 角色不存在
public class DeptHierarchyException extends PermissionException   // 部门层级异常
```

### 错误处理策略

1. **权限验证失败**: 抛出具体的权限异常，记录审计日志
2. **数据权限不足**: 返回空结果集，不抛出异常，记录访问尝试
3. **部门层级错误**: 抛出部门层级异常，阻止操作执行
4. **角色配置错误**: 抛出角色异常，提供详细错误信息

## 测试策略

### 双重测试方法

本系统将采用单元测试和基于属性的测试相结合的方法：

- **单元测试**验证具体示例、边界情况和错误条件
- **基于属性的测试**验证应该在所有输入中保持的通用属性
- 两者结合提供全面覆盖：单元测试捕获具体错误，属性测试验证一般正确性

### 基于属性的测试

将使用**JUnit 5 + jqwik**作为属性测试框架，每个属性测试运行最少100次迭代。

每个基于属性的测试必须使用以下格式标记：
`**Feature: permission-system, Property {number}: {property_text}**`

每个正确性属性将通过单个基于属性的测试实现。

### 单元测试

单元测试将涵盖：
- 具体的权限验证场景
- 部门层级计算的边界情况  
- 权限分配和回收的具体流程
- 异常处理和错误恢复

### 测试数据生成

- 使用智能生成器创建有效的部门层级结构
- 生成符合业务规则的用户-角色-权限关系
- 创建时间相关的权限过期测试场景
- 模拟真实的权限分配和访问模式