-- =============================================
-- 修复 job_info 表主键问题并初始化数据
-- 版本: 3.0
-- 创建时间: 2025-12-09
-- 说明: 将主键从复合主键改为单主键 id，并插入 Binance 同步任务
-- =============================================

DROP TABLE IF EXISTS `job_info`;

CREATE TABLE `job_info` (
    `id`              INT AUTO_INCREMENT COMMENT '任务ID',
    `job_name`        VARCHAR(64)  DEFAULT ''        NOT NULL COMMENT '任务名称',
    `job_group`       VARCHAR(64)  DEFAULT 'DEFAULT' NOT NULL COMMENT '任务组名',
    `invoke_target`   VARCHAR(256)                   NOT NULL COMMENT '调用目标',
    `job_params`      VARCHAR(500) DEFAULT ''        NULL COMMENT '任务参数',
    `cron_expression` VARCHAR(255) DEFAULT ''        NULL COMMENT 'cron执行表达式',
    `misfire_policy`  TINYINT      DEFAULT 3         NULL COMMENT '计划执行错误策略（1立即执行 2执行一次 3放弃执行）',
    `concurrent`      TINYINT      DEFAULT 1         NULL COMMENT '是否并发执行（0允许 1禁止）',
    `status`          TINYINT      DEFAULT 0         NULL COMMENT '状态（0正常 1暂停）',
    `remark`          VARCHAR(500) DEFAULT ''        NULL COMMENT '备注信息',
    `created`         DATETIME     DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    `created_by`      BIGINT       DEFAULT 0         NOT NULL COMMENT '创建者',
    `updated`         DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NULL COMMENT '更新时间',
    `updated_by`      BIGINT       DEFAULT 0         NULL COMMENT '更新者',
    `version`         BIGINT       DEFAULT 0         NOT NULL COMMENT '乐观锁',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时任务调度表';

-- =============================================
-- 初始化任务数据
-- =============================================

-- K线数据同步任务 (每分钟执行)
INSERT INTO `job_info` (`job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `remark`, `created_by`) 
VALUES 
('Binance K-line Sync', 'DEFAULT', 'binanceSyncTask.syncKlinesTask()', '0 0/1 * * * ?', 3, 1, 0, 'Binance K线数据同步任务(持续同步直到最新)', 1);
