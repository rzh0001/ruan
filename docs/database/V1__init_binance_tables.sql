-- =============================================
-- Binance 模块数据库初始化脚本
-- 版本: 2.0
-- 创建时间: 2025-11-27
-- 说明: 遵循项目设计规范,所有表包含5个公共字段
-- =============================================

-- =============================================
-- 1. Binance 账户表
-- =============================================
DROP TABLE IF EXISTS `binance_trade`;
DROP TABLE IF EXISTS `binance_order`;
DROP TABLE IF EXISTS `binance_account_balance`;
DROP TABLE IF EXISTS `binance_account`;
CREATE TABLE IF NOT EXISTS `binance_account`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_name` VARCHAR(50)  NOT NULL COMMENT '账户名称',
    `mobile`       VARCHAR(20)           DEFAULT NULL COMMENT '绑定手机号',
    `email`        VARCHAR(100)          DEFAULT NULL COMMENT '绑定邮箱',
    `api_key`      VARCHAR(200) NOT NULL COMMENT 'Binance API Key',
    `secret_key`   VARCHAR(200) NOT NULL COMMENT 'Binance Secret Key(加密存储)',
    `is_active`    TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用',
    `remark`       VARCHAR(500)          DEFAULT NULL COMMENT '备注',
    `created`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`   BIGINT                DEFAULT NULL COMMENT '创建人ID',
    `updated`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`   BIGINT                DEFAULT NULL COMMENT '更新人ID',
    `version`      BIGINT       NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_api_key` (`api_key`),
    KEY `idx_account_name` (`account_name`),
    KEY `idx_is_active` (`is_active`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='Binance账户表';

-- =============================================
-- 2. 交易对信息表
-- =============================================
DROP TABLE IF EXISTS `binance_symbol`;
CREATE TABLE IF NOT EXISTS `binance_symbol`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `symbol`      VARCHAR(20) NOT NULL COMMENT '交易对符号,如BTCUSDT',
    `base_asset`  VARCHAR(20) NOT NULL COMMENT '基础资产,如BTC',
    `quote_asset` VARCHAR(20) NOT NULL COMMENT '计价资产,如USDT',
    `status`      VARCHAR(20) NOT NULL COMMENT '交易对状态(TRADING,BREAK等)',
    `is_active`   TINYINT     NOT NULL DEFAULT 1 COMMENT '是否启用监控',
    `created`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`  BIGINT               DEFAULT NULL COMMENT '创建人ID',
    `updated`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`  BIGINT               DEFAULT NULL COMMENT '更新人ID',
    `version`     BIGINT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_symbol` (`symbol`),
    KEY `idx_base_asset` (`base_asset`),
    KEY `idx_quote_asset` (`quote_asset`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='交易对信息表';

-- =============================================
-- 3. K线数据表
-- =============================================
DROP TABLE IF EXISTS `binance_kline`;
CREATE TABLE IF NOT EXISTS `binance_kline`
(
    `id`                     BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `symbol`                 VARCHAR(20)    NOT NULL COMMENT '交易对符号',
    `interval`               VARCHAR(10)    NOT NULL COMMENT 'K线周期(1m,5m,15m,1h,4h,1d等)',
    `open_time`              DATETIME       NOT NULL COMMENT '开盘时间',
    `open_price`             DECIMAL(20, 8) NOT NULL COMMENT '开盘价',
    `high_price`             DECIMAL(20, 8) NOT NULL COMMENT '最高价',
    `low_price`              DECIMAL(20, 8) NOT NULL COMMENT '最低价',
    `close_price`            DECIMAL(20, 8) NOT NULL COMMENT '收盘价',
    `volume`                 DECIMAL(20, 8) NOT NULL COMMENT '成交量(基础资产)',
    `close_time`             DATETIME       NOT NULL COMMENT '收盘时间',
    `quote_volume`           DECIMAL(20, 8) NOT NULL COMMENT '成交额(计价资产)',
    `trade_count`            INT            NOT NULL COMMENT '成交笔数',
    `taker_buy_base_volume`  DECIMAL(20, 8) NULL COMMENT '主动买入成交量(基础资产)',
    `taker_buy_quote_volume` DECIMAL(20, 8) NULL COMMENT '主动买入成交额(计价资产)',
    `created`                DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`             BIGINT                  DEFAULT NULL COMMENT '创建人ID',
    `updated`                DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`             BIGINT                  DEFAULT NULL COMMENT '更新人ID',
    `version`                BIGINT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_symbol_interval_time` (`symbol`, `interval`, `open_time`),
    KEY `idx_symbol_interval` (`symbol`, `interval`),
    KEY `idx_open_time` (`open_time`),
    KEY `idx_close_time` (`close_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='K线数据表';

-- =============================================
-- 4. 订单表
-- =============================================
CREATE TABLE IF NOT EXISTS `binance_order`
(
    `id`                   BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id`           BIGINT         NOT NULL COMMENT 'Binance账户ID',
    `symbol`               VARCHAR(20)    NOT NULL COMMENT '交易对符号',
    `order_id`             BIGINT         NOT NULL COMMENT 'Binance订单ID',
    `client_order_id`      VARCHAR(50)             DEFAULT NULL COMMENT '客户端订单ID',
    `price`                DECIMAL(20, 8) NOT NULL COMMENT '订单价格',
    `orig_qty`             DECIMAL(20, 8) NOT NULL COMMENT '原始下单数量',
    `executed_qty`         DECIMAL(20, 8) NOT NULL DEFAULT 0 COMMENT '已成交数量',
    `cumulative_quote_qty` DECIMAL(20, 8) NOT NULL DEFAULT 0 COMMENT '累计成交金额',
    `status`               VARCHAR(20)    NOT NULL COMMENT '订单状态(NEW,PARTIALLY_FILLED,FILLED,CANCELED,EXPIRED等)',
    `time_in_force`        VARCHAR(10)    NOT NULL COMMENT '有效方式(GTC,IOC,FOK)',
    `type`                 VARCHAR(30)    NOT NULL COMMENT '订单类型(LIMIT,MARKET,STOP_LOSS等)',
    `side`                 VARCHAR(10)    NOT NULL COMMENT '订单方向(BUY,SELL)',
    `stop_price`           DECIMAL(20, 8)          DEFAULT NULL COMMENT '止损价格',
    `iceberg_qty`          DECIMAL(20, 8)          DEFAULT NULL COMMENT '冰山订单数量',
    `order_time`           DATETIME       NOT NULL COMMENT '订单创建时间',
    `update_time`          DATETIME       NOT NULL COMMENT '订单更新时间',
    `is_working`           TINYINT        NOT NULL DEFAULT 1 COMMENT '订单是否有效',
    `orig_quote_order_qty` DECIMAL(20, 8)          DEFAULT NULL COMMENT '原始下单金额(市价单)',
    `order_list_id`        BIGINT                  DEFAULT NULL COMMENT 'OCO订单列表ID(-1表示非OCO)',
    `created`              DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`           BIGINT                  DEFAULT NULL COMMENT '创建人ID',
    `updated`              DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`           BIGINT                  DEFAULT NULL COMMENT '更新人ID',
    `version`              BIGINT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_id` (`order_id`),
    KEY `idx_account_id` (`account_id`),
    KEY `idx_symbol` (`symbol`),
    KEY `idx_client_order_id` (`client_order_id`),
    KEY `idx_status` (`status`),
    KEY `idx_order_time` (`order_time`),
    KEY `idx_symbol_status` (`symbol`, `status`),
    CONSTRAINT `fk_order_account` FOREIGN KEY (`account_id`) REFERENCES `binance_account` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单表';

-- =============================================
-- 5. 成交记录表
-- =============================================
CREATE TABLE IF NOT EXISTS `binance_trade`
(
    `id`               BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id`       BIGINT         NOT NULL COMMENT 'Binance账户ID',
    `symbol`           VARCHAR(20)    NOT NULL COMMENT '交易对符号',
    `trade_id`         BIGINT         NOT NULL COMMENT 'Binance成交ID',
    `order_id`         BIGINT         NOT NULL COMMENT '订单ID',
    `price`            DECIMAL(20, 8) NOT NULL COMMENT '成交价格',
    `qty`              DECIMAL(20, 8) NOT NULL COMMENT '成交数量',
    `quote_qty`        DECIMAL(20, 8) NOT NULL COMMENT '成交金额',
    `commission`       DECIMAL(20, 8) NOT NULL COMMENT '手续费',
    `commission_asset` VARCHAR(10)    NOT NULL COMMENT '手续费资产',
    `trade_time`       DATETIME       NOT NULL COMMENT '成交时间',
    `is_buyer`         TINYINT        NOT NULL COMMENT '是否为买方',
    `is_maker`         TINYINT        NOT NULL COMMENT '是否为挂单方',
    `is_best_match`    TINYINT                 DEFAULT NULL COMMENT '是否为最优匹配',
    `created`          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`       BIGINT                  DEFAULT NULL COMMENT '创建人ID',
    `updated`          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`       BIGINT                  DEFAULT NULL COMMENT '更新人ID',
    `version`          BIGINT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_trade_id` (`trade_id`),
    KEY `idx_account_id` (`account_id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_symbol` (`symbol`),
    KEY `idx_trade_time` (`trade_time`),
    CONSTRAINT `fk_trade_account` FOREIGN KEY (`account_id`) REFERENCES `binance_account` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='成交记录表';

-- =============================================
-- 6. 账户余额表
-- =============================================
DROP TABLE IF EXISTS `binance_account_balance`;
CREATE TABLE IF NOT EXISTS `binance_account_balance`
(
    `id`            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id`    BIGINT         NOT NULL COMMENT 'Binance账户ID',
    `account_type`  VARCHAR(20)    NOT NULL COMMENT '账户类型(SPOT/MARGIN/FUTURES/EARN)',
    `asset`         VARCHAR(10)    NOT NULL COMMENT '资产名称',
    `free`          DECIMAL(20, 8) NOT NULL COMMENT '可用余额',
    `locked`        DECIMAL(20, 8) NOT NULL COMMENT '冻结余额',
    `borrowed`      DECIMAL(20, 8) DEFAULT NULL COMMENT '借款金额(仅MARGIN账户)',
    `interest`      DECIMAL(20, 8) DEFAULT NULL COMMENT '利息(仅MARGIN账户)',
    `net_asset`     DECIMAL(20, 8) DEFAULT NULL COMMENT '净资产(仅MARGIN账户)',
    `snapshot_time` DATETIME       NOT NULL COMMENT '快照时间',
    `created`       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`    BIGINT                  DEFAULT NULL COMMENT '创建人ID',
    `updated`       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`    BIGINT                  DEFAULT NULL COMMENT '更新人ID',
    `version`       BIGINT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_account_type_asset` (`account_id`, `account_type`, `asset`),
    KEY `idx_snapshot_time` (`snapshot_time`),
    CONSTRAINT `fk_balance_account` FOREIGN KEY (`account_id`) REFERENCES `binance_account` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='账户余额表';

-- =============================================
-- 7. K线同步配置表
-- =============================================
DROP TABLE IF EXISTS `binance_kline_config`;
CREATE TABLE IF NOT EXISTS `binance_kline_config`
(
    `id`              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `symbol`          VARCHAR(20) NOT NULL COMMENT '交易对符号,如BTCUSDT',
    `interval`        VARCHAR(10) NOT NULL COMMENT 'K线周期(1m,5m,1h,1d等)',
    `start_time`      DATETIME    NOT NULL COMMENT '配置的同步起始时间',
    `last_check_time` DATETIME             DEFAULT NULL COMMENT '上次完整性检查/同步完成的时间点',
    `status`          TINYINT     NOT NULL DEFAULT 1 COMMENT '状态(1:启用, 0:暂停)',
    `remark`          VARCHAR(500)         DEFAULT NULL COMMENT '备注',
    `created`         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by`      BIGINT               DEFAULT NULL COMMENT '创建人ID',
    `updated`         DATETIME    NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by`      BIGINT               DEFAULT NULL COMMENT '更新人ID',
    `version`         BIGINT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_symbol_interval` (`symbol`, `interval`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='Binance K线同步配置表';

-- =============================================
-- 初始化示例数据(可选)
-- =============================================

-- 插入K线同步配置示例
INSERT INTO `binance_kline_config` (`symbol`, `interval`, `start_time`, `status`, `remark`, `created_by`)
VALUES ('BTCUSDT', '1h', '2024-01-01 00:00:00', 1, 'BTC/USDT 1小时K线', 1),
       ('ETHUSDT', '1h', '2024-01-01 00:00:00', 1, 'ETH/USDT 1小时K线', 1)
ON DUPLICATE KEY UPDATE `updated` = CURRENT_TIMESTAMP;
