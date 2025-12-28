package com.ruanzh.dev.service.impl;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.dev.dao.DevGlobalConfigMapper;
import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.service.DevGlobalConfigService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import static com.ruanzh.dev.entity.table.DevGlobalConfigTableDef.DEV_GLOBAL_CONFIG;

/**
 * 开发工具全局配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Service
public class DevGlobalConfigServiceImpl implements DevGlobalConfigService {

    private final DevGlobalConfigMapper devGlobalConfigMapper;

    public DevGlobalConfigServiceImpl(DevGlobalConfigMapper devGlobalConfigMapper) {
        this.devGlobalConfigMapper = devGlobalConfigMapper;
    }

    @Override
    public BaseMapper<DevGlobalConfig> getMapper() {
        return devGlobalConfigMapper;
    }

    @Override
    public Class<DevGlobalConfig> getEntityClass() {
        return DevGlobalConfig.class;
    }

    @Override
    @Cacheable(value = "dev_global_config", key = "'global'")
    public DevGlobalConfig getGlobalConfig() {
        // 查询第一条记录作为全局配置
        DevGlobalConfig config = getMapper().selectOneByQuery(QueryWrapper.create().orderBy(DEV_GLOBAL_CONFIG.ID.asc()));
        
        if (config == null) {
            // 如果没有配置，创建默认配置
            config = createDefaultConfig();
            save(config);
        }
        
        return config;
    }

    /**
     * 更新全局配置
     * @param config 配置信息
     * @return 更新后的配置
     */
    @Override
    @CacheEvict(value = "dev_global_config", key = "'global'")
    public DevGlobalConfig updateGlobalConfig(DevGlobalConfig config) {
        DevGlobalConfig existingConfig = getGlobalConfig();
        
        if (existingConfig != null) {
            // 更新现有配置
            config.setId(existingConfig.getId());
            updateById(config);
        } else {
            // 创建新配置
            save(config);
        }
        
        return config;
    }

    /**
     * 创建默认配置
     * @return 默认配置
     */
    private DevGlobalConfig createDefaultConfig() {
        return DevGlobalConfig.builder()
                .defaultAuthor("ruanzh")
                .defaultVersion("1.0")
                .backendBasePackage("com.ruanzh")
                .backendBaseEntity("com.ruanzh.base.BaseEntity")
                .backendBaseController("com.ruanzh.base.BaseController")
                .backendBaseService("com.ruanzh.base.BaseService")
                .backendEnable(1)
                .backendUseLombok(1)
                .backendUseSwagger(1)
                .backendUseValidation(1)
                .backendUseRecordDto(1)
                .backendModulesPath("ruan-modules")
                .frontendEnable(1)
                .frontendModulesPath("ruan-frontend/src/modules")
                .frontendExcludeColumns("id,created,created_by,updated,updated_by,version")
                .build();
    }
}