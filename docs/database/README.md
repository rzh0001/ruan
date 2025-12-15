# 数据库迁移说明

## 权限系统数据库初始化

### 手动执行迁移脚本

由于项目未使用 Flyway 或 Liquibase 等自动化迁移工具，需要手动执行数据库迁移脚本。

#### 执行步骤

1. 确保 MySQL 服务正在运行
2. 连接到数据库：
   ```bash
   mysql -h 127.0.0.1 -P 3306 -u root -p
   ```
3. 选择数据库：
   ```sql
   USE ruan;
   ```
4. 执行权限系统迁移脚本：
   ```bash
   source docs/database/V5__create_permission_system.sql
   ```
   
   或者直接在 MySQL 客户端中复制粘贴 `V5__create_permission_system.sql` 文件的内容并执行。

#### Windows 环境执行

如果在 Windows 环境下，可以使用以下方式：

1. 使用 MySQL Workbench 或其他 GUI 工具
2. 打开 `docs/database/V5__create_permission_system.sql` 文件
3. 复制全部内容并在 MySQL 客户端中执行

#### 验证迁移结果

执行完成后，应该能看到以下新表：
- `sys_dept` - 部门表
- `sys_position` - 职位表  
- `sys_role` - 角色表
- `sys_account_role` - 用户角色关联表
- `sys_menu` - 菜单表（如果不存在）
- `sys_permission` - 权限表
- `sys_role_menu` - 角色菜单关联表
- `sys_role_permission` - 角色权限关联表
- `sys_data_permission` - 数据权限表

同时 `sys_account` 表会被扩展以下字段：
- `dept_id` - 所属部门ID
- `position_id` - 职位ID
- `real_name` - 真实姓名
- `is_dept_leader` - 是否部门主管

## 注意事项

1. 执行前请备份现有数据库
2. 确保数据库连接配置正确
3. 如果表已存在，脚本会报错，这是正常现象
4. 初始化数据包含默认的部门、职位、角色和菜单数据