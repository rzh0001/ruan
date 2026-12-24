-- ============================================================================
-- V28: PM 模块阶段 1 —— sys_role.scope 列 + 11 张 pm_ 表 + PM 权限/角色/菜单种子
-- ----------------------------------------------------------------------------
-- 依据：docs/PRD-AI编程任务管理平台.md v0.8 §5.3 / §5.8 / §8.3.3、
--       docs/PM技术设计.md §2（已定）
-- 范围：
--   1) sys_role.scope 列（VARCHAR(16) NOT NULL DEFAULT 'system'，system|project）+
--      存量角色统一回落 system；索引 idx_role_scope。角色管理按 scope 隔离、项目角色
--      走 scope=project（复用同一 sys_role / sys_role_permission 表）。
--   2) 11 张 pm_ 表 DDL（PRD §5.3 逐表核对；deleted/delete_time 双字段、UUID v7 主键
--      BINARY(16)、审计列、中文 COMMENT、utf8mb4_unicode_ci）：
--        pm_project / pm_plan / pm_task / pm_task_standard / pm_task_case /
--        pm_task_activity / pm_task_attachment / pm_project_member /
--        pm_project_member_manage / pm_bad_case / pm_task_state
--      唯一键一律含 delete_time 末列（后缀 _dt）；pm_project.key / pm_task(project_id,num) /
--      pm_task_attachment(owner_type,owner_id,file_id) / pm_project_member(project_id,account_id) /
--      pm_task_state(project_id,code) 五张带业务唯一键的表按 V24 约定用 _dt 后缀。
--   3) PM 权限码种子（全部三段式，scope 作用域分工）：
--        系统域（scope=system 角色持有）：pm:module:access / pm:project:create /
--          pm:project:manage
--        项目域（scope=project 角色持有）：任务/标准/案例/附件/BadCase/成员/项目/计划
--          全部展开，不用通配符。
--   4) 默认角色：project_owner / project_admin / project_member（scope=project，固定
--      UUID v7）；默认授权：admin 全部 pm 码、user 授予 pm:module:access +
--      pm:project:create、三个项目角色按 §5.8.2 角色-权限矩阵授予项目域码。
--   5) PM 菜单种子（目录 + 项目列表 + 任务看板 + Bad Case 经验库），授予 admin 与 user。
-- 幂等：建表 CREATE TABLE IF NOT EXISTS；加列/建索引先查 information_schema 再
--       PREPARE/EXECUTE；种子用 INSERT IGNORE + 固定 UUID v7（唯一键/唯一约束兜底）；
--       UPDATE 回填仅幂等兜底（列默认值已覆盖）。
-- 约束：不修改 V1~V27 已发布迁移；本迁移为当前最高版本（V27→V28 连续）。
-- ============================================================================

-- ============================================================================
-- 1. sys_role.scope 列 + 存量回填 + 索引
-- ============================================================================

SET @ruan_v28_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role'
              AND COLUMN_NAME = 'scope'),
    'SELECT 1',
    'ALTER TABLE sys_role ADD COLUMN scope VARCHAR(16) NOT NULL DEFAULT ''system'' COMMENT ''角色作用域：system=系统角色，project=项目角色'' AFTER role_code'
);
PREPARE ruan_v28_stmt FROM @ruan_v28_sql;
EXECUTE ruan_v28_stmt;
DEALLOCATE PREPARE ruan_v28_stmt;

-- 存量角色统一回落 system（DEFAULT 'system' 已覆盖，此处显式回填幂等兜底）
UPDATE sys_role SET scope = 'system' WHERE scope IS NULL OR scope = '';

SET @ruan_v28_sql = IF(
    EXISTS (SELECT 1 FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'sys_role'
              AND INDEX_NAME = 'idx_role_scope'),
    'SELECT 1',
    'CREATE INDEX idx_role_scope ON sys_role (scope)'
);
PREPARE ruan_v28_stmt FROM @ruan_v28_sql;
EXECUTE ruan_v28_stmt;
DEALLOCATE PREPARE ruan_v28_stmt;

