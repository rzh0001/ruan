-- 权限系统数据库设计
-- V5__create_permission_system.sql

-- 删除现有表（按依赖关系倒序删除）
DROP TABLE IF EXISTS sys_data_permission;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_role_menu;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_menu;
DROP TABLE IF EXISTS sys_account_role;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_position;
DROP TABLE IF EXISTS sys_dept;

-- 部门表
CREATE TABLE sys_dept (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '部门ID',
    dept_name VARCHAR(50) NOT NULL COMMENT '部门名称',
    parent_id BIGINT DEFAULT 0 COMMENT '父部门ID，0表示顶级部门',
    dept_code VARCHAR(50) UNIQUE COMMENT '部门编码',
    dept_level INT DEFAULT 1 COMMENT '部门层级，1为顶级',
    dept_path VARCHAR(500) COMMENT '部门路径，如：1,2,3',
    leader_account_id BIGINT COMMENT '部门主管账户ID',
    phone VARCHAR(20) COMMENT '联系电话',
    email VARCHAR(50) COMMENT '邮箱',
    status TINYINT DEFAULT 1 COMMENT '状态：1正常，0停用',
    sort_order INT DEFAULT 0 COMMENT '显示顺序',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_parent_id (parent_id),
    INDEX idx_dept_code (dept_code),
    INDEX idx_leader_account_id (leader_account_id)
) COMMENT='部门表';

-- 职位表
CREATE TABLE sys_position (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '职位ID',
    position_name VARCHAR(50) NOT NULL COMMENT '职位名称',
    position_code VARCHAR(50) UNIQUE COMMENT '职位编码',
    position_level INT DEFAULT 1 COMMENT '职位级别，数字越大级别越高',
    description VARCHAR(200) COMMENT '职位描述',
    status TINYINT DEFAULT 1 COMMENT '状态：1正常，0停用',
    sort_order INT DEFAULT 0 COMMENT '显示顺序',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_position_code (position_code)
) COMMENT='职位表';



-- 角色表
CREATE TABLE sys_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '角色ID',
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    role_code VARCHAR(50) UNIQUE COMMENT '角色编码',
    description VARCHAR(200) COMMENT '角色描述',
    data_scope TINYINT DEFAULT 1 COMMENT '数据权限范围：1全部，2本部门及下级，3本部门，4仅本人',
    status TINYINT DEFAULT 1 COMMENT '状态：1正常，0停用',
    sort_order INT DEFAULT 0 COMMENT '显示顺序',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_role_code (role_code)
) COMMENT='角色表';

-- 账户角色关联表
CREATE TABLE sys_account_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    account_id BIGINT NOT NULL COMMENT '账户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    UNIQUE KEY uk_account_role (account_id, role_id),
    FOREIGN KEY (account_id) REFERENCES sys_account(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
) COMMENT='账户角色关联表';

-- 菜单表
CREATE TABLE sys_menu (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '菜单ID',
    menu_name VARCHAR(50) NOT NULL COMMENT '菜单名称',
    menu_code VARCHAR(100) UNIQUE COMMENT '菜单编码',
    parent_id BIGINT DEFAULT 0 COMMENT '父菜单ID，0表示顶级菜单',
    menu_type TINYINT DEFAULT 1 COMMENT '菜单类型：1目录，2菜单，3按钮',
    path VARCHAR(200) COMMENT '路由路径',
    component VARCHAR(200) COMMENT '组件路径',
    redirect VARCHAR(200) COMMENT '重定向路径',
    icon VARCHAR(50) COMMENT '图标',
    title VARCHAR(50) COMMENT '菜单标题',
    is_hidden TINYINT DEFAULT 0 COMMENT '是否隐藏：1隐藏，0显示',
    is_cache TINYINT DEFAULT 1 COMMENT '是否缓存：1缓存，0不缓存',
    is_affix TINYINT DEFAULT 0 COMMENT '是否固定：1固定，0不固定',
    permission_code VARCHAR(100) COMMENT '权限标识',
    sort_order INT DEFAULT 0 COMMENT '显示顺序',
    status TINYINT DEFAULT 1 COMMENT '状态：1正常，0停用',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_menu_code (menu_code),
    INDEX idx_parent_id (parent_id),
    INDEX idx_permission_code (permission_code)
) COMMENT='菜单表';

