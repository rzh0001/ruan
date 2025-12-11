-- =============================================
-- Binance 账户余额分表重建脚本
-- 说明: 将原 binance_account_balance 拆分为四个独立表
-- =============================================

-- 删除旧表
DROP TABLE IF EXISTS `binance_account_balance`;

-- 1. 现货余额表
DROP TABLE IF EXISTS `binance_spot_balance`;
CREATE TABLE `binance_spot_balance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id` BIGINT NOT NULL COMMENT 'Binance账户ID',
    `asset` VARCHAR(20) NOT NULL COMMENT '资产名称',
    `free` DECIMAL(30, 8) NOT NULL COMMENT '可用余额',
    `locked` DECIMAL(30, 8) NOT NULL COMMENT '冻结余额',
    `snapshot_time` DATETIME NOT NULL COMMENT '快照时间',
    `created` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by` BIGINT DEFAULT NULL COMMENT '创建人ID',
    `updated` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by` BIGINT DEFAULT NULL COMMENT '更新人ID',
    `version` BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_spot_account_asset` (`account_id`, `asset`),
    KEY `idx_spot_time` (`snapshot_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='现货余额表';

-- 2. 杠杆余额表
DROP TABLE IF EXISTS `binance_margin_balance`;
CREATE TABLE `binance_margin_balance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id` BIGINT NOT NULL COMMENT 'Binance账户ID',
    `asset` VARCHAR(20) NOT NULL COMMENT '资产名称',
    `free` DECIMAL(30, 8) NOT NULL COMMENT '可用余额',
    `locked` DECIMAL(30, 8) NOT NULL COMMENT '冻结余额',
    `borrowed` DECIMAL(30, 8) NOT NULL DEFAULT 0 COMMENT '借款金额',
    `interest` DECIMAL(30, 8) NOT NULL DEFAULT 0 COMMENT '应还利息',
    `net_asset` DECIMAL(30, 8) NOT NULL DEFAULT 0 COMMENT '净资产',
    `is_isolated` TINYINT NOT NULL DEFAULT 0 COMMENT '是否逐仓(0:全仓, 1:逐仓)',
    `snapshot_time` DATETIME NOT NULL COMMENT '快照时间',
    `created` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by` BIGINT DEFAULT NULL COMMENT '创建人ID',
    `updated` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by` BIGINT DEFAULT NULL COMMENT '更新人ID',
    `version` BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_margin_account_asset` (`account_id`, `asset`, `is_isolated`),
    KEY `idx_margin_time` (`snapshot_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='杠杆余额表';

-- 3. 合约余额表
DROP TABLE IF EXISTS `binance_futures_balance`;
CREATE TABLE `binance_futures_balance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id` BIGINT NOT NULL COMMENT 'Binance账户ID',
    `asset` VARCHAR(20) NOT NULL COMMENT '资产名称',
    `balance` DECIMAL(30, 8) NOT NULL COMMENT '账户余额',
    `cross_wallet_balance` DECIMAL(30, 8) DEFAULT 0 COMMENT '全仓钱包余额',
    `cross_un_pnl` DECIMAL(30, 8) DEFAULT 0 COMMENT '全仓未实现盈亏',
    `available_balance` DECIMAL(30, 8) DEFAULT 0 COMMENT '下单可用余额',
    `max_withdraw_amount` DECIMAL(30, 8) DEFAULT 0 COMMENT '最大可转出余额',
    `futures_type` VARCHAR(10) NOT NULL COMMENT '合约类型(USDM/COINM)',
    `snapshot_time` DATETIME NOT NULL COMMENT '快照时间',
    `created` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by` BIGINT DEFAULT NULL COMMENT '创建人ID',
    `updated` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by` BIGINT DEFAULT NULL COMMENT '更新人ID',
    `version` BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_futures_account_asset` (`account_id`, `asset`, `futures_type`),
    KEY `idx_futures_time` (`snapshot_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合约余额表';

-- 4. 理财余额表
DROP TABLE IF EXISTS `binance_earn_balance`;
CREATE TABLE `binance_earn_balance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id` BIGINT NOT NULL COMMENT 'Binance账户ID',
    `asset` VARCHAR(20) NOT NULL COMMENT '资产名称',
    `total_amount` DECIMAL(30, 8) NOT NULL COMMENT '总持有数量',
    `collateral_amount` DECIMAL(30, 8) DEFAULT 0 COMMENT '抵押数量',
    `locked_amount` DECIMAL(30, 8) DEFAULT 0 COMMENT '锁定数量',
    `flexible_amount` DECIMAL(30, 8) DEFAULT 0 COMMENT '活期数量',
    `product_type` VARCHAR(20) DEFAULT NULL COMMENT '产品类型',
    `snapshot_time` DATETIME NOT NULL COMMENT '快照时间',
    `created` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `created_by` BIGINT DEFAULT NULL COMMENT '创建人ID',
    `updated` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updated_by` BIGINT DEFAULT NULL COMMENT '更新人ID',
    `version` BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (`id`),
    KEY `idx_earn_account_asset` (`account_id`, `asset`),
    KEY `idx_earn_time` (`snapshot_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='理财余额表';
