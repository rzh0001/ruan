-- ============================================================================
-- Ruan 全量初始化脚本（UUID v7 终态）
-- ----------------------------------------------------------------------------
-- 空库一次执行即可得到完整结构、应用/菜单/权限/字典/参数与 PM 状态模板种子。
-- 表结构采用逻辑删除双列（deleted/delete_time）与 (业务键..., delete_time) 唯一键；
-- 应用可见性只由 sys_role_menu 与 sys_permission/sys_role_permission 推导，
-- sys_app 不保存任何权限字段。
-- ============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `sys_app` (
  `id` binary(16) NOT NULL COMMENT '主键UUID v7',
  `app_code` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '应用编码',
  `app_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '应用名称',
  `icon` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图标',
  `base_path` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '路径前缀',
  `default_path` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '默认落地页',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态：1启用，0停用',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_app_code_dt` (`app_code`,`delete_time`),
  KEY `idx_sys_app_sort` (`sort_order`,`status`,`delete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='应用元数据';

CREATE TABLE `QRTZ_BLOB_TRIGGERS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `BLOB_DATA` blob,
  PRIMARY KEY (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`),
  CONSTRAINT `FK_QRTZ_BLOB_TRIGGERS_TRIGGERS` FOREIGN KEY (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`) REFERENCES `QRTZ_TRIGGERS` (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_CALENDARS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `CALENDAR_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `CALENDAR` blob NOT NULL,
  PRIMARY KEY (`SCHED_NAME`,`CALENDAR_NAME`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_CRON_TRIGGERS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `CRON_EXPRESSION` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TIME_ZONE_ID` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`),
  CONSTRAINT `FK_QRTZ_CRON_TRIGGERS_TRIGGERS` FOREIGN KEY (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`) REFERENCES `QRTZ_TRIGGERS` (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_FIRED_TRIGGERS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `ENTRY_ID` varchar(95) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `INSTANCE_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `FIRED_TIME` bigint NOT NULL,
  `SCHED_TIME` bigint NOT NULL,
  `PRIORITY` int NOT NULL,
  `STATE` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL,
  `JOB_NAME` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `JOB_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `IS_NONCONCURRENT` varchar(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `REQUESTS_RECOVERY` varchar(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`SCHED_NAME`,`ENTRY_ID`),
  KEY `IDX_QRTZ_FT_TRIG_INST_NAME` (`SCHED_NAME`,`INSTANCE_NAME`),
  KEY `IDX_QRTZ_FT_INST_JOB_REQ_RCVRY` (`SCHED_NAME`,`INSTANCE_NAME`,`REQUESTS_RECOVERY`),
  KEY `IDX_QRTZ_FT_J_G` (`SCHED_NAME`,`JOB_NAME`,`JOB_GROUP`),
  KEY `IDX_QRTZ_FT_JG` (`SCHED_NAME`,`JOB_GROUP`),
  KEY `IDX_QRTZ_FT_T_G` (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`),
  KEY `IDX_QRTZ_FT_TG` (`SCHED_NAME`,`TRIGGER_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_JOB_DETAILS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `JOB_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `JOB_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `DESCRIPTION` varchar(250) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `JOB_CLASS_NAME` varchar(250) COLLATE utf8mb4_unicode_ci NOT NULL,
  `IS_DURABLE` varchar(1) COLLATE utf8mb4_unicode_ci NOT NULL,
  `IS_NONCONCURRENT` varchar(1) COLLATE utf8mb4_unicode_ci NOT NULL,
  `IS_UPDATE_DATA` varchar(1) COLLATE utf8mb4_unicode_ci NOT NULL,
  `REQUESTS_RECOVERY` varchar(1) COLLATE utf8mb4_unicode_ci NOT NULL,
  `JOB_DATA` blob,
  PRIMARY KEY (`SCHED_NAME`,`JOB_NAME`,`JOB_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_LOCKS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `LOCK_NAME` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`SCHED_NAME`,`LOCK_NAME`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_PAUSED_TRIGGER_GRPS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`SCHED_NAME`,`TRIGGER_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_SCHEDULER_STATE` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `INSTANCE_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `LAST_CHECKIN_TIME` bigint NOT NULL,
  `CHECKIN_INTERVAL` bigint NOT NULL,
  PRIMARY KEY (`SCHED_NAME`,`INSTANCE_NAME`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_SIMPLE_TRIGGERS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `REPEAT_COUNT` bigint NOT NULL,
  `REPEAT_INTERVAL` bigint NOT NULL,
  `TIMES_TRIGGERED` bigint NOT NULL,
  PRIMARY KEY (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`),
  CONSTRAINT `FK_QRTZ_SIMPLE_TRIGGERS_TRIGGERS` FOREIGN KEY (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`) REFERENCES `QRTZ_TRIGGERS` (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_SIMPROP_TRIGGERS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `STR_PROP_1` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `STR_PROP_2` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `STR_PROP_3` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `INT_PROP_1` int DEFAULT NULL,
  `INT_PROP_2` int DEFAULT NULL,
  `LONG_PROP_1` bigint DEFAULT NULL,
  `LONG_PROP_2` bigint DEFAULT NULL,
  `DEC_PROP_1` decimal(13,4) DEFAULT NULL,
  `DEC_PROP_2` decimal(13,4) DEFAULT NULL,
  `BOOL_PROP_1` varchar(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `BOOL_PROP_2` varchar(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`),
  CONSTRAINT `FK_QRTZ_SIMPROP_TRIGGERS_TRIGGERS` FOREIGN KEY (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`) REFERENCES `QRTZ_TRIGGERS` (`SCHED_NAME`, `TRIGGER_NAME`, `TRIGGER_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `QRTZ_TRIGGERS` (
  `SCHED_NAME` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `JOB_NAME` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `JOB_GROUP` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `DESCRIPTION` varchar(250) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `NEXT_FIRE_TIME` bigint DEFAULT NULL,
  `PREV_FIRE_TIME` bigint DEFAULT NULL,
  `PRIORITY` int DEFAULT NULL,
  `TRIGGER_STATE` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL,
  `TRIGGER_TYPE` varchar(8) COLLATE utf8mb4_unicode_ci NOT NULL,
  `START_TIME` bigint NOT NULL,
  `END_TIME` bigint DEFAULT NULL,
  `CALENDAR_NAME` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `MISFIRE_INSTR` smallint DEFAULT NULL,
  `JOB_DATA` blob,
  PRIMARY KEY (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`),
  KEY `IDX_QRTZ_T_J` (`SCHED_NAME`,`JOB_NAME`,`JOB_GROUP`),
  KEY `IDX_QRTZ_T_C` (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`,`TRIGGER_STATE`),
  KEY `IDX_QRTZ_T_N_G_STATE` (`SCHED_NAME`,`TRIGGER_GROUP`,`TRIGGER_STATE`),
  KEY `IDX_QRTZ_T_N_STATE` (`SCHED_NAME`,`TRIGGER_NAME`,`TRIGGER_GROUP`,`TRIGGER_STATE`),
  KEY `IDX_QRTZ_T_NEXT_FIRE_TIME` (`SCHED_NAME`,`NEXT_FIRE_TIME`),
  KEY `IDX_QRTZ_T_NFT_ST` (`SCHED_NAME`,`TRIGGER_STATE`,`NEXT_FIRE_TIME`),
  KEY `IDX_QRTZ_T_NFT_MISFIRE` (`SCHED_NAME`,`MISFIRE_INSTR`,`NEXT_FIRE_TIME`),
  KEY `IDX_QRTZ_T_NFT_ST_MISFIRE` (`SCHED_NAME`,`MISFIRE_INSTR`,`NEXT_FIRE_TIME`,`TRIGGER_STATE`),
  KEY `IDX_QRTZ_T_NFT_ST_MISFIRE_GRP` (`SCHED_NAME`,`MISFIRE_INSTR`,`NEXT_FIRE_TIME`,`TRIGGER_GROUP`,`TRIGGER_STATE`),
  CONSTRAINT `FK_QRTZ_TRIGGERS_JOB_DETAILS` FOREIGN KEY (`SCHED_NAME`, `JOB_NAME`, `JOB_GROUP`) REFERENCES `QRTZ_JOB_DETAILS` (`SCHED_NAME`, `JOB_NAME`, `JOB_GROUP`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `job_info` (
  `id` binary(16) NOT NULL COMMENT '任务ID(UUID v7)',
  `job_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务名称',
  `job_group` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DEFAULT' COMMENT '任务组名',
  `invoke_target` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '调用目标',
  `job_params` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '任务参数',
  `cron_expression` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT 'cron执行表达式',
  `misfire_policy` tinyint DEFAULT '3' COMMENT '计划执行错误策略：1立即执行 2执行一次 3放弃执行',
  `concurrent` tinyint DEFAULT '1' COMMENT '是否并发执行：0允许 1禁止',
  `status` tinyint DEFAULT '0' COMMENT '状态：0正常 1暂停',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '备注信息',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_job_info_updated` (`updated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务调度表';
CREATE TABLE `job_log` (
  `id` binary(16) NOT NULL COMMENT '任务日志ID(UUID v7)',
  `job_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务名称',
  `job_group` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务组名',
  `invoke_target` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '调用目标',
  `job_params` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '任务参数',
  `job_message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '日志信息',
  `trace_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '链路追踪编号：关联同一次任务执行的后台运行日志',
  `status` tinyint DEFAULT '0' COMMENT '执行状态：0正常 1失败',
  `exception_info` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '异常信息',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `stop_time` datetime DEFAULT NULL COMMENT '结束时间',
  `cost_time` bigint DEFAULT '0' COMMENT '耗时(毫秒)',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_job_log_updated` (`updated`),
  KEY `idx_job_log_job_name_created` (`job_name`,`created`),
  KEY `idx_job_log_status_created` (`status`,`created`),
  KEY `idx_job_log_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务调度日志表';
CREATE TABLE `pm_bad_case` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目（经验库按项目汇总）',
  `task_id` binary(16) NOT NULL COMMENT '关联任务',
  `activity_id` binary(16) DEFAULT NULL COMMENT '关联哪次参与/活动（哪次 AI 执行）',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '哪里犯错了（现象/错误描述）',
  `lesson` text COLLATE utf8mb4_unicode_ci COMMENT '正确做法/应检查项（沉淀结论）',
  `source` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '来源端：frontend|backend|client|docs|test|other（必填）',
  `category` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类code：requirement|implementation|test_gap|edge_case|convention|other',
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'open' COMMENT '处理状态：open|processed|checklist',
  `standard_id` binary(16) DEFAULT NULL COMMENT '关联验收标准（可选）',
  `actor_type` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '记录者身份：user|agent',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_pm_bad_case_task` (`task_id`),
  KEY `idx_pm_bad_case_project_cat` (`project_id`,`source`,`category`,`created`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bad Case 记录（AI 执行犯错）';
CREATE TABLE `pm_plan` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '计划名称，如"12月迭代""Q1交付"',
  `goal` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '计划目标',
  `start_date` date DEFAULT NULL COMMENT '计划开始',
  `end_date` date DEFAULT NULL COMMENT '计划结束',
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'planned' COMMENT '状态：planned|active|closed',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_pm_plan_project` (`project_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='计划/排期';
CREATE TABLE `pm_project` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `key` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目KEY，如PROJ（工作项编号前缀）',
  `name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '项目名称',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '项目描述',
  `repo_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '代码仓库地址指针（平台不托管代码）',
  `base_branch` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '默认基线分支（如 master）',
  `num_seq` int NOT NULL DEFAULT '0' COMMENT '任务编号计数器（事务内自增分配 num）',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_project_key_dt` (`key`,`delete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目';
CREATE TABLE `pm_project_member` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目',
  `account_id` binary(16) NOT NULL COMMENT 'sys_account.id（人或agent）',
  `role_id` binary(16) NOT NULL COMMENT '项目角色：sys_role.id，且 scope=project',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_member_dt` (`project_id`,`account_id`,`delete_time`),
  KEY `idx_pm_member_account` (`account_id`),
  KEY `idx_pm_member_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目成员（当前有效）';
CREATE TABLE `pm_project_member_manage` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目',
  `account_id` binary(16) NOT NULL COMMENT '申请人或受邀人（sys_account.id）',
  `type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型：apply=申请加入|invite=邀请加入',
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '审批状态：pending|approved|rejected|expired',
  `requested_by` binary(16) NOT NULL COMMENT '发起者：申请人自己 / 邀请人',
  `handled_by` binary(16) DEFAULT NULL COMMENT '处理者：apply由admin审 / invite由被邀请人同意',
  `handled_at` datetime DEFAULT NULL COMMENT '处理时间',
  `target_role_id` binary(16) DEFAULT NULL COMMENT '目标项目角色 sys_role.id(scope=project)；apply默认member可改、invite由邀请人指定',
  `expires_at` datetime DEFAULT NULL COMMENT '邀请/申请过期时间，到期系统置 status=expired',
  `message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '申请理由/邀请附言',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_pm_join_project_status` (`project_id`,`status`),
  KEY `idx_pm_join_account` (`account_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目加入申请/邀请记录';
CREATE TABLE `pm_task` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目',
  `num` int NOT NULL COMMENT '项目内序号，与key组成PROJ-123',
  `type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型：epic|story|task|bug|subtask',
  `title` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务标题',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '结构化描述（JSON/Markdown）',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'backlog' COMMENT '状态code，指向 pm_task_state.code（全局模板+项目可覆盖，状态可自由编辑、无流程规则）',
  `priority` tinyint NOT NULL DEFAULT '3' COMMENT '优先级：1最高 2高 3中 4低 5最低',
  `assignee_id` binary(16) DEFAULT NULL COMMENT '当前执行人(actor：人或agent；任务当前分派给谁)',
  `reporter_id` binary(16) DEFAULT NULL COMMENT '创建人/报告人（sys_account.id）',
  `parent_id` binary(16) DEFAULT NULL COMMENT '父工作项（层级）',
  `plan_id` binary(16) DEFAULT NULL COMMENT '所属计划（排期）',
  `estimate` int DEFAULT NULL COMMENT '估点/工时',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_task_project_num_dt` (`project_id`,`num`,`delete_time`),
  KEY `idx_pm_task_type_status` (`type`,`status`),
  KEY `idx_pm_task_project_status` (`project_id`,`status`),
  KEY `idx_pm_task_project_assignee` (`project_id`,`assignee_id`,`status`),
  KEY `idx_pm_task_parent` (`parent_id`),
  KEY `idx_pm_task_plan` (`plan_id`),
  KEY `idx_pm_task_assignee` (`assignee_id`,`status`),
  KEY `idx_pm_task_updated` (`updated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一工作项';
CREATE TABLE `pm_task_activity` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
  `task_id` binary(16) NOT NULL COMMENT '所属任务',
  `operation` varchar(24) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '活动操作类型：comment|attachment|edit|system',
  `actor_id` binary(16) DEFAULT NULL COMMENT '动作账户（sys_account.id，人或agent）',
  `actor_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '动作身份类型：user|agent|system',
  `body` text COLLATE utf8mb4_unicode_ci COMMENT '评论正文/变更描述',
  `metadata` json DEFAULT NULL COMMENT '结构化载荷：edit记{field,from,to}（状态/转派/字段变更）',
  `session_id` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'AI会话ID（外部工具会话，如 orca_session_id），用于回溯会话原文',
  `model` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '执行所用模型（如 gpt-5-codex/claude-sonnet-4.5）',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_pm_task_act_time` (`task_id`,`created`),
  KEY `idx_pm_task_act_project` (`project_id`),
  KEY `idx_pm_task_act_session` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一活动流（业务只追加，禁止 UPDATE/DELETE；通用列保留对齐 BaseEntity）';
CREATE TABLE `pm_task_attachment` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
  `file_id` binary(16) NOT NULL COMMENT 'sys_file.id（复用文件存储/上传/去重）',
  `owner_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '挂载对象类型：activity|task|standard',
  `owner_id` binary(16) NOT NULL COMMENT '活动id或任务id或验收标准id',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_att_owner_file_dt` (`owner_type`,`owner_id`,`file_id`,`delete_time`),
  KEY `idx_pm_att_owner` (`owner_type`,`owner_id`),
  KEY `idx_pm_att_file` (`file_id`),
  KEY `idx_pm_att_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务附件关联（复用sys_file）';
CREATE TABLE `pm_task_case` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
  `standard_id` binary(16) NOT NULL COMMENT '所属验收标准',
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '测试案例描述，如"密码错误时返回401"',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '案例状态：pending|passed|failed',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_pm_case_project` (`project_id`),
  KEY `idx_pm_case_standard` (`standard_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='测试案例（绑定验收标准）';
CREATE TABLE `pm_task_standard` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) NOT NULL COMMENT '所属项目（冗余，用于项目维度数据权限）',
  `task_id` binary(16) NOT NULL COMMENT '所属任务',
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '验收条件描述，如"lint 0 error"',
  `status` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '验收状态：pending|passed|failed',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_pm_standard_project` (`project_id`,`task_id`),
  KEY `idx_pm_standard_task` (`task_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='验收标准';
CREATE TABLE `pm_task_state` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `project_id` binary(16) DEFAULT NULL COMMENT 'NULL=全局模板；非 NULL=项目覆盖/新增',
  `code` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '状态 code，如 backlog/todo/designing/developing/reviewing/testing/deploying/verifying/blocked/done/closed',
  `name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '显示名',
  `color` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '显示色',
  `category` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '语义分类：todo|active|done（仅语义分类，不驱动流程规则）',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pm_task_state_scope_code_dt` (`project_id`,`code`,`delete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务状态字典（全局模板+项目可覆盖）';
CREATE TABLE `sys_account` (
  `id` binary(16) NOT NULL COMMENT '主键(UUID v7)',
  `login_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `password` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '密码',
  `account_type` tinyint NOT NULL DEFAULT '0' COMMENT '账户类型',
  `nickname` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '昵称',
  `mobile` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '手机电话',
  `email` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '邮件',
  `avatar` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '账户头像',
  `data_scope` int DEFAULT '1' COMMENT '数据权限类型',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '数据状态：1正常，0停用',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '备注',
  `activation_token` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '激活链接',
  `activation_expired` datetime DEFAULT NULL COMMENT '过期时间',
  `activation_date` datetime DEFAULT NULL COMMENT '激活时间',
  `dept_id` binary(16) DEFAULT NULL COMMENT '所属部门ID',
  `position_id` binary(16) DEFAULT NULL COMMENT '职位ID',
  `real_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '真实姓名',
  `is_dept_leader` tinyint DEFAULT '0' COMMENT '是否部门主管：1是，0否',
  `pwd_update_time` datetime DEFAULT NULL COMMENT '密码最后修改时间（密码过期策略）',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '修改人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  `must_change_password` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否必须修改密码：1=必须（首次登录/重置后），0=否',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uni_login_name_dt` (`login_name`,`delete_time`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_position_id` (`position_id`),
  KEY `idx_account_email` (`email`),
  KEY `idx_account_activation_token` (`activation_token`),
  KEY `idx_sys_account_updated` (`updated`),
  KEY `idx_account_login_name` (`login_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账户';
CREATE TABLE `sys_account_dept` (
  `id` binary(16) NOT NULL COMMENT '主键(UUID v7)',
  `account_id` binary(16) NOT NULL COMMENT '账户ID',
  `dept_id` binary(16) NOT NULL COMMENT '部门ID',
  `position_id` binary(16) DEFAULT NULL COMMENT '在该部门担任的职位ID',
  `data_scope` tinyint DEFAULT NULL COMMENT '该部门数据权限覆盖：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=继承角色/职位',
  `is_primary` tinyint DEFAULT '0' COMMENT '是否主部门：1是，0否（登录默认选中）',
  `status` tinyint DEFAULT '1' COMMENT '状态：1正常，0停用',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_account_dept_dt` (`account_id`,`dept_id`,`delete_time`),
  KEY `fk_ad_position` (`position_id`),
  KEY `idx_ad_dept` (`dept_id`),
  KEY `idx_ad_account` (`account_id`),
  CONSTRAINT `fk_ad_account` FOREIGN KEY (`account_id`) REFERENCES `sys_account` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ad_dept` FOREIGN KEY (`dept_id`) REFERENCES `sys_dept` (`id`),
  CONSTRAINT `fk_ad_position` FOREIGN KEY (`position_id`) REFERENCES `sys_position` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账户-部门关联表（多部门数据权限）';
CREATE TABLE `sys_account_role` (
  `id` binary(16) NOT NULL COMMENT 'ID(UUID)',
  `account_id` binary(16) NOT NULL COMMENT '账户ID',
  `role_id` binary(16) NOT NULL COMMENT '角色ID',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_account_role_dt` (`account_id`,`role_id`,`delete_time`),
  KEY `idx_sar_role_id` (`role_id`),
  KEY `idx_sar_account_id` (`account_id`),
  CONSTRAINT `fk_sar_account` FOREIGN KEY (`account_id`) REFERENCES `sys_account` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_sar_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账户角色关联表';
CREATE TABLE `sys_api_key` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `account_id` binary(16) NOT NULL COMMENT '绑定的sys_account.id',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Key名称/用途',
  `key` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公开标识，如pk_8f3a1b2c；格式 pk_[0-9a-z]{8,28}',
  `secret_hash` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'hex(SHA-256(secret))，64位小写hex，不存明文',
  `allowed_permission_codes` json NOT NULL DEFAULT (_utf8mb4'[]') COMMENT 'API Key 允许的三段式接口权限码',
  `scopes` json NOT NULL DEFAULT (_utf8mb4'[]') COMMENT '【已废弃】旧技术白名单 scope，恒写[]，不复用/不解析/不参与判定',
  `last_used_at` datetime DEFAULT NULL COMMENT '最后使用时间（节流更新，>60s才写库）',
  `expires_at` datetime DEFAULT NULL COMMENT '过期时间，NULL=永不过期',
  `revoked` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否吊销：0=正常，1=已吊销（业务状态，与deleted分工）',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_api_key_key` (`key`),
  KEY `idx_sys_api_key_account` (`account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API Key(key+secret认证)';
CREATE TABLE `sys_config` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `config_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '参数名称',
  `config_key` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '参数键名',
  `config_value` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '参数键值',
  `remark` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '描述',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key_dt` (`config_key`,`delete_time`),
  KEY `idx_config_created` (`created`),
  KEY `idx_sys_config_updated` (`updated`),
  KEY `idx_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';
CREATE TABLE `sys_data_permission` (
  `id` binary(16) NOT NULL COMMENT 'ID(UUID v7)',
  `account_id` binary(16) NOT NULL COMMENT '账户ID',
  `data_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '数据类型（如：order, task等）',
  `data_id` binary(16) NOT NULL COMMENT '数据ID',
  `permission_type` tinyint DEFAULT '1' COMMENT '权限类型：1查看，2编辑，3删除',
  `assigned_by` binary(16) DEFAULT NULL COMMENT '分配人ID',
  `assigned_time` datetime DEFAULT NULL COMMENT '分配时间',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `status` tinyint DEFAULT '1' COMMENT '状态：1有效，0无效',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_sdp_account_data` (`account_id`,`data_type`,`data_id`),
  KEY `idx_sdp_assigned_by` (`assigned_by`),
  CONSTRAINT `fk_sdp_account` FOREIGN KEY (`account_id`) REFERENCES `sys_account` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据权限表';
CREATE TABLE `sys_dept` (
  `id` binary(16) NOT NULL COMMENT '部门ID(UUID v7)',
  `dept_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '部门名称',
  `parent_id` binary(16) DEFAULT NULL COMMENT '父部门ID：NULL表示顶级部门',
  `dept_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '部门编码',
  `dept_level` int DEFAULT '1' COMMENT '部门层级：1为顶级',
  `dept_path` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '部门路径：如：id1,id2,id3',
  `leader_account_id` binary(16) DEFAULT NULL COMMENT '部门主管账户ID',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `status` tinyint DEFAULT '1' COMMENT '状态：1正常，0停用',
  `sort_order` int DEFAULT '0' COMMENT '显示顺序',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept_code_dt` (`dept_code`,`delete_time`),
  KEY `idx_dept_code` (`dept_code`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_leader_account_id` (`leader_account_id`),
  KEY `idx_sys_dept_updated` (`updated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='部门表';
CREATE TABLE `sys_dict` (
  `id` binary(16) NOT NULL COMMENT '字典ID(UUID v7)',
  `dict_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典名称',
  `dict_code` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典标识',
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '字典描述',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_code_dt` (`dict_code`,`delete_time`),
  KEY `idx_dict_code` (`dict_code`),
  KEY `idx_sys_dict_updated` (`updated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典表';
CREATE TABLE `sys_dict_data` (
  `id` binary(16) NOT NULL COMMENT '字典数据ID(UUID v7)',
  `dict_code` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典标识',
  `dict_label` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典标签',
  `dict_value` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典键值',
  `parent_id` binary(16) DEFAULT NULL COMMENT '上级ID：NULL表示顶级',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '显示顺序',
  `tag_color` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签颜色',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_code_value_dt` (`dict_code`,`dict_value`,`delete_time`),
  KEY `idx_dd_dict_code` (`dict_code`),
  KEY `idx_dd_parent_id` (`parent_id`),
  KEY `idx_dd_sort_order` (`sort_order`),
  KEY `idx_sys_dict_data_updated` (`updated`),
  KEY `idx_dict_code_dict_value` (`dict_code`,`dict_value`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典数据表';
CREATE TABLE `sys_file` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `file_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `file_path` varchar(500) NOT NULL COMMENT '存储相对路径',
  `file_size` bigint NOT NULL COMMENT '文件大小(字节)',
  `file_md5` varchar(64) DEFAULT NULL COMMENT '文件MD5',
  `mime_type` varchar(100) DEFAULT NULL COMMENT 'MIME类型',
  `extension` varchar(20) DEFAULT NULL COMMENT '文件扩展名',
  `storage_config_id` binary(16) DEFAULT NULL COMMENT '存储配置ID',
  `url` varchar(500) DEFAULT NULL COMMENT '访问URL',
  `ref_count` int DEFAULT '1' COMMENT '引用计数',
  `is_public` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否公开访问：1是，0否',
  `created` datetime DEFAULT CURRENT_TIMESTAMP,
  `created_by` binary(16) DEFAULT NULL,
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `updated_by` binary(16) DEFAULT NULL,
  `version` bigint DEFAULT '0',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_md5` (`file_md5`),
  KEY `idx_storage_config` (`storage_config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件存储记录';
CREATE TABLE `sys_file_config` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `config_name` varchar(100) NOT NULL COMMENT '配置名称',
  `storage_type` varchar(20) NOT NULL DEFAULT 'local' COMMENT '存储类型: local/minio/oss',
  `is_default` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否默认配置',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态: 0=禁用 1=启用',
  `base_path` varchar(500) DEFAULT './uploads' COMMENT '本地存储根路径',
  `endpoint` varchar(500) DEFAULT NULL COMMENT 'MinIO endpoint',
  `access_key` varchar(255) DEFAULT NULL COMMENT 'MinIO accessKey',
  `secret_key` varchar(255) DEFAULT NULL COMMENT 'MinIO secretKey',
  `bucket` varchar(100) DEFAULT NULL COMMENT 'MinIO bucket',
  `region` varchar(50) DEFAULT NULL COMMENT 'MinIO region',
  `max_file_size` bigint DEFAULT '0' COMMENT '允许最大字节，0=不限制',
  `allowed_extensions` text COMMENT '允许扩展名白名单，逗号分隔',
  `enable_thumbnail` tinyint(1) DEFAULT '0' COMMENT '是否生成缩略图',
  `thumbnail_width` int DEFAULT '300' COMMENT '缩略图最大宽度',
  `thumbnail_height` int DEFAULT '300' COMMENT '缩略图最大高度',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人',
  `version` bigint DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件存储配置';
CREATE TABLE `sys_file_folder` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `name` varchar(100) NOT NULL COMMENT '文件夹名称',
  `user_id` binary(16) NOT NULL COMMENT '所属用户ID',
  `parent_id` binary(16) DEFAULT NULL COMMENT '父文件夹ID：NULL表示顶级',
  `sort_order` int DEFAULT '0' COMMENT '排序号',
  `created` datetime DEFAULT CURRENT_TIMESTAMP,
  `created_by` binary(16) DEFAULT NULL,
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `updated_by` binary(16) DEFAULT NULL,
  `version` bigint DEFAULT '0',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户文件文件夹';
CREATE TABLE `sys_file_upload_log` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `user_id` binary(16) DEFAULT NULL COMMENT '用户ID',
  `file_id` binary(16) DEFAULT NULL COMMENT '文件ID',
  `source` varchar(50) DEFAULT NULL COMMENT '上传来源',
  `upload_ip` varchar(50) DEFAULT NULL COMMENT '上传IP',
  `result` varchar(20) NOT NULL DEFAULT 'success' COMMENT '结果: success/failed',
  `fail_reason` varchar(500) DEFAULT NULL COMMENT '失败原因',
  `created` datetime DEFAULT CURRENT_TIMESTAMP,
  `created_by` binary(16) DEFAULT NULL,
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `updated_by` binary(16) DEFAULT NULL,
  `version` bigint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_file` (`file_id`),
  KEY `idx_source` (`source`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件上传日志';
CREATE TABLE `sys_login_log` (
  `id` binary(16) NOT NULL COMMENT '主键(UUID v7)',
  `account_id` binary(16) DEFAULT NULL COMMENT '账号ID',
  `login_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `login_ip` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '登录IP',
  `login_time` datetime NOT NULL COMMENT '登录时间',
  `status` int NOT NULL COMMENT '登录状态',
  `message` varchar(126) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '描述信息',
  `user_agent` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户代理',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID（异步线程无登录上下文时为空）',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '修改人ID',
  `version` bigint unsigned NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_login_log_account_time` (`account_id`,`login_time`),
  KEY `idx_sys_login_log_updated` (`updated`),
  KEY `idx_sys_login_log_login_time` (`login_time`),
  KEY `idx_sys_login_log_status_login_time` (`status`,`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录日志表';
CREATE TABLE `sys_menu` (
  `id` binary(16) NOT NULL COMMENT '菜单ID(UUID v7)',
  `app_id` binary(16) NOT NULL COMMENT '归属应用ID',
  `menu_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单名称',
  `menu_code` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单编码',
  `parent_id` binary(16) DEFAULT NULL COMMENT '父菜单ID：NULL表示顶级菜单',
  `menu_type` tinyint DEFAULT '1' COMMENT '菜单类型：1目录，2菜单，3按钮',
  `path` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '路由路径',
  `component` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '组件路径',
  `redirect` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '重定向路径',
  `icon` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图标',
  `title` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单标题',
  `is_hidden` tinyint DEFAULT '0' COMMENT '是否隐藏：1隐藏，0显示',
  `is_cache` tinyint DEFAULT '1' COMMENT '是否缓存：1缓存，0不缓存',
  `is_affix` tinyint DEFAULT '0' COMMENT '是否固定：1固定，0不固定',
  `permission_code` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '权限标识',
  `sort_order` int DEFAULT '0' COMMENT '显示顺序',
  `status` tinyint DEFAULT '1' COMMENT '状态：1正常，0停用',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_menu_code_dt` (`menu_code`,`delete_time`),
  KEY `idx_menu_code` (`menu_code`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_permission_code` (`permission_code`),
  KEY `idx_sys_menu_updated` (`updated`),
  KEY `idx_sys_menu_app_parent` (`app_id`,`parent_id`,`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单表';
CREATE TABLE `sys_notification` (
  `id` binary(16) NOT NULL COMMENT '主键UUIDv7',
  `recipient_id` binary(16) NOT NULL COMMENT '接收账户ID：sys_account.id',
  `channel` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'in_app' COMMENT '通知通道：in_app=站内通知',
  `category` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务分类：system/pm/file/job/security或调用方自定义分类',
  `event_type` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务事件码：约定<category>.<entity>.<action>',
  `title` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '通知标题（纯文本，禁止敏感信息）',
  `content` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '通知摘要（纯文本，禁止敏感信息）',
  `target_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '跳转对象类型：由调用方定义（如project/task/file）',
  `target_id` binary(16) DEFAULT NULL COMMENT '跳转对象ID',
  `target_url` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '站内相对跳转路径：由调用方生成',
  `actor_id` binary(16) DEFAULT NULL COMMENT '触发人账户ID：系统事件为NULL',
  `payload_json` json DEFAULT NULL COMMENT '最小结构化上下文JSON：禁止存secret/口令/敏感原文',
  `event_key` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '幂等键：按recipient_id+event_key+delete_time去重',
  `read_status` tinyint(1) NOT NULL DEFAULT '0' COMMENT '阅读状态：0=未读，1=已读',
  `read_at` datetime DEFAULT NULL COMMENT '阅读时间',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_noti_idempotency` (`recipient_id`,`event_key`,`delete_time`),
  KEY `idx_noti_recipient_created` (`recipient_id`,`read_status`,`created` DESC,`delete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内通知主表（单人单条）';
CREATE TABLE `sys_operation_log` (
  `id` binary(16) NOT NULL COMMENT '主键(UUID v7)',
  `module` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务模块',
  `action` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作动作',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作描述',
  `operator_id` binary(16) DEFAULT NULL COMMENT '操作人ID（未登录为空）',
  `operator_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '匿名' COMMENT '操作人名称',
  `request_method` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '请求方法（GET/POST/...）',
  `request_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '请求URL（含查询串）',
  `ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '客户端IP',
  `auth_type` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '认证方式：web=普通会话，apikey=API Key',
  `api_key` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'API Key公开标识（web请求为NULL）',
  `trace_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '链路追踪号（MDC traceId）',
  `params` text COLLATE utf8mb4_unicode_ci COMMENT '请求参数（敏感字段已脱敏）',
  `cost_ms` bigint NOT NULL DEFAULT '0' COMMENT '执行耗时（毫秒）',
  `status` int NOT NULL DEFAULT '1' COMMENT '执行状态：1成功 0失败',
  `error_info` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '异常简要信息',
  `operation_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作发生时间',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '修改人ID',
  `version` bigint unsigned NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_operation_log_time` (`operation_time`),
  KEY `idx_operation_log_operator` (`operator_id`,`operation_time`),
  KEY `idx_operation_log_module` (`module`,`operation_time`),
  KEY `idx_operation_log_status_time` (`status`,`operation_time`),
  KEY `idx_operation_log_api_key` (`api_key`),
  KEY `idx_operation_log_trace_id` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作审计日志表';
CREATE TABLE `sys_password_history` (
  `id` binary(16) NOT NULL COMMENT 'ID(UUID v7)',
  `account_id` binary(16) NOT NULL COMMENT '账户ID',
  `password` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '历史密码(BCrypt)',
  `created` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` bigint NOT NULL DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_ph_account_created` (`account_id`,`created`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账户密码历史表';
CREATE TABLE `sys_permission` (
  `id` binary(16) NOT NULL COMMENT '权限ID(UUID v7)',
  `permission_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '权限名称',
  `permission_code` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '权限编码',
  `permission_type` tinyint DEFAULT '3' COMMENT '权限类型：3接口权限',
  `resource_url` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '资源URL',
  `request_method` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '请求方法：GET,POST,PUT,DELETE等',
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '权限描述',
  `sort_order` int DEFAULT '0' COMMENT '显示顺序',
  `status` tinyint DEFAULT '1' COMMENT '状态：1正常，0停用',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_code_dt` (`permission_code`,`delete_time`),
  KEY `idx_perm_code` (`permission_code`),
  KEY `idx_resource_url` (`resource_url`),
  KEY `idx_sys_permission_updated` (`updated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限表';
CREATE TABLE `sys_position` (
  `id` binary(16) NOT NULL COMMENT '职位ID(UUID v7)',
  `position_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '职位名称',
  `position_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '职位编码',
  `position_level` int DEFAULT '1' COMMENT '职位级别，数字越大级别越高',
  `dept_id` binary(16) DEFAULT NULL COMMENT '职位归属部门ID',
  `data_scope` tinyint DEFAULT NULL COMMENT '职位携带的数据权限范围：1全部 2本部门及下级 3本部门 4仅本人 5自定义；NULL=不指定',
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '职位描述',
  `status` tinyint DEFAULT '1' COMMENT '状态：1正常，0停用',
  `sort_order` int DEFAULT '0' COMMENT '显示顺序',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_position_code_dt` (`position_code`,`delete_time`),
  KEY `idx_position_code` (`position_code`),
  KEY `idx_position_dept` (`dept_id`),
  KEY `idx_sys_position_updated` (`updated`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='职位表';
CREATE TABLE `sys_role` (
  `id` binary(16) NOT NULL COMMENT '角色ID(UUID v7)',
  `role_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `role_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色编码',
  `scope` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'system' COMMENT '角色作用域：system=系统角色，project=项目角色',
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色描述',
  `data_scope` tinyint DEFAULT '1' COMMENT '数据权限范围：1全部，2本部门及下级，3本部门，4仅本人',
  `status` tinyint DEFAULT '1' COMMENT '状态：1正常，0停用',
  `sort_order` int DEFAULT '0' COMMENT '显示顺序',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `role_code_dt` (`role_code`,`delete_time`),
  KEY `idx_role_code` (`role_code`),
  KEY `idx_sys_role_updated` (`updated`),
  KEY `idx_role_scope` (`scope`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';
CREATE TABLE `sys_role_menu` (
  `id` binary(16) NOT NULL COMMENT 'ID(UUID)',
  `role_id` binary(16) NOT NULL COMMENT '角色ID',
  `menu_id` binary(16) NOT NULL COMMENT '菜单ID',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu_dt` (`role_id`,`menu_id`,`delete_time`),
  KEY `idx_srm_menu_id` (`menu_id`),
  KEY `idx_srm_role_id` (`role_id`),
  CONSTRAINT `fk_srm_menu` FOREIGN KEY (`menu_id`) REFERENCES `sys_menu` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_srm_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';
CREATE TABLE `sys_role_permission` (
  `id` binary(16) NOT NULL COMMENT 'ID(UUID)',
  `role_id` binary(16) NOT NULL COMMENT '角色ID',
  `permission_id` binary(16) NOT NULL COMMENT '权限ID',
  `created` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `created_by` binary(16) DEFAULT NULL COMMENT '创建人ID',
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updated_by` binary(16) DEFAULT NULL COMMENT '更新人ID',
  `version` int DEFAULT '0' COMMENT '乐观锁',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_permission_dt` (`role_id`,`permission_id`,`delete_time`),
  KEY `idx_srp_permission_id` (`permission_id`),
  KEY `idx_srp_role_id` (`role_id`),
  CONSTRAINT `fk_srp_permission` FOREIGN KEY (`permission_id`) REFERENCES `sys_permission` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_srp_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色权限关联表';
CREATE TABLE `sys_user_file` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `user_id` binary(16) NOT NULL COMMENT '用户ID',
  `file_id` binary(16) NOT NULL COMMENT '文件ID',
  `folder_id` binary(16) DEFAULT NULL COMMENT '所属文件夹ID：NULL表示根目录',
  `file_name` varchar(255) NOT NULL COMMENT '用户侧文件名',
  `is_favorite` tinyint(1) DEFAULT '0' COMMENT '是否收藏',
  `deleted_at` datetime DEFAULT NULL COMMENT '软删除时间',
  `created` datetime DEFAULT CURRENT_TIMESTAMP,
  `created_by` binary(16) DEFAULT NULL,
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `updated_by` binary(16) DEFAULT NULL,
  `version` bigint DEFAULT '0',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_file` (`file_id`),
  KEY `idx_folder` (`folder_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户文件关联';
CREATE TABLE `sys_user_file_share` (
  `id` binary(16) NOT NULL COMMENT '主键ID(UUID v7)',
  `user_file_id` binary(16) NOT NULL COMMENT '用户文件ID',
  `file_id` binary(16) NOT NULL COMMENT '文件ID',
  `share_code` varchar(32) NOT NULL COMMENT '分享码',
  `share_type` tinyint NOT NULL DEFAULT '1' COMMENT '分享类型：1公开 2密码访问',
  `password` varchar(255) DEFAULT NULL COMMENT '访问密码(BCrypt)',
  `expire_at` datetime DEFAULT NULL COMMENT '过期时间',
  `download_limit` int DEFAULT '0' COMMENT '下载次数限制(0=不限)',
  `download_count` int DEFAULT '0' COMMENT '已下载次数',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1有效 0已撤销',
  `remark` varchar(500) DEFAULT NULL COMMENT '分享备注',
  `sharer_nickname` varchar(100) DEFAULT NULL COMMENT '分享人昵称',
  `created` datetime DEFAULT CURRENT_TIMESTAMP,
  `created_by` binary(16) DEFAULT NULL,
  `updated` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `updated_by` binary(16) DEFAULT NULL,
  `version` bigint DEFAULT '0',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '删除标记：0=正常，1=已删除',
  `delete_time` bigint NOT NULL DEFAULT '0' COMMENT '删除时间戳：0=正常，删除时写当前毫秒时间戳（唯一键差分）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_share_code_dt` (`share_code`,`delete_time`),
  KEY `idx_user_file` (`user_file_id`),
  KEY `idx_file` (`file_id`),
  KEY `idx_share_code` (`share_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户文件分享';

-- ============================================================================
-- 基础数据种子
-- ============================================================================

INSERT INTO `sys_app` (`id`, `app_code`, `app_name`, `icon`, `base_path`, `default_path`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F50070008000000000000001,'ruan-admin','Ruan 管理后台','Settings','/','/dashboard',10,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_app` (`id`, `app_code`, `app_name`, `icon`, `base_path`, `default_path`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F50070008000000000000002,'pm-workspace','项目管理','FolderKanban','/pm','/pm/project',20,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_account` (`id`, `login_name`, `password`, `account_type`, `nickname`, `mobile`, `email`, `avatar`, `data_scope`, `status`, `remark`, `activation_token`, `activation_expired`, `activation_date`, `dept_id`, `position_id`, `real_name`, `is_dept_leader`, `pwd_update_time`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`, `must_change_password`) VALUES (0x018CC251F402796A81574E606A2F3958,'admin','$2a$10$434ijQk7xgaxUBFSMGYA9uA32YMtn3.OFrRGzGH.UDPNF8cCdqM0S',1,'Admin','','admin@ruanzh.com','',1,1,'超级管理员账户',NULL,NULL,NULL,NULL,NULL,'系统管理员',0,NULL,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:52',NULL,0,0,0,1);
INSERT INTO `sys_account_role` (`id`, `account_id`, `role_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF052D1027F11F2948522FED3B93E81,0x018CC251F402796A81574E606A2F3958,0x018CC251F40071D7834F5E1CC912B79F,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `scope`, `description`, `data_scope`, `status`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40071D7834F5E1CC912B79F,'超级管理员','admin','system','系统超级管理员，拥有所有权限',1,1,0,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `scope`, `description`, `data_scope`, `status`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F4017C588B8D7F32383C0581,'普通用户','user','system','普通用户，拥有基本访问权限',2,1,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `scope`, `description`, `data_scope`, `status`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F43070008000000000000001,'项目负责人','project_owner','project','项目内最高角色：全部项目域权限 + 转让 owner + 删本项目',1,1,10,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `scope`, `description`, `data_scope`, `status`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F43070008000000000000002,'项目管理员','project_admin','project','项目管理员：成员管理/项目设置/计划/删除任务等',1,1,11,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `scope`, `description`, `data_scope`, `status`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F43070008000000000000003,'项目成员','project_member','project','项目成员：任务创建/评论/编辑/验收标准勾选，受限的编辑与标准维护',1,1,12,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF305CC027F11F2948522FED3B93E81,'密码最小长度','security.password.min.length','8','密码最短字符数，建议 6~12。修改后新密码即按此校验，存量密码不受影响','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF3065E027F11F2948522FED3B93E81,'密码最大长度','security.password.max.length','32','密码最长字符数，防止超长输入造成哈希计算开销。建议 32~128','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF306CE027F11F2948522FED3B93E81,'必须含大写字母','security.password.require.upper','true','1/true 时新密码必须包含 A-Z；0/false 关闭','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF306F8027F11F2948522FED3B93E81,'必须含小写字母','security.password.require.lower','true','1/true 时新密码必须包含 a-z；0/false 关闭','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF3071E027F11F2948522FED3B93E81,'必须含数字','security.password.require.digit','true','1/true 时新密码必须包含 0-9；0/false 关闭','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF30742027F11F2948522FED3B93E81,'必须含特殊字符','security.password.require.special','false','1/true 时新密码必须包含特殊符号(如 !@#$%)；0/false 关闭','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF30767027F11F2948522FED3B93E81,'密码有效期(天)','security.password.expire.days','90','密码过期天数，0 表示永不过期。到期后登录强制要求改密','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF30789027F11F2948522FED3B93E81,'禁止重复密码次数','security.password.history.count','5','登录/改密时不能使用最近这个次数的历史密码，0 表示不校验','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF307AB027F11F2948522FED3B93E81,'登录失败锁定次数','security.login.fail.max.count','5','密码错误达到该次数即触发账号锁定（与下方编号配合使用）','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF307CB027F11F2948522FED3B93E81,'登录失败锁定分钟','security.login.fail.lock.minutes','30','锁定持续时长（分钟），到期自动解除','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF307EA027F11F2948522FED3B93E81,'失败计数统计窗口','security.login.fail.lock.window','15','仅统计最近这个分钟内的失败次数，避免历史累计误锁','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF3080A027F11F2948522FED3B93E81,'登录失败锁定开关','security.login.fail.lock.enabled','true','1/true 启用失败锁定；0/false 仅记录日志不锁定','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF3082A027F11F2948522FED3B93E81,'自助注册开关','security.register.enabled','true','是否开放自助注册接口，0/false 关闭注册仅管理员建号','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F412748283F01E501CFC10AF,'文件存储类型','file_storage_type','文件存储配置的存储引擎类型','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F4137E5C8BDC2D46ABABFC47,'文件分享类型','file_share_type','用户文件分享的访问方式','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0191D770000070008000000000001901,'任务执行状态','job_exec_status','定时任务日志执行状态：0成功、1失败','2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D391190027F11F2948522FED3B93E81,'账户类型','sys_account_account_type','系统账户类型','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3974C9027F11F2948522FED3B93E81,'是否','YES_NO','通用是否字典','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F1991027F11F2948522FED3B93E81,'账户状态','sys_account_status','账户数据状态','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F1B0A027F11F2948522FED3B93E81,'数据权限范围','sys_account_data_scope','账户/角色的数据权限范围','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F1B45027F11F2948522FED3B93E81,'菜单类型','sys_menu_menu_type','菜单节点类型','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F1B6B027F11F2948522FED3B93E81,'启用状态','ENABLE_STATUS','通用启用/停用状态','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F1B8F027F11F2948522FED3B93E81,'角色状态','sys_role_status','角色状态','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0191D770000070008000000000001902,'job_exec_status','成功','0',NULL,1,'#52c41a','任务执行成功','2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0191D770000070008000000000001903,'job_exec_status','失败','1',NULL,2,'#ff4d4f','任务执行失败','2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF2BF96027F11F2948522FED3B93E81,'file_storage_type','本地存储','local',NULL,1,'#52c41a','服务器本地文件系统','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF2C0E9027F11F2948522FED3B93E81,'file_storage_type','MinIO','minio',NULL,2,'#1890ff','MinIO 对象存储','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF2C157027F11F2948522FED3B93E81,'file_storage_type','阿里云OSS','oss',NULL,3,'#ff4d4f','阿里云对象存储','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF2DB66027F11F2948522FED3B93E81,'file_share_type','公开分享','1',NULL,1,'#52c41a','无需密码可直接访问','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF2DC10027F11F2948522FED3B93E81,'file_share_type','密码访问','2',NULL,2,'#faad14','需要密码才能访问','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3952C6027F11F2948522FED3B93E81,'sys_account_account_type','管理员','1',NULL,1,'#1677ff','系统管理员','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3953E2027F11F2948522FED3B93E81,'sys_account_account_type','普通用户','2',NULL,2,'#52c41a','普通用户','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D395481027F11F2948522FED3B93E81,'sys_account_account_type','部门管理员','3',NULL,3,'#faad14','部门管理员','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3954DC027F11F2948522FED3B93E81,'sys_account_account_type','审计员','4',NULL,4,'#722ed1','审计员','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D39552A027F11F2948522FED3B93E81,'sys_account_account_type','访客','5',NULL,5,'#8c8c8c','访客','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D398232027F11F2948522FED3B93E81,'YES_NO','是','1',NULL,1,'#52c41a','是','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3982C4027F11F2948522FED3B93E81,'YES_NO','否','0',NULL,2,'#ff4d4f','否','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F46BA027F11F2948522FED3B93E81,'sys_account_status','正常','1',NULL,1,'#52c41a','账户正常','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F47CD027F11F2948522FED3B93E81,'sys_account_status','冻结','-1',NULL,2,'#ff4d4f','账户冻结','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F65A1027F11F2948522FED3B93E81,'sys_account_data_scope','全部数据','1',NULL,1,'#1677ff','超级管理员','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F6658027F11F2948522FED3B93E81,'sys_account_data_scope','本部门及下级','2',NULL,2,'#52c41a','部门主管','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F66B9027F11F2948522FED3B93E81,'sys_account_data_scope','仅本部门','3',NULL,3,'#faad14','部门员工','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F6708027F11F2948522FED3B93E81,'sys_account_data_scope','仅本人','4',NULL,4,'#722ed1','普通员工','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F6752027F11F2948522FED3B93E81,'sys_account_data_scope','自定义','5',NULL,5,'#8c8c8c','特殊分配','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F7ABC027F11F2948522FED3B93E81,'sys_menu_menu_type','目录','1',NULL,1,'#1677ff','目录','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F7B45027F11F2948522FED3B93E81,'sys_menu_menu_type','菜单','2',NULL,2,'#52c41a','菜单','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F7B95027F11F2948522FED3B93E81,'sys_menu_menu_type','按钮','3',NULL,3,'#faad14','按钮','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F920F027F11F2948522FED3B93E81,'ENABLE_STATUS','启用','1',NULL,1,'#52c41a','启用','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3F9289027F11F2948522FED3B93E81,'ENABLE_STATUS','停用','0',NULL,2,'#ff4d4f','停用','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3FA627027F11F2948522FED3B93E81,'sys_role_status','正常','1',NULL,1,'#52c41a','正常','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D3FA6B1027F11F2948522FED3B93E81,'sys_role_status','停用','0',NULL,2,'#ff4d4f','停用','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_dict_data` (`id`, `dict_code`, `dict_label`, `dict_value`, `parent_id`, `sort_order`, `tag_color`, `remark`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D442011027F11F2948522FED3B93E81,'sys_account_status','未激活','0',NULL,3,'#faad14','账户未激活（与 STATUS_INACTIVATE=0 对齐）','2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_file_config` (`id`, `config_name`, `storage_type`, `is_default`, `status`, `base_path`, `endpoint`, `access_key`, `secret_key`, `bucket`, `region`, `max_file_size`, `allowed_extensions`, `enable_thumbnail`, `thumbnail_width`, `thumbnail_height`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F41471508B334C699FDD2C97,'本地开发存储','local',1,1,'./uploads',NULL,NULL,NULL,NULL,NULL,52428800,'jpg,jpeg,png,gif,bmp,webp,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,zip,rar,7z,md',0,300,300,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F4037DEC879F003288DC0889,0x018CC251F50070008000000000000001,'仪表盘','dashboard',NULL,2,'/dashboard','/dashboard/page',NULL,'Home',NULL,0,1,0,'dashboard:view',1,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40477E983F455363447D96B,0x018CC251F50070008000000000000001,'系统管理','system',NULL,1,NULL,NULL,NULL,'Settings',NULL,0,1,0,NULL,2,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F406766B8FE3A0F0391B0501,0x018CC251F50070008000000000000001,'文件管理','file',NULL,1,NULL,NULL,NULL,'File',NULL,0,1,0,NULL,4,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F407716B8B88F3FE1B2E7D20,0x018CC251F50070008000000000000001,'账户管理','system:account',0x018CC251F40477E983F455363447D96B,2,'/system/account','/system/account/page',NULL,'Users',NULL,0,1,0,'system:account:view',1,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F408784789877423451C1DB8,0x018CC251F50070008000000000000001,'角色管理','system:role',0x018CC251F40477E983F455363447D96B,2,'/system/role','/system/role/page',NULL,'Shield',NULL,0,1,0,'system:role:view',2,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40973348CB55EBE475C4757,0x018CC251F50070008000000000000001,'部门管理','system:dept',0x018CC251F40477E983F455363447D96B,2,'/system/sysDept','/system/sysDept/page',NULL,'Building',NULL,0,1,0,'system:dept:view',3,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40A791287C1B443832E2166,0x018CC251F50070008000000000000001,'菜单管理','system:menu',0x018CC251F40477E983F455363447D96B,2,'/system/sysMenu','/system/sysMenu/page',NULL,'Menu',NULL,0,1,0,'system:menu:view',4,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40B72C489C7277B7831A72A,0x018CC251F50070008000000000000001,'字典管理','system:dict',0x018CC251F40477E983F455363447D96B,2,'/system/sysDict','/system/sysDict/page',NULL,'Bookmark',NULL,0,1,0,'system:dict:view',5,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40C7D3885EDCB954C80458A,0x018CC251F50070008000000000000001,'字典数据','system:dict-data',0x018CC251F40477E983F455363447D96B,2,'/system/sysDict/data','/system/sysDict/data/page',NULL,'List',NULL,0,1,0,'system:dictData:view',6,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40D746587BA4F7ABE63FBCF,0x018CC251F50070008000000000000001,'系统配置','system:config',0x018CC251F40477E983F455363447D96B,2,'/system/config','/system/config/page',NULL,'Cog',NULL,0,1,0,'system:config:view',7,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F40E78618326A9366F83176F,0x018CC251F50070008000000000000001,'职位管理','system:position',0x018CC251F40477E983F455363447D96B,2,'/system/sysPosition','/system/sysPosition/page',NULL,'UserCheck',NULL,0,1,0,'system:position:view',8,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F41071668E99E1EBFA858F3E,0x018CC251F50070008000000000000001,'我的文件','file:my',0x018CC251F406766B8FE3A0F0391B0501,2,'/file','/file/page',NULL,'FolderOpen',NULL,0,1,0,'file:my:view',1,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F41177DE81A55B61004E4BF4,0x018CC251F50070008000000000000001,'存储配置','file:config',0x018CC251F406766B8FE3A0F0391B0501,2,'/file/config','/file/config/page',NULL,'HardDrive',NULL,0,1,0,'file:config:view',2,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F42070008000000000000001,0x018CC251F50070008000000000000001,'定时任务','job',NULL,1,NULL,NULL,NULL,'Clock',NULL,1,1,0,NULL,5,0,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F42070008000000000000002,0x018CC251F50070008000000000000001,'定时任务','job:jobInfo',0x018CC251F42170008000000000000001,2,'/job/job-info','/job/job-info/page',NULL,'CalendarClock',NULL,0,1,0,'job:jobInfo:view',1,1,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F42070008000000000000003,0x018CC251F50070008000000000000001,'任务日志','job:jobLog',0x018CC251F42170008000000000000001,2,'/job/job-log','/job/job-log/page',NULL,'FileClock',NULL,0,1,0,'job:jobLog:view',2,1,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F42070008000000000000004,0x018CC251F50070008000000000000001,'运行日志','job:runtimeLog',0x018CC251F42170008000000000000001,2,'/job/runtime-log','job/runtimeLog/RuntimeLogPage',NULL,'FileText',NULL,0,1,0,'job:jobLog:logView',3,1,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F42170008000000000000001,0x018CC251F50070008000000000000001,'运维工具','ops',NULL,1,NULL,NULL,NULL,'Wrench',NULL,0,1,0,NULL,5,1,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47070008000000000000001,0x018CC251F50070008000000000000002,'项目管理','pm',NULL,1,'/pm',NULL,NULL,'FolderKanban',NULL,0,1,0,'pm:module:access',7,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47070008000000000000002,0x018CC251F50070008000000000000002,'项目列表','pm:project',0x018CC251F47070008000000000000001,2,'/pm/project','/pm/project/page',NULL,'FolderKanban',NULL,0,1,0,'pm:module:access',1,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47070008000000000000003,0x018CC251F50070008000000000000002,'任务看板','pm:task',0x018CC251F47070008000000000000001,2,'/pm/task','/pm/task/page',NULL,'ListTodo',NULL,0,1,0,'pm:task:read',2,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47070008000000000000004,0x018CC251F50070008000000000000002,'Bad Case 经验库','pm:badcase',0x018CC251F47070008000000000000001,2,'/pm/bad-case','/pm/bad-case/page',NULL,'BookMarked',NULL,0,1,0,'pm:badcase:read',3,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0192B000000070008000000000000001,0x018CC251F50070008000000000000001,'API 密钥','api-key',NULL,2,'/api-key','/api-key/page',NULL,'Key',NULL,0,1,0,NULL,6,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_menu` (`id`, `app_id`, `menu_name`, `menu_code`, `parent_id`, `menu_type`, `path`, `component`, `redirect`, `icon`, `title`, `is_hidden`, `is_cache`, `is_affix`, `permission_code`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000010,0x018CC251F50070008000000000000001,'应用管理','system:app',0x018CC251F40477E983F455363447D96B,2,'/system/app','/system/app/page',NULL,'Layers',NULL,0,1,0,'system:app:view',9,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F42070018000000000000001,'任务日志-查看运行日志','job:jobLog:logView',3,NULL,NULL,'任务日志-查看后台运行日志正文接口权限',89,1,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46070008000000000000001,'项目模块-准入','pm:module:access',3,NULL,NULL,'进入项目管理模块、查看自己参与的项目',201,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46070008000000000000002,'项目-创建','pm:project:create',3,NULL,NULL,'创建项目（创建者自动成为该项目 owner）',202,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46070008000000000000003,'项目-全局管理','pm:project:manage',3,NULL,NULL,'全局项目管理：读/改任意项目设置、介入任意项目成员管理；不含删除项目（仅 owner 可删）',203,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46170008000000000000001,'任务-查看','pm:task:read',3,NULL,NULL,'查看项目任务',301,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46170008000000000000002,'任务-创建','pm:task:create',3,NULL,NULL,'创建任务（可带初始验收标准/案例）',302,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46170008000000000000003,'任务-评论','pm:task:comment',3,NULL,NULL,'评论/带附件（独立码，不与 create 共用）',303,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46170008000000000000004,'任务-编辑','pm:task:edit',3,NULL,NULL,'编辑基础字段/改状态（状态自由编辑，无流程控制；member 限 assignee/创建者）',304,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46170008000000000000005,'任务-删除','pm:task:delete',3,NULL,NULL,'逻辑删除任务',305,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46170008000000000000006,'任务-验收','pm:task:verify',3,NULL,NULL,'勾选验收标准状态（pending/passed/failed）',306,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000001,'验收标准-查看','pm:standard:read',3,NULL,NULL,'查看验收标准',311,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000002,'验收标准-创建','pm:standard:create',3,NULL,NULL,'创建验收标准',312,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000003,'验收标准-更新','pm:standard:update',3,NULL,NULL,'更新验收标准',313,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000004,'验收标准-删除','pm:standard:delete',3,NULL,NULL,'删除验收标准',314,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000005,'测试案例-查看','pm:case:read',3,NULL,NULL,'查看测试案例',315,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000006,'测试案例-创建','pm:case:create',3,NULL,NULL,'创建测试案例',316,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000007,'测试案例-更新','pm:case:update',3,NULL,NULL,'更新测试案例',317,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46270008000000000000008,'测试案例-删除','pm:case:delete',3,NULL,NULL,'删除测试案例',318,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46370008000000000000001,'附件-上传','pm:attachment:upload',3,NULL,NULL,'上传证据/附件并挂载',321,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46370008000000000000002,'附件-查看','pm:attachment:read',3,NULL,NULL,'查看/下载项目附件（受控下载端点）',322,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46370008000000000000003,'附件-删除','pm:attachment:delete',3,NULL,NULL,'删除附件关联',323,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46470008000000000000001,'Bad Case-查看','pm:badcase:read',3,NULL,NULL,'查看/检索经验库',331,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46470008000000000000002,'Bad Case-创建','pm:badcase:create',3,NULL,NULL,'记录 Bad Case',332,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46470008000000000000003,'Bad Case-更新','pm:badcase:update',3,NULL,NULL,'更新 Bad Case（含沉淀 checklist）',333,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46470008000000000000004,'Bad Case-删除','pm:badcase:delete',3,NULL,NULL,'删除 Bad Case',334,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000001,'成员-查看','pm:member:read',3,NULL,NULL,'查看项目成员',341,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000002,'成员-邀请','pm:member:invite',3,NULL,NULL,'邀请成员/发起邀请',342,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000003,'成员-审批','pm:member:approve',3,NULL,NULL,'审批加入申请/同意邀请',343,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000004,'成员-更新','pm:member:update',3,NULL,NULL,'改角色/发起 owner 转让（owner 专属动作 Service 校验 role_code=project_owner）',344,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000005,'成员-移除','pm:member:remove',3,NULL,NULL,'移除项目成员',345,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000006,'项目-更新','pm:project:update',3,NULL,NULL,'修改项目设置（项目内）',346,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000007,'计划-创建','pm:plan:create',3,NULL,NULL,'创建计划/排期',347,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000008,'计划-更新','pm:plan:update',3,NULL,NULL,'更新计划/排期',348,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46570008000000000000009,'计划-删除','pm:plan:delete',3,NULL,NULL,'删除计划/排期',349,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46670008000000000000001,'计划-查看','pm:plan:read',3,NULL,NULL,'查看项目计划列表',350,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46670008000000000000002,'任务状态-查看','pm:task-state:read',3,NULL,NULL,'查看项目生效任务状态列表',351,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F46670008000000000000003,'项目-查看','pm:project:read',3,NULL,NULL,'查看项目详情与项目列表（API Key 须指定 projectId）',352,1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19070D027F11F2948522FED3B93E81,'账户-创建','system:account:create',3,NULL,NULL,'账户-创建接口权限',1,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1908A9027F11F2948522FED3B93E81,'账户-更新','system:account:update',3,NULL,NULL,'账户-更新接口权限',2,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190925027F11F2948522FED3B93E81,'账户-删除','system:account:delete',3,NULL,NULL,'账户-删除接口权限',3,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190969027F11F2948522FED3B93E81,'账户-查看','system:account:view',3,NULL,NULL,'账户-查看接口权限',4,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19099E027F11F2948522FED3B93E81,'账户-导出','system:account:export',3,NULL,NULL,'账户-导出接口权限',5,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1909FA027F11F2948522FED3B93E81,'账户-统计','system:account:count',3,NULL,NULL,'账户-统计接口权限',6,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190A36027F11F2948522FED3B93E81,'角色-创建','system:role:create',3,NULL,NULL,'角色-创建接口权限',7,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190A67027F11F2948522FED3B93E81,'角色-更新','system:role:update',3,NULL,NULL,'角色-更新接口权限',8,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190AA0027F11F2948522FED3B93E81,'角色-删除','system:role:delete',3,NULL,NULL,'角色-删除接口权限',9,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190B15027F11F2948522FED3B93E81,'角色-查看','system:role:view',3,NULL,NULL,'角色-查看接口权限',10,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190B49027F11F2948522FED3B93E81,'角色-导出','system:role:export',3,NULL,NULL,'角色-导出接口权限',11,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190B79027F11F2948522FED3B93E81,'角色-统计','system:role:count',3,NULL,NULL,'角色-统计接口权限',12,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190BA8027F11F2948522FED3B93E81,'部门-创建','system:dept:create',3,NULL,NULL,'部门-创建接口权限',13,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190BD5027F11F2948522FED3B93E81,'部门-更新','system:dept:update',3,NULL,NULL,'部门-更新接口权限',14,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190C02027F11F2948522FED3B93E81,'部门-删除','system:dept:delete',3,NULL,NULL,'部门-删除接口权限',15,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190C34027F11F2948522FED3B93E81,'部门-查看','system:dept:view',3,NULL,NULL,'部门-查看接口权限',16,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190C63027F11F2948522FED3B93E81,'部门-导出','system:dept:export',3,NULL,NULL,'部门-导出接口权限',17,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190C93027F11F2948522FED3B93E81,'部门-统计','system:dept:count',3,NULL,NULL,'部门-统计接口权限',18,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190CC1027F11F2948522FED3B93E81,'菜单-创建','system:menu:create',3,NULL,NULL,'菜单-创建接口权限',19,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190CEE027F11F2948522FED3B93E81,'菜单-更新','system:menu:update',3,NULL,NULL,'菜单-更新接口权限',20,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190D1B027F11F2948522FED3B93E81,'菜单-删除','system:menu:delete',3,NULL,NULL,'菜单-删除接口权限',21,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190D4B027F11F2948522FED3B93E81,'菜单-查看','system:menu:view',3,NULL,NULL,'菜单-查看接口权限',22,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190D7B027F11F2948522FED3B93E81,'菜单-导出','system:menu:export',3,NULL,NULL,'菜单-导出接口权限',23,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190DC7027F11F2948522FED3B93E81,'菜单-统计','system:menu:count',3,NULL,NULL,'菜单-统计接口权限',24,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190DFE027F11F2948522FED3B93E81,'字典-创建','system:dict:create',3,NULL,NULL,'字典-创建接口权限',25,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190E31027F11F2948522FED3B93E81,'字典-更新','system:dict:update',3,NULL,NULL,'字典-更新接口权限',26,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190E64027F11F2948522FED3B93E81,'字典-删除','system:dict:delete',3,NULL,NULL,'字典-删除接口权限',27,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190E91027F11F2948522FED3B93E81,'字典-查看','system:dict:view',3,NULL,NULL,'字典-查看接口权限',28,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190EC1027F11F2948522FED3B93E81,'字典-导出','system:dict:export',3,NULL,NULL,'字典-导出接口权限',29,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190EED027F11F2948522FED3B93E81,'字典-统计','system:dict:count',3,NULL,NULL,'字典-统计接口权限',30,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190F19027F11F2948522FED3B93E81,'字典数据-创建','system:dictData:create',3,NULL,NULL,'字典数据-创建接口权限',31,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190F49027F11F2948522FED3B93E81,'字典数据-更新','system:dictData:update',3,NULL,NULL,'字典数据-更新接口权限',32,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190F77027F11F2948522FED3B93E81,'字典数据-删除','system:dictData:delete',3,NULL,NULL,'字典数据-删除接口权限',33,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190FAC027F11F2948522FED3B93E81,'字典数据-查看','system:dictData:view',3,NULL,NULL,'字典数据-查看接口权限',34,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D190FDC027F11F2948522FED3B93E81,'字典数据-导出','system:dictData:export',3,NULL,NULL,'字典数据-导出接口权限',35,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19100C027F11F2948522FED3B93E81,'字典数据-统计','system:dictData:count',3,NULL,NULL,'字典数据-统计接口权限',36,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19103A027F11F2948522FED3B93E81,'系统配置-创建','system:config:create',3,NULL,NULL,'系统配置-创建接口权限',37,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19107B027F11F2948522FED3B93E81,'系统配置-更新','system:config:update',3,NULL,NULL,'系统配置-更新接口权限',38,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1910AA027F11F2948522FED3B93E81,'系统配置-删除','system:config:delete',3,NULL,NULL,'系统配置-删除接口权限',39,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1910D7027F11F2948522FED3B93E81,'系统配置-查看','system:config:view',3,NULL,NULL,'系统配置-查看接口权限',40,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19110B027F11F2948522FED3B93E81,'系统配置-导出','system:config:export',3,NULL,NULL,'系统配置-导出接口权限',41,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191139027F11F2948522FED3B93E81,'系统配置-统计','system:config:count',3,NULL,NULL,'系统配置-统计接口权限',42,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191167027F11F2948522FED3B93E81,'职位-创建','system:position:create',3,NULL,NULL,'职位-创建接口权限',43,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191196027F11F2948522FED3B93E81,'职位-更新','system:position:update',3,NULL,NULL,'职位-更新接口权限',44,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1911C6027F11F2948522FED3B93E81,'职位-删除','system:position:delete',3,NULL,NULL,'职位-删除接口权限',45,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1911F5027F11F2948522FED3B93E81,'职位-查看','system:position:view',3,NULL,NULL,'职位-查看接口权限',46,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191236027F11F2948522FED3B93E81,'职位-导出','system:position:export',3,NULL,NULL,'职位-导出接口权限',47,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191266027F11F2948522FED3B93E81,'职位-统计','system:position:count',3,NULL,NULL,'职位-统计接口权限',48,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191293027F11F2948522FED3B93E81,'权限-创建','system:permission:create',3,NULL,NULL,'权限-创建接口权限',49,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191316027F11F2948522FED3B93E81,'权限-更新','system:permission:update',3,NULL,NULL,'权限-更新接口权限',50,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1913B9027F11F2948522FED3B93E81,'权限-删除','system:permission:delete',3,NULL,NULL,'权限-删除接口权限',51,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191400027F11F2948522FED3B93E81,'权限-查看','system:permission:view',3,NULL,NULL,'权限-查看接口权限',52,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19143E027F11F2948522FED3B93E81,'权限-导出','system:permission:export',3,NULL,NULL,'权限-导出接口权限',53,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191472027F11F2948522FED3B93E81,'权限-统计','system:permission:count',3,NULL,NULL,'权限-统计接口权限',54,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1914A2027F11F2948522FED3B93E81,'登录日志-创建','system:loginLog:create',3,NULL,NULL,'登录日志-创建接口权限',55,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1914D7027F11F2948522FED3B93E81,'登录日志-更新','system:loginLog:update',3,NULL,NULL,'登录日志-更新接口权限',56,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191507027F11F2948522FED3B93E81,'登录日志-删除','system:loginLog:delete',3,NULL,NULL,'登录日志-删除接口权限',57,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191536027F11F2948522FED3B93E81,'登录日志-查看','system:loginLog:view',3,NULL,NULL,'登录日志-查看接口权限',58,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191567027F11F2948522FED3B93E81,'登录日志-导出','system:loginLog:export',3,NULL,NULL,'登录日志-导出接口权限',59,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19159B027F11F2948522FED3B93E81,'登录日志-统计','system:loginLog:count',3,NULL,NULL,'登录日志-统计接口权限',60,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1915CF027F11F2948522FED3B93E81,'角色权限关联-创建','system:rolePermission:create',3,NULL,NULL,'角色权限关联-创建接口权限',61,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191604027F11F2948522FED3B93E81,'角色权限关联-更新','system:rolePermission:update',3,NULL,NULL,'角色权限关联-更新接口权限',62,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191636027F11F2948522FED3B93E81,'角色权限关联-删除','system:rolePermission:delete',3,NULL,NULL,'角色权限关联-删除接口权限',63,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191668027F11F2948522FED3B93E81,'角色权限关联-查看','system:rolePermission:view',3,NULL,NULL,'角色权限关联-查看接口权限',64,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19169C027F11F2948522FED3B93E81,'角色菜单关联-创建','system:roleMenu:create',3,NULL,NULL,'角色菜单关联-创建接口权限',65,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1916CE027F11F2948522FED3B93E81,'角色菜单关联-更新','system:roleMenu:update',3,NULL,NULL,'角色菜单关联-更新接口权限',66,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1916FC027F11F2948522FED3B93E81,'角色菜单关联-删除','system:roleMenu:delete',3,NULL,NULL,'角色菜单关联-删除接口权限',67,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19172C027F11F2948522FED3B93E81,'角色菜单关联-查看','system:roleMenu:view',3,NULL,NULL,'角色菜单关联-查看接口权限',68,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19175D027F11F2948522FED3B93E81,'账户角色关联-创建','system:accountRole:create',3,NULL,NULL,'账户角色关联-创建接口权限',69,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19178C027F11F2948522FED3B93E81,'账户角色关联-更新','system:accountRole:update',3,NULL,NULL,'账户角色关联-更新接口权限',70,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1917BC027F11F2948522FED3B93E81,'账户角色关联-删除','system:accountRole:delete',3,NULL,NULL,'账户角色关联-删除接口权限',71,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1917EE027F11F2948522FED3B93E81,'账户角色关联-查看','system:accountRole:view',3,NULL,NULL,'账户角色关联-查看接口权限',72,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191821027F11F2948522FED3B93E81,'数据权限-创建','system:dataPermission:create',3,NULL,NULL,'数据权限-创建接口权限',73,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191851027F11F2948522FED3B93E81,'数据权限-更新','system:dataPermission:update',3,NULL,NULL,'数据权限-更新接口权限',74,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191885027F11F2948522FED3B93E81,'数据权限-删除','system:dataPermission:delete',3,NULL,NULL,'数据权限-删除接口权限',75,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191909027F11F2948522FED3B93E81,'数据权限-查看','system:dataPermission:view',3,NULL,NULL,'数据权限-查看接口权限',76,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191955027F11F2948522FED3B93E81,'任务信息-创建','job:jobInfo:create',3,NULL,NULL,'任务信息-创建接口权限',77,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191983027F11F2948522FED3B93E81,'任务信息-更新','job:jobInfo:update',3,NULL,NULL,'任务信息-更新接口权限',78,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1919B0027F11F2948522FED3B93E81,'任务信息-删除','job:jobInfo:delete',3,NULL,NULL,'任务信息-删除接口权限',79,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1919DB027F11F2948522FED3B93E81,'任务信息-查看','job:jobInfo:view',3,NULL,NULL,'任务信息-查看接口权限',80,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191A09027F11F2948522FED3B93E81,'任务信息-导出','job:jobInfo:export',3,NULL,NULL,'任务信息-导出接口权限',81,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191A4A027F11F2948522FED3B93E81,'任务信息-统计','job:jobInfo:count',3,NULL,NULL,'任务信息-统计接口权限',82,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191A78027F11F2948522FED3B93E81,'任务日志-创建','job:jobLog:create',3,NULL,NULL,'任务日志-创建接口权限',83,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191AA4027F11F2948522FED3B93E81,'任务日志-更新','job:jobLog:update',3,NULL,NULL,'任务日志-更新接口权限',84,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191AD1027F11F2948522FED3B93E81,'任务日志-删除','job:jobLog:delete',3,NULL,NULL,'任务日志-删除接口权限',85,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191B13027F11F2948522FED3B93E81,'任务日志-查看','job:jobLog:view',3,NULL,NULL,'任务日志-查看接口权限',86,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191B45027F11F2948522FED3B93E81,'任务日志-导出','job:jobLog:export',3,NULL,NULL,'任务日志-导出接口权限',87,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191B74027F11F2948522FED3B93E81,'任务日志-统计','job:jobLog:count',3,NULL,NULL,'任务日志-统计接口权限',88,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191BA1027F11F2948522FED3B93E81,'我的文件-创建','file:my:create',3,NULL,NULL,'我的文件-创建接口权限',89,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191BCB027F11F2948522FED3B93E81,'我的文件-更新','file:my:update',3,NULL,NULL,'我的文件-更新接口权限',90,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191BF6027F11F2948522FED3B93E81,'我的文件-删除','file:my:delete',3,NULL,NULL,'我的文件-删除接口权限',91,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191C2A027F11F2948522FED3B93E81,'我的文件-查看','file:my:view',3,NULL,NULL,'我的文件-查看接口权限',92,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191C58027F11F2948522FED3B93E81,'文件配置-创建','file:config:create',3,NULL,NULL,'文件配置-创建接口权限',93,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191C85027F11F2948522FED3B93E81,'文件配置-更新','file:config:update',3,NULL,NULL,'文件配置-更新接口权限',94,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191CB2027F11F2948522FED3B93E81,'文件配置-删除','file:config:delete',3,NULL,NULL,'文件配置-删除接口权限',95,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D191CDE027F11F2948522FED3B93E81,'文件配置-查看','file:config:view',3,NULL,NULL,'文件配置-查看接口权限',96,1,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000001,'应用管理-创建','system:app:create',3,NULL,NULL,'应用管理-创建接口权限',353,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000002,'应用管理-更新','system:app:update',3,NULL,NULL,'应用管理-更新接口权限',354,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000003,'应用管理-删除','system:app:delete',3,NULL,NULL,'应用管理-删除接口权限',355,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000004,'应用管理-查看','system:app:view',3,NULL,NULL,'应用管理-查看接口权限',356,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000005,'应用管理-导出','system:app:export',3,NULL,NULL,'应用管理-导出接口权限',357,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_permission` (`id`, `permission_name`, `permission_code`, `permission_type`, `resource_url`, `request_method`, `description`, `sort_order`, `status`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000006,'应用管理-统计','system:app:count',3,NULL,NULL,'应用管理-统计接口权限',358,1,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000001,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F47070008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000002,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F47070008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000003,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F47070008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000004,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F47070008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000011,0x018CC251F4017C588B8D7F32383C0581,0x018CC251F47070008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000012,0x018CC251F4017C588B8D7F32383C0581,0x018CC251F47070008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000013,0x018CC251F4017C588B8D7F32383C0581,0x018CC251F47070008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F47170008000000000000014,0x018CC251F4017C588B8D7F32383C0581,0x018CC251F47070008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0191D770000070008000000000000002,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F42070008000000000000004,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0191D770000070008000000000000003,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F42170008000000000000001,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0192B000000070008000000000000002,0x018CC251F40071D7834F5E1CC912B79F,0x0192B000000070008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0192B000000070008000000000000003,0x018CC251F4017C588B8D7F32383C0581,0x0192B000000070008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25CC3027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F4037DEC879F003288DC0889,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25DB4027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40477E983F455363447D96B,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25E6A027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F406766B8FE3A0F0391B0501,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25EA4027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F407716B8B88F3FE1B2E7D20,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25EC6027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F408784789877423451C1DB8,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25EE2027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40973348CB55EBE475C4757,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25EFD027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40A791287C1B443832E2166,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25F1A027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40B72C489C7277B7831A72A,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25F33027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40C7D3885EDCB954C80458A,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25F4E027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40D746587BA4F7ABE63FBCF,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25F68027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F40E78618326A9366F83176F,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25F9B027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F41071668E99E1EBFA858F3E,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6CF25FB5027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F41177DE81A55B61004E4BF4,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D51578B027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F42070008000000000000001,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D5158C5027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F42070008000000000000002,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D51590C027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F42070008000000000000003,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_role_menu` (`id`, `role_id`, `menu_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000011,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000010,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x0191D770000070008000000000000001,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F42070018000000000000001,'2026-12-28 05:27:52',NULL,'2026-12-28 05:27:52',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195135027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191C58027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195232027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191CB2027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195293027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191C85027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1952BD027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191CDE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1952E1027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191BA1027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195301027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191BF6027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195338027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191BCB027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19535E027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191C2A027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195381027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191A4A027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1953A4027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191955027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1953C9027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1919B0027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195403027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191A09027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195428027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191983027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195447027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1919DB027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195467027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191B74027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195486027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191A78027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1954A8027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191AD1027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1954C9027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191B45027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1954EC027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191AA4027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19550E027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191B13027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19552F027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1909FA027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19554E027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19070D027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19556D027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190925027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19558D027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19099E027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1955C8027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1908A9027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1955F7027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190969027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19561F027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19175D027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195644027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1917BC027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195668027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19178C027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19568C027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1917EE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1956AC027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191139027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1956CB027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19103A027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1956ED027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1910AA027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19570C027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19110B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19572C027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19107B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195762027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1910D7027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195784027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191821027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1957A6027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191885027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1957C6027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191851027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1957E6027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191909027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195807027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190C93027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195826027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190BA8027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195844027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190C02027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195863027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190C63027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195884027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190BD5027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1958A6027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190C34027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1958C9027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190EED027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1958EC027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190DFE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19590D027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190E64027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195930027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190EC1027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195952027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190E31027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195975027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190E91027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195998027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19100C027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1959B8027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190F19027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1959D6027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190F77027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D1959F7027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190FDC027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195A18027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190F49027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195A36027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190FAC027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195A55027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19159B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195A75027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1914A2027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195A94027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191507027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195AB4027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191567027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195AD4027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1914D7027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195AF5027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191536027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195B58027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190DC7027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195B79027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190CC1027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195BC5027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190D1B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195BE7027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190D7B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195C05027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190CEE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195C25027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190D4B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195C45027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191472027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195C66027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191293027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195C89027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1913B9027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195CAD027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19143E027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195CD0027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191316027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195CF0027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191400027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195D0F027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191266027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195D38027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191167027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195D59027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1911C6027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195D79027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191236027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195D98027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191196027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195DD8027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1911F5027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195E04027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190B79027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195E23027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190A36027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195E45027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190AA0027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195E64027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190B49027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195E84027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190A67027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195EA3027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D190B15027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195EC2027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19169C027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195EE1027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1916FC027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195F00027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1916CE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195F1F027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D19172C027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195F40027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D1915CF027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195F5F027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191636027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195F7E027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191604027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D195F9D027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x6D191668027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BC53027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191CDE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BCBA027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191C2A027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BCE3027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D1919DB027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BD08027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191B13027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BD2D027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D190969027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BD53027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D1917EE027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BD78027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D1910D7027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BD9E027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191909027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BDC3027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D190C34027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BDE7027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D190E91027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BE0B027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D190FAC027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BE2F027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191536027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BE53027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D190D4B027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BE77027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191400027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BE9B027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D1911F5027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BEBE027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D190B15027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BEE8027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D19172C027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6D19BF12027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x6D191668027F11F2948522FED3B93E81,'2026-12-28 05:27:51',NULL,'2026-12-28 05:27:51',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E240B65027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F46070008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E240C15027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F46070008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E240C60027F11F2948522FED3B93E81,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F46070008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24255E027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x018CC251F46070008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2425CB027F11F2948522FED3B93E81,0x018CC251F4017C588B8D7F32383C0581,0x018CC251F46070008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24376E027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46370008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2437D7027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46370008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243811027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46370008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243845027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46470008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243879027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46470008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2438AA027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2438DD027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000008,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24390D027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24396D027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000007,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2439A1027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46570008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2439D0027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2439FF027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243A2D027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243A5C027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46270008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243A8B027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46170008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243AB8027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46170008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243AE5027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46170008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243B11027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46170008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E243B3D027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46170008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245BCC027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46370008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245C32027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46370008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245C6C027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46370008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245C9D027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46470008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245CCF027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46470008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245D02027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46470008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245D34027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46470008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245D65027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245D95027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000008,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245DC3027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245DF1027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000007,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245E1F027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245E4F027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245E7F027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245EAF027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245EDF027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245F0C027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000007,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245F3A027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000009,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245F68027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000008,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245F96027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46570008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245FC4027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E245FF4027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E246024027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E246051027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46270008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2460B5027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46170008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2460E7027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46170008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E246114027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46170008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E246143027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46170008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E246171027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46170008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24619C027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46170008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247C65027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46370008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247CCA027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46370008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247D02027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46370008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247D32027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46470008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247D63027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46470008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247D94027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46470008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247DC2027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46470008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247DF0027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247E1E027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000008,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247E4C027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E247FDE027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000007,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248013027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248046027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248076027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2480A7027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2480D6027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248104027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000007,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248132027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000009,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248160027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000008,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24818D027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46570008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2481BC027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2481EB027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248218027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248244027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46270008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248271027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46170008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E24829E027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46170008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2482CB027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46170008000000000000005,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E2482F9027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46170008000000000000004,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248326027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46170008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E248353027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46170008000000000000006,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E36CAF9027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46670008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E36CC46027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46670008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E36CCA5027F11F2948522FED3B93E81,0x018CC251F43070008000000000000001,0x018CC251F46670008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E370029027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46670008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E3700BD027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46670008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E370106027F11F2948522FED3B93E81,0x018CC251F43070008000000000000002,0x018CC251F46670008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E371A18027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46670008000000000000001,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E371A90027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46670008000000000000003,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x6E371AC8027F11F2948522FED3B93E81,0x018CC251F43070008000000000000003,0x018CC251F46670008000000000000002,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000001,NULL,'backlog','待规划','#8B8C8F','todo',1,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000002,NULL,'todo','待办','#3B82F6','todo',2,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000003,NULL,'designing','设计中','#8B5CF6','active',3,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000004,NULL,'developing','开发中','#06B6D4','active',4,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000005,NULL,'reviewing','评审中','#F59E0B','active',5,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000006,NULL,'testing','测试中','#EC4899','active',6,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000007,NULL,'deploying','发布中','#14B8A6','active',7,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000008,NULL,'verifying','验收中','#A855F7','active',8,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000009,NULL,'blocked','阻塞','#EF4444','active',9,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000010,NULL,'done','已完成','#22C55E','done',10,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `pm_task_state` (`id`, `project_id`, `code`, `name`, `color`, `category`, `sort_order`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F45070008000000000000011,NULL,'closed','已关闭','#6B7280','done',11,'2026-12-28 05:27:53',NULL,'2026-12-28 05:27:53',NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000021,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000001,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000022,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000002,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000023,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000003,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000024,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000004,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000025,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000005,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `created`, `created_by`, `updated`, `updated_by`, `version`, `deleted`, `delete_time`) VALUES (0x018CC251F52070008000000000000026,0x018CC251F40071D7834F5E1CC912B79F,0x018CC251F52070008000000000000006,CURRENT_TIMESTAMP,NULL,CURRENT_TIMESTAMP,NULL,0,0,0);

SET FOREIGN_KEY_CHECKS = 1;
