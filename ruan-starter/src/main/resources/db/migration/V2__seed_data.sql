-- ============================================================================
-- V2: 种子数据
-- 描述: 插入系统运行所需的初始化数据
-- 注意: 使用 INSERT IGNORE 确保在已有数据的数据库上安全运行
-- ============================================================================

-- 超级管理员角色
INSERT IGNORE INTO sys_role (id, role_name, role_code, description, data_scope, status, sort_order)
VALUES (1, '超级管理员', 'admin', '系统超级管理员，拥有所有权限', 1, 1, 0);

-- 普通用户角色
INSERT IGNORE INTO sys_role (id, role_name, role_code, description, data_scope, status, sort_order)
VALUES (2, '普通用户', 'user', '普通用户，拥有基本访问权限', 2, 1, 1);

-- 管理员账户 (密码: admin123，使用 BCrypt 加密)
INSERT IGNORE INTO sys_account (id, login_name, password, account_type, nickname, email, status, remark, real_name)
VALUES (1, 'admin', '$2b$10$434ijQk7xgaxUBFSMGYA9uA32YMtn3.OFrRGzGH.UDPNF8cCdqM0S',
        1, 'Admin', 'admin@ruanzh.com', 1, '超级管理员账户', '系统管理员');

-- 关联管理员账户与超级管理员角色
INSERT IGNORE INTO sys_account_role (id, account_id, role_id)
VALUES (1, 1, 1);
