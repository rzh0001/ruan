-- ============================================================================
-- V19: 任务日志执行状态字典
--
-- 说明：
-- 1. job_log.status 的语义为 0=成功、1=失败，与通用是否字典相反；
-- 2. 新增独立字典，避免继续复用 YES_NO 导致标签与颜色反转；
-- 3. 固定 UUID v7 与 INSERT IGNORE，重复执行安全；不修改已发布迁移。
-- ============================================================================

INSERT IGNORE INTO sys_dict (id, dict_name, dict_code, description)
VALUES (
  UUID_TO_BIN('0191d770-0000-7000-8000-000000001901'),
  '任务执行状态', 'job_exec_status', '定时任务日志执行状态：0成功、1失败'
);

INSERT IGNORE INTO sys_dict_data (id, dict_code, dict_label, dict_value, sort_order, tag_color, remark)
VALUES (
  UUID_TO_BIN('0191d770-0000-7000-8000-000000001902'),
  'job_exec_status', '成功', '0', 1, '#52c41a', '任务执行成功'
), (
  UUID_TO_BIN('0191d770-0000-7000-8000-000000001903'),
  'job_exec_status', '失败', '1', 2, '#ff4d4f', '任务执行失败'
);
