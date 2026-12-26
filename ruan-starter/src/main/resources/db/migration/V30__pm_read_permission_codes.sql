-- ============================================================================
-- V30: PM 补齐计划 / 任务状态 / 项目细粒度读权限码（API Key 读校验收紧）
-- ----------------------------------------------------------------------------
-- 背景：V28 已种子任务/Bad Case/成员/附件等读码，但缺计划、任务状态、项目读码，
--       对应 4 个 GET 接口只能依赖 pm:module:access，API Key 无法按细粒度读码授权。
-- 范围：
--   1) sys_permission 新增 3 个项目域接口权限码（permission_type=3 AND status=1），
--      固定 UUID v7 主键 + INSERT IGNORE 幂等（不改 V25/V28/V29 已发布迁移）；
--   2) 授权给三个默认项目角色 project_member / project_admin / project_owner
--      （scope=project；系统角色 admin/user 不直接授项目域码，保持域约束）；
--   3) 授权行主键逐行 UUID_TO_BIN(UUID())，幂等由 uk_role_permission_dt + INSERT IGNORE 保证。
-- ============================================================================

-- 1. 项目域细粒度读权限码种子（固定 UUID v7 主键，permission_type=3，status=1）
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f466-7000-8000-000000000001'), '计划-查看', 'pm:plan:read', 3, '查看项目计划列表', 350, 1),
       (UUID_TO_BIN('018cc251-f466-7000-8000-000000000002'), '任务状态-查看', 'pm:task-state:read', 3, '查看项目生效任务状态列表', 351, 1),
       (UUID_TO_BIN('018cc251-f466-7000-8000-000000000003'), '项目-查看', 'pm:project:read', 3, '查看项目详情与项目列表（API Key 须指定 projectId）', 352, 1);

-- 2. 默认项目角色授权（project_owner / project_admin / project_member 均可读；逐行随机主键）
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f430-7000-8000-000000000001'), p.id
FROM sys_permission p
WHERE p.permission_code IN ('pm:plan:read', 'pm:task-state:read', 'pm:project:read');

INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f430-7000-8000-000000000002'), p.id
FROM sys_permission p
WHERE p.permission_code IN ('pm:plan:read', 'pm:task-state:read', 'pm:project:read');

INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f430-7000-8000-000000000003'), p.id
FROM sys_permission p
WHERE p.permission_code IN ('pm:plan:read', 'pm:task-state:read', 'pm:project:read');
