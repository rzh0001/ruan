-- 修复早期以错误字符集写入的 testuser 昵称乱码，恢复正常中文展示。
UPDATE sys_account
SET nickname = '测试用户'
WHERE login_name = 'testuser';
