-- ============================================================================
-- V20: 出厂超管首登强制改密标记
-- ----------------------------------------------------------------------------
-- 说明：
--   只为账户增加「必须改密」标记，不修改 V1 已发布的种子账号/角色/关联关系。
--   V1 的种子 admin 口令 hash 属于历史迁移数据，运行时由
--   BootstrapAdminInitializer 读取 app.bootstrap-admin.password 覆盖。
--   生产环境该配置项无默认值，必须注入环境变量，且首登强制改密。
-- ============================================================================
ALTER TABLE sys_account
    ADD COLUMN must_change_password TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '是否必须修改密码：1=必须（首次登录/重置后），0=否';

UPDATE sys_account SET must_change_password = 1 WHERE login_name = 'admin';
