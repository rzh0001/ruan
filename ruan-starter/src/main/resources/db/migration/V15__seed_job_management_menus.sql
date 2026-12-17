-- ============================================================================
-- V15: 定时任务管理菜单与超管授权种子
--
-- 说明：
-- 1. 后端 job:jobInfo:* / job:jobLog:* 权限码已由 V5/V7 插入 sys_permission；
--    本脚本补 sys_menu 中的目录与两个页面菜单，并授权给超级管理员角色。
-- 2. 使用固定 UUID v7 与 INSERT IGNORE，重复执行安全；不修改任何已发布迁移。
-- 3. 超级管理员角色 UUID 与 V1/V5/V7 保持一致，角色菜单与接口权限均显式授权。
-- ============================================================================

-- 定时任务目录（顶级）
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, icon, sort_order, status)
VALUES (
  UUID_TO_BIN('018cc251-f420-7000-8000-000000000001'),
  '定时任务', 'job', NULL, 1, 'Clock', 5, 1
);

-- 任务管理菜单
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (
  UUID_TO_BIN('018cc251-f420-7000-8000-000000000002'),
  '任务管理', 'job:jobInfo',
  UUID_TO_BIN('018cc251-f420-7000-8000-000000000001'),
  2, '/job/job-info', '/job/job-info/page', 'CalendarClock', 'job:jobInfo:view', 1, 1
);

-- 任务日志菜单
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (
  UUID_TO_BIN('018cc251-f420-7000-8000-000000000003'),
  '任务日志', 'job:jobLog',
  UUID_TO_BIN('018cc251-f420-7000-8000-000000000001'),
  2, '/job/job-log', '/job/job-log/page', 'FileClock', 'job:jobLog:view', 2, 1
);

-- 超级管理员角色菜单授权（角色 UUID 与 V1 保持一致）
INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), id
FROM sys_menu
WHERE menu_code IN ('job', 'job:jobInfo', 'job:jobLog');

-- 超级管理员角色接口权限授权：job:* 已由 V5/V7 插入 sys_permission，
-- 此处按 V5/V7 的写法补齐角色授权，保证菜单与接口权限均完整可用。
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), p.id
FROM sys_permission p
WHERE p.permission_code IN (
  'job:jobInfo:create', 'job:jobInfo:update', 'job:jobInfo:delete',
  'job:jobInfo:view', 'job:jobInfo:export', 'job:jobInfo:count',
  'job:jobLog:create', 'job:jobLog:update', 'job:jobLog:delete',
  'job:jobLog:view', 'job:jobLog:export', 'job:jobLog:count'
);