-- 权限表（接口权限）
CREATE TABLE sys_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '权限ID',
    permission_name VARCHAR(50) NOT NULL COMMENT '权限名称',
    permission_code VARCHAR(100) UNIQUE COMMENT '权限编码',
    permission_type TINYINT DEFAULT 3 COMMENT '权限类型：3接口权限',
    resource_url VARCHAR(200) COMMENT '资源URL',
    request_method VARCHAR(10) COMMENT '请求方法：GET,POST,PUT,DELETE等',
    description VARCHAR(200) COMMENT '权限描述',
    sort_order INT DEFAULT 0 COMMENT '显示顺序',
    status TINYINT DEFAULT 1 COMMENT '状态：1正常，0停用',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_permission_code (permission_code),
    INDEX idx_resource_url (resource_url)
) COMMENT='权限表';

-- 角色菜单关联表
CREATE TABLE sys_role_menu (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    menu_id BIGINT NOT NULL COMMENT '菜单ID',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    UNIQUE KEY uk_role_menu (role_id, menu_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
    FOREIGN KEY (menu_id) REFERENCES sys_menu(id) ON DELETE CASCADE
) COMMENT='角色菜单关联表';

-- 角色权限关联表
CREATE TABLE sys_role_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    UNIQUE KEY uk_role_permission (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES sys_permission(id) ON DELETE CASCADE
) COMMENT='角色权限关联表';

-- 数据权限表（用于记录账户被分配处理的具体数据）
CREATE TABLE sys_data_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT 'ID',
    account_id BIGINT NOT NULL COMMENT '账户ID',
    data_type VARCHAR(50) NOT NULL COMMENT '数据类型（如：order, task等）',
    data_id BIGINT NOT NULL COMMENT '数据ID',
    permission_type TINYINT DEFAULT 1 COMMENT '权限类型：1查看，2编辑，3删除',
    assigned_by BIGINT COMMENT '分配人ID',
    assigned_time DATETIME COMMENT '分配时间',
    expire_time DATETIME COMMENT '过期时间',
    status TINYINT DEFAULT 1 COMMENT '状态：1有效，0无效',
    created DATETIME COMMENT '创建时间',
    created_by BIGINT COMMENT '创建人',
    updated DATETIME COMMENT '更新时间',
    updated_by BIGINT COMMENT '更新人',
    version INT DEFAULT 0 COMMENT '版本号',
    INDEX idx_account_data (account_id, data_type, data_id),
    INDEX idx_assigned_by (assigned_by),
    FOREIGN KEY (account_id) REFERENCES sys_account(id) ON DELETE CASCADE
) COMMENT='数据权限表';

-- 初始化数据

-- 插入默认部门
INSERT INTO sys_dept (id, dept_name, parent_id, dept_code, dept_level, dept_path, sort_order) VALUES
(1, '总公司', 0, 'ROOT', 1, '1', 1),
(2, '技术部', 1, 'TECH', 2, '1,2', 1),
(3, '市场部', 1, 'MARKET', 2, '1,3', 2),
(4, '财务部', 1, 'FINANCE', 2, '1,4', 3),
(5, '前端组', 2, 'FRONTEND', 3, '1,2,5', 1),
(6, '后端组', 2, 'BACKEND', 3, '1,2,6', 2);

-- 插入默认职位
INSERT INTO sys_position (id, position_name, position_code, position_level, description) VALUES
(1, '总经理', 'CEO', 10, '公司最高管理者'),
(2, '部门经理', 'MANAGER', 8, '部门负责人'),
(3, '组长', 'TEAM_LEADER', 6, '小组负责人'),
(4, '高级工程师', 'SENIOR_ENGINEER', 5, '高级技术人员'),
(5, '工程师', 'ENGINEER', 4, '普通技术人员'),
(6, '初级工程师', 'JUNIOR_ENGINEER', 3, '初级技术人员');

-- 插入默认角色
INSERT INTO sys_role (id, role_name, role_code, description, data_scope) VALUES
(1, '超级管理员', 'SUPER_ADMIN', '系统超级管理员，拥有所有权限', 1),
(2, '部门主管', 'DEPT_MANAGER', '部门主管，可查看本部门及下级部门数据', 2),
(3, '普通员工', 'EMPLOYEE', '普通员工，只能查看自己的数据', 4);

