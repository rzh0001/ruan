-- =============================================
-- V7: 分享备注 + 分享人昵称
-- =============================================

ALTER TABLE sys_user_file_share
ADD COLUMN remark          VARCHAR(500)  DEFAULT NULL COMMENT '分享备注' AFTER download_count,
ADD COLUMN sharer_nickname VARCHAR(100)  DEFAULT NULL COMMENT '分享人昵称' AFTER remark;
