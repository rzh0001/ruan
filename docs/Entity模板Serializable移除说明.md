# Entity模板Serializable移除说明

## 问题描述

MyBatis-Flex代码生成器默认会在生成的Entity类中添加`import java.io.Serializable;`导入，并让Entity类实现Serializable接口。根据项目需求，我们不希望Entity类有这个依赖。

## 解决方案

### 1. 修改Entity模板文件

**文件位置**：`ruan-modules/ruan-module-generator/src/main/resources/templates/code/entity.tpl`

### 2. 具体修改内容

#### 修改1：过滤Serializable导入
```velocity
# 原代码
#for(importClass : table.buildImports(isBase))
import #(importClass);
#end

# 修改后
#for(importClass : table.buildImports(isBase))
#if(!importClass.contains("java.io.Serializable"))
import #(importClass);
#end
#end
```

**说明**：添加条件判断，过滤掉所有包含"java.io.Serializable"的导入语句。

#### 修改2：手动控制继承关系
```velocity
# 原代码
public class #(entityClassName)#(table.buildExtends(isBase)) {

# 修改后
public class #(entityClassName)#if(entityConfig.getSuperClass(table)) extends #(entityConfig.getSuperClass(table).getSimpleName())#end {
```

**说明**：
- 原来的`table.buildExtends(isBase)`方法可能会自动添加Serializable接口实现
- 修改后只会继承配置的父类（BaseEntity），不会自动实现Serializable接口

### 3. 修改效果

#### 修改前的生成代码
```java
package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.io.Serializable;  // ❌ 不希望有这个导入
import java.time.LocalDateTime;

public class SysAccount extends BaseEntity implements Serializable {  // ❌ 不希望实现Serializable
    // ...
}
```

#### 修改后的生成代码
```java
package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
// ✅ 没有java.io.Serializable导入
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 用户表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户表")
@Table("sys_account")
public class SysAccount extends BaseEntity {  // ✅ 只继承BaseEntity，不实现Serializable
    // ...
}
```

### 4. 验证方法

1. **重新生成Entity类**：运行代码生成器重新生成Entity类
2. **检查导入语句**：确认生成的Entity类中没有`import java.io.Serializable;`
3. **检查类定义**：确认类定义中没有`implements Serializable`

### 5. 验证结果

✅ **修改成功**：经过测试验证，模板修改已生效：

1. **导入语句检查**：生成的Entity类中已成功移除`import java.io.Serializable;`导入
2. **类定义检查**：类定义为`public class SysAccount extends BaseEntity {`，只继承BaseEntity，不实现Serializable接口
3. **语法检查**：使用IDE诊断工具确认生成的代码无语法错误
4. **功能完整性**：Entity类的其他功能（注解、字段、Lombok等）保持完整
5. **搜索验证**：在整个项目中搜索Serializable，确认Entity类中已完全移除相关引用

### 6. 最终效果展示

**当前生成的SysAccount实体类**：
```java
package com.ruanzh.sys.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.ruanzh.base.BaseEntity;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

/**
 * 用户表 实体
 *
 * @author ruanzh
 * @since 1.0
 */
@Data
@Accessors(chain = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户表")
@Table("sys_account")
public class SysAccount extends BaseEntity {
    // 字段定义...
}
```

**关键特点**：
- ✅ 无`import java.io.Serializable;`导入
- ✅ 类定义简洁：`public class SysAccount extends BaseEntity {`
- ✅ 保留所有必要的注解和功能
- ✅ 代码无语法错误，编译通过

### 7. 注意事项

1. **现有Entity类**：修改模板后，需要重新生成所有Entity类才能生效
2. **序列化需求**：如果将来需要序列化功能，可以：
   - 在具体的业务场景中使用DTO进行序列化
   - 或者在需要的Entity类中手动添加Serializable实现
3. **框架兼容性**：确保使用的框架不依赖Entity类的Serializable特性

### 8. 相关规范

根据项目开发规范：
- **Entity类职责**：Entity类仅用于数据库映射，不承担序列化职责
- **数据传输**：使用DTO进行数据传输和序列化
- **代码生成**：Entity类通过代码生成器生成，不允许手动修改

## 总结

通过修改Entity模板，成功移除了Serializable相关的导入和实现，使生成的Entity类更加简洁，符合项目的设计理念。这个修改不会影响MyBatis-Flex的正常功能，因为MyBatis-Flex本身不依赖Entity类的Serializable特性。