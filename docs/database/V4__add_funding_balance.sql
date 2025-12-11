-- ----------------------------
-- Table structure for binance_funding_balance
-- ----------------------------
DROP TABLE IF EXISTS `binance_funding_balance`;
CREATE TABLE `binance_funding_balance`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `account_id` bigint(20) NOT NULL COMMENT 'Binance账户ID',
  `asset` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '资产名称',
  `free` decimal(30, 10) NULL DEFAULT NULL COMMENT '可用余额',
  `locked` decimal(30, 10) NULL DEFAULT NULL COMMENT '冻结余额 (资金账户锁定)',
  `freeze` decimal(30, 10) NULL DEFAULT NULL COMMENT '冻结余额 (交易锁定)',
  `withdrawing` decimal(30, 10) NULL DEFAULT NULL COMMENT '提现中',
  `btc_valuation` decimal(30, 10) NULL DEFAULT NULL COMMENT 'BTC估值',
  `snapshot_time` datetime NULL DEFAULT NULL COMMENT '快照时间',
  `created` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `created_by` bigint(20) NULL DEFAULT NULL COMMENT '创建人',
  `updated` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `updated_by` bigint(20) NULL DEFAULT NULL COMMENT '更新人',
  `version` bigint(20) NULL DEFAULT 0 COMMENT '乐观锁',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_account_asset`(`account_id`, `asset`) USING BTREE,
  INDEX `idx_snapshot_time`(`snapshot_time`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'Binance资金账户余额表' ROW_FORMAT = Dynamic;
