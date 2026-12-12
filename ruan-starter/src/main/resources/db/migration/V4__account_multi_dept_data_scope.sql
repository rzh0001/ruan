-- ============================================================================
-- V4: 账户多部门 + 会话级数据权限（方案 B）
--
-- 背景：旧模型把「部门 + 职位 + data_scope」全部塞在 sys_account 单行上，
-- 一个账户只能属于一个部门，无法表达「一个账户挂多个部门、且各部门数据
-- 权限不同」。本迁移引入账户-部门关联表，并给职位增加部门归属与数据范围，
-- 为「角色能级 + 部门上下文」的数据权限模型提供存储基础。
--
-- 兼容：保留 sys_account.dept_id / position_id / data_scope 三列不动，作为
-- 存量数据的回退来源；新模型优先读 sys_account_dept，无关联数据时回退旧列。
--
-- 维护提示 / ⚠️ 已执行过【草稿 V4】的环境：
--   本文件现在作为【新库基线】保持内容不变。若某环境已经执行过旧版/草稿 V4（checksum 与本文件不同），
--   直接升级会在 V4 处触发 Flyway checksum mismatch；此时须先执行 `flyway repair` 刷新 V4 校验和。
--   但注意：`flyway repair` 只刷新校验和，不会让已经 success 的草稿 V5 / V6 重跑——
--   草稿 V5 若少码会永久缺权限码，草稿 V6 的加固逻辑也不会再执行。
--   因此不要依赖"repair 后执行 V6"这种对已 success 迁移无效的说法：对已 success 的草稿 V5/V6，
--   要么删除 flyway_schema_history 中 V5/V6 的成功记录让 Flyway 重新执行，
--   要么（推荐）直接靠 V7__permission_reconcile.sql 幂等收敛（补 96 码种子 + admin/user 授权
--   + 重复 V6 的加固 DDL/DML），无需删除历史记录。
--   严禁就地修改本文件来"修复"数据（修改即改变 checksum）。
-- ============================================================================

-- 1. 账户-部门关联表：一个账户可挂多个部门，每个部门可独立配置职位与数据范围。
CREATE TABLE IF NOT EXISTS sys_account_dept
(
    id          BINARY(16)  NOT NULL COMMENT '主键(UUID v7)',
    account_id  BINARY(16)  NOT NULL COMMENT '账户ID',
    dept_id     BINARY(16)  NOT NULL COMMENT '部门ID',
    position_id BINARY(16)  NULL     COMMENT '在该部门担任的职位ID',
    data_scope  TINYINT     NULL     COMMENT '该部门数据权限覆盖：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=继承角色/职位',
    is_primary  TINYINT  DEFAULT 0   NULL COMMENT '是否主部门：1是，0否（登录默认选中）',
    status      TINYINT  DEFAULT 1   NULL COMMENT '状态：1正常，0停用',
    created     DATETIME    NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)  NULL COMMENT '创建人ID',
    updated     DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)  NULL COMMENT '更新人ID',
    version     BIGINT  DEFAULT 0   NULL COMMENT '乐观锁',
    PRIMARY KEY (id),
    CONSTRAINT uk_account_dept UNIQUE (account_id, dept_id),
    CONSTRAINT fk_ad_account FOREIGN KEY (account_id) REFERENCES sys_account (id) ON DELETE CASCADE,
    CONSTRAINT fk_ad_dept FOREIGN KEY (dept_id) REFERENCES sys_dept (id),
    CONSTRAINT fk_ad_position FOREIGN KEY (position_id) REFERENCES sys_position (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '账户-部门关联表（多部门数据权限）';

-- 不单独建 idx_ad_account：uk_account_dept(account_id, dept_id) 的最左前缀已覆盖 account_id 查询。
CREATE INDEX idx_ad_dept ON sys_account_dept (dept_id);

-- 2. 职位表增加「归属部门」与「携带的数据范围」。
--    data_scope 为 NULL 表示该职位不额外指定数据范围，由角色能级决定。
ALTER TABLE sys_position
    ADD COLUMN dept_id    BINARY(16) NULL COMMENT '职位归属部门ID' AFTER position_level,
    ADD COLUMN data_scope TINYINT    NULL COMMENT '职位携带的数据权限范围：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=不指定' AFTER dept_id;

CREATE INDEX idx_position_dept ON sys_position (dept_id);

-- 3. 存量回填：把 sys_account 上原有的单部门信息迁成一条主部门关联记录。
--    sys_account_dept 为本次新建空表，无需去重；Flyway 保证本脚本只执行一次。
--    注意：sys_account.data_scope 在 V1 中 DEFAULT 1(ALL)，绝大多数存量账户从未
--    显式设置过该列。若原样复制，迁移后这些账户会拿到 ALL，造成权限放大。
--    因此只迁移显式配置过的 2~5 档；1(ALL) 与 NULL 一律落成 NULL（继承角色/职位）。
--    注意：旧列的 dept_id / position_id 可能指向已被删除的部门或职位（遗留脏数据），
--    直接 INSERT 会违反外键约束导致整个迁移失败，故用 EXISTS 跳过这些悬空引用。
INSERT INTO sys_account_dept (id, account_id, dept_id, position_id, data_scope, is_primary, status)
SELECT UUID_TO_BIN(UUID()), a.id, a.dept_id, a.position_id,
       CASE WHEN a.data_scope BETWEEN 2 AND 5 THEN a.data_scope ELSE NULL END, 1, 1
FROM sys_account a
WHERE a.dept_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM sys_dept d WHERE d.id = a.dept_id)
  AND (a.position_id IS NULL
       OR EXISTS (SELECT 1 FROM sys_position p WHERE p.id = a.position_id));

-- 4. 复活角色能级：sys_role.data_scope 已存在（admin=1 全部, user=2 本部门及下级）。
--    高能级角色（如 ALL）天然跨部门，不被会话当前部门框住——由应用层合并逻辑保证，
--    此处仅补注释说明其语义，无需改列。
