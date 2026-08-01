package com.ruanzh.sys.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.base.BaseServiceImpl;
import com.ruanzh.sys.entity.SysConfig;
import com.ruanzh.sys.dao.SysConfigMapper;
import com.ruanzh.sys.service.SysConfigService;
import com.ruanzh.ErrorCode;
import com.ruanzh.web.exception.BusinessException;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.ruanzh.sys.entity.table.SysConfigTableDef.SYS_CONFIG;

/**
 * 系统配置表 服务层实现。
 *
 * @author ruanzh
 * @since 1.0
 */
@Slf4j
@Service
public class SysConfigServiceImpl extends BaseServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {

    /**
     * 创建前检查：校验参数键名唯一性，写入后自动失效缓存
     */
    @Override
    @CacheEvict(value = "sys:config", allEntries = true)
    public SysConfig createCheck(SysConfig entity) {
        log.debug("执行系统配置创建前检查: {}", entity);

        // 参数键名唯一性检查
        if (entity.getConfigKey() == null || entity.getConfigKey().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "参数键名不能为空");
        }
        SysConfig existing = getByConfigKey(entity.getConfigKey());
        if (existing != null) {
            throw new BusinessException(ErrorCode.DATA_EXISTS, "参数键名已存在: " + entity.getConfigKey());
        }

        return entity;
    }

    /**
     * 更新前检查：校验参数键名唯一性，写入后自动失效缓存
     */
    @Override
    @CacheEvict(value = "sys:config", allEntries = true)
    public SysConfig updateCheck(SysConfig entity) {
        log.debug("执行系统配置更新前检查: {}", entity);

        // 检查实体是否存在
        SysConfig existingEntity = getById(entity.getId());
        if (existingEntity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "系统配置不存在，无法更新，ID: " + entity.getId());
        }

        // 参数键名唯一性检查（排除自身）
        if (entity.getConfigKey() == null || entity.getConfigKey().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.DATA_INVALID, "参数键名不能为空");
        }
        SysConfig duplicate = getByConfigKey(entity.getConfigKey());
        if (duplicate != null && !duplicate.getId().equals(entity.getId())) {
            throw new BusinessException(ErrorCode.DATA_EXISTS, "参数键名已存在: " + entity.getConfigKey());
        }

        return entity;
    }

    /**
     * 删除前检查，删除后自动失效缓存
     */
    @Override
    @CacheEvict(value = "sys:config", allEntries = true)
    public SysConfig deleteCheck(java.io.Serializable id) {
        log.debug("执行删除前检查: id={}", id);

        // 检查实体是否存在
        SysConfig entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.DATA_NOT_FOUND, "系统配置不存在，无法删除，ID: " + id);
        }

        return entity;
    }

    @Override
    public String getConfigValue(String configKey) {
        return getConfigValue(configKey, null);
    }

    @Override
    @Cacheable(value = "sys:config", key = "#configKey")
    public String getConfigValue(String configKey, String defaultValue) {
        SysConfig config = getByConfigKey(configKey);
        return config != null ? config.getConfigValue() : defaultValue;
    }

    @Override
    public Map<String, String> getConfigMap() {
        List<SysConfig> configs = list();
        return configs.stream()
                .collect(Collectors.toMap(SysConfig::getConfigKey, SysConfig::getConfigValue));
    }

    @Override
    @CacheEvict(value = "sys:config", allEntries = true)
    public void saveOrUpdateConfig(String configName, String configKey, String configValue, String remark) {
        SysConfig existingConfig = getByConfigKey(configKey);

        if (existingConfig != null) {
            // 更新现有配置
            existingConfig.setConfigName(configName);
            existingConfig.setConfigValue(configValue);
            existingConfig.setRemark(remark);
            updateById(existingConfig);
            log.debug("更新配置: configKey={}, configValue={}", configKey, configValue);
        } else {
            // 插入新配置
            SysConfig newConfig = SysConfig.builder()
                    .configName(configName)
                    .configKey(configKey)
                    .configValue(configValue)
                    .remark(remark)
                    .build();
            save(newConfig);
            log.debug("新增配置: configKey={}, configValue={}", configKey, configValue);
        }
    }

    /**
     * 根据参数键名查询配置
     */
    private SysConfig getByConfigKey(String configKey) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(SYS_CONFIG.CONFIG_KEY.eq(configKey));
        return getOne(queryWrapper);
    }
}
