-- ============================================================================
-- V3: 初始化菜单数据
-- 描述: 插入系统导航菜单，与前端路由对应
-- 注意: INSERT IGNORE 确保幂等
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 一级菜单（目录/页面）
-- ----------------------------------------------------------------------------

-- 仪表盘
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status, is_hidden)
VALUES (1, '仪表盘', 'dashboard', 0, 2, '/dashboard', '/dashboard/page', 'Home', 'dashboard:view', 1, 1, 0);

-- 系统管理目录
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (2, '系统管理', 'system', 0, 1, 'Settings', 2, 1);

-- 开发工具目录
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (3, '开发工具', 'dev', 0, 1, 'Code', 3, 1);


-- ----------------------------------------------------------------------------
-- 二级菜单（系统管理）
-- ----------------------------------------------------------------------------

-- 账户管理
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (10, '账户管理', 'system:account', 2, 2, '/system/account', '/system/account/page', 'Users', 'system:account:view', 1, 1);

-- 角色管理
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (11, '角色管理', 'system:role', 2, 2, '/system/role', '/system/role/page', 'Shield', 'system:role:view', 2, 1);

-- 部门管理
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (12, '部门管理', 'system:dept', 2, 2, '/system/sysDept', '/system/sysDept/page', 'Building', 'system:dept:view', 3, 1);

-- 菜单管理
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (13, '菜单管理', 'system:menu', 2, 2, '/system/sysMenu', '/system/sysMenu/page', 'Menu', 'system:menu:view', 4, 1);

-- 字典管理
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (14, '字典管理', 'system:dict', 2, 2, '/system/sysDict', '/system/sysDict/page', 'Bookmark', 'system:dict:view', 5, 1);

-- 字典数据
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (15, '字典数据', 'system:dict-data', 2, 2, '/system/sysDictData', '/system/sysDictData/page', 'List', 'system:dictData:view', 6, 1);

-- 系统配置
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (16, '系统配置', 'system:config', 2, 2, '/system/config', '/system/config/page', 'Cog', 'system:config:view', 7, 1);

-- 职位管理
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (17, '职位管理', 'system:position', 2, 2, '/system/sysPosition', '/system/sysPosition/page', 'UserCheck', 'system:position:view', 8, 1);


-- ----------------------------------------------------------------------------
-- 二级菜单（开发工具）
-- ----------------------------------------------------------------------------

-- 表配置
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (20, '表配置', 'dev:table-config', 3, 2, '/dev/tableConfig', '/dev/tableConfig/page', 'Table', 'dev:tableConfig:view', 1, 1);


-- ----------------------------------------------------------------------------
-- 分配菜单给管理员角色
-- ----------------------------------------------------------------------------

-- 为 admin 角色（id=1）分配所有菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu
WHERE id NOT IN (SELECT menu_id FROM sys_role_menu WHERE role_id = 1);