-- ============================================================================
-- 2. 11 张 pm_ 表 DDL（PRD §5.3；utf8mb4_unicode_ci；UUID v7 主键 BINARY(16)）
-- ============================================================================

-- 2.1 项目（多项目隔离 + 编号前缀；不在除 pm_project 外的列清单内，project_id 冗余到全部子表）
CREATE TABLE IF NOT EXISTS pm_project
(
    id          BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    `key`       VARCHAR(16)  NOT NULL COMMENT '项目KEY，如PROJ（工作项编号前缀）',
    name        VARCHAR(200) NOT NULL COMMENT '项目名称',
    description TEXT         NULL COMMENT '项目描述',
    repo_url    VARCHAR(500) NULL COMMENT '代码仓库地址指针（平台不托管代码）',
    base_branch VARCHAR(100) NULL COMMENT '默认基线分支（如 master）',
    num_seq     INT          NOT NULL DEFAULT 0 COMMENT '任务编号计数器（事务内自增分配 num）',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pm_project_key_dt (`key`, delete_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '项目';

-- 2.2 计划/排期（挂项目下）
CREATE TABLE IF NOT EXISTS pm_plan
(
    id          BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)   NOT NULL COMMENT '所属项目',
    name        VARCHAR(100) NOT NULL COMMENT '计划名称，如"12月迭代""Q1交付"',
    goal        VARCHAR(500) NULL COMMENT '计划目标',
    start_date  DATE         NULL COMMENT '计划开始',
    end_date    DATE         NULL COMMENT '计划结束',
    status      VARCHAR(16)  NOT NULL DEFAULT 'planned' COMMENT '状态：planned|active|closed',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    KEY idx_pm_plan_project (project_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '计划/排期';

-- 2.3 统一工作项（Epic/Story/Task/Bug/Subtask 单表，type 区分；层级 parent_id 自引用）
CREATE TABLE IF NOT EXISTS pm_task
(
    id          BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)   NOT NULL COMMENT '所属项目',
    num         INT          NOT NULL COMMENT '项目内序号，与key组成PROJ-123',
    type        VARCHAR(16)  NOT NULL COMMENT '类型：epic|story|task|bug|subtask',
    title       VARCHAR(500) NOT NULL COMMENT '任务标题',
    description TEXT         NULL COMMENT '结构化描述（JSON/Markdown）',
    status      VARCHAR(32)  NOT NULL DEFAULT 'backlog' COMMENT '状态code，指向 pm_task_state.code（全局模板+项目可覆盖，状态可自由编辑、无流程规则）',
    priority    TINYINT      NOT NULL DEFAULT 3 COMMENT '优先级：1最高 2高 3中 4低 5最低',
    assignee_id BINARY(16)   NULL COMMENT '当前执行人(actor：人或agent；任务当前分派给谁)',
    reporter_id BINARY(16)   NULL COMMENT '创建人/报告人（sys_account.id）',
    parent_id   BINARY(16)   NULL COMMENT '父工作项（层级）',
    plan_id     BINARY(16)   NULL COMMENT '所属计划（排期）',
    estimate    INT          NULL COMMENT '估点/工时',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pm_task_project_num_dt (project_id, num, delete_time),
    KEY idx_pm_task_type_status (type, status),
    KEY idx_pm_task_project_status (project_id, status),
    KEY idx_pm_task_project_assignee (project_id, assignee_id, status),
    KEY idx_pm_task_parent (parent_id),
    KEY idx_pm_task_plan (plan_id),
    KEY idx_pm_task_assignee (assignee_id, status),
    KEY idx_pm_task_updated (updated)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '统一工作项';

-- 2.4 验收标准（随返工/需求变更可增删，单表；状态 pending|passed|failed）
CREATE TABLE IF NOT EXISTS pm_task_standard
(
    id          BINARY(16)    NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)    NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
    task_id     BINARY(16)    NOT NULL COMMENT '所属任务',
    content     VARCHAR(1000) NOT NULL COMMENT '验收条件描述，如"lint 0 error"',
    status      VARCHAR(32)   NOT NULL DEFAULT 'pending' COMMENT '验收状态：pending|passed|failed',
    created     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)    NULL COMMENT '创建人ID',
    updated     DATETIME      NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)    NULL COMMENT '更新人ID',
    version     BIGINT        NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT        NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    KEY idx_pm_standard_project (project_id, task_id),
    KEY idx_pm_standard_task (task_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '验收标准';

-- 2.5 测试案例（绑定某条验收标准；状态 pending|passed|failed）
CREATE TABLE IF NOT EXISTS pm_task_case
(
    id          BINARY(16)    NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)    NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
    standard_id BINARY(16)    NOT NULL COMMENT '所属验收标准',
    content     VARCHAR(1000) NOT NULL COMMENT '测试案例描述，如"密码错误时返回401"',
    status      VARCHAR(32)   NOT NULL DEFAULT 'pending' COMMENT '案例状态：pending|passed|failed',
    created     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)    NULL COMMENT '创建人ID',
    updated     DATETIME      NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)    NULL COMMENT '更新人ID',
    version     BIGINT        NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT        NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    KEY idx_pm_case_project (project_id),
    KEY idx_pm_case_standard (standard_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '测试案例（绑定验收标准）';

-- 2.6 统一活动流（评论 + 所有修改节点；状态历史也在这里；只追加、禁止修改/删除）
CREATE TABLE IF NOT EXISTS pm_task_activity
(
    id          BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)   NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
    task_id     BINARY(16)   NOT NULL COMMENT '所属任务',
    operation   VARCHAR(24)  NOT NULL COMMENT '活动操作类型：comment|attachment|edit|system',
    actor_id    BINARY(16)   NULL COMMENT '动作账户（sys_account.id，人或agent）',
    actor_type  VARCHAR(16)  NOT NULL COMMENT '动作身份类型：user|agent|system',
    body        TEXT         NULL COMMENT '评论正文/变更描述',
    metadata    JSON         NULL COMMENT '结构化载荷：edit记{field,from,to}（状态/转派/字段变更）',
    session_id  VARCHAR(128) NULL COMMENT 'AI会话ID（外部工具会话，如 orca_session_id），用于回溯会话原文',
    model       VARCHAR(64)  NULL COMMENT '执行所用模型（如 gpt-5-codex/claude-sonnet-4.5）',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    KEY idx_pm_task_act_time (task_id, created),
    KEY idx_pm_task_act_project (project_id),
    KEY idx_pm_task_act_session (session_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '统一活动流（业务只追加，禁止 UPDATE/DELETE；通用列保留对齐 BaseEntity）';

-- 2.7 任务附件关联（复用 sys_file 存储，挂到活动/任务/验收标准）
CREATE TABLE IF NOT EXISTS pm_task_attachment
(
    id          BINARY(16)  NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)  NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
    file_id     BINARY(16)  NOT NULL COMMENT 'sys_file.id（复用文件存储/上传/去重）',
    owner_type  VARCHAR(16) NOT NULL COMMENT '挂载对象类型：activity|task|standard',
    owner_id    BINARY(16)  NOT NULL COMMENT '活动id或任务id或验收标准id',
    created     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)  NULL COMMENT '创建人ID',
    updated     DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)  NULL COMMENT '更新人ID',
    version     BIGINT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT      NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pm_att_owner_file_dt (owner_type, owner_id, file_id, delete_time),
    KEY idx_pm_att_owner (owner_type, owner_id),
    KEY idx_pm_att_file (file_id),
    KEY idx_pm_att_project (project_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '任务附件关联（复用sys_file）';

-- 2.8 项目成员（当前有效成员，一人一条；role_id 指向 scope=project 的 sys_role）
CREATE TABLE IF NOT EXISTS pm_project_member
(
    id          BINARY(16) NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16) NOT NULL COMMENT '所属项目',
    account_id  BINARY(16) NOT NULL COMMENT 'sys_account.id（人或agent）',
    role_id     BINARY(16) NOT NULL COMMENT '项目角色：sys_role.id，且 scope=project',
    joined_at   DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    created     DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16) NULL COMMENT '创建人ID',
    updated     DATETIME   NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16) NULL COMMENT '更新人ID',
    version     BIGINT     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1) NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT     NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pm_member_dt (project_id, account_id, delete_time),
    KEY idx_pm_member_account (account_id),
    KEY idx_pm_member_role (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '项目成员（当前有效）';

-- 2.9 加入申请/邀请记录（每次事件一条，可追溯多次；同一 account+project 只允许一条 pending）
CREATE TABLE IF NOT EXISTS pm_project_member_manage
(
    id             BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    project_id     BINARY(16)   NOT NULL COMMENT '所属项目',
    account_id     BINARY(16)   NOT NULL COMMENT '申请人或受邀人（sys_account.id）',
    type           VARCHAR(16)  NOT NULL COMMENT '类型：apply=申请加入|invite=邀请加入',
    status         VARCHAR(16)  NOT NULL DEFAULT 'pending' COMMENT '审批状态：pending|approved|rejected|expired',
    requested_by   BINARY(16)   NOT NULL COMMENT '发起者：申请人自己 / 邀请人',
    handled_by     BINARY(16)   NULL COMMENT '处理者：apply由admin审 / invite由被邀请人同意',
    handled_at     DATETIME     NULL COMMENT '处理时间',
    target_role_id BINARY(16)   NULL COMMENT '目标项目角色 sys_role.id(scope=project)；apply默认member可改、invite由邀请人指定',
    expires_at     DATETIME     NULL COMMENT '邀请/申请过期时间，到期系统置 status=expired',
    message        VARCHAR(500) NULL COMMENT '申请理由/邀请附言',
    created        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by     BINARY(16)   NULL COMMENT '创建人ID',
    updated        DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by     BINARY(16)   NULL COMMENT '更新人ID',
    version        BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted        TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time    BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    KEY idx_pm_join_project_status (project_id, status),
    KEY idx_pm_join_account (account_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '项目加入申请/邀请记录';

-- 2.10 Bad Case 记录（AI 执行过程中哪里犯错了；按项目汇总成经验库）
CREATE TABLE IF NOT EXISTS pm_bad_case
(
    id          BINARY(16)   NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)   NOT NULL COMMENT '所属项目（经验库按项目汇总）',
    task_id     BINARY(16)   NOT NULL COMMENT '关联任务',
    activity_id BINARY(16)   NULL COMMENT '关联哪次参与/活动（哪次 AI 执行）',
    content     TEXT         NOT NULL COMMENT '哪里犯错了（现象/错误描述）',
    lesson      TEXT         NULL COMMENT '正确做法/应检查项（沉淀结论）',
    source      VARCHAR(16)  NOT NULL COMMENT '来源端：frontend|backend|client|docs|test|other（必填）',
    category    VARCHAR(32)  NULL COMMENT '分类code：requirement|implementation|test_gap|edge_case|convention|other',
    status      VARCHAR(16)  NOT NULL DEFAULT 'open' COMMENT '处理状态：open|processed|checklist',
    standard_id BINARY(16)   NULL COMMENT '关联验收标准（可选）',
    actor_type  VARCHAR(16)  NULL COMMENT '记录者身份：user|agent',
    created     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)   NULL COMMENT '创建人ID',
    updated     DATETIME     NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)   NULL COMMENT '更新人ID',
    version     BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT       NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    KEY idx_pm_bad_case_task (task_id),
    KEY idx_pm_bad_case_project_cat (project_id, source, category, created)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'Bad Case 记录（AI 执行犯错）';

-- 2.11 任务状态字典（全局模板 + 项目可覆盖；全局模板行 project_id IS NULL）
CREATE TABLE IF NOT EXISTS pm_task_state
(
    id          BINARY(16)  NOT NULL COMMENT '主键UUIDv7',
    project_id  BINARY(16)  NULL COMMENT 'NULL=全局模板；非 NULL=项目覆盖/新增',
    code        VARCHAR(32) NOT NULL COMMENT '状态 code，如 backlog/todo/designing/developing/reviewing/testing/deploying/verifying/blocked/done/closed',
    name        VARCHAR(64) NOT NULL COMMENT '显示名',
    color       VARCHAR(32) NULL COMMENT '显示色',
    category    VARCHAR(16) NOT NULL COMMENT '语义分类：todo|active|done（仅语义分类，不驱动流程规则）',
    sort_order  INT         NOT NULL DEFAULT 0 COMMENT '显示顺序',
    created     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BINARY(16)  NULL COMMENT '创建人ID',
    updated     DATETIME    NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BINARY(16)  NULL COMMENT '更新人ID',
    version     BIGINT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted     TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '删除标记：0=正常，1=已删除',
    delete_time BIGINT      NOT NULL DEFAULT 0 COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pm_task_state_scope_code_dt (project_id, code, delete_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '任务状态字典（全局模板+项目可覆盖）';

-- ============================================================================
-- 3. pm_task_state 全局模板 11 个预设状态（project_id IS NULL；固定 UUID v7 + INSERT IGNORE 幂等）
--    MySQL 唯一键对 NULL 不去重（多行 NULL 不触发唯一冲突），故全局模板用固定 UUID 主键 +
--    业务层按 project_id IS NULL AND code 校验唯一，重跑安全。
-- ============================================================================
INSERT IGNORE INTO pm_task_state (id, project_id, code, name, color, category, sort_order)
VALUES (UUID_TO_BIN('018cc251-f450-7000-8000-000000000001'), NULL, 'backlog', '待规划', '#8B8C8F', 'todo', 1),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000002'), NULL, 'todo', '待办', '#3B82F6', 'todo', 2),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000003'), NULL, 'designing', '设计中', '#8B5CF6', 'active', 3),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000004'), NULL, 'developing', '开发中', '#06B6D4', 'active', 4),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000005'), NULL, 'reviewing', '评审中', '#F59E0B', 'active', 5),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000006'), NULL, 'testing', '测试中', '#EC4899', 'active', 6),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000007'), NULL, 'deploying', '发布中', '#14B8A6', 'active', 7),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000008'), NULL, 'verifying', '验收中', '#A855F7', 'active', 8),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000009'), NULL, 'blocked', '阻塞', '#EF4444', 'active', 9),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000010'), NULL, 'done', '已完成', '#22C55E', 'done', 10),
       (UUID_TO_BIN('018cc251-f450-7000-8000-000000000011'), NULL, 'closed', '已关闭', '#6B7280', 'done', 11);

-- ============================================================================
-- 4. 项目域角色（scope=project；固定 UUID v7 幂等）
--    project_owner / project_admin / project_member 的 role_code 不可改、不可删
--    （owner 唯一/转让与权限矩阵依赖它们）；自定义项目角色可按权限码配置。
-- ============================================================================
INSERT IGNORE INTO sys_role (id, role_name, role_code, scope, description, data_scope, status, sort_order)
VALUES (UUID_TO_BIN('018cc251-f430-7000-8000-000000000001'), '项目负责人', 'project_owner', 'project',
        '项目内最高角色：全部项目域权限 + 转让 owner + 删本项目', 1, 1, 10),
       (UUID_TO_BIN('018cc251-f430-7000-8000-000000000002'), '项目管理员', 'project_admin', 'project',
        '项目管理员：成员管理/项目设置/计划/删除任务等', 1, 1, 11),
       (UUID_TO_BIN('018cc251-f430-7000-8000-000000000003'), '项目成员', 'project_member', 'project',
        '项目成员：任务创建/评论/编辑/验收标准勾选，受限的编辑与标准维护', 1, 1, 12);

-- 幂等兜底：若项目角色已存在但 scope 未写对（历史草稿），修正为 project
UPDATE sys_role SET scope = 'project'
WHERE role_code IN ('project_owner', 'project_admin', 'project_member') AND scope <> 'project';

-- ============================================================================
-- 5. PM 权限码种子（全部三段式；permission_code 唯一约束 + INSERT IGNORE 幂等）
--    5.1 系统域 3 个（scope=system 角色持有，管全局动作 / 模块准入）
-- ============================================================================
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f460-7000-8000-000000000001'), '项目模块-准入', 'pm:module:access', 3, '进入项目管理模块、查看自己参与的项目', 201, 1),
       (UUID_TO_BIN('018cc251-f460-7000-8000-000000000002'), '项目-创建', 'pm:project:create', 3, '创建项目（创建者自动成为该项目 owner）', 202, 1),
       (UUID_TO_BIN('018cc251-f460-7000-8000-000000000003'), '项目-全局管理', 'pm:project:manage', 3, '全局项目管理：读/改任意项目设置、介入任意项目成员管理；不含删除项目（仅 owner 可删）', 203, 1);

-- 5.2 项目域权限码（scope=project 角色持有；全部展开为具体三段式码，不用通配符）
-- 任务 6
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f461-7000-8000-000000000001'), '任务-查看', 'pm:task:read', 3, '查看项目任务', 301, 1),
       (UUID_TO_BIN('018cc251-f461-7000-8000-000000000002'), '任务-创建', 'pm:task:create', 3, '创建任务（可带初始验收标准/案例）', 302, 1),
       (UUID_TO_BIN('018cc251-f461-7000-8000-000000000003'), '任务-评论', 'pm:task:comment', 3, '评论/带附件（独立码，不与 create 共用）', 303, 1),
       (UUID_TO_BIN('018cc251-f461-7000-8000-000000000004'), '任务-编辑', 'pm:task:edit', 3, '编辑基础字段/改状态（状态自由编辑，无流程控制；member 限 assignee/创建者）', 304, 1),
       (UUID_TO_BIN('018cc251-f461-7000-8000-000000000005'), '任务-删除', 'pm:task:delete', 3, '逻辑删除任务', 305, 1),
       (UUID_TO_BIN('018cc251-f461-7000-8000-000000000006'), '任务-验收', 'pm:task:verify', 3, '勾选验收标准状态（pending/passed/failed）', 306, 1);

-- 验收标准/测试案例 8
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f462-7000-8000-000000000001'), '验收标准-查看', 'pm:standard:read', 3, '查看验收标准', 311, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000002'), '验收标准-创建', 'pm:standard:create', 3, '创建验收标准', 312, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000003'), '验收标准-更新', 'pm:standard:update', 3, '更新验收标准', 313, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000004'), '验收标准-删除', 'pm:standard:delete', 3, '删除验收标准', 314, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000005'), '测试案例-查看', 'pm:case:read', 3, '查看测试案例', 315, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000006'), '测试案例-创建', 'pm:case:create', 3, '创建测试案例', 316, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000007'), '测试案例-更新', 'pm:case:update', 3, '更新测试案例', 317, 1),
       (UUID_TO_BIN('018cc251-f462-7000-8000-000000000008'), '测试案例-删除', 'pm:case:delete', 3, '删除测试案例', 318, 1);

