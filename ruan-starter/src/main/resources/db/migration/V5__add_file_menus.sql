-- ============================================================================
-- V5: 添加文件存储模块菜单
-- 描述: 为文件管理模块添加导航菜单项
-- 注意: INSERT IGNORE 确保幂等
-- ============================================================================

-- 一级菜单：文件管理目录
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (4, '文件管理', 'file', 0, 1, 'File', 4, 1);

-- 二级菜单：我的文件
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (30, '我的文件', 'file:my', 4, 2, '/file', '/file/page', 'FolderOpen', 'file:my:view', 1, 1);

-- 二级菜单：存储配置
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (31, '存储配置', 'file:config', 4, 2, '/file/config', '/file/config/page', 'HardDrive', 'file:config:view', 2, 1);

-- 为 admin 角色（id=1）分配文件模块菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu
WHERE menu_code IN ('file', 'file:my', 'file:config')
  AND id NOT IN (SELECT menu_id FROM sys_role_menu WHERE role_id = 1);
