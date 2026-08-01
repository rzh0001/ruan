package com.ruanzh.sys.service;

import com.ruanzh.base.BaseService;
import com.ruanzh.sys.entity.SysConfig;

import java.util.Map;

/**
 * 系统配置表 服务层。
 *
 * @author ruanzh
 * @since 1.0
 */
public interface SysConfigService extends BaseService<SysConfig> {

    /**
     * 根据参数键名获取配置值
     *
     * @param configKey 参数键名
     * @return 配置值，如果不存在返回null
     */
    String getConfigValue(String configKey);

    /**
     * 根据参数键名获取配置值，如果不存在返回默认值
     *
     * @param configKey    参数键名
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    String getConfigValue(String configKey, String defaultValue);

    /**
     * 获取全部配置Map
     *
     * @return 配置Map，key为参数键名，value为参数键值
     */
    Map<String, String> getConfigMap();

    /**
     * 更新或插入配置
     *
     * @param configName  参数名称
     * @param configKey   参数键名
     * @param configValue 参数键值
     * @param remark      备注
     */
    void saveOrUpdateConfig(String configName, String configKey, String configValue, String remark);
}