-- 附件 3
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f463-7000-8000-000000000001'), '附件-上传', 'pm:attachment:upload', 3, '上传证据/附件并挂载', 321, 1),
       (UUID_TO_BIN('018cc251-f463-7000-8000-000000000002'), '附件-查看', 'pm:attachment:read', 3, '查看/下载项目附件（受控下载端点）', 322, 1),
       (UUID_TO_BIN('018cc251-f463-7000-8000-000000000003'), '附件-删除', 'pm:attachment:delete', 3, '删除附件关联', 323, 1);

-- Bad Case 4
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f464-7000-8000-000000000001'), 'Bad Case-查看', 'pm:badcase:read', 3, '查看/检索经验库', 331, 1),
       (UUID_TO_BIN('018cc251-f464-7000-8000-000000000002'), 'Bad Case-创建', 'pm:badcase:create', 3, '记录 Bad Case', 332, 1),
       (UUID_TO_BIN('018cc251-f464-7000-8000-000000000003'), 'Bad Case-更新', 'pm:badcase:update', 3, '更新 Bad Case（含沉淀 checklist）', 333, 1),
       (UUID_TO_BIN('018cc251-f464-7000-8000-000000000004'), 'Bad Case-删除', 'pm:badcase:delete', 3, '删除 Bad Case', 334, 1);

