-- ============================================================
-- V2: 移除代码生成器（dev）模块遗留数据
--
-- V1 仍保留原始建表/种子脚本，以保证已执行过 V1 的库 checksum 不变。
-- 本迁移负责在「新库」和「已有库」上统一清理 dev 模块残留：
--   1. 删除 dev_table_config / dev_column_config 两张配置表
--   2. 删除「开发工具」菜单及其子菜单，以及角色-菜单关联
--   3. 兜底清理 dev 模块可能写入的系统配置/字典数据
-- 所有语句均为幂等写法，可安全重复执行。
-- ============================================================

-- 1) 先删子表（存在外键 dev_column_config.config_id -> dev_table_config.id）
DROP TABLE IF EXISTS dev_column_config;
DROP TABLE IF EXISTS dev_table_config;

-- 2) 删除角色与 dev 菜单的关联（V1 中超级管理员被授予全部菜单）
DELETE FROM sys_role_menu
WHERE menu_id IN (
    UUID_TO_BIN('018cc251-f405-7c0d-8e3f-7b4c80d7b70e'),  -- 开发工具（顶级菜单）
    UUID_TO_BIN('018cc251-f40f-7554-86d6-271d4f406003')   -- 表配置（子菜单）
)
   OR menu_id IN (SELECT id FROM (
        SELECT id FROM sys_menu
        WHERE menu_code LIKE 'dev%'
           OR permission_code LIKE 'dev:%'
           OR path LIKE '/dev/%'
    ) AS dev_menus);

-- 3) 删除 dev 菜单：先子项后顶级
DELETE FROM sys_menu
WHERE menu_code LIKE 'dev%'
   OR permission_code LIKE 'dev:%'
   OR path LIKE '/dev/%';

-- 4) 兜底清理：历史版本中 dev 模块可能写入的配置与字典数据
DELETE FROM sys_config
WHERE config_key LIKE '%code-generator%'
   OR config_name LIKE '%代码生成%'
   OR config_key LIKE 'dev.%';

DELETE FROM sys_dict_data WHERE dict_code LIKE 'dev%';
DELETE FROM sys_dict WHERE dict_code LIKE 'dev%' OR dict_name LIKE '%开发%';
