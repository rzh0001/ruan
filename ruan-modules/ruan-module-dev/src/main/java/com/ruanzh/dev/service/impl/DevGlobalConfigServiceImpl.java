package com.ruanzh.dev.service.impl;

import com.ruanzh.dev.entity.DevGlobalConfig;
import com.ruanzh.dev.dao.DevGlobalConfigMapper;
import com.ruanzh.dev.service.DevGlobalConfigService;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.mybatisflex.core.BaseMapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 开发工具全局配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevGlobalConfigServiceImpl  implements DevGlobalConfigService{

    private final DevGlobalConfigMapper devGlobalConfigMapper;

    @Override
    public BaseMapper<DevGlobalConfig> getMapper() {
        return devGlobalConfigMapper;
    }

    @Override
    public Class<DevGlobalConfig> getEntityClass() {
        return DevGlobalConfig.class;
    }

    @Override
    public DevGlobalConfig getGlobalConfig() {
        // 查询第一条配置记录
        List<DevGlobalConfig> configs = devGlobalConfigMapper.selectAll();
        
        if (configs.isEmpty()) {
            // 如果没有配置，创建默认配置
            return createDefaultConfig();
        }
        
        return configs.get(0);
    }
    
    @Override
    public DevGlobalConfig updateGlobalConfig(DevGlobalConfig config) {
        // 查询是否已存在配置
        List<DevGlobalConfig> existingConfigs = devGlobalConfigMapper.selectAll();
        
        if (existingConfigs.isEmpty()) {
            // 如果不存在，创建新配置
            config.setCreated(LocalDateTime.now());
            config.setUpdated(LocalDateTime.now());
            devGlobalConfigMapper.insert(config);
            return config;
        } else {
            // 如果存在，更新第一条配置
            DevGlobalConfig existingConfig = existingConfigs.get(0);
            config.setId(existingConfig.getId());
            config.setCreated(existingConfig.getCreated());
            config.setUpdated(LocalDateTime.now());
            devGlobalConfigMapper.update(config);
            return config;
        }
    }
    
    /**
     * 创建默认配置
     */
    private DevGlobalConfig createDefaultConfig() {
        DevGlobalConfig defaultConfig = DevGlobalConfig.builder()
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
                .frontendExcludeColumns("id,created,updated,createdBy,updatedBy,version")
                .build();
        
        defaultConfig.setCreated(LocalDateTime.now());
        defaultConfig.setUpdated(LocalDateTime.now());
        
        devGlobalConfigMapper.insert(defaultConfig);
        log.info("创建默认全局配置: {}", defaultConfig);
        
        return defaultConfig;
    }

    /**
     * 创建前检查
     * 子类可以重写此方法实现创建前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public DevGlobalConfig createCheck(DevGlobalConfig entity) {
        // TODO: 实现创建前的业务检查逻辑
        // 例如：数据验证、重复性检查、默认值设置等
        log.debug("执行创建前检查: {}", entity);
        
        return entity;
    }

    /**
     * 更新前检查
     * 子类可以重写此方法实现更新前的业务检查和数据处理
     * 
     * @param entity 实体对象
     * @return 处理后的实体
     */
    @Override
    public DevGlobalConfig updateCheck(DevGlobalConfig entity) {
        // TODO: 实现更新前的业务检查逻辑
        // 例如：数据验证、权限检查、版本控制等
        log.debug("执行更新前检查: {}", entity);
        
        return entity;
    }

    /**
     * 删除前检查
     * 子类可以重写此方法实现删除前的业务检查
     * 
     * @param id 实体ID
     * @return 要删除的实体（用于删除后处理）
     * @throws RuntimeException 当实体不存在或不允许删除时抛出异常
     */
    @Override
    public DevGlobalConfig deleteCheck(java.io.Serializable id) {
        // TODO: 实现删除前的业务检查逻辑
        // 例如：关联数据检查、权限验证、业务规则验证等
        log.debug("执行删除前检查: id={}", id);
        
        // 检查实体是否存在
        DevGlobalConfig entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("开发工具全局配置表不存在，无法删除，ID: " + id);
        }
        
        // TODO: 添加具体的业务检查逻辑
        
        return entity;
    }

}