-- 成员/项目/计划 9
INSERT IGNORE INTO sys_permission (id, permission_name, permission_code, permission_type, description, sort_order, status)
VALUES (UUID_TO_BIN('018cc251-f465-7000-8000-000000000001'), '成员-查看', 'pm:member:read', 3, '查看项目成员', 341, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000002'), '成员-邀请', 'pm:member:invite', 3, '邀请成员/发起邀请', 342, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000003'), '成员-审批', 'pm:member:approve', 3, '审批加入申请/同意邀请', 343, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000004'), '成员-更新', 'pm:member:update', 3, '改角色/发起 owner 转让（owner 专属动作 Service 校验 role_code=project_owner）', 344, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000005'), '成员-移除', 'pm:member:remove', 3, '移除项目成员', 345, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000006'), '项目-更新', 'pm:project:update', 3, '修改项目设置（项目内）', 346, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000007'), '计划-创建', 'pm:plan:create', 3, '创建计划/排期', 347, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000008'), '计划-更新', 'pm:plan:update', 3, '更新计划/排期', 348, 1),
       (UUID_TO_BIN('018cc251-f465-7000-8000-000000000009'), '计划-删除', 'pm:plan:delete', 3, '删除计划/排期', 349, 1);

-- 说明：sys_role_permission 授权行用 INSERT IGNORE ... SELECT UUID_TO_BIN(UUID()), <role>, p.id
--       （与 V5 同样的幂等写法）：主键逐行随机，幂等由 sys_role_permission 上 (role_id, permission_id,
--       delete_time) 唯一键（uk_role_permission_dt）+ INSERT IGNORE 保证；若用固定主键则一次 SELECT
--       多码只插得进第一行（PRIMARY 冲突被 IGNORE 丢弃），因此不得使用固定 UUID 主键。
-- ============================================================================
-- 6. 默认授予
--    6.1 系统角色 admin：PM 系统域 3 码（pm:module:access / pm:project:create / pm:project:manage）；
--        项目域码（30 个）只能由 scope=project 的项目角色持有——与 PermissionDomain 域约束
--        （系统角色只能绑系统域码、项目角色只能绑项目域码）及 PRD §5.8.2 / §5.8.2(7) 一致
--    6.2 系统角色 user：pm:module:access + pm:project:create
--    6.3 项目角色 project_member / project_admin / project_owner：按 §5.8.2 矩阵
-- ============================================================================

INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), p.id
FROM sys_permission p
WHERE p.permission_code IN ('pm:module:access', 'pm:project:create', 'pm:project:manage');

INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), p.id
FROM sys_permission p
WHERE p.permission_code IN ('pm:module:access', 'pm:project:create');

-- project_member：全部 read + task:create/comment/edit/verify + standard/case 增删改
--                 + badcase:create + attachment:upload/delete + member:read
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f430-7000-8000-000000000003'), p.id
FROM sys_permission p
WHERE p.permission_code IN (
    'pm:task:read', 'pm:task:create', 'pm:task:comment', 'pm:task:edit', 'pm:task:verify',
    'pm:standard:read', 'pm:standard:create', 'pm:standard:update', 'pm:standard:delete',
    'pm:case:read', 'pm:case:create', 'pm:case:update', 'pm:case:delete',
    'pm:attachment:upload', 'pm:attachment:read', 'pm:attachment:delete',
    'pm:badcase:read', 'pm:badcase:create',
    'pm:member:read'
);

-- project_admin：member 全部 + task:delete + member:*（invite/approve/update/remove）
--                 + project:update + plan:* + badcase:update/delete
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f430-7000-8000-000000000002'), p.id
FROM sys_permission p
WHERE p.permission_code IN (
    'pm:task:read', 'pm:task:create', 'pm:task:comment', 'pm:task:edit', 'pm:task:delete', 'pm:task:verify',
    'pm:standard:read', 'pm:standard:create', 'pm:standard:update', 'pm:standard:delete',
    'pm:case:read', 'pm:case:create', 'pm:case:update', 'pm:case:delete',
    'pm:attachment:upload', 'pm:attachment:read', 'pm:attachment:delete',
    'pm:badcase:read', 'pm:badcase:create', 'pm:badcase:update', 'pm:badcase:delete',
    'pm:member:read', 'pm:member:invite', 'pm:member:approve', 'pm:member:update', 'pm:member:remove',
    'pm:project:update', 'pm:plan:create', 'pm:plan:update', 'pm:plan:delete'
);

