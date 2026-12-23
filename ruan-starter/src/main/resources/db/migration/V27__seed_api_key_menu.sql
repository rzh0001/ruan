-- ============================================================================
-- V27: 一级菜单「API 密钥」种子（用户个人域 U3 前端页面入口）
-- ----------------------------------------------------------------------------
-- 说明：
--   1. API Key 生命周期（创建/列表/吊销/轮换/改 scope）归「用户个人隐私域」，
--      UserApiKeyController 自管端点 /api/user/apikey（任意登录用户管理自己的 Key）。
--      因此菜单 permission_code = NULL（不需要任何权限码）；个人隐私域入口，任意登录
--      用户都应可见；前端 RoutePermissionGuard 对未配置权限码的路径默认放行（仅需登录）。
--   2. 一级顶级菜单（parent_id = NULL）：menu_type = 2（菜单）、path = '/api-key'、
--      component = '/api-key/page'、icon = 'Key'（前端 icon-mapper 已有 'Key'）、
--      sort_order = 6（在「定时任务」sort_order=5 之后）、is_hidden = 0、status = 1。
--   3. 授权：sys_role_menu 同时授予 admin 角色（018cc251-f400-71d7-834f-5e1cc912b79f）
--      与普通用户 user 角色（018cc251-f401-7c58-8b8d-7f32383c0581）；固定 UUID v7 幂等
--      （INSERT IGNORE + 固定 id，按 menu_code='api-key' 关联 menu_id，重跑安全）。
--   4. 纯幂等：只 INSERT IGNORE sys_menu / sys_role_menu 两处，不改其他表、不改 V1~V26。
-- ============================================================================

-- 1. 一级菜单「API 密钥」（顶级，无权限码；个人自管入口，任意登录用户可见）
INSERT IGNORE INTO sys_menu
(id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code,
 sort_order, status, is_hidden)
VALUES (
  UUID_TO_BIN('0192b000-0000-7000-8000-000000000001'),
  'API 密钥', 'api-key', NULL, 2,
  '/api-key', '/api-key/page', 'Key', NULL,
  6, 1, 0
);

-- 2. 角色菜单授权：admin 角色（固定 UUID v7）
INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0192b000-0000-7000-8000-000000000002'),
       UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'),
       m.id
FROM sys_menu m
WHERE m.menu_code = 'api-key';

-- 3. 角色菜单授权：普通用户 user 角色（固定 UUID v7）
INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
SELECT UUID_TO_BIN('0192b000-0000-7000-8000-000000000003'),
       UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'),
       m.id
FROM sys_menu m
WHERE m.menu_code = 'api-key';
