-- ============================================================================
-- V16: 定时任务运行日志查看权限与菜单种子
--
-- 说明：
-- 1. job:jobLog:logView 为三段式权限码，仅授予运行日志正文查看能力；
-- 2. 菜单挂在“定时任务”目录下，与任务日志同属 job 模块；
-- 3. 全部使用固定 UUID v7 与 INSERT IGNORE，重复执行安全；不修改已发布迁移。
-- ============================================================================

INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (
  UUID_TO_BIN('018cc251-f420-7001-8000-000000000001'),
  '任务日志-查看运行日志', 'job:jobLog:logView', 3, '任务日志-查看后台运行日志正文接口权限', 89, 1
);

-- 运行日志菜单（固定 UUID，重复执行幂等）
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status)
VALUES (
  UUID_TO_BIN('018cc251-f420-7000-8000-000000000004'),
  '运行日志', 'job:runtimeLog', UUID_TO_BIN('018cc251-f420-7000-8000-000000000001'), 1,
  '/job/runtime-log', 'job/runtimeLog/RuntimeLogPage', 'FileText', 'job:jobLog:logView', 3, 1
);

-- 超管授予新增权限码并补齐新增菜单授权
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN('0191d770-0000-7000-8000-000000000001'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), p.id
FROM sys_permission p
WHERE p.permission_code = 'job:jobLog:logView';

INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0191d770-0000-7000-8000-000000000002'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), m.id
FROM sys_menu m
WHERE m.menu_code = 'job:runtimeLog';
