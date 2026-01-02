-- 初始化代码生成器配置数据
-- 将默认配置保存到系统配置表中

INSERT INTO sys_config (module, `group`, code, value, remark, created, updated, version) VALUES
('code-generator', 'config', 'author', 'ruanzh', '代码生成器作者', NOW(), NOW(), 0),
('code-generator', 'config', 'packageName', 'com.ruanzh', '包名', NOW(), NOW(), 0),
('code-generator', 'config', 'entityBase', 'com.ruanzh.commons.entity.BaseEntity', '实体基类', NOW(), NOW(), 0),
('code-generator', 'config', 'backendRootDir', 'ruan-modules', '后端根目录', NOW(), NOW(), 0),
('code-generator', 'config', 'entityPath', 'entity', '实体类路径', NOW(), NOW(), 0),
('code-generator', 'config', 'mapperPath', 'dao', 'Mapper路径', NOW(), NOW(), 0),
('code-generator', 'config', 'servicePath', 'service', 'Service路径', NOW(), NOW(), 0),
('code-generator', 'config', 'controllerPath', 'controller', 'Controller路径', NOW(), NOW(), 0),
('code-generator', 'config', 'frontendRootDir', 'ruan-frontend/src/modules', '前端根目录', NOW(), NOW(), 0);