-- project_owner：admin 全部 + 转让 owner / 删本项目（Service 校验 role_code=project_owner）
INSERT IGNORE INTO sys_role_permission (id, role_id, permission_id)
SELECT UUID_TO_BIN(UUID()), UUID_TO_BIN('018cc251-f430-7000-8000-000000000001'), p.id
FROM sys_permission p
WHERE p.permission_code IN (
    'pm:task:read', 'pm:task:create', 'pm:task:comment', 'pm:task:edit', 'pm:task:delete', 'pm:task:verify',
    'pm:standard:read', 'pm:standard:create', 'pm:standard:update', 'pm:standard:delete',
    'pm:case:read', 'pm:case:create', 'pm:case:update', 'pm:case:delete',
    'pm:attachment:upload', 'pm:attachment:read', 'pm:attachment:delete',
    'pm:badcase:read', 'pm:badcase:create', 'pm:badcase:update', 'pm:badcase:delete',
    'pm:member:read', 'pm:member:invite', 'pm:member:approve', 'pm:member:update', 'pm:member:remove',
    'pm:project:update', 'pm:plan:create', 'pm:plan:update', 'pm:plan:delete'
);

-- ============================================================================
-- 7. PM 模块菜单种子（与 pm:module:access 一起 seed，否则 web 前端无入口）
--    固定 UUID v7 幂等；目录（menu_type=1）+ 3 个菜单项（menu_type=2）。
-- ============================================================================

