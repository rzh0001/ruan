# 前后端API端点修复记录

## 问题描述

前后端API端点不一致导致前端无法正常调用后端接口：

- **前端请求**：`/api/system/account/list`
- **后端提供**：`/api/sysAccount/list`

## 解决方案

根据新的开发规范，采用以下解决方案：

### 1. 临时修复（已完成）

修改前端API调用，使其与当前后端生成的接口保持一致：

**修改文件**：`ruan-web/src/api/system/account.ts`

**修改内容**：
- `getAccountList`: `/api/system/account/list` → `/api/sysAccount/list`
- `getAccountById`: `/api/system/account/{id}` → `/api/sysAccount/getInfo/{id}`
- `createAccount`: `/api/system/account` → `/api/sysAccount/add`
- `updateAccount`: `/api/system/account` → `/api/sysAccount/update`
- `deleteAccount`: `/api/system/account/{id}` → `/api/sysAccount/remove/{id}`

### 2. 长期解决方案

按照新的开发规范，应该：

1. **修改代码生成器模板**
   - 统一API路径格式为：`/api/system/{module}`
   - 确保生成的Controller符合Spring Boot开发规范
   - 自动添加@Valid注解和中文注释

2. **重新生成后端代码**
   - 使用更新后的模板重新生成SysAccountController
   - 确保API路径为：`/api/system/account`
   - 保证前后端API路径完全一致

3. **恢复前端API调用**
   - 将前端API路径改回：`/api/system/account`
   - 确保前后端完全对应

## 开发规范更新

### 代码生成器管理规范

1. **禁止手动修改生成的代码**
   - Entity、Controller、Mapper等均通过代码生成器生成
   - 严禁手动修改生成的代码
   - 保证开发速度和代码一致性

2. **业务逻辑扩展**
   - 复杂业务逻辑通过独立的BusinessService实现
   - 不在生成的代码中添加业务方法
   - 数据转换在Service层进行

3. **修改流程**
   - 修改数据库表结构
   - 更新生成器模板（如需要）
   - 重新生成所有相关代码
   - 更新自定义业务代码
   - 测试验证

## 当前状态

- ✅ 前端API调用已临时修复，与后端保持一致
- ✅ 后端服务正常启动，API接口可访问
- ✅ 开发规范已更新，明确代码生成器管理流程
- 🔄 待完成：更新代码生成器模板，实现标准化API路径

## 下一步计划

1. 更新MyBatis-Flex代码生成器模板
2. 重新生成符合规范的Controller代码
3. 恢复前端API路径为标准格式
4. 完整测试前后端集成功能

## 注意事项

- 所有Controller代码必须通过代码生成器生成
- 不允许手动修改生成的代码
- API路径应统一使用`/api/system/{module}`格式
- 前后端API接口必须完全对应