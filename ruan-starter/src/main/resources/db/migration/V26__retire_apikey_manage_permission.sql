-- ============================================================================
-- V26: 退役 sys:apikey:manage 权限码（API Key 生命周期改为用户个人自管）
-- ----------------------------------------------------------------------------
-- 背景（owner 决策）：
--   API Key 生命周期（创建/列表/吊销/轮换/改 scope）归「用户个人隐私域」
--   （ruan-module-user 的 UserApiKeyController → /api/user/apikey）；任意已登录用户
--   （Sa-Token checkLogin）即可管理**自己的** Key（行级隔离由 UserScopeProvider 强制
--   account_id = 当前登录账户，superAdmin / dataScope=ALL 也不例外），不再需要
--   sys:apikey:manage 权限码。旧 @ApiKeyPermission / @ApiSysKeyController 已移除。
--   V25 已发布迁移不改（V25 仍种子该码并授予 admin）；本迁移把该权限码及其授权
--   从数据库里**物理删除**（sys_permission 与 sys_role_permission 均为业务表，
--   该权限码退役后不再需要保留行；deleted/delete_time 列由 V23 提供，这里用物理
--   DELETE 保持幂等、不产生「逻辑删但唯一码仍占位」的残留）。
-- 幂等：
--   - 先删 sys_role_permission（外键 fk_srp_permission → sys_permission ON DELETE CASCADE
--     也会级联，但这里显式先删，保证层级清晰且不依赖外键级联行为）；
--   - 再删 sys_permission；
--   - 两条均为按 permission_code 精确匹配的 DELETE（WHERE permission_code='sys:apikey:manage'），
--     重复执行结果恒为 0 行删除（幂等，不报错）。
-- 范围：
--   - 只删除 sys:apikey:manage 这一条权限码及其 role 授权；不动任何其他权限码、
--     不动 V5/V16 等已发布迁移、不改表结构。
--   - 该权限码若在 sys_role_menu / sys_menu 中没有对应菜单行（V25 只种子了
--     sys_permission + sys_role_permission），不涉及。
-- ============================================================================

-- 1. 先删 sys_role_permission 中该权限码的所有授权（按 permission_id 关联）
DELETE
FROM sys_role_permission
WHERE permission_id IN (SELECT id FROM sys_permission WHERE permission_code = 'sys:apikey:manage');

-- 2. 再删 sys_permission 中该权限码本身
DELETE
FROM sys_permission
WHERE permission_code = 'sys:apikey:manage';