-- 7.1 一级目录「项目管理」
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status, is_hidden)
VALUES (UUID_TO_BIN('018cc251-f470-7000-8000-000000000001'), '项目管理', 'pm', NULL, 1,
        '/pm', NULL, 'FolderKanban', 'pm:module:access', 7, 1, 0);

-- 7.2 项目列表
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status, is_hidden)
VALUES (UUID_TO_BIN('018cc251-f470-7000-8000-000000000002'), '项目列表', 'pm:project', UUID_TO_BIN('018cc251-f470-7000-8000-000000000001'), 2,
        '/pm/project', '/pm/project/page', 'FolderKanban', 'pm:module:access', 1, 1, 0);

-- 7.3 任务看板
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status, is_hidden)
VALUES (UUID_TO_BIN('018cc251-f470-7000-8000-000000000003'), '任务看板', 'pm:task', UUID_TO_BIN('018cc251-f470-7000-8000-000000000001'), 2,
        '/pm/task', '/pm/task/page', 'ListTodo', 'pm:task:read', 2, 1, 0);

-- 7.4 Bad Case 经验库
INSERT IGNORE INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, permission_code, sort_order, status, is_hidden)
VALUES (UUID_TO_BIN('018cc251-f470-7000-8000-000000000004'), 'Bad Case 经验库', 'pm:badcase', UUID_TO_BIN('018cc251-f470-7000-8000-000000000001'), 2,
        '/pm/bad-case', '/pm/bad-case/page', 'BookMarked', 'pm:badcase:read', 3, 1, 0);

-- 7.5 菜单授权：admin 4 个菜单 + user 4 个菜单（固定 UUID v7 幂等）
INSERT IGNORE INTO sys_role_menu (id, role_id, menu_id)
VALUES (UUID_TO_BIN('018cc251-f471-7000-8000-000000000001'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000001')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000002'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000002')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000003'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000003')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000004'), UUID_TO_BIN('018cc251-f400-71d7-834f-5e1cc912b79f'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000004')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000011'), UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000001')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000012'), UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000002')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000013'), UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000003')),
       (UUID_TO_BIN('018cc251-f471-7000-8000-000000000014'), UUID_TO_BIN('018cc251-f401-7c58-8b8d-7f32383c0581'), UUID_TO_BIN('018cc251-f470-7000-8000-000000000004'));
