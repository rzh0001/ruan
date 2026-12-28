-- ============================================================================
-- Orca bot 账户初始化（5 个 bot 账户 + 系统角色 user 绑定）
-- ----------------------------------------------------------------------------
-- 仅用于本地/测试新建库；不含任何凭据、API Key、真实/测试项目、任务、成员或通知种子。
-- 全部 INSERT IGNORE + 固定 UUID v7；账户口令写不可登录占位。
-- 随机登录口令与 API Key（按需创建）由 scripts/init-test-bot-credentials.sh
-- 在运行时生成并落库（凭据文件权限 0600，不打印、不提交）。
-- 真实 PM 项目由总助 bot_zongzhi 通过正规 API 创建并成为唯一 project_owner。
-- 生产不加载本脚本（启动期 ProdBotSeedGuard 兜底校验）。
-- ============================================================================

SET NAMES utf8mb4;

-- 5 个 bot 账户（系统角色统一 user，禁止强制改密）
-- password 为不可登录占位；运行 scripts/init-test-bot-credentials.sh 后置入随机 BCrypt 哈希。

INSERT IGNORE INTO sys_account (id, login_name, password, account_type, nickname, mobile, email, avatar, data_scope, status, remark, real_name, is_dept_leader, pwd_update_time, created, version, deleted, delete_time, must_change_password) VALUES

(0x018CC251F60070008000000000000001,'bot_zongzhi','!BOT_PASSWORD_UNSET!',0,'总助','','','',2,1,'Orca bot 总助 - 项目创建者与 owner','总助',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,0,0,0,0),
(0x018CC251F60070008000000000000002,'bot_laoba','!BOT_PASSWORD_UNSET!',0,'老八','','','',2,1,'Orca bot 老八 - 编码/实现测试','老八',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,0,0,0,0),
(0x018CC251F60070008000000000000003,'bot_reviewer','!BOT_PASSWORD_UNSET!',0,'挑剔的阮老师','','','',2,1,'Orca bot 挑剔的阮老师 - 只读评审测试','挑剔的阮老师',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,0,0,0,0),
(0x018CC251F60070008000000000000004,'bot_tester','!BOT_PASSWORD_UNSET!',0,'测试小妹','','','',2,1,'Orca bot 测试小妹 - 测试执行与验证','测试小妹',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,0,0,0,0),
(0x018CC251F60070008000000000000005,'bot_deploy','!BOT_PASSWORD_UNSET!',0,'光头强','','','',2,1,'Orca bot 光头强 - 部署只读确认','光头强',0,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,0,0,0,0);

-- 系统角色 user 绑定

INSERT IGNORE INTO sys_account_role (id, account_id, role_id, created, version, deleted, delete_time) VALUES

(0x018CC251F60170008000000000000001,0x018CC251F60070008000000000000001,0x018CC251F4017C588B8D7F32383C0581,CURRENT_TIMESTAMP,0,0,0),
(0x018CC251F60170008000000000000002,0x018CC251F60070008000000000000002,0x018CC251F4017C588B8D7F32383C0581,CURRENT_TIMESTAMP,0,0,0),
(0x018CC251F60170008000000000000003,0x018CC251F60070008000000000000003,0x018CC251F4017C588B8D7F32383C0581,CURRENT_TIMESTAMP,0,0,0),
(0x018CC251F60170008000000000000004,0x018CC251F60070008000000000000004,0x018CC251F4017C588B8D7F32383C0581,CURRENT_TIMESTAMP,0,0,0),
(0x018CC251F60170008000000000000005,0x018CC251F60070008000000000000005,0x018CC251F4017C588B8D7F32383C0581,CURRENT_TIMESTAMP,0,0,0);
