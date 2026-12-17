-- ============================================================================
-- V18: 定时任务菜单位置调整
--
-- 说明：
-- 1. 新增一级目录“运维工具”，停用原一级目录“定时任务”，去掉多余菜单层级；
-- 2. 任务管理/任务日志/运行日志三个页面直接挂到“运维工具”下；
-- 3. 任务管理改名为“定时任务”，运行日志菜单类型由目录(1)改为菜单(2)；
-- 4. 运行日志正文权限仅保留 admin 角色，清理历史残留的非超管授权；
-- 5. 全部使用固定 UUID v7 与 INSERT IGNORE，重复执行安全；不修改 V1–V17。
-- ============================================================================

INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (
  UUID_TO_BIN('018cc251-f421-7000-8000-000000000001'),
  '运维工具', 'ops', NULL, 1, 'Wrench', 5, 1
);

UPDATE sys_menu
SET parent_id = UUID_TO_BIN('018cc251-f421-7000-8000-000000000001'),
    menu_name = '定时任务',
    menu_type = 2,
    status = 1
WHERE menu_code = 'job:jobInfo';

UPDATE sys_menu
SET parent_id = UUID_TO_BIN('018cc251-f421-7000-8000-000000000001'),
    menu_type = 2,
    status = 1
WHERE menu_code = 'job:jobLog';

UPDATE sys_menu
SET parent_id = UUID_TO_BIN('018cc251-f421-7000-8000-000000000001'),
    menu_type = 2,
    status = 1
WHERE menu_code = 'job:runtimeLog';

UPDATE sys_menu
SET is_hidden = 1,
    status = 0
WHERE menu_code = 'job';

INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0191d770-0000-7000-8000-000000000003'),
       UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'),
       id
FROM sys_menu
WHERE menu_code = 'ops';

INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0191d770-0000-7000-8000-000000000004'),
       UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'),
       id
FROM sys_menu
WHERE menu_code = 'job:jobInfo';

INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0191d770-0000-7000-8000-000000000005'),
       UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'),
       id
FROM sys_menu
WHERE menu_code = 'job:jobLog';

INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0191d770-0000-7000-8000-000000000006'),
       UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'),
       id
FROM sys_menu
WHERE menu_code = 'job:runtimeLog';

-- 运行日志正文仅超管可见：清理历史脚本可能遗留的 user 角色 logView 授权。
DELETE rp
FROM sys_role_permission rp
INNER JOIN sys_role r ON r.id = rp.role_id
INNER JOIN sys_permission p ON p.id = rp.permission_id
WHERE p.permission_code = 'job:jobLog:logView'
  AND r.role_code <> 'admin';