-- 插入默认菜单
INSERT INTO sys_menu (id, menu_name, menu_code, parent_id, menu_type, path, component, icon, title, permission_code, sort_order) VALUES
(1, '系统管理', 'system', 0, 1, '/system', 'Layout', 'system', '系统管理', 'system', 1),
(2, '账户管理', 'system:account', 1, 2, '/system/account', 'system/account/index', 'user', '账户管理', 'system:account:view', 1),
(3, '部门管理', 'system:dept', 1, 2, '/system/dept', 'system/dept/index', 'tree', '部门管理', 'system:dept:view', 2),
(4, '角色管理', 'system:role', 1, 2, '/system/role', 'system/role/index', 'peoples', '角色管理', 'system:role:view', 3),
(5, '菜单管理', 'system:menu', 1, 2, '/system/menu', 'system/menu/index', 'tree-table', '菜单管理', 'system:menu:view', 4),
(6, '权限管理', 'system:permission', 1, 2, '/system/permission', 'system/permission/index', 'lock', '权限管理', 'system:permission:view', 5),

-- 用户管理按钮
(10, '新增用户', 'system:account:add', 2, 3, '', '', '', '新增用户', 'system:account:add', 1),
(11, '编辑用户', 'system:account:edit', 2, 3, '', '', '', '编辑用户', 'system:account:edit', 2),
(12, '删除用户', 'system:account:delete', 2, 3, '', '', '', '删除用户', 'system:account:delete', 3),
(13, '重置密码', 'system:account:reset', 2, 3, '', '', '', '重置密码', 'system:account:reset', 4),

-- 部门管理按钮
(20, '新增部门', 'system:dept:add', 3, 3, '', '', '', '新增部门', 'system:dept:add', 1),
(21, '编辑部门', 'system:dept:edit', 3, 3, '', '', '', '编辑部门', 'system:dept:edit', 2),
(22, '删除部门', 'system:dept:delete', 3, 3, '', '', '', '删除部门', 'system:dept:delete', 3),

-- 角色管理按钮
(30, '新增角色', 'system:role:add', 4, 3, '', '', '', '新增角色', 'system:role:add', 1),
(31, '编辑角色', 'system:role:edit', 4, 3, '', '', '', '编辑角色', 'system:role:edit', 2),
(32, '删除角色', 'system:role:delete', 4, 3, '', '', '', '删除角色', 'system:role:delete', 3),
(33, '分配权限', 'system:role:assign', 4, 3, '', '', '', '分配权限', 'system:role:assign', 4);

-- 插入默认接口权限
INSERT INTO sys_permission (id, permission_name, permission_code, resource_url, request_method, description) VALUES
(1, '查看用户列表', 'system:account:view', '/api/system/accounts', 'GET', '查看用户列表接口'),
(2, '新增用户', 'system:account:add', '/api/system/accounts', 'POST', '新增用户接口'),
(3, '编辑用户', 'system:account:edit', '/api/system/accounts/*', 'PUT', '编辑用户接口'),
(4, '删除用户', 'system:account:delete', '/api/system/accounts/*', 'DELETE', '删除用户接口'),
(5, '重置密码', 'system:account:reset', '/api/system/accounts/*/reset-password', 'POST', '重置用户密码接口'),

(10, '查看部门列表', 'system:dept:view', '/api/system/depts', 'GET', '查看部门列表接口'),
(11, '新增部门', 'system:dept:add', '/api/system/depts', 'POST', '新增部门接口'),
(12, '编辑部门', 'system:dept:edit', '/api/system/depts/*', 'PUT', '编辑部门接口'),
(13, '删除部门', 'system:dept:delete', '/api/system/depts/*', 'DELETE', '删除部门接口'),

(20, '查看角色列表', 'system:role:view', '/api/system/roles', 'GET', '查看角色列表接口'),
(21, '新增角色', 'system:role:add', '/api/system/roles', 'POST', '新增角色接口'),
(22, '编辑角色', 'system:role:edit', '/api/system/roles/*', 'PUT', '编辑角色接口'),
(23, '删除角色', 'system:role:delete', '/api/system/roles/*', 'DELETE', '删除角色接口'),
(24, '分配权限', 'system:role:assign', '/api/system/roles/*/permissions', 'POST', '为角色分配权限接口');

-- 为超级管理员角色分配所有菜单
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6),
(1, 10), (1, 11), (1, 12), (1, 13),
(1, 20), (1, 21), (1, 22),
(1, 30), (1, 31), (1, 32), (1, 33);

-- 为超级管理员角色分配所有权限
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5),
(1, 10), (1, 11), (1, 12), (1, 13),
(1, 20), (1, 21), (1, 22), (1, 23), (1, 24);