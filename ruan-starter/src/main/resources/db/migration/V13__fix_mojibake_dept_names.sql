-- 修复早期以错误字符集写入的两条部门名称乱码，恢复正常中文展示。
UPDATE sys_dept
SET dept_name = '研发部'
WHERE id = UUID_TO_BIN('018cc251-f500-0000-0000-000000000002');

UPDATE sys_dept
SET dept_name = '运维部'
WHERE id = UUID_TO_BIN('018cc251-f500-0000-0000-000000000003